package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Server-authoritative, rideable combat form for True Several Thousand Hands. */
public final class TrueSeveralThousandHandsEntity extends Entity {
    private static final String OWNER_KEY = "Owner";
    private static final String TARGET_KEY = "SalvoTarget";
    private static final String DIRECT_AIM_KEY = "DirectAimMode";
    private static final EntityDataAccessor<Boolean> DIRECT_AIM = SynchedEntityData.defineId(
            TrueSeveralThousandHandsEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double MOVEMENT_SPEED = 0.45D;
    private static final int CHAKRA_DRAIN_PER_TICK = 50;
    private static final int CHAKRA_PER_DAMAGE = 100;
    private static final int CONTROL_TIMEOUT_TICKS = 12;
    private static final int MAX_PENDING_SHATTER_BLOCKS = 4096;
    private static final int SHATTER_BLOCK_UPDATE_BUDGET = 256;
    private static final int TARGET_SCAN_INTERVAL_TICKS = 20;
    private static final double TARGET_RANGE_SQR = 700.0D * 700.0D;
    private static final int[] RING_COUNTS = {20, 26, 32, 38, 44, 50};
    private static final int ARM_COUNT = 210;
    private static final double SEAT_HEIGHT = 66.0D;
    private static final double SEAT_FORWARD_OFFSET = 23.0D;

    @Nullable
    private UUID ownerUuid;
    @Nullable
    private UUID salvoTargetUuid;
    private float controlStrafe;
    private float controlForward;
    private float controlYaw;
    private float controlPitch;
    private int lastControlTick = Integer.MIN_VALUE;
    private BlockPos lastShatterPlane = BlockPos.ZERO;
    private final ArrayDeque<BlockPos> pendingShatterBlocks = new ArrayDeque<>();
    private final Set<BlockPos> pendingShatterIndex = new HashSet<>();
    private final List<Integer> armOrder = new ArrayList<>(ARM_COUNT);
    private final List<UUID> activeDragons = new ArrayList<>();
    private int nextArm;
    /** Fractional launches carried between ticks so any per-second rate from the panel is honoured. */
    private double launchCredit;

    public TrueSeveralThousandHandsEntity(EntityType<? extends TrueSeveralThousandHandsEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setInvulnerable(false);
        for (int arm = 0; arm < ARM_COUNT; arm++) {
            armOrder.add(arm);
        }
    }

    public void setOwnerUuid(UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
        Collections.shuffle(armOrder, new java.util.Random(ownerUuid.getMostSignificantBits() ^ ownerUuid.getLeastSignificantBits()));
    }

    public void setSalvoTarget(LivingEntity target) {
        salvoTargetUuid = target.getUUID();
    }

    public boolean isDirectAimMode() {
        return entityData.get(DIRECT_AIM);
    }

    public void toggleAttackMode(ServerPlayer owner) {
        boolean direct = !isDirectAimMode();
        entityData.set(DIRECT_AIM, direct);
        if (direct) {
            salvoTargetUuid = null;
        } else {
            LivingEntity lastTarget = owner.getLastHurtMob();
            if (lastTarget != null && lastTarget.isAlive() && lastTarget.level() == level()) {
                salvoTargetUuid = lastTarget.getUUID();
            }
        }
        owner.displayClientMessage(ModText.text(direct
                ? "message.true_hands.mode.direct"
                : "message.true_hands.mode.tracking"), true);
    }

    public boolean isOwnedBy(UUID candidate) {
        return candidate.equals(ownerUuid);
    }

    public void acceptControl(float strafe, float forward, float yaw, float pitch) {
        controlStrafe = strafe;
        controlForward = forward;
        controlYaw = yaw;
        controlPitch = pitch;
        lastControlTick = tickCount;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DIRECT_AIM, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ownerUuid = tag.hasUUID(OWNER_KEY) ? tag.getUUID(OWNER_KEY) : null;
        salvoTargetUuid = tag.hasUUID(TARGET_KEY) ? tag.getUUID(TARGET_KEY) : null;
        entityData.set(DIRECT_AIM, tag.getBoolean(DIRECT_AIM_KEY));
        if (ownerUuid != null) {
            setOwnerUuid(ownerUuid);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) {
            tag.putUUID(OWNER_KEY, ownerUuid);
        }
        if (salvoTargetUuid != null) {
            tag.putUUID(TARGET_KEY, salvoTargetUuid);
        }
        tag.putBoolean(DIRECT_AIM_KEY, isDirectAimMode());
    }

    @Override
    public void tick() {
        super.tick();
        noPhysics = true;
        setNoGravity(true);

        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        ServerPlayer owner = resolveOwner(serverLevel);
        if (owner == null || !owner.isAlive() || owner.level() != serverLevel) {
            deactivate(false);
            return;
        }

        if (owner.getVehicle() != this && !owner.startRiding(this, true)) {
            deactivate(false);
            return;
        }

        if (PlayerSkillData.drainChakra(owner, CHAKRA_DRAIN_PER_TICK) < CHAKRA_DRAIN_PER_TICK) {
            owner.displayClientMessage(ModText.text("message.true_hands.exhausted"), true);
            deactivate(false);
            return;
        }

        tickMovement(serverLevel);
        processPendingShatter(serverLevel);
        tickArmSalvo(serverLevel, owner);
        owner.fallDistance = 0.0F;
        owner.setDeltaMovement(Vec3.ZERO);
    }

    private void tickMovement(ServerLevel level) {
        if (tickCount - lastControlTick > CONTROL_TIMEOUT_TICKS) {
            controlStrafe = 0.0F;
            controlForward = 0.0F;
        }

        float inputLength = Mth.sqrt(controlStrafe * controlStrafe + controlForward * controlForward);
        if (inputLength < 0.01F) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }

        float strafe = controlStrafe / Math.max(1.0F, inputLength);
        float forward = controlForward / Math.max(1.0F, inputLength);
        double yawRadians = Math.toRadians(controlYaw);
        Vec3 movement = new Vec3(
                (-Math.sin(yawRadians) * forward + Math.cos(yawRadians) * strafe) * MOVEMENT_SPEED,
                0.0D,
                (Math.cos(yawRadians) * forward + Math.sin(yawRadians) * strafe) * MOVEMENT_SPEED
        );

        setYRot(controlYaw);
        yRotO = controlYaw;
        shatterObstacles(level, movement);
        setDeltaMovement(movement);
        move(MoverType.SELF, movement);
    }

