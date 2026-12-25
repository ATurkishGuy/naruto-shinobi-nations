package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Server-authoritative, player-controlled body used by Asena's Celestial Wolf form. */
public final class AsenaWolfEntity extends Wolf implements GeoEntity {
    private static final String FORM_OWNER_KEY = "AsenaFormOwner";
    private static final float MOVEMENT_SPEED = 0.46F;

    private UUID formOwner;
    private int meleeCooldown;
    private int orbCooldown;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public AsenaWolfEntity(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Wolf.createAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 4, state -> state.setAndContinue(RawAnimation.begin()
                .thenLoop(getX() == xo && getZ() == zo ? "animation.turk_asena.idle" : "animation.turk_asena.run")))
                .triggerableAnim("bite", RawAnimation.begin().thenPlay("animation.turk_asena.bite")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    protected void registerGoals() {
        // Movement and attacks are controlled by the owning player and validated server-side.
    }

    public void setFormOwner(ServerPlayer player) {
        formOwner = player.getUUID();
        setOwnerUUID(formOwner);
        setTame(true);
        setOrderedToSit(false);
        setInvulnerable(true);
        setHealth(getMaxHealth());
    }

    public boolean isFormOwner(UUID playerId) {
        return formOwner != null && formOwner.equals(playerId);
    }

    public ServerPlayer resolveFormOwner() {
        if (formOwner == null || !(level() instanceof ServerLevel serverLevel)) return null;
        return serverLevel.getServer().getPlayerList().getPlayer(formOwner);
    }

    public void acceptControl(float strafe, float forward, float yaw, boolean jump) {
        // Kept for network compatibility with older clients; transformed players now move directly.
    }

    public boolean beginMeleeAttack() {
        if (meleeCooldown > 0) return false;
        meleeCooldown = 10;
        return true;
    }

    public boolean beginOrbAttack() {
        if (orbCooldown > 0) return false;
        orbCooldown = 15;
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        fallDistance = 0.0F;

        if (!level().isClientSide) {
            ServerPlayer owner = resolveFormOwner();
            if (owner == null || !owner.isAlive() || owner.level() != level()) {
                dismiss();
                return;
            }
            moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), owner.getXRot());
            yRotO = owner.yRotO;
            yBodyRot = owner.getYRot();
            yHeadRot = owner.getYHeadRot();
            setDeltaMovement(owner.getDeltaMovement());
            setHealth(getMaxHealth());
            if (meleeCooldown > 0) meleeCooldown--;
            if (orbCooldown > 0) orbCooldown--;
        }
    }

    public void dismiss() {
        if (isRemoved()) return;
        discard();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return false;
    }

    @Override
    public boolean canBeLeashed(net.minecraft.world.entity.player.Player player) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return false;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID(FORM_OWNER_KEY)) formOwner = tag.getUUID(FORM_OWNER_KEY);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (formOwner != null) tag.putUUID(FORM_OWNER_KEY, formOwner);
    }
}
