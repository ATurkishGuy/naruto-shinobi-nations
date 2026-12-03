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

/** Precise, short-lived visuals used only by Naruto's signature techniques. */
public final class NarutoJutsuFxEntity extends Entity {
    public static final byte SHADOW_CLONE_SMOKE = 0;
    public static final byte RASENGAN_HAND = 1;
    public static final byte RASENSHURIKEN_PROJECTILE = 2;

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(
            NarutoJutsuFxEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(
            NarutoJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(
            NarutoJutsuFxEntity.class, EntityDataSerializers.INT);

    public NarutoJutsuFxEntity(EntityType<? extends NarutoJutsuFxEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    private NarutoJutsuFxEntity(Level level, byte kind, Entity owner, Vec3 position, int duration) {
        this(ModEntities.NARUTO_JUTSU_FX.get(), level);
        entityData.set(KIND, kind);
        entityData.set(OWNER_ID, owner == null ? -1 : owner.getId());
        entityData.set(DURATION, Math.max(1, duration));
        setPos(position.x, position.y, position.z);
    }

    public static void spawnSmoke(ServerLevel level, Vec3 center) {
        level.addFreshEntity(new NarutoJutsuFxEntity(
                level, SHADOW_CLONE_SMOKE, null, center.add(0.0D, 0.95D, 0.0D), 20));
    }

    public static void spawnRasengan(ServerLevel level, Entity owner, int duration) {
        level.addFreshEntity(new NarutoJutsuFxEntity(
                level, RASENGAN_HAND, owner, handPosition(owner), Math.max(8, duration + 2)));
    }

    public static void spawnRasenshuriken(ServerLevel level, Entity projectile, int duration) {
        level.addFreshEntity(new NarutoJutsuFxEntity(
                level, RASENSHURIKEN_PROJECTILE, projectile, projectile.position(), Math.max(8, duration)));
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, SHADOW_CLONE_SMOKE);
        entityData.define(OWNER_ID, -1);
        entityData.define(DURATION, 20);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= duration()) {
            discard();
            return;
        }
        if (kind() == SHADOW_CLONE_SMOKE) return;
        Entity owner = level().getEntity(entityData.get(OWNER_ID));
        // Keep the final position for the remaining frames if the linked entity disappears.
        if (owner == null || !owner.isAlive()) return;
        Vec3 position = kind() == RASENGAN_HAND ? handPosition(owner) : owner.position();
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
        return owner.position().add(0.0D, owner.getBbHeight() * 0.67D, 0.0D)
                .add(horizontal.scale(0.52D)).add(right.scale(0.34D));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(KIND, tag.getByte("Kind"));
        entityData.set(OWNER_ID, tag.getInt("OwnerId"));
        entityData.set(DURATION, tag.getInt("Duration"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putByte("Kind", kind());
        tag.putInt("OwnerId", entityData.get(OWNER_ID));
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
