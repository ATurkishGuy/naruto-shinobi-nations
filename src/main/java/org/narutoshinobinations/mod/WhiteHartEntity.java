package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A single real horse-like mount rendered and persisted as a magical white hart. */
public final class WhiteHartEntity extends Horse implements GeoEntity {
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private static final String OWNER_KEY = "WhiteHartOwner";
    private UUID abilityOwner;

    public WhiteHartEntity(EntityType<? extends Horse> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        applyMountAttributes();
    }
    public static AttributeSupplier.Builder createAttributes() {
        // Horse already registers health, speed and jump strength. Adding them to this
        // builder a second time crashes Forge while entity attributes are registered.
        return Horse.createBaseHorseAttributes()
                .add(net.minecraftforge.common.ForgeMod.STEP_HEIGHT_ADDITION.get(), 20.0D);
    }
    private void applyMountAttributes() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0D);
        getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(24.0D);
        setSpeedTier(1);
    }
    public void setSpeedTier(int tier) {
        int safeTier = Math.max(1, Math.min(4, tier));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(2.55D * safeTier / 4.0D);
    }
    public void bind(UUID owner) { abilityOwner=owner;applyMountAttributes();setTamed(true);setOwnerUUID(owner);setInvulnerable(true);setHealth(getMaxHealth()); }
    public boolean belongs(UUID owner) { return owner.equals(abilityOwner); }
    @Override public boolean causeFallDamage(float distance,float multiplier,net.minecraft.world.damagesource.DamageSource source){fallDistance=0;return false;}
    @Override public boolean removeWhenFarAway(double distance){return false;}
    @Override public void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);if(abilityOwner!=null)tag.putUUID(OWNER_KEY,abilityOwner);}
    @Override public void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);applyMountAttributes();if(tag.hasUUID(OWNER_KEY))abilityOwner=tag.getUUID(OWNER_KEY);}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 4, state -> state.setAndContinue(RawAnimation.begin()
                .thenLoop(getX() == xo && getZ() == zo ? "animation.nation_en_hart.idle" : "animation.nation_en_hart.run"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
