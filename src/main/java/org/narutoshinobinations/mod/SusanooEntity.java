package org.narutoshinobinations.mod;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Six-stage Susanoo armor anchored around its caster. */
public final class SusanooEntity extends Entity implements AvatarVisual {
    private final software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache cache = software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(SusanooEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> ACTION_START=SynchedEntityData.defineId(SusanooEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> IMPACT_AT=SynchedEntityData.defineId(SusanooEntity.class,EntityDataSerializers.LONG);
    private static final String OWNER_KEY = "Owner";
    private static final EntityDataAccessor<Byte> STAGE = SynchedEntityData.defineId(
            SusanooEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> OWNER_ENTITY_ID = SynchedEntityData.defineId(
            SusanooEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHIELD_FLASH = SynchedEntityData.defineId(
            SusanooEntity.class, EntityDataSerializers.INT);
    // Texture variant: obito / sasuke / madara / itachi (prefix of MangekyouType.key()).
    private static final EntityDataAccessor<String> VARIANT = SynchedEntityData.defineId(
            SusanooEntity.class, EntityDataSerializers.STRING);

    @Nullable
    private UUID ownerUuid;
    private boolean previouslyFlying;
    private int landingUntil;

    public SusanooEntity(EntityType<? extends SusanooEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static SusanooEntity create(ServerLevel level, ServerPlayer owner, int stage) {
        SusanooEntity susanoo = new SusanooEntity(ModEntities.SUSANOO.get(), level);
        susanoo.ownerUuid = owner.getUUID();
        susanoo.entityData.set(OWNER_ENTITY_ID, owner.getId());
        susanoo.setStage(stage);
        MangekyouType type = PlayerMangekyouData.getType(owner);
        if (type != null) {
            susanoo.entityData.set(VARIANT, type.key().split("_")[0]);
        }
        susanoo.snapToOwner(owner);
        return susanoo;
    }

    public boolean isOwnedBy(UUID candidate) {
        return candidate.equals(ownerUuid);
    }

    public boolean isOwnedBy(Entity candidate) {
        return candidate != null && candidate.getId() == entityData.get(OWNER_ENTITY_ID);
    }

    public int stage() {
        return Math.max(1, Math.min(6, entityData.get(STAGE)));
    }

    public int visualStage() {
        return stage();
    }

    public void setStage(int stage) {
        entityData.set(STAGE, (byte) Math.max(1, Math.min(6, stage)));
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STAGE.equals(key)) {
            refreshDimensions();
        }
    }

    public void flashShield() {
        entityData.set(SHIELD_FLASH, tickCount);
    }

    public float shieldFlash(float partialTick) {
        float elapsed = tickCount + partialTick - entityData.get(SHIELD_FLASH);
        return Math.max(0.0F, 1.0F - elapsed / 8.0F);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(STAGE, (byte) 1);
        entityData.define(OWNER_ENTITY_ID, -1);
        entityData.define(SHIELD_FLASH, -100);
        entityData.define(ACTION,0);
        entityData.define(ACTION_START,0L);
        entityData.define(IMPACT_AT,-1L);
        entityData.define(VARIANT, "sasuke");
    }

    public String variant() {
        return entityData.get(VARIANT);
    }

    @Override
    public void tick() {
        super.tick();
        noPhysics = true;
        setNoGravity(true);

        Entity owner = owner();
        if (owner == null || !owner.isAlive()) {
            discard();
            return;
        }
        snapToOwner(owner);
        boolean flying=avatarFlying();if(previouslyFlying&&!flying)landingUntil=tickCount+8;previouslyFlying=flying;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.getEntity() == owner()) {
            return false;
        }
        Entity owner = owner();
        return owner instanceof ServerPlayer player && SusanooManager.absorbDirectHit(player, source, amount);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    /** How far the owner is lifted inside each stage's rig (client render + camera, server aim). */
    public static float playerVisualOffset(int stage) {
        return switch (stage) {
            case 1 -> 1.15F;
            case 2 -> 2.44F;
            case 3 -> 4.44F;
            case 4 -> 5.29F;
            case 5 -> 9.79F;
            default -> 22.96F;
        };
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (stage()) {
            case 1 -> EntityDimensions.scalable(3.0F, 3.6F);
            case 2 -> EntityDimensions.scalable(5.5F, 7.5F);
            case 3 -> EntityDimensions.scalable(6.5F, 9.5F);
            case 4 -> EntityDimensions.scalable(7.5F, 11.0F);
            case 5 -> EntityDimensions.scalable(9.0F, 13.0F);
            default -> EntityDimensions.scalable(24.0F, 29.0F);
        };
    }

    private void snapToOwner(Entity owner) {
        setPos(owner.getX(), owner.getY(), owner.getZ());
        setYRot(owner.getYRot());
        yRotO = getYRot();
    }

    public void setAvatarAction(int action,long start,long impactAt){entityData.set(ACTION,action);entityData.set(ACTION_START,start);entityData.set(IMPACT_AT,impactAt);}
    @Override public long avatarImpactAt(){return entityData.get(IMPACT_AT);}
    @Override public int avatarAction(){return entityData.get(ACTION);}
    @Override public long avatarActionStart(){return entityData.get(ACTION_START);}
    @Override public boolean avatarFlying(){return stage()==6&&owner() instanceof net.minecraft.world.entity.player.Player p&&p.getAbilities().flying;}
    // Position delta, not velocity: other players' velocity is not synced to this client.
    @Override public boolean avatarMoving(){Entity p=owner();if(p==null)return false;double dx=p.getX()-p.xo,dz=p.getZ()-p.zo;return dx*dx+dz*dz>.0004;}
    public boolean avatarSprinting(){return owner() instanceof net.minecraft.world.entity.player.Player p&&p.isSprinting();}
    public boolean landing(){return tickCount<landingUntil;}
    @Override public void registerControllers(software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar controllers){AvatarAnimations.register(this,controllers);}
    @Override public software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}

    @Nullable
    public Entity owner() {
        int id = entityData.get(OWNER_ENTITY_ID);
        if (id >= 0) {
            Entity entity = level().getEntity(id);
            if (entity != null) {
                return entity;
            }
        }
        if (ownerUuid != null && level() instanceof ServerLevel serverLevel) {
            return serverLevel.getPlayerByUUID(ownerUuid);
        }
        return null;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ownerUuid = tag.hasUUID(OWNER_KEY) ? tag.getUUID(OWNER_KEY) : null;
        entityData.set(STAGE, tag.contains("Stage") ? tag.getByte("Stage") : (byte) 1);
        if (tag.contains("Variant")) {
            entityData.set(VARIANT, tag.getString("Variant"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) {
            tag.putUUID(OWNER_KEY, ownerUuid);
        }
        tag.putByte("Stage", entityData.get(STAGE));
        tag.putString("Variant", entityData.get(VARIANT));
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
