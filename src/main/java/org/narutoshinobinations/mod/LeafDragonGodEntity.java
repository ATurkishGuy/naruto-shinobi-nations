package org.narutoshinobinations.mod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Stationary owner-following dragon current from the legacy Leaf Dragon God. */
public final class LeafDragonGodEntity extends Fireball {
    public LeafDragonGodEntity(EntityType<? extends LeafDragonGodEntity> type, Level level) {
        super(type, level);
        noCulling = true;
        noPhysics = true;
    }

    public LeafDragonGodEntity(Level level, LivingEntity owner) {
        super(ModEntities.LEAF_DRAGON_GOD.get(), owner, 0.0D, 0.0D, 0.0D, level);
        setOwner(owner);
        noCulling = true;
        noPhysics = true;
        setNoGravity(true);
        setDeltaMovement(0.0D, 0.0D, 0.0D);
        setPos(owner.position());
        setYRot(owner.getYHeadRot());
        setXRot(0.0F);
        yRotO = getYRot();
        xRotO = getXRot();
    }

    @Override
    public void tick() {
        super.tick();
        Entity owner = getOwner();
        if (!level().isClientSide && (owner == null || !owner.isAlive() || tickCount >= 300)) {
            discard();
            return;
        }
        if (owner != null) {
            setPos(owner.getX(), owner.getY(), owner.getZ());
            float stableYaw = owner instanceof LivingEntity living ? living.getYHeadRot() : owner.getYRot();
            setYRot(stableYaw);
            setXRot(0.0F);
            yRotO = stableYaw;
            xRotO = 0.0F;
        }
        setDeltaMovement(0.0D, 0.0D, 0.0D);

        if (!level().isClientSide && level() instanceof ServerLevel serverLevel) {
            AABB area = getBoundingBox().inflate(13.0D, 3.0D, 3.0D);
            for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, area,
                    entity -> entity.isAlive() && entity != owner && !owner.isAlliedTo(entity))) {
                target.hurt(serverLevel.damageSources().indirectMagic(this, owner), 15.0F);
            }
            if (tickCount % 2 == 0) {
                serverLevel.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.0D, getZ(), 20,
                        3.0D, 1.5D, 3.0D, 0.04D);
            }
        }
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    public ItemStack getItem() {
        return ItemStack.EMPTY;
    }
}
