package org.narutoshinobinations.mod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Enkidu, friend of the Iraqi clan's shinobi. A tamed wolf's mind (follow, defend, attack what he attacks) in a wild man's body. */
public final class EnkiduEntity extends Wolf implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public EnkiduEntity(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Wolf.createAttributes()
                .add(Attributes.MAX_HEALTH, 60.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.36D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D);
    }

    /** His friend, and how strong their friendship (0 to 100) has made him. */
    void bind(ServerPlayer friend, int bond) {
        tame(friend);   // a wolf's own taming resets its health and damage, so ours come after it
        grow(bond);
        setHealth(getMaxHealth());
    }

    void grow(int bond) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(60 + 2.4D * bond);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(8 + 0.22D * bond);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (!(getOwner() instanceof ServerPlayer friend) || friend.level() != level() || !PlayerShinobiData.hasClan(friend, ShinobiClan.IRAQ)) discard();
        else if (tickCount % 40 == 0) heal(getMaxHealth() * 0.01F);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAnim("act", "strike");
        return super.doHurtTarget(target);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel && getOwner() instanceof ServerPlayer friend) IraqClanManager.mourn(friend);
    }

    /** No sitting, no collar, no feeding: he is a man. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean isFood(net.minecraft.world.item.ItemStack stack) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 4, state -> state.setAndContinue(RawAnimation.begin()
                .thenLoop(state.isMoving() ? "animation.nation_iq_enkidu.run" : "animation.nation_iq_enkidu.idle"))));
        controllers.add(new AnimationController<>(this, "act", 2, state -> software.bernie.geckolib.core.object.PlayState.STOP)
                .triggerableAnim("strike", RawAnimation.begin().thenPlay("animation.nation_iq_enkidu.strike")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
