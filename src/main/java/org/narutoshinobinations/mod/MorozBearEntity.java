package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A real, grounded Siberian bear summon using vanilla bear locomotion and animations. */
public final class MorozBearEntity extends PolarBear implements GeoEntity {
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private static final String OWNER_KEY = "MorozBearOwner";
    private UUID abilityOwner;

    public MorozBearEntity(EntityType<? extends PolarBear> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PolarBear.createAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 16.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7D);
    }

    public void bind(UUID owner) {
        abilityOwner = owner;
        setInvulnerable(true);
        setHealth(getMaxHealth());
    }

    public boolean belongs(UUID owner) {
        return owner.equals(abilityOwner);
    }

    @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean causeFallDamage(float distance, float multiplier,
            net.minecraft.world.damagesource.DamageSource source) { fallDistance = 0; return false; }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (abilityOwner != null) tag.putUUID(OWNER_KEY, abilityOwner);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID(OWNER_KEY)) abilityOwner = tag.getUUID(OWNER_KEY);
        setInvulnerable(true);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 4, state -> state.setAndContinue(RawAnimation.begin()
                .thenLoop(getX() == xo && getZ() == zo ? "animation.nation_ru_bear.idle" : "animation.nation_ru_bear.run")))
                .triggerableAnim("bite", RawAnimation.begin().thenPlay("animation.nation_ru_bear.bite")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
