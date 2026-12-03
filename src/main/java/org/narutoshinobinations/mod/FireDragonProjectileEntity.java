package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class FireDragonProjectileEntity extends Fireball {
    private static final int[] TRAIL_SEGMENTS = {1, 4, 7};
    private static final float IMPACT_DAMAGE = 28.0F;
    private static final float EXPLOSION_RADIUS = 6.0F;
    private static final double EXTRA_DAMAGE_RADIUS = 8.0D;
    private static final int FIRE_RADIUS = 9;

    public FireDragonProjectileEntity(EntityType<? extends FireDragonProjectileEntity> entityType, Level level) {
        super(entityType, level);
        setItem(new ItemStack(Items.FIRE_CHARGE));
    }

    public FireDragonProjectileEntity(Level level, LivingEntity owner, Vec3 direction) {
        super(ModEntities.FIRE_DRAGON_PROJECTILE.get(), owner, direction.x, direction.y, direction.z, level);
        setItem(new ItemStack(Items.FIRE_CHARGE));
        setOwner(owner);
        setPos(
                owner.getX() + direction.x * 1.3D,
                owner.getEyeY() - 0.2D + direction.y * 1.3D,
                owner.getZ() + direction.z * 1.3D
        );
        Vec3 velocity = direction.normalize().scale(1.05D);
        setDeltaMovement(velocity);
        xPower = velocity.x * 0.05D;
        yPower = velocity.y * 0.05D;
        zPower = velocity.z * 0.05D;

        if (!level.isClientSide) {
            level.playSound(null, blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.75F + random.nextFloat() * 0.25F);
        }
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            Vec3 velocity = getDeltaMovement();

            if (velocity.lengthSqr() > 0.0001D) {
                Vec3 normalized = velocity.normalize().scale(1.05D);
                setDeltaMovement(normalized);
                xPower = normalized.x * 0.03D;
                yPower = normalized.y * 0.03D;
                zPower = normalized.z * 0.03D;
            }

            if (tickCount % 2 == 0 && level() instanceof ServerLevel serverLevel) {
                emitFireballTrail(serverLevel);
            }

            if (tickCount > 100) {
                explodeAndDiscard(blockPosition());
                return;
            }
        }

        super.tick();
    }

    @Override
    protected boolean shouldBurn() {
        return true;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!level().isClientSide && result.getEntity() instanceof LivingEntity livingEntity && result.getEntity() != getOwner()) {
            Entity owner = getOwner();
            livingEntity.hurt(level().damageSources().fireball(this, owner), IMPACT_DAMAGE);
            livingEntity.setSecondsOnFire(10);

            Vec3 direction = getDeltaMovement();

            if (direction.lengthSqr() > 0.0001D) {
                Vec3 normalized = direction.normalize();
                livingEntity.knockback(0.6D, -normalized.x, -normalized.z);
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);

        if (!level().isClientSide) {
            explodeAndDiscard(BlockPos.containing(result.getLocation()));
        }
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(Items.FIRE_CHARGE);
    }

    private void explodeAndDiscard(BlockPos impactPos) {
        if (!(level() instanceof ServerLevel serverLevel) || isRemoved()) {
            return;
        }

        serverLevel.explode(this, getX(), getY(), getZ(), EXPLOSION_RADIUS, false, Level.ExplosionInteraction.BLOCK);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 3, 0.55D, 0.35D, 0.55D, 0.02D);
        serverLevel.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 80, 2.2D, 1.2D, 2.2D, 0.16D);
        serverLevel.sendParticles(ParticleTypes.LAVA, getX(), getY(), getZ(), 18, 1.0D, 0.7D, 1.0D, 0.08D);
        serverLevel.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 45, 1.6D, 0.8D, 1.6D, 0.05D);
        serverLevel.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.4F, 0.85F + random.nextFloat() * 0.2F);
        damageNearbyEntities(serverLevel, position());
        igniteImpactArea(serverLevel, impactPos);
        discard();
    }

    private void igniteImpactArea(ServerLevel level, BlockPos center) {
        for (int x = -FIRE_RADIUS; x <= FIRE_RADIUS; x++) {
            for (int z = -FIRE_RADIUS; z <= FIRE_RADIUS; z++) {
                if (x * x + z * z > FIRE_RADIUS * FIRE_RADIUS || random.nextFloat() > 0.68F) {
                    continue;
                }

                BlockPos firePos = findGroundFirePosition(level, center.offset(x, 0, z));

                if (firePos != null && ShinobiTerrainProtection.canDamage(level, firePos)) {
                    level.setBlock(firePos, Blocks.FIRE.defaultBlockState(), 3);
                }
            }
        }
    }

    private BlockPos findGroundFirePosition(ServerLevel level, BlockPos columnCenter) {
        for (int yOffset = 5; yOffset >= -10; yOffset--) {
            BlockPos pos = columnCenter.offset(0, yOffset, 0);

            if ((level.getBlockState(pos).isAir() || level.getBlockState(pos).canBeReplaced())
                    && level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
                return pos;
            }
        }

        return null;
    }

    private void emitFireballTrail(ServerLevel level) {
        Vec3 direction = getDeltaMovement();

        if (direction.lengthSqr() < 0.0001D) {
            return;
        }

        Vec3 forward = direction.normalize();
        Vec3 center = position();

        for (int segment : TRAIL_SEGMENTS) {
            Vec3 trail = center.subtract(forward.scale(segment * 0.35D));
            double spread = 0.1D + segment * 0.045D;
            int flameCount = Math.max(4, 11 - segment);
            int smokeCount = segment > 2 ? 3 : 2;
            level.sendParticles(ParticleTypes.FLAME, trail.x, trail.y, trail.z, flameCount, spread, spread, spread, 0.045D);
            level.sendParticles(ParticleTypes.SMOKE, trail.x, trail.y, trail.z, smokeCount, spread * 0.9D, spread * 0.7D, spread * 0.9D, 0.015D);
        }

        Vec3 front = center.add(forward.scale(0.45D));
        level.sendParticles(ParticleTypes.FLAME, front.x, front.y, front.z, 8, 0.18D, 0.18D, 0.18D, 0.07D);
    }

    private void damageNearbyEntities(ServerLevel level, Vec3 center) {
        AABB area = new AABB(
                center.x - EXTRA_DAMAGE_RADIUS,
                center.y - EXTRA_DAMAGE_RADIUS,
                center.z - EXTRA_DAMAGE_RADIUS,
                center.x + EXTRA_DAMAGE_RADIUS,
                center.y + EXTRA_DAMAGE_RADIUS,
                center.z + EXTRA_DAMAGE_RADIUS
        );

        for (LivingEntity livingEntity : level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.isAlive() && entity != getOwner())) {
            double distance = Math.sqrt(livingEntity.distanceToSqr(center));

            if (distance > EXTRA_DAMAGE_RADIUS) {
                continue;
            }

            double closeness = 1.0D - distance / EXTRA_DAMAGE_RADIUS;
            float damage = (float) (10.0D + closeness * 18.0D);
            livingEntity.hurt(level.damageSources().fireball(this, getOwner()), damage);
            livingEntity.setSecondsOnFire(12);

            Vec3 knockback = livingEntity.position().subtract(center);

            if (knockback.lengthSqr() > 0.0001D) {
                Vec3 normalized = knockback.normalize();
                livingEntity.knockback(0.85D + closeness * 0.35D, -normalized.x, -normalized.z);
            }
        }
    }
}
