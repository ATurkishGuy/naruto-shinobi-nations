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

/** Attached Raikiri and Kamui visuals plus a static earth-wall growth effect. */
public final class KakashiJutsuFxEntity extends Entity {
    public static final byte RAIKIRI_HAND = 0;
    public static final byte EARTH_WALL = 1;
    public static final byte KAMUI_TARGET = 2;

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(
            KakashiJutsuFxEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> LINKED_ENTITY_ID = SynchedEntityData.defineId(
            KakashiJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(
            KakashiJutsuFxEntity.class, EntityDataSerializers.INT);

    public KakashiJutsuFxEntity(EntityType<? extends KakashiJutsuFxEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    private KakashiJutsuFxEntity(Level level, byte kind, Entity linked, Vec3 position, int duration) {
        this(ModEntities.KAKASHI_JUTSU_FX.get(), level);
        entityData.set(KIND, kind);
        entityData.set(LINKED_ENTITY_ID, linked == null ? -1 : linked.getId());
        entityData.set(DURATION, Math.max(1, duration));
        setPos(position.x, position.y, position.z);
    }

    public static void spawnRaikiri(ServerLevel level, NarutoNpcEntity caster, int duration) {
        level.addFreshEntity(new KakashiJutsuFxEntity(
                level, RAIKIRI_HAND, caster, handPosition(caster), Math.max(8, duration + 3)));
    }

    public static void spawnWall(ServerLevel level, Vec3 position) {
        level.addFreshEntity(new KakashiJutsuFxEntity(level, EARTH_WALL, null, position, 24));
    }

    public static void spawnKamui(ServerLevel level, Entity target) {
        level.addFreshEntity(new KakashiJutsuFxEntity(
                level, KAMUI_TARGET, target, bodyPosition(target), 30));
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, RAIKIRI_HAND);
        entityData.define(LINKED_ENTITY_ID, -1);
        entityData.define(DURATION, 20);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= duration()) {
            discard();
            return;
        }
        if (kind() == EARTH_WALL) return;
        Entity linked = level().getEntity(entityData.get(LINKED_ENTITY_ID));
        if (linked == null || !linked.isAlive()) return;
        Vec3 position = kind() == RAIKIRI_HAND ? handPosition(linked) : bodyPosition(linked);
        setPos(position.x, position.y, position.z);
    }

    public byte kind() {
        return entityData.get(KIND);
    }

    public int duration() {
        return entityData.get(DURATION);
    }

    private static Vec3 handPosition(Entity owner) {
        Vec3 look = owner.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 0.001D) horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        horizontal = horizontal.normalize();
        Vec3 right = new Vec3(-horizontal.z, 0.0D, horizontal.x);
        return owner.position().add(0.0D, owner.getBbHeight() * 0.66D, 0.0D)
                .add(horizontal.scale(0.5D)).add(right.scale(0.34D));
    }

    private static Vec3 bodyPosition(Entity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.52D, 0.0D);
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
