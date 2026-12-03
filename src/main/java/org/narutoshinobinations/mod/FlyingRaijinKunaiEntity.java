package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class FlyingRaijinKunaiEntity extends AbstractArrow {
    private static final EntityDataAccessor<Integer> SLOT = SynchedEntityData.defineId(
            FlyingRaijinKunaiEntity.class,
            EntityDataSerializers.INT
    );
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(
            FlyingRaijinKunaiEntity.class,
            EntityDataSerializers.BOOLEAN
    );
    private static final EntityDataAccessor<Boolean> HIT_ENTITY = SynchedEntityData.defineId(
            FlyingRaijinKunaiEntity.class,
            EntityDataSerializers.BOOLEAN
    );
    private static final EntityDataAccessor<Boolean> GRAVITY_PHASE = SynchedEntityData.defineId(
            FlyingRaijinKunaiEntity.class,
            EntityDataSerializers.BOOLEAN
    );
    private static final double STRAIGHT_FLIGHT_DISTANCE = 600.0D;
    private static final double STRAIGHT_FLIGHT_SPEED = 2.6D;
    private UUID markedOwnerId;
    private Vec3 straightDirection = Vec3.ZERO;
    private double straightDistance;

    public FlyingRaijinKunaiEntity(EntityType<? extends FlyingRaijinKunaiEntity> type, Level level) {
        super(type, level);
    }

    public FlyingRaijinKunaiEntity(Level level, LivingEntity owner, int slot) {
        super(ModEntities.FLYING_RAIJIN_KUNAI.get(), owner, level);
        markedOwnerId = owner.getUUID();
        setSlot(slot);
        pickup = Pickup.DISALLOWED;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SLOT, 0);
        entityData.define(STUCK, false);
        entityData.define(HIT_ENTITY, false);
        entityData.define(GRAVITY_PHASE, false);
    }

    @Override
    protected ItemStack getPickupItem() {
        return new ItemStack(ModItems.FLYING_RAIJIN_KUNAI.get());
    }

    @Override
    public void tick() {
        if (!isStuck() && !isGravityPhase()) {
            if (straightDirection.lengthSqr() < 1.0E-6D && getDeltaMovement().lengthSqr() > 1.0E-6D) {
                straightDirection = getDeltaMovement().normalize();
            }
            if (straightDirection.lengthSqr() > 1.0E-6D) {
                setNoGravity(true);
                setDeltaMovement(straightDirection.scale(STRAIGHT_FLIGHT_SPEED));
            }
        }

        Vec3 before = position();
        super.tick();

        if (!isStuck() && !isGravityPhase()) {
            straightDistance += before.distanceTo(position());
            if (straightDistance >= STRAIGHT_FLIGHT_DISTANCE) {
                entityData.set(GRAVITY_PHASE, true);
                setNoGravity(false);
            }
        }

        if (!level().isClientSide && tickCount % 5 == 0 && getOwner() instanceof ServerPlayer owner) {
            FlyingRaijinManager.update(owner, this);
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !hasHitEntity() && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!(level() instanceof ServerLevel serverLevel) || hasHitEntity()) {
            return;
        }

        Entity owner = getOwner();
        Entity hit = result.getEntity();
        if (hit instanceof LivingEntity target
                && target != owner
                && (!(owner instanceof LivingEntity livingOwner) || !livingOwner.isAlliedTo(target))) {
            target.hurt(serverLevel.damageSources().thrown(this, owner), 9.0F);
        }

        entityData.set(HIT_ENTITY, true);
        entityData.set(GRAVITY_PHASE, true);
        setNoGravity(false);
        setPos(result.getLocation().add(getDeltaMovement().normalize().scale(0.2D)));
        setDeltaMovement(getDeltaMovement().scale(0.22D).add(0.0D, 0.08D, 0.0D));
        serverLevel.playSound(null, blockPosition(), SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 0.7F, 0.9F);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!(level() instanceof ServerLevel serverLevel)) return;
        entityData.set(STUCK, true);

        if (getOwner() instanceof ServerPlayer owner) {
            FlyingRaijinManager.update(owner, this);
        }
    }

    public int getSlot() {
        return entityData.get(SLOT);
    }

    public void setSlot(int slot) {
        entityData.set(SLOT, Math.max(0, Math.min(FlyingRaijinManager.SLOT_COUNT - 1, slot)));
    }

    public boolean isStuck() {
        return entityData.get(STUCK);
    }

    public boolean hasHitEntity() {
        return entityData.get(HIT_ENTITY);
    }

    public boolean isGravityPhase() {
        return entityData.get(GRAVITY_PHASE);
    }

    public UUID getMarkedOwnerId() {
        return markedOwnerId;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FlyingRaijinSlot", getSlot());
        tag.putBoolean("Stuck", isStuck());
        tag.putBoolean("HitEntity", hasHitEntity());
        tag.putBoolean("GravityPhase", isGravityPhase());
        tag.putDouble("StraightDistance", straightDistance);
        tag.putDouble("StraightDirectionX", straightDirection.x);
        tag.putDouble("StraightDirectionY", straightDirection.y);
        tag.putDouble("StraightDirectionZ", straightDirection.z);
        if (markedOwnerId != null) {
            tag.putUUID("MarkedOwner", markedOwnerId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSlot(tag.getInt("FlyingRaijinSlot"));
        entityData.set(STUCK, tag.getBoolean("Stuck"));
        entityData.set(HIT_ENTITY, tag.getBoolean("HitEntity"));
        entityData.set(GRAVITY_PHASE, tag.getBoolean("GravityPhase"));
        straightDistance = tag.getDouble("StraightDistance");
        straightDirection = new Vec3(
                tag.getDouble("StraightDirectionX"),
                tag.getDouble("StraightDirectionY"),
                tag.getDouble("StraightDirectionZ")
        );
        if (tag.hasUUID("MarkedOwner")) {
            markedOwnerId = tag.getUUID("MarkedOwner");
        }
        setNoGravity(!isGravityPhase() && !isStuck());
    }
}
