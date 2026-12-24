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
    /** Another player's abilities never reach this client. */
    private static final EntityDataAccessor<Boolean> FLYING=SynchedEntityData.defineId(SusanooEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> IMPACT_AT=SynchedEntityData.defineId(SusanooEntity.class,EntityDataSerializers.LONG);
    private static final String OWNER_KEY = "Owner";
    private static final EntityDataAccessor<Byte> STAGE = SynchedEntityData.defineId(
            SusanooEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> OWNER_ENTITY_ID = SynchedEntityData.defineId(
            SusanooEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHIELD_FLASH = SynchedEntityData.defineId(
            SusanooEntity.class, EntityDataSerializers.INT);
    // Whose it is: the prefix of MangekyouType.key(); colour and weapons in SusanooLook.
    private static final EntityDataAccessor<String> VARIANT = SynchedEntityData.defineId(
            SusanooEntity.class, EntityDataSerializers.STRING);

    /** Kagutsuchi on his weapons (SusanooManager.flames). */
    private static final EntityDataAccessor<Boolean> BURNING = SynchedEntityData.defineId(
            SusanooEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private UUID ownerUuid;
    private final Body[] body = {new Body(this)};
    private boolean previouslyFlying;
    private int landingUntil;

    public SusanooEntity(EntityType<? extends SusanooEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setId(ENTITY_COUNTER.getAndAdd(2) + 1);
        refreshDimensions();   // stage 1 is what the client starts from: no change of data tells it
    }

    public static SusanooEntity create(ServerLevel level, ServerPlayer owner, int stage) {
        SusanooEntity susanoo = new SusanooEntity(ModEntities.SUSANOO.get(), level);
        susanoo.ownerUuid = owner.getUUID();
        susanoo.entityData.set(OWNER_ENTITY_ID, owner.getId());
        susanoo.setStage(stage);
        MangekyouType type = PlayerMangekyouData.getType(owner);
        if (KinshikiForm.kind(owner) == KinshikiForm.INDRA) {
            susanoo.entityData.set(VARIANT, "indra");
        } else if (type != null) {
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
        entityData.define(FLYING,false);
        entityData.define(VARIANT, "sasuke");
        entityData.define(BURNING, false);
    }

    void setVariant(String user) {
        entityData.set(VARIANT, user);
    }

    void setBurning(boolean burning) {
        entityData.set(BURNING, burning);
    }

    public boolean burning() {
        return entityData.get(BURNING);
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
        if(!level().isClientSide&&owner instanceof ServerPlayer p)entityData.set(FLYING,stage()==6&&p.getAbilities().flying);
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
            case 1 -> 0;
            case 2 -> 2.3F;
            case 3 -> 3.1F;
            case 4 -> 3.9F;
            case 5 -> 11.4F;
            default -> 77;   // behind the jewel of the brow
        };
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(WIDTH[stage()], HEIGHT[stage()]);
    }

    /** Blocks, by stage; install.py of the model counts with the same heights. */
    static final float[] WIDTH = {0, 3.4F, 6, 7, 8, 9, 26}, HEIGHT = {0, 4, 8, 10.5F, 12.5F, 20, 84};
    /** The eyes of the two that are looked out of: a share of the height, up and ahead. */
    public static final double EYE = .873, EYE_AHEAD = .09;

    /**
     * The same box once more as a part: the game looks for an entity only near its feet, so what flies at the chest of a giant
     * would pass through; parts are looked for everywhere.
     */
    private static final class Body extends net.minecraftforge.entity.PartEntity<SusanooEntity> {
        Body(SusanooEntity of) {
            super(of);
            noPhysics = true;
        }

        @Override
        protected void defineSynchedData() {
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {
        }

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {
        }

        @Override
        public EntityDimensions getDimensions(Pose pose) {
            return getParent().getDimensions(pose);
        }

        @Override
        public boolean isPickable() {
            return !getParent().isRemoved();
        }

        @Override
        public boolean is(Entity other) {
            return this == other || getParent() == other;
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return getParent().hurt(source, amount);
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public net.minecraftforge.entity.PartEntity<?>[] getParts() {
        return body;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        body[0].setId(id + 1);
    }

    private void snapToOwner(Entity owner) {
        setPos(owner.getX(), owner.getY(), owner.getZ());
        setYRot(owner.getYRot());
        yRotO = getYRot();
        if (body[0].getBbHeight() != getBbHeight()) body[0].refreshDimensions();
        body[0].setPos(getX(), getY(), getZ());
    }

    public void setAvatarAction(int action,long start,long impactAt){entityData.set(ACTION,action);entityData.set(ACTION_START,start);entityData.set(IMPACT_AT,impactAt);}
    @Override public long avatarImpactAt(){return entityData.get(IMPACT_AT);}
    @Override public int avatarAction(){return entityData.get(ACTION);}
    @Override public long avatarActionStart(){return entityData.get(ACTION_START);}
    @Override public boolean avatarFlying(){return entityData.get(FLYING);}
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
