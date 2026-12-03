package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FireNovaShardEntity extends Entity {
    private static final int LIFE_TICKS = 22;
    private static final String LIFE_TICKS_KEY = "LifeTicks";
    private LivingEntity owner;
    private int lifeTicks = LIFE_TICKS;

    public FireNovaShardEntity(EntityType<? extends FireNovaShardEntity> entityType, Level level) {
        super(entityType, level);
        noPhysics = true;
    }

    public FireNovaShardEntity(Level level, LivingEntity owner, Vec3 direction) {
        this(ModEntities.FIRE_NOVA_SHARD.get(), level);
        this.owner = owner;
        lifeTicks = 20 + level.random.nextInt(7);
        setPos(owner.getX(), owner.getY() + 0.85D, owner.getZ());
        setDeltaMovement(direction.normalize().scale(0.78D));
    }

    public LivingEntity getOwnerEntity() {
        return owner;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);

        if (level() instanceof ServerLevel serverLevel) {
            if (tickCount % 2 == 0) {
                serverLevel.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 8, 0.18D, 0.13D, 0.18D, 0.055D);
            }

            if (tickCount % 4 == 0) {
                serverLevel.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 3, 0.12D, 0.08D, 0.12D, 0.02D);
                igniteGround(serverLevel);
            }

            damageNearby(serverLevel);

            if (tickCount >= lifeTicks) {
                serverLevel.explode(this, getX(), getY(), getZ(), 1.45F, true, Level.ExplosionInteraction.BLOCK);
                serverLevel.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0.12D, 0.08D, 0.12D, 0.01D);
            }
        }

        if (tickCount >= lifeTicks) {
            discard();
        }
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains(LIFE_TICKS_KEY)) {
            lifeTicks = tag.getInt(LIFE_TICKS_KEY);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt(LIFE_TICKS_KEY, lifeTicks);
    }

    private void igniteGround(ServerLevel level) {
        BlockPos base = blockPosition();

        for (int yOffset = 1; yOffset >= -2; yOffset--) {
            BlockPos pos = base.offset(0, yOffset, 0);

            if (ShinobiTerrainProtection.canDamage(level, pos)
                    && (level.getBlockState(pos).isAir() || level.getBlockState(pos).canBeReplaced())
                    && level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
                level.setBlock(pos, Blocks.FIRE.defaultBlockState(), 3);
                return;
            }
        }
    }

    private void damageNearby(ServerLevel level) {
        AABB area = getBoundingBox().inflate(1.35D);

        for (LivingEntity livingEntity : level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.isAlive() && entity != owner)) {
            livingEntity.hurt(level.damageSources().onFire(), 5.0F);
            livingEntity.setSecondsOnFire(5);
            Vec3 knockback = livingEntity.position().subtract(position());

            if (knockback.lengthSqr() > 0.0001D) {
                Vec3 normalized = knockback.normalize();
                livingEntity.knockback(0.45D, -normalized.x, -normalized.z);
            }
        }
    }
}
