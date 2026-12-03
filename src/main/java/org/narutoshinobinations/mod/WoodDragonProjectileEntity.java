package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class WoodDragonProjectileEntity extends AbstractJutsuProjectileEntity {
    private static final float IMPACT_DAMAGE = 18.0F;
    /** True Hands volley hands hit twice as hard as a Wood Dragon. */
    private static final float HAND_IMPACT_DAMAGE = IMPACT_DAMAGE * 2.0F;
    private static final int MAX_HAND_LIFE = 260;
    private static final double TRUE_HANDS_SPEED = 3.4D;
    private static final int SILENT_VOLLEY_BLOCK_BUDGET = 12;
    private static final String HANDS_VOLLEY_KEY = "HandsVolley";
    private static final String TARGET_KEY = "HomingTarget";
    private static final String HANDS_SOURCE_KEY = "HandsSource";
    /** Synced so the client draws True Hands volleys as wooden hands instead of dragons. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> HAND =
            net.minecraft.network.syncher.SynchedEntityData.defineId(WoodDragonProjectileEntity.class,
                    net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    private boolean handsVolley;
    private UUID homingTargetUuid;
    private UUID handsSourceUuid;
    /** Flight time to the aim point plus slack, so a miss frees its slot instead of flying the full 13 s. */
    private int handLife = MAX_HAND_LIFE;

    public WoodDragonProjectileEntity(EntityType<? extends WoodDragonProjectileEntity> entityType, Level level) {
        super(entityType, level);
    }

    public WoodDragonProjectileEntity(Level level, LivingEntity owner, Vec3 direction) {
        super(ModEntities.WOOD_DRAGON_PROJECTILE.get(), level, owner, direction, 1.35D);
    }

    static int flightLife(double distance, int slack) {
        return (int)Math.min(MAX_HAND_LIFE, Math.ceil(distance / TRUE_HANDS_SPEED) + slack);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(HAND, false);
    }

    public boolean isHand() {
        return entityData.get(HAND);
    }

    private void markHandsVolley(UUID source) {
        handsVolley = true;
        handsSourceUuid = source;
        entityData.set(HAND, true);
    }

    public static WoodDragonProjectileEntity fromTrueHands(
            ServerLevel level,
            LivingEntity owner,
            Vec3 launchPosition,
            LivingEntity target,
            UUID handsSourceUuid
    ) {
        Vec3 predictedTarget = target.getEyePosition().add(target.getDeltaMovement().scale(8.0D));
        WoodDragonProjectileEntity dragon = new WoodDragonProjectileEntity(
                level,
                owner,
                predictedTarget.subtract(launchPosition)
        );
        dragon.markHandsVolley(handsSourceUuid);
        dragon.homingTargetUuid = target.getUUID();
        dragon.handLife = flightLife(predictedTarget.distanceTo(launchPosition), 60);
        dragon.setPos(launchPosition);
        dragon.setDeltaMovement(predictedTarget.subtract(launchPosition).normalize().scale(TRUE_HANDS_SPEED));
        return dragon;
    }

    public static WoodDragonProjectileEntity fromTrueHandsDirect(
            ServerLevel level,
            LivingEntity owner,
            Vec3 launchPosition,
            Vec3 direction,
            UUID handsSourceUuid
    ) {
        Vec3 safeDirection = direction.lengthSqr() < 0.001D ? owner.getLookAngle() : direction;
        WoodDragonProjectileEntity dragon = new WoodDragonProjectileEntity(
                level,
                owner,
                safeDirection
        );
        dragon.markHandsVolley(handsSourceUuid);
        dragon.handLife = flightLife(direction.length(), 20);
        dragon.setPos(launchPosition);
        dragon.setDeltaMovement(safeDirection.normalize().scale(TRUE_HANDS_SPEED));
        return dragon;
    }

    @Override
    public void tick() {
        if (handsVolley && level() instanceof ServerLevel serverLevel) {
            if (handsSourceUuid == null
                    || !(serverLevel.getEntity(handsSourceUuid) instanceof TrueSeveralThousandHandsEntity source)
                    || !source.isAlive()) {
                discard();
                return;
            }
            Vec3 next = position().add(getDeltaMovement());
            if (!serverLevel.hasChunkAt(blockPosition())
                    || !serverLevel.hasChunkAt(BlockPos.containing(next))) {
                discard();
                return;
            }
        }
        super.tick();
    }

    @Override
    protected void beforeMove() {
        if (!handsVolley || homingTargetUuid == null || !(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(serverLevel.getEntity(homingTargetUuid) instanceof LivingEntity target) || !target.isAlive()) {
            return;
        }

        Vec3 current = getDeltaMovement();
        double speed = Math.max(TRUE_HANDS_SPEED, current.length());
        double flightTicks = Math.min(14.0D, Math.sqrt(distanceToSqr(target)) / speed * 0.28D);
        Vec3 aim = target.getEyePosition()
                .add(target.getDeltaMovement().scale(flightTicks))
                .subtract(position());
        if (aim.lengthSqr() < 0.001D) {
            return;
        }

        // Strong tracking, but the 9% turn rate deliberately leaves room for a fast dodge.
        Vec3 steered = current.normalize().scale(0.91D).add(aim.normalize().scale(0.09D));
        setDeltaMovement(steered.normalize().scale(speed));
    }

    @Override
    protected void emitTrail(ServerLevel level) {
        Vec3 motion = getDeltaMovement();

        if (motion.lengthSqr() > 0.0001D) {
            Vec3 tail = position().subtract(motion.normalize().scale(1.4D));
            level.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LOG.defaultBlockState()),
                    tail.x,
                    tail.y,
                    tail.z,
                    8,
                    0.42D,
                    0.34D,
                    0.42D,
                    0.04D
            );
            level.sendParticles(ParticleTypes.COMPOSTER, tail.x, tail.y, tail.z, 7, 0.5D, 0.35D, 0.5D, 0.05D);
        }
    }

    @Override
    protected void hitLivingEntity(ServerLevel level, LivingEntity target) {
        LivingEntity owner = getOwnerEntity();
        float healthBefore = target.getHealth();

        if (owner instanceof ServerPlayer serverPlayer) {
            target.hurt(level.damageSources().playerAttack(serverPlayer), damage());
        } else {
            target.hurt(level.damageSources().generic(), damage());
        }

        float healthDamage = Math.max(0.0F, healthBefore - target.getHealth());
        target.knockback(0.45D, -getDeltaMovement().x, -getDeltaMovement().z);

        if (owner instanceof ServerPlayer caster) {
            if (target instanceof ServerPlayer victim) {
                int stolenChakra = PlayerSkillData.getChakra(victim) / 32;

                if (stolenChakra > 0 && PlayerSkillData.consumeChakra(victim, stolenChakra)) {
                    PlayerSkillData.restoreChakra(caster, stolenChakra);
                    caster.displayClientMessage(
                            ModText.text("message.wood_dragon_stole_chakra", stolenChakra),
                            true
                    );
                }
            } else {
                int restoredChakra = EntityChakra.drain(target, Math.round((healthDamage / 2.0F) * 10.0F));

                if (restoredChakra > 0) {
                    PlayerSkillData.restoreChakra(caster, restoredChakra);
                }
            }
        }

        explode(level);
    }

    @Override
    protected void onBlockImpact(ServerLevel level) {
        explode(level);
    }

    private void explode(ServerLevel level) {
        if (handsVolley) {
            silentVolleyTerrainImpact(level);
            return;
        }
        level.explode(
                this,
                getX(),
                getY(),
                getZ(),
                2.0F,
                false,
                Level.ExplosionInteraction.BLOCK
        );
        level.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LOG.defaultBlockState()),
                getX(),
                getY(),
                getZ(),
                48,
                1.2D,
                0.9D,
                1.2D,
                0.12D
        );
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 2, 0.4D, 0.3D, 0.4D, 0.0D);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, getSoundSource(), 1.2F, 0.72F);
        level.playSound(null, blockPosition(), SoundEvents.WOOD_BREAK, getSoundSource(), 1.6F, 0.65F);
    }

    private void silentVolleyTerrainImpact(ServerLevel level) {
        BlockPos center = blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int removed = 0;
        for (int y = -1; y <= 1 && removed < SILENT_VOLLEY_BLOCK_BUDGET; y++) {
            for (int x = -2; x <= 2 && removed < SILENT_VOLLEY_BLOCK_BUDGET; x++) {
                for (int z = -2; z <= 2 && removed < SILENT_VOLLEY_BLOCK_BUDGET; z++) {
                    if (x * x + y * y + z * z > 4) continue;
                    cursor.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    if (!level.hasChunkAt(cursor)) continue;
                    BlockState state = level.getBlockState(cursor);
                    if (state.isAir() || state.hasBlockEntity()
                            || state.getDestroySpeed(level, cursor) < 0.0F) continue;
                    // Flag 2 only sends the client block update. No neighbour cascade,
                    // explosion entity, sound, particles, drops, or impact animation.
                    if (ShinobiTerrainProtection.canDamage(level, cursor)
                            && level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2)) removed++;
                }
            }
        }
    }

    @Override
    protected int lifeTicks() {
        return handsVolley ? handLife : 100;
    }

    @Override
    protected float damage() {
        return handsVolley ? HAND_IMPACT_DAMAGE : IMPACT_DAMAGE;
    }

    @Override
    protected double knockback() {
        return 0.45D;
    }

    @Override
    protected double collisionInflate() {
        return 1.25D;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent impactSound() {
        return SoundEvents.WOOD_BREAK;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        handsVolley = tag.getBoolean(HANDS_VOLLEY_KEY);
        entityData.set(HAND, handsVolley);
        homingTargetUuid = tag.hasUUID(TARGET_KEY) ? tag.getUUID(TARGET_KEY) : null;
        handsSourceUuid = tag.hasUUID(HANDS_SOURCE_KEY) ? tag.getUUID(HANDS_SOURCE_KEY) : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(HANDS_VOLLEY_KEY, handsVolley);
        if (homingTargetUuid != null) {
            tag.putUUID(TARGET_KEY, homingTargetUuid);
        }
        if (handsSourceUuid != null) tag.putUUID(HANDS_SOURCE_KEY, handsSourceUuid);
    }
}
