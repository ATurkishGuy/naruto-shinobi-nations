package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class HomingFireballEntity extends SmallFireball {
    private static final String TARGET_ID_KEY = "target_id";
    private int targetId = -1;

    public HomingFireballEntity(EntityType<? extends HomingFireballEntity> entityType, Level level) {
        super(entityType, level);
        setItem(new ItemStack(Items.FIRE_CHARGE));
    }

    public HomingFireballEntity(Level level, LivingEntity owner, LivingEntity target, Vec3 offset) {
        this(ModEntities.HOMING_FIREBALL.get(), level);
        setOwner(owner);
        setPos(owner.getX() + offset.x, owner.getEyeY() - 0.15D + offset.y, owner.getZ() + offset.z);
        setTarget(target);
        aimAtTarget(target, 0.55D);
    }

    public void setTarget(LivingEntity target) {
        targetId = target.getId();
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            Entity target = targetEntity();

            if (target instanceof LivingEntity livingTarget && livingTarget.isAlive()) {
                Vec3 toTarget = livingTarget.getEyePosition().subtract(position()).normalize();
                Vec3 blended = getDeltaMovement().scale(0.78D).add(toTarget.scale(0.22D));

                if (blended.lengthSqr() > 0.0001D) {
                    Vec3 velocity = blended.normalize().scale(0.62D);
                    setDeltaMovement(velocity);
                    xPower = velocity.x * 0.08D;
                    yPower = velocity.y * 0.08D;
                    zPower = velocity.z * 0.08D;
                }
            }

            if (tickCount > 120) {
                discard();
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
            livingEntity.hurt(level().damageSources().fireball(this, owner), 6.0F);
            livingEntity.setSecondsOnFire(5);

            Vec3 direction = getDeltaMovement();

            if (direction.lengthSqr() > 0.0001D) {
                Vec3 normalized = direction.normalize();
                livingEntity.knockback(0.25D, -normalized.x, -normalized.z);
            }

            discard();
        }
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(Items.FIRE_CHARGE);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TARGET_ID_KEY, targetId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        targetId = tag.getInt(TARGET_ID_KEY);
    }

    private Entity targetEntity() {
        if (targetId < 0 || !(level() instanceof ServerLevel serverLevel)) {
            return null;
        }

        return serverLevel.getEntity(targetId);
    }

    private void aimAtTarget(LivingEntity target, double speed) {
        Vec3 velocity = target.getEyePosition().subtract(position()).normalize().scale(speed);
        setDeltaMovement(velocity);
        xPower = velocity.x * 0.08D;
        yPower = velocity.y * 0.08D;
        zPower = velocity.z * 0.08D;
    }
}
