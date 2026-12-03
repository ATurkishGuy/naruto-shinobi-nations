package org.narutoshinobinations.mod;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class WoodCloneEntity extends net.minecraft.world.entity.TamableAnimal {
    public static final int MAX_LIFETIME_TICKS = 20 * 60 * 5;
    private static final String LIFE_TICKS_KEY = "WoodCloneLifeTicks";
    private static final String SHADOW_CLONE_KEY = "ShadowClone";
    private static final String SHADOW_CLONE_JUMP_MULTIPLIER_KEY = "ShadowCloneJumpMultiplier";
    private int lifeTicks;
    private boolean shadowClone;
    private double shadowCloneJumpMultiplier = 1.0D;

    public WoodCloneEntity(EntityType<? extends WoodCloneEntity> entityType, Level level) {
        super(entityType, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2.5D)
                .add(Attributes.ATTACK_DAMAGE, 0.125D)
                .add(Attributes.MOVEMENT_SPEED, 0.31D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.ARMOR, 0.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, true));
        goalSelector.addGoal(2, new FollowOwnerGoal(this, 1.1D, 5.0F, 2.0F, false));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }

    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide) {
            CompoundTag data = getPersistentData();
            if (data.hasUUID(KamuiJutsuManager.ECHO_OWNER_KEY)) {
                if (tickCount % 20 == 0 && !KamuiJutsuManager.isActiveEcho(
                        data.getUUID(KamuiJutsuManager.ECHO_OWNER_KEY), getUUID())) {
                    discard();
                }
            } else if (++lifeTicks >= MAX_LIFETIME_TICKS) {
                discard();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof net.minecraft.world.entity.LivingEntity livingEntity && isOwnedBy(livingEntity)) {
            return false;
        }

        return super.hurt(source, amount);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        if (shadowClone) {
            fallDistance = 0.0F;
            return false;
        }
        return super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    public boolean canAttack(net.minecraft.world.entity.LivingEntity target) {
        return !isOwnedBy(target) && super.canAttack(target);
    }

    public boolean isShadowClone() {
        return shadowClone;
    }

    public void setShadowClone(boolean shadowClone) {
        this.shadowClone = shadowClone;
    }

    public void setShadowCloneJumpMultiplier(double multiplier) {
        shadowCloneJumpMultiplier = Math.max(1.0D, multiplier);
    }

    public double shadowCloneJumpMultiplier() {
        return shadowCloneJumpMultiplier;
    }

    @Override
    public void die(DamageSource source) {
        if (shadowClone && level() instanceof ServerLevel serverLevel) {
            NarutoJutsuFxEntity.spawnSmoke(serverLevel, position());
        }
        super.die(source);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    public boolean canMate(Animal other) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(LIFE_TICKS_KEY, lifeTicks);
        tag.putBoolean(SHADOW_CLONE_KEY, shadowClone);
        tag.putDouble(SHADOW_CLONE_JUMP_MULTIPLIER_KEY, shadowCloneJumpMultiplier);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lifeTicks = tag.getInt(LIFE_TICKS_KEY);
        shadowClone = tag.getBoolean(SHADOW_CLONE_KEY);
        shadowCloneJumpMultiplier = tag.contains(SHADOW_CLONE_JUMP_MULTIPLIER_KEY)
                ? Math.max(1.0D, tag.getDouble(SHADOW_CLONE_JUMP_MULTIPLIER_KEY))
                : 1.0D;
    }
}
