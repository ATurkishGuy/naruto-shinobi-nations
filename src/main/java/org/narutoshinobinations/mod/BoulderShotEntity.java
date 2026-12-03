package org.narutoshinobinations.mod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class BoulderShotEntity extends AbstractJutsuProjectileEntity {
    public BoulderShotEntity(EntityType<? extends BoulderShotEntity> entityType, Level level) {
        super(entityType, level);
    }

    public BoulderShotEntity(Level level, LivingEntity owner, Vec3 direction) {
        super(ModEntities.BOULDER_SHOT.get(), level, owner, direction, 1.0D);
    }

    @Override
    protected void beforeMove() {
        setDeltaMovement(getDeltaMovement().add(0.0D, -0.025D, 0.0D));
    }

    @Override
    protected void emitTrail(ServerLevel level) {
        level.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 4, 0.18D, 0.18D, 0.18D, 0.03D);
    }

    @Override
    protected void emitImpact(ServerLevel level) {
        level.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 36, 0.75D, 0.45D, 0.75D, 0.11D);
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0.1D, 0.1D, 0.1D, 0.0D);
    }

    @Override
    protected int lifeTicks() {
        return 60;
    }

    @Override
    protected float damage() {
        return 16.0F;
    }

    @Override
    protected double knockback() {
        return 0.85D;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent impactSound() {
        return SoundEvents.STONE_BREAK;
    }

    @Override
    protected float impactVolume() {
        return 1.25F;
    }
}
