package org.narutoshinobinations.mod;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class CuttingWoodProjectileEntity extends AbstractJutsuProjectileEntity {
    private static final EntityDataAccessor<Integer> OWNER_ENTITY_ID =
            SynchedEntityData.defineId(CuttingWoodProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_ENTITY_ID =
            SynchedEntityData.defineId(CuttingWoodProjectileEntity.class, EntityDataSerializers.INT);

    public CuttingWoodProjectileEntity(EntityType<? extends CuttingWoodProjectileEntity> entityType, Level level) {
        super(entityType, level);
    }

    public CuttingWoodProjectileEntity(Level level, LivingEntity owner, LivingEntity target) {
        super(
                ModEntities.CUTTING_WOOD_PROJECTILE.get(),
                level,
                owner,
                target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D).subtract(owner.getEyePosition()),
                1.25D
        );
        entityData.set(OWNER_ENTITY_ID, owner.getId());
        entityData.set(TARGET_ENTITY_ID, target.getId());
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER_ENTITY_ID, -1);
        entityData.define(TARGET_ENTITY_ID, -1);
    }

    public Entity getVisualOwner() {
        int ownerId = entityData.get(OWNER_ENTITY_ID);
        return ownerId < 0 ? null : level().getEntity(ownerId);
    }

    @Override
    protected void beforeMove() {
        Entity targetEntity = level().getEntity(entityData.get(TARGET_ENTITY_ID));

        if (targetEntity instanceof LivingEntity target && target.isAlive()) {
            Vec3 targetPoint = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
            Vec3 desired = targetPoint.subtract(position());

            if (desired.lengthSqr() > 0.0001D) {
                Vec3 current = getDeltaMovement().normalize();
                Vec3 homing = current.scale(0.72D).add(desired.normalize().scale(0.28D)).normalize();
                setDeltaMovement(homing.scale(1.25D));
            }
        }
    }

    @Override
    protected void afterEntityHit(ServerLevel level, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 5, 3));
    }

    @Override
    protected void emitTrail(ServerLevel level) {
        if (tickCount % 2 == 0) {
            level.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_WOOD.defaultBlockState()),
                    getX(),
                    getY(),
                    getZ(),
                    3,
                    0.1D,
                    0.1D,
                    0.1D,
                    0.015D
            );
        }
    }

    @Override
    protected void emitImpact(ServerLevel level) {
        level.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_WOOD.defaultBlockState()),
                getX(),
                getY(),
                getZ(),
                34,
                0.65D,
                0.8D,
                0.65D,
                0.08D
        );
    }

    @Override
    protected int lifeTicks() {
        return 80;
    }

    @Override
    protected float damage() {
        return 52.0F;
    }

    @Override
    protected double knockback() {
        return 0.18D;
    }

    @Override
    protected double collisionInflate() {
        return 0.55D;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent impactSound() {
        return SoundEvents.WOOD_BREAK;
    }

}
