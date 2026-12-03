package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Brief marks left at both ends of Minato's Flying Raijin movement. */
public final class MinatoJutsuFxEntity extends Entity {
    public static final byte AFTERIMAGE = 0;
    public static final byte ARRIVAL_FLASH = 1;

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(
            MinatoJutsuFxEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(
            MinatoJutsuFxEntity.class, EntityDataSerializers.INT);

    public MinatoJutsuFxEntity(EntityType<? extends MinatoJutsuFxEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    private MinatoJutsuFxEntity(Level level, byte kind, Vec3 position) {
        this(ModEntities.MINATO_JUTSU_FX.get(), level);
        entityData.set(KIND, kind);
        entityData.set(DURATION, 16);
        setPos(position.x, position.y, position.z);
    }

    public static void spawnRaijin(ServerLevel level, Vec3 start, Vec3 end) {
        level.addFreshEntity(new MinatoJutsuFxEntity(level, AFTERIMAGE, start.add(0.0D, 0.9D, 0.0D)));
        level.addFreshEntity(new MinatoJutsuFxEntity(level, ARRIVAL_FLASH, end.add(0.0D, 0.75D, 0.0D)));
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, AFTERIMAGE);
        entityData.define(DURATION, 16);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= duration()) discard();
    }

    public byte kind() {
        return entityData.get(KIND);
    }

    public int duration() {
        return entityData.get(DURATION);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(KIND, tag.getByte("Kind"));
        entityData.set(DURATION, tag.getInt("Duration"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putByte("Kind", kind());
        tag.putInt("Duration", duration());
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
