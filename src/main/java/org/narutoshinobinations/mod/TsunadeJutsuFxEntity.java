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

/** Ground impacts and the attached Hundred Healings aura used by Tsunade. */
public final class TsunadeJutsuFxEntity extends Entity {
    public static final byte HEAVEN_KICK = 0;
    public static final byte CHAKRA_PUNCH = 1;
    public static final byte HUNDRED_SEAL = 2;

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(
            TsunadeJutsuFxEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> LINKED_ENTITY_ID = SynchedEntityData.defineId(
            TsunadeJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(
            TsunadeJutsuFxEntity.class, EntityDataSerializers.INT);

    public TsunadeJutsuFxEntity(EntityType<? extends TsunadeJutsuFxEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    private TsunadeJutsuFxEntity(Level level, byte kind, Entity linked, Vec3 position, int duration) {
        this(ModEntities.TSUNADE_JUTSU_FX.get(), level);
        entityData.set(KIND, kind);
        entityData.set(LINKED_ENTITY_ID, linked == null ? -1 : linked.getId());
        entityData.set(DURATION, Math.max(1, duration));
        setPos(position.x, position.y, position.z);
    }

    public static void spawnImpact(ServerLevel level, byte kind, Vec3 position) {
        level.addFreshEntity(new TsunadeJutsuFxEntity(level, kind, null, position, 22));
    }

    public static void spawnSeal(ServerLevel level, NarutoNpcEntity caster, int duration) {
        level.addFreshEntity(new TsunadeJutsuFxEntity(
                level, HUNDRED_SEAL, caster, bodyPosition(caster), Math.max(24, duration)));
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, HEAVEN_KICK);
        entityData.define(LINKED_ENTITY_ID, -1);
        entityData.define(DURATION, 22);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= duration()) {
            discard();
            return;
        }
        if (kind() != HUNDRED_SEAL) return;
        Entity linked = level().getEntity(entityData.get(LINKED_ENTITY_ID));
        if (linked == null || !linked.isAlive()) return;
        Vec3 position = bodyPosition(linked);
        setPos(position.x, position.y, position.z);
    }

    public byte kind() {
        return entityData.get(KIND);
    }

    public int duration() {
        return entityData.get(DURATION);
    }

    private static Vec3 bodyPosition(Entity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.48D, 0.0D);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(KIND, tag.getByte("Kind"));
        entityData.set(LINKED_ENTITY_ID, tag.getInt("LinkedEntityId"));
        entityData.set(DURATION, tag.getInt("Duration"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putByte("Kind", kind());
        tag.putInt("LinkedEntityId", entityData.get(LINKED_ENTITY_ID));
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
