package org.narutoshinobinations.mod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class WaterBladeEntity extends AbstractJutsuProjectileEntity {
    public WaterBladeEntity(EntityType<? extends WaterBladeEntity> entityType, Level level) {
        super(entityType, level);
    }

    public WaterBladeEntity(Level level, LivingEntity owner, Vec3 direction) {
        super(ModEntities.WATER_BLADE.get(), level, owner, direction, 1.35D);
    }

    @Override
    protected void emitTrail(ServerLevel level) {
        level.sendParticles(ParticleTypes.SPLASH, getX(), getY(), getZ(), 7, 0.18D, 0.12D, 0.18D, 0.08D);
        level.sendParticles(ParticleTypes.BUBBLE, getX(), getY(), getZ(), 3, 0.12D, 0.08D, 0.12D, 0.02D);
    }

    @Override
    protected void afterEntityHit(ServerLevel level, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 2, 0));
    }

    @Override
    protected int lifeTicks() {
        return 45;
    }

    @Override
    protected float damage() {
        return 12.0F;
    }

    @Override
    protected double knockback() {
        return 0.45D;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent impactSound() {
        return SoundEvents.PLAYER_SPLASH;
    }
}
