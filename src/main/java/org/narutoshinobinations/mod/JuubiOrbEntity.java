package org.narutoshinobinations.mod;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** An indestructible visual body. All gameplay decisions live in JuubiOrbManager. */
public final class JuubiOrbEntity extends Entity {
    public static final int BACK=0, DEFENSE=1, PLATFORM=2, HAND=3, SHIELD=4, FLYING=5, STUCK=6, GROUND=7;
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(JuubiOrbEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> INDEX = SynchedEntityData.defineId(JuubiOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(JuubiOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(JuubiOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COUNT = SynchedEntityData.defineId(JuubiOrbEntity.class, EntityDataSerializers.INT);
    public Vec3 launch = Vec3.ZERO;
    public Vec3 impactOffset = Vec3.ZERO;
    public float actualHit;
    public UUID targetUuid;
    public boolean wasOutside;
    public JuubiOrbEntity(EntityType<? extends JuubiOrbEntity> type, Level level) { super(type,level); noPhysics=true; }
    @Override protected void defineSynchedData() {
        entityData.define(OWNER,Optional.empty()); entityData.define(INDEX,0); entityData.define(STATE,BACK);
        entityData.define(TARGET,-1); entityData.define(COUNT,0);
    }
    public UUID ownerId() { return entityData.get(OWNER).orElse(null); }
    public int index() { return entityData.get(INDEX); }
    public int state() { return entityData.get(STATE); }
    public int targetId() { return entityData.get(TARGET); }
    public int defenseCount() { return entityData.get(COUNT); }
    public void initialize(UUID owner,int index) { entityData.set(OWNER,Optional.of(owner)); entityData.set(INDEX,index); }
    public void state(int state) { entityData.set(STATE,state); }
    public void target(int target) { entityData.set(TARGET,target); if(target<0) targetUuid=null; }
    public void count(int count) { entityData.set(COUNT,count); }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && !JuubiOrbManager.isManaged(this)) discard();
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { discard(); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source,float amount) { return false; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
