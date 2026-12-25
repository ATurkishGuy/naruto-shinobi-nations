package org.narutoshinobinations.mod;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Server-authoritative visual body for the China clan's celestial dragon form. */
public final class ChinaCelestialDragonEntity extends PathfinderMob implements GeoEntity {
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private static final String OWNER_KEY = "CelestialDragonOwner";
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(
            ChinaCelestialDragonEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    public ChinaCelestialDragonEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 120.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.5D)
                .add(Attributes.FLYING_SPEED, 0.6D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(OWNER, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        // The owner's movement drives this body; it never runs autonomous mob AI.
    }

    public void setFormOwner(ServerPlayer player) {
        entityData.set(OWNER, Optional.of(player.getUUID()));
        setInvulnerable(true);
        setHealth(getMaxHealth());
    }

    public boolean isFormOwner(UUID id) {
        return entityData.get(OWNER).filter(id::equals).isPresent();
    }

    public boolean isOwnedBy(Player player) {
        return player != null && isFormOwner(player.getUUID());
    }

    private ServerPlayer owner() {
        if (!(level() instanceof ServerLevel serverLevel)) return null;
        return entityData.get(OWNER)
                .map(id -> serverLevel.getServer().getPlayerList().getPlayer(id)).orElse(null);
    }

    @Override
    public void tick() {
        super.tick();
        fallDistance = 0.0F;
        if (!level().isClientSide) {
            ServerPlayer owner = owner();
            if (owner == null || !owner.isAlive() || owner.level() != level()) {
                discard();
                return;
            }
            moveTo(owner.getX(), owner.getY() - 0.35D, owner.getZ(), owner.getYRot(), owner.getXRot());
            yRotO = owner.yRotO;
            yBodyRot = owner.getYRot();
            yHeadRot = owner.getYHeadRot();
            setDeltaMovement(owner.getDeltaMovement());
            setHealth(getMaxHealth());
        }
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean canCollideWith(Entity other) { return false; }
    @Override public void push(Entity other) { }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID(OWNER_KEY)) entityData.set(OWNER, Optional.of(tag.getUUID(OWNER_KEY)));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        entityData.get(OWNER).ifPresent(id -> tag.putUUID(OWNER_KEY, id));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 0, state -> state.setAndContinue(RawAnimation.begin().thenLoop("animation.nation_cn_celestial.active"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
