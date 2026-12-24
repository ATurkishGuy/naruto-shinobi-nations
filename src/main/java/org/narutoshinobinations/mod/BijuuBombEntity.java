package org.narutoshinobinations.mod;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** A charged, server-authoritative tailed-beast bomb fired directly by a transformed player. */
public final class BijuuBombEntity extends Projectile {
    public static final float STAGE_FOUR_DAMAGE = 9_000.0F;
    private static final int NORMAL_CHARGE_DRAIN_PER_TICK = 50;
    private static final int JUUBI_CHARGE_DRAIN_PER_TICK = NORMAL_CHARGE_DRAIN_PER_TICK * 5;
    /** Three times the affected volume without turning the radius into a destructive 27x-volume jump. */
    private static final double TRIPLE_VOLUME_RADIUS_SCALE = Math.cbrt(3.0D);
    private static final EntityDataAccessor<Integer> CHARGE_REMAINING = SynchedEntityData.defineId(
            BijuuBombEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TOTAL_CHARGE = SynchedEntityData.defineId(
            BijuuBombEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FORM_STAGE = SynchedEntityData.defineId(
            BijuuBombEntity.class, EntityDataSerializers.INT);
    /** The gathering ball's full size, the beast's own (BijuuManager.bombSize). */
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(
            BijuuBombEntity.class, EntityDataSerializers.FLOAT);
    /** Entity id of whose jaws it hangs at: the client draws it at the jaws it draws. */
    private static final EntityDataAccessor<Integer> HOLDER = SynchedEntityData.defineId(
            BijuuBombEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LAUNCHED = SynchedEntityData.defineId(
            BijuuBombEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> RELEASE_TICKS = SynchedEntityData.defineId(
            BijuuBombEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RELEASE_PERCENT = SynchedEntityData.defineId(
            BijuuBombEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> CHARGE_OWNER = SynchedEntityData.defineId(
            BijuuBombEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    /** Uses Minecraft's native explosion while letting Bijuu power break obsidian, never bedrock. */
    private static final ExplosionDamageCalculator BIJUU_EXPLOSION_CALCULATOR = new ExplosionDamageCalculator() {
        @Override
        public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter level,
                                                            BlockPos pos, BlockState state, FluidState fluid) {
            if (state.is(Blocks.BEDROCK) || state.is(Blocks.BARRIER)
                    || state.is(Blocks.COMMAND_BLOCK) || state.is(Blocks.CHAIN_COMMAND_BLOCK)
                    || state.is(Blocks.REPEATING_COMMAND_BLOCK) || state.is(Blocks.STRUCTURE_BLOCK)
                    || state.is(Blocks.JIGSAW) || state.getDestroySpeed(level, pos) < 0.0F) {
                return Optional.of(Float.MAX_VALUE);
            }
            return super.getBlockExplosionResistance(explosion, level, pos, state, fluid)
                    .map(resistance -> Math.min(resistance, state.is(Blocks.OBSIDIAN) ? 10.0F : 30.0F));
        }
    };

    private int legacyPower = 1;
    private Vec3 launchDirection = Vec3.ZERO;
    private float releasedProgress = 1.0F;
    private boolean tenTails;
    private boolean detonated;

    public BijuuBombEntity(EntityType<? extends BijuuBombEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = false;
    }

    /** A wild or raging beast's bomb: with a delay it gathers at the beast's mouth first. */
    public void configure(LivingEntity owner, Vec3 direction, int delay, int power) {
        setOwner(owner);
        entityData.set(HOLDER, owner.getId());
        launchDirection = direction.normalize();
        legacyPower = Math.max(1, Math.min(3, power));
        entityData.set(TOTAL_CHARGE, Math.max(0, delay));
        entityData.set(CHARGE_REMAINING, Math.max(0, delay));
        entityData.set(FORM_STAGE, 0);
        if (owner instanceof BijuuEntity beast) {
            entityData.set(SIZE, BijuuManager.bombSize(beast.bijuuType(), beast.usesPartialForm() ? 3 : 4));
        }
        entityData.set(LAUNCHED, delay <= 0);
    }

    public void beginCharge(ServerPlayer owner, int ticks, int stage) {
        setOwner(owner);
        entityData.set(CHARGE_OWNER, Optional.of(owner.getUUID()));
        entityData.set(HOLDER, owner.getId());
        entityData.set(TOTAL_CHARGE, Math.max(1, ticks));
        entityData.set(CHARGE_REMAINING, Math.max(1, ticks));
        entityData.set(FORM_STAGE, Math.max(3, stage));
        entityData.set(SIZE, BijuuManager.bombSize(PlayerBijuuData.type(owner), stage));
        entityData.set(LAUNCHED, false);
        tenTails = stage >= 4 && PlayerBijuuData.type(owner) == BijuuType.JUUBI;
        setDeltaMovement(Vec3.ZERO);
    }

    public void releaseCharge() {
        if (formStage() < 4 || !isCharging() || entityData.get(RELEASE_TICKS) >= 0) return;
        releasedProgress = Math.max(0.0F, chargeProgress());
        entityData.set(RELEASE_PERCENT, Math.max(1, Math.min(100, Math.round(releasedProgress * 100.0F))));
        entityData.set(RELEASE_TICKS, 4);
    }

    public boolean isOwnedBy(ServerPlayer player) {
        return getOwner() != null && getOwner().getUUID().equals(player.getUUID());
    }

    public boolean isChargeOwner(UUID player) {
        return entityData.get(CHARGE_OWNER).filter(player::equals).isPresent();
    }

    public boolean isCharging() { return !entityData.get(LAUNCHED); }
    public Entity holder() { return level().getEntity(entityData.get(HOLDER)); }
    public int formStage() { return entityData.get(FORM_STAGE); }
    public boolean isTenTailsBomb() { return tenTails && formStage() >= 4; }
    public float chargeProgress() {
        int total = Math.max(1, entityData.get(TOTAL_CHARGE));
        return 1.0F - Math.max(0, entityData.get(CHARGE_REMAINING)) / (float) total;
    }

    public float visualRadius() {
        float size = entityData.get(SIZE), progress = Math.max(0.01F, chargeProgress());
        if (formStage() <= 0) return size * 0.45F * (isCharging() ? progress : 1.0F);
        float compact = Math.min(size, 0.45F + 2.75F * Math.max(0.01F, entityData.get(RELEASE_PERCENT) / 100.0F));
        if (!isCharging()) return compact;
        float least = size * 0.1F;
        if (formStage() >= 4) {
            int releaseTicks = entityData.get(RELEASE_TICKS);
            float grown = least + (size - least) * progress;
            return releaseTicks >= 0 ? compact + (grown - compact) * releaseTicks / 4.0F : grown;
        }
        if (progress <= 0.82F) return least + (size - least) * (progress / 0.82F);
        // Anime-like compression: the chakra mass collapses into a dense black core.
        return size + (Math.min(size, 1.4F) - size) * (progress - 0.82F) / 0.18F;
    }

    /** The ball and the beads spiralling into it, not the small collision box. */
    @Override public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3.0D + visualRadius() * 2.6D);
    }

    @Override public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0D * 256.0D;
    }

    @Override protected void defineSynchedData() {
        entityData.define(CHARGE_REMAINING, 0);
        entityData.define(TOTAL_CHARGE, 0);
        entityData.define(FORM_STAGE, 0);
        entityData.define(SIZE, 2.7F);
        entityData.define(HOLDER, 0);
        entityData.define(LAUNCHED, true);
        entityData.define(RELEASE_TICKS, -1);
        entityData.define(RELEASE_PERCENT, 100);
        entityData.define(CHARGE_OWNER, Optional.empty());
    }

    @Override public void tick() {
        super.tick();
        if (isCharging()) tickCharge();
        else tickFlight();
    }

    /** The ball hangs right before the jaws, so it moves ahead as it grows. */
    private void hangAt(Vec3 mouth, int stage, float yaw) {
        Vec3 at = BijuuManager.beforeMouth(mouth, stage, Vec3.directionFromRotation(0.0F, yaw), visualRadius());
        moveTo(at.x, at.y, at.z, yaw, 0.0F);
    }

    private void tickCharge() {
        setDeltaMovement(Vec3.ZERO);
        if (formStage() <= 0) {
            if (level().isClientSide) return;   // the server moves it with the beast
            if (!(getOwner() instanceof BijuuEntity beast) || !beast.isAlive()) {
                discard();
                return;
            }
            LivingEntity prey = beast.getTarget();
            if (prey != null && prey.isAlive()) {   // it stands and takes aim, or the bomb would leave through its own body
                beast.getNavigation().stop();
                float yaw = (float) Math.toDegrees(Math.atan2(beast.getX() - prey.getX(), prey.getZ() - beast.getZ()));
                beast.setYRot(yaw);
                beast.setYBodyRot(yaw);
                beast.setYHeadRot(yaw);
            }
            hangAt(beast.mouth(), beast.usesPartialForm() ? 3 : 4, beast.yBodyRot);
            int left = entityData.get(CHARGE_REMAINING) - 1;
            entityData.set(CHARGE_REMAINING, Math.max(0, left));
            if (left > 0) return;
            if (prey != null && prey.isAlive()) launchDirection = prey.getEyePosition().subtract(position()).normalize();
            setDeltaMovement(launchDirection.scale(1.35D));
            entityData.set(LAUNCHED, true);
            return;
        }
        if (!(getOwner() instanceof ServerPlayer owner) || !owner.isAlive()
                || PlayerBijuuData.type(owner) == BijuuType.JUUBI && PlayerBijuuData.activeStage(owner) == 5
                || PlayerBijuuData.activeStage(owner) < 3
                || formStage() >= 4 && PlayerBijuuData.activeStage(owner) != formStage()) {
            if (level().isClientSide) return;
            if (getOwner() instanceof ServerPlayer gone) BijuuManager.triggerAvatarAction(gone, "bomb_fire");   // the jaws close again
            discard();
            return;
        }
        hangAt(BijuuManager.bombMouthPosition(owner), PlayerBijuuData.activeStage(owner), owner.getYRot());
        if (level().isClientSide) return;

        if (formStage() >= 4 && entityData.get(RELEASE_TICKS) < 0) {
            int drain = tenTails ? JUUBI_CHARGE_DRAIN_PER_TICK : NORMAL_CHARGE_DRAIN_PER_TICK;
            if (PlayerSkillData.drainChakra(owner, drain) < drain) {
                releaseCharge();
                owner.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "message.naruto_shinobi_nations.bijuu.bomb_chakra_exhausted"), true);
            }
        }

        int remaining = entityData.get(CHARGE_REMAINING);
        int releaseTicks = entityData.get(RELEASE_TICKS);
        if (formStage() >= 4 && releaseTicks < 0) {
            entityData.set(CHARGE_REMAINING, Math.max(0, remaining - 1));
            return;
        }
        if (releaseTicks >= 0) {
            entityData.set(RELEASE_TICKS, releaseTicks - 1);
            if (releaseTicks > 1) return;
        }
        if (remaining <= 1 || formStage() >= 4) {
            launchDirection = owner.getLookAngle().normalize();
            setDeltaMovement(launchDirection.scale(formStage() >= 4 ? 2.35D : 1.85D));
            entityData.set(CHARGE_REMAINING, 0);
            entityData.set(LAUNCHED, true);
            BijuuManager.triggerAvatarAction(owner, "bomb_fire");
        } else entityData.set(CHARGE_REMAINING, remaining - 1);
    }

    private void tickFlight() {
        if (getDeltaMovement().lengthSqr() < 0.01D && launchDirection.lengthSqr() > 0.01D) {
            setDeltaMovement(launchDirection.scale(formStage() >= 4 ? 2.35D : 1.35D));
        }
        Vec3 movement = getDeltaMovement();
        Vec3 start = position();
        Vec3 end = start.add(movement);
        if (!level().isClientSide) {
            HitResult block = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this));
            if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
            EntityHitResult entity = ProjectileUtil.getEntityHitResult(level(), this, start, end,
                    getBoundingBox().expandTowards(movement).inflate(Math.max(0.8D, visualRadius() * 0.35D)),
                    this::canHitEntity);
            if (entity != null) {
                setPos(entity.getLocation());
                onHitEntity(entity);
                return;
            }
            setPos(end);
            if (block.getType() != HitResult.Type.MISS) {
                onHit(block);
                return;
            }
        } else setPos(end);
        if (tickCount > 400) discard();
    }

    @Override protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && entity != getOwner()
                && (!(entity instanceof BijuuEntity bijuu)
                || !(getOwner() instanceof ServerPlayer owner) || !bijuu.isOwnedBy(owner));
    }

    @Override protected void onHitEntity(EntityHitResult hit) {
        explode();
    }

    @Override protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (hit.getType() != HitResult.Type.MISS) explode();
    }

    private void explode() {
        if (!(level() instanceof ServerLevel serverLevel) || !isAlive() || detonated) return;
        detonated = true;
        if (formStage() >= 3) {
            // Resolve damage and the filled sphere on this collision tick.
            if (formStage() >= 4) {
                // Twenty server-authoritative power steps, frozen when the button is released.
                double radius = BijuuBombPower.radius(releasedProgress, tenTails);
                float damage = BijuuBombPower.damage(releasedProgress, tenTails);
                BijuuBombDestructionManager.detonateInstant(serverLevel, position(), radius,
                        damage, getOwner(), BijuuBombPower.strength(releasedProgress));
            } else {
                double radius = Math.max(8, Math.round(40.0D * TRIPLE_VOLUME_RADIUS_SCALE)) * .5D;
                BijuuBombDestructionManager.detonateInstant(serverLevel, position(), radius,
                        STAGE_FOUR_DAMAGE * 0.25F, getOwner());
            }
        } else {
            BijuuBombDestructionManager.detonateLegacy(serverLevel,position(),
                    (float)((4.0D + legacyPower * 2.0D) * TRIPLE_VOLUME_RADIUS_SCALE),getOwner());
        }
        discard();
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Charge", entityData.get(CHARGE_REMAINING));
        tag.putInt("TotalCharge", entityData.get(TOTAL_CHARGE));
        tag.putInt("FormStage", formStage());
        tag.putBoolean("Launched", entityData.get(LAUNCHED));
        tag.putInt("Power", legacyPower);
        tag.putInt("ReleaseTicks", entityData.get(RELEASE_TICKS));
        tag.putInt("ReleasePercent", entityData.get(RELEASE_PERCENT));
        tag.putFloat("ReleasedProgress", releasedProgress);
        tag.putFloat("Size", entityData.get(SIZE));
        tag.putBoolean("TenTails", tenTails);
        entityData.get(CHARGE_OWNER).ifPresent(owner -> tag.putUUID("ChargeOwner", owner));
        tag.putDouble("DirX", launchDirection.x);
        tag.putDouble("DirY", launchDirection.y);
        tag.putDouble("DirZ", launchDirection.z);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(CHARGE_REMAINING, tag.getInt("Charge"));
        entityData.set(TOTAL_CHARGE, tag.getInt("TotalCharge"));
        entityData.set(FORM_STAGE, tag.getInt("FormStage"));
        entityData.set(LAUNCHED, tag.getBoolean("Launched"));
        legacyPower = tag.getInt("Power");
        // A held mouse button cannot survive a save/reload; finish any parked Stage 4 charge.
        entityData.set(RELEASE_TICKS, tag.getInt("FormStage") >= 4 && !tag.getBoolean("Launched")
                ? 4 : tag.contains("ReleaseTicks") ? tag.getInt("ReleaseTicks") : -1);
        releasedProgress = tag.contains("ReleasedProgress") ? tag.getFloat("ReleasedProgress")
                : Math.max(0.01F, chargeProgress());
        entityData.set(RELEASE_PERCENT, tag.contains("ReleasePercent")
                ? Math.max(1, Math.min(100, tag.getInt("ReleasePercent")))
                : Math.max(1, Math.min(100, Math.round(releasedProgress * 100.0F))));
        if (tag.contains("Size")) entityData.set(SIZE, tag.getFloat("Size"));
        tenTails = tag.getBoolean("TenTails");
        entityData.set(CHARGE_OWNER, tag.hasUUID("ChargeOwner")
                ? Optional.of(tag.getUUID("ChargeOwner")) : Optional.empty());
        launchDirection = new Vec3(tag.getDouble("DirX"), tag.getDouble("DirY"), tag.getDouble("DirZ"));
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
