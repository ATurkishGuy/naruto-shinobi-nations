package org.narutoshinobinations.mod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class WindSlashEntity extends AbstractJutsuProjectileEntity {
    public WindSlashEntity(EntityType<? extends WindSlashEntity> entityType, Level level) {
        super(entityType, level);
    }

    public WindSlashEntity(Level level, LivingEntity owner, Vec3 direction) {
        super(ModEntities.WIND_SLASH.get(), level, owner, direction, 1.65D);
    }

    @Override
    protected void emitTrail(ServerLevel level) {
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 6, 0.22D, 0.08D, 0.22D, 0.05D);
        level.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 2, 0.12D, 0.04D, 0.12D, 0.03D);
    }

    @Override
    protected int lifeTicks() {
        return 35;
    }

    @Override
    protected float damage() {
        return 10.0F;
    }

    @Override
    protected double knockback() {
        return 0.9D;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent impactSound() {
        return SoundEvents.PLAYER_ATTACK_SWEEP;
    }
}
