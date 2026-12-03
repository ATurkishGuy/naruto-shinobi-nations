package org.narutoshinobinations.mod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Forge 1.20.1 port of the legacy 1.7.10 Daytime Tiger pressure projectile. */
public final class DaytimeTigerEntity extends Fireball {
    public DaytimeTigerEntity(EntityType<? extends DaytimeTigerEntity> type, Level level) {
        super(type, level);
        setItem(new ItemStack(Items.AIR));
        noCulling = true;
    }

    public DaytimeTigerEntity(Level level, LivingEntity owner) {
        super(ModEntities.DAYTIME_TIGER.get(), owner, 0.0D, 0.0D, 0.0D, level);
        setOwner(owner);
        noCulling = true;
        Vec3 direction = owner.getLookAngle().normalize();
        setPos(owner.getX() + direction.x * 1.2D, owner.getEyeY(), owner.getZ() + direction.z * 1.2D);
        setDeltaMovement(direction.scale(0.8D));
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(getDeltaMovement().normalize().scale(0.8D));
        if (!level().isClientSide && level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 10,
                    1.0D, 0.7D, 1.0D, 0.03D);
            if (tickCount >= 250) discard();
        }
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        if (!level().isClientSide && target instanceof LivingEntity living && target != getOwner()) {
            float damage = 50.0F;
            if (getOwner() instanceof net.minecraft.server.level.ServerPlayer player) {
                damage += PlayerSkillData.taijutsuDamageBonus(player);
            }
            living.hurt(level().damageSources().fireball(this, getOwner()), damage);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide && level() instanceof ServerLevel serverLevel && !isRemoved()) {
            serverLevel.explode(getOwner(), getX(), getY(), getZ(), 10.0F,
                    Level.ExplosionInteraction.BLOCK);
            discard();
        }
    }

    @Override
    public ItemStack getItem() {
        return ItemStack.EMPTY;
    }
}