    private void shatterObstacles(ServerLevel level, Vec3 movement) {
        Vec3 direction = movement.normalize();
        Vec3 right = new Vec3(direction.z, 0.0D, -direction.x);
        Vec3 planeCenter = position().add(direction.scale(20.0D));
        BlockPos planeBlock = BlockPos.containing(planeCenter);
        if (planeBlock.equals(lastShatterPlane)) {
            return;
        }
        lastShatterPlane = planeBlock;

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int side = -24; side <= 24; side++) {
            for (int y = 0; y <= 72; y++) {
                if (pendingShatterBlocks.size() >= MAX_PENDING_SHATTER_BLOCKS) {
                    return;
                }
                double x = planeCenter.x + right.x * side;
                double z = planeCenter.z + right.z * side;
                cursor.set(Mth.floor(x), Mth.floor(getY() + y), Mth.floor(z));
                if (!level.hasChunkAt(cursor)) {
                    continue;
                }

                BlockState state = level.getBlockState(cursor);
                if (state.isAir() || state.getDestroySpeed(level, cursor) < 0.0F) {
                    continue;
                }

                BlockPos queuedPos = cursor.immutable();
                if (pendingShatterIndex.add(queuedPos)) {
                    pendingShatterBlocks.addLast(queuedPos);
                }
            }
        }
    }

    private void processPendingShatter(ServerLevel level) {
        int destroyed = 0;
        int processed = 0;
        while (processed++ < SHATTER_BLOCK_UPDATE_BUDGET && !pendingShatterBlocks.isEmpty()) {
            BlockPos brokenPos = pendingShatterBlocks.removeFirst();
            pendingShatterIndex.remove(brokenPos);
            if (!level.hasChunkAt(brokenPos)) {
                continue;
            }
            BlockState state = level.getBlockState(brokenPos);
            if (state.isAir() || state.getDestroySpeed(level, brokenPos) < 0.0F) {
                continue;
            }

            // Client update only: thousands of neighbour cascades in one server tick
            // were the second True Hands freeze source. Lighting/chunk state still
            // updates, while redstone and shape cascades are not recursively fanned out.
            if (!ShinobiTerrainProtection.canDamage(level, brokenPos)) continue;
            level.setBlock(brokenPos, Blocks.AIR.defaultBlockState(), 2);
            if ((destroyed & 31) == 0) {
                level.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, state),
                        brokenPos.getX() + 0.5D,
                        brokenPos.getY() + 0.5D,
                        brokenPos.getZ() + 0.5D,
                        10,
                        0.45D,
                        0.45D,
                        0.45D,
                        0.12D
                );
            }
            destroyed++;
        }

        if (destroyed > 0 && tickCount % 4 == 0) {
            level.playSound(null, blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 3.0F, 0.55F);
        }
    }

    private void tickArmSalvo(ServerLevel level, ServerPlayer owner) {
        Iterator<UUID> iterator = activeDragons.iterator();
        while (iterator.hasNext()) {
            Entity entity = level.getEntity(iterator.next());
            if (!(entity instanceof WoodDragonProjectileEntity) || !entity.isAlive()) {
                iterator.remove();
            }
        }

        int perSecond = PerformanceSettings.get(level.getServer()).trueHandsPerSecond();
        launchCredit = Math.min(launchCredit + perSecond / 20.0D, perSecond / 20.0D + 1.0D);
        int available = PerformanceSettings.maxActiveHands(perSecond) - activeDragons.size();
        int launches = Math.min((int)launchCredit, Math.max(0, available));
        if (launches <= 0) return;

        boolean directAim = isDirectAimMode();
        LivingEntity target = directAim ? null : resolveCombatTarget(level, owner);
        if (!directAim && (target == null || target == owner || target.distanceToSqr(this) > TARGET_RANGE_SQR)) {
            return;
        }
        Vec3 directDirection = Vec3.directionFromRotation(controlPitch, controlYaw).normalize();
        Vec3 directAimPoint = null;
        if (directAim) {
            Vec3 rayStart = owner.getEyePosition();
            Vec3 rayEnd = rayStart.add(directDirection.scale(Math.sqrt(TARGET_RANGE_SQR)));
            HitResult hit = level.clip(new ClipContext(
                    rayStart,
                    rayEnd,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    owner));
            directAimPoint = hit.getType() == HitResult.Type.MISS ? rayEnd : hit.getLocation();
        }
        for (int launch = 0; launch < launches; launch++) {
            int armIndex = armOrder.get(nextArm++ % ARM_COUNT);
            Vec3 launchPosition = loadedArmLaunchPosition(level, armIndex);
            WoodDragonProjectileEntity dragon = directAim
                    ? WoodDragonProjectileEntity.fromTrueHandsDirect(
                            level, owner, launchPosition, directAimPoint.subtract(launchPosition), getUUID())
                    : WoodDragonProjectileEntity.fromTrueHands(
                            level, owner, launchPosition, target, getUUID());
            level.addFreshEntity(dragon);
            activeDragons.add(dragon.getUUID());
        }
        launchCredit -= launches;

        if (launches > 0 && tickCount % 8 == 0) {
            level.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.4F, 1.45F);
        }
    }

    private Vec3 loadedArmLaunchPosition(ServerLevel level, int armIndex) {
        Vec3 intended = armLaunchPosition(armIndex);
        if (level.hasChunkAt(BlockPos.containing(intended))) {
            return intended;
        }

        // Outer arms can sit beyond the server view distance. Never let projectile
        // creation synchronously request those chunks; use the farthest loaded point
        // on the same arm ray instead. A client could not see an unloaded endpoint.
        Vec3 center = position().add(0.0D, SEAT_HEIGHT, 0.0D);
        for (int step = 19; step >= 0; step--) {
            Vec3 candidate = center.lerp(intended, step / 20.0D);
            if (level.hasChunkAt(BlockPos.containing(candidate))) {
                return candidate;
            }
        }
        return center;
    }

    private Vec3 armLaunchPosition(int armIndex) {
        int ring = 0;
        int indexInRing = armIndex;
        while (ring < RING_COUNTS.length - 1 && indexInRing >= RING_COUNTS[ring]) {
            indexInRing -= RING_COUNTS[ring++];
        }
        int count = RING_COUNTS[ring];
        double angle = Math.toRadians(-102.0D + indexInRing * (204.0D / Math.max(1, count - 1)));
        double localX = Math.sin(angle) * (205.0D + ring * 7.0D);
        double localY = 48.0D + Math.cos(angle) * (186.0D + ring * 6.0D);
        double localZ = (ring - 2.5D) * 4.0D + Math.cos(angle) * 10.0D;
        double yaw = Math.toRadians(getYRot());
        Vec3 right = new Vec3(Math.cos(yaw), 0.0D, Math.sin(yaw));
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        return position().add(right.scale(localX)).add(forward.scale(localZ)).add(0.0D, localY, 0.0D);
    }

    @Nullable
    private ServerPlayer resolveOwner(ServerLevel level) {
        return ownerUuid == null ? null : level.getServer().getPlayerList().getPlayer(ownerUuid);
    }

    @Nullable
    private LivingEntity resolveCombatTarget(ServerLevel level, ServerPlayer owner) {
        if (salvoTargetUuid != null) {
            Entity entity = level.getEntity(salvoTargetUuid);
            if (entity instanceof LivingEntity living && living.isAlive() && !living.isRemoved()) {
                return living;
            }

            if (entity instanceof LivingEntity) {
                salvoTargetUuid = null;
            }

            if (salvoTargetUuid != null) {
                ServerPlayer playerTarget = level.getServer().getPlayerList().getPlayer(salvoTargetUuid);
                if (playerTarget != null && playerTarget.isAlive() && playerTarget.serverLevel() == level) {
                    return playerTarget;
                }

                if (playerTarget != null && !playerTarget.isAlive()) {
                    salvoTargetUuid = null;
                } else {
                    // An unloaded or cross-dimensional target is still the locked target.
                    return null;
                }
            }
        }

        if (tickCount % TARGET_SCAN_INTERVAL_TICKS != 0) {
            return null;
        }

        LivingEntity nearest = null;
        double nearestDistance = TARGET_RANGE_SQR;
        // A 700-block AABB around this 80x130 entity traversed hundreds of thousands of
        // entity sections and intermittently stalled the server thread. Iterating the
        // already-loaded entity collection preserves the range without probing empty sections.
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof LivingEntity candidate) || !isFallbackEnemy(owner, candidate)) continue;
            double distance = distanceToSqr(candidate);
            if (distance < nearestDistance) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }

        if (nearest != null) {
            salvoTargetUuid = nearest.getUUID();
        }
        return nearest;
    }

    private static boolean isFallbackEnemy(ServerPlayer owner, LivingEntity candidate) {
        if (!candidate.isAlive() || candidate == owner || candidate.isSpectator() || owner.isAlliedTo(candidate)) {
            return false;
        }
        return candidate instanceof Enemy
                || candidate instanceof Mob mob && (mob.getTarget() == owner || mob.getLastHurtByMob() == owner);
    }

    public void deactivate(boolean showMessage) {
        if (!(level() instanceof ServerLevel serverLevel)) {
            discard();
            return;
        }

        ServerPlayer owner = resolveOwner(serverLevel);
        discardActiveDragons(serverLevel);
        if (owner != null) {
            if (owner.getVehicle() == this) {
                owner.stopRiding();
            }
            int surfaceY = serverLevel.getHeight(
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Mth.floor(getX()),
                    Mth.floor(getZ())
            );
            owner.teleportTo(getX(), Math.max(surfaceY, serverLevel.getMinBuildHeight() + 1), getZ());
            owner.fallDistance = 0.0F;
            if (showMessage) {
                owner.displayClientMessage(ModText.text("message.true_hands.deactivated"), true);
            }
        }
        ejectPassengers();
        discard();
    }

    private void discardActiveDragons(ServerLevel level) {
        for (UUID dragonUuid : activeDragons) {
            Entity dragon = level.getEntity(dragonUuid);
            if (dragon instanceof WoodDragonProjectileEntity) dragon.discard();
        }
        activeDragons.clear();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && passenger instanceof ServerPlayer player && isOwnedBy(player.getUUID());
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (!hasPassenger(passenger)) {
            return;
        }
        double yaw = Math.toRadians(getYRot());
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        Vec3 seat = position().add(forward.scale(SEAT_FORWARD_OFFSET)).add(0.0D, SEAT_HEIGHT, 0.0D);
        moveFunction.accept(passenger, seat.x, seat.y, seat.z);
        passenger.setDeltaMovement(Vec3.ZERO);
        passenger.fallDistance = 0.0F;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || amount <= 0.0F || !(level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        ServerPlayer owner = resolveOwner(serverLevel);
        if (owner == null || source.getEntity() == owner || source.getDirectEntity() == owner) {
            return false;
        }

        Vec3 impactPosition = source.getSourcePosition();
        if (impactPosition != null && impactPosition.distanceToSqr(owner.position()) <= 7.0D * 7.0D) {
            return owner.hurt(source, amount);
        }

        int chakraDamage = Math.max(1, Mth.ceil(amount * CHAKRA_PER_DAMAGE));
        PlayerSkillData.drainChakra(owner, chakraDamage);
        serverLevel.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LOG.defaultBlockState()),
                getX(), getY() + 52.0D, getZ(), 80, 8.0D, 18.0D, 8.0D, 0.15D
        );
        serverLevel.playSound(null, blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 2.5F, 0.6F);
        if (PlayerSkillData.getChakra(owner) <= 0) {
            deactivate(false);
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
