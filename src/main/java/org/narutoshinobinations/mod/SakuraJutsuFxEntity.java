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

/** One-shot impact and healing visuals for Sakura's three-technique cycle. */
public final class SakuraJutsuFxEntity extends Entity {
    public static final byte GROUND_SMASH = 0;
    public static final byte CHERRY_PUNCH = 1;
    public static final byte MITOTIC_AURA = 2;

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(
            SakuraJutsuFxEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> LINKED_ENTITY_ID = SynchedEntityData.defineId(
            SakuraJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(
            SakuraJutsuFxEntity.class, EntityDataSerializers.INT);

    public SakuraJutsuFxEntity(EntityType<? extends SakuraJutsuFxEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    private SakuraJutsuFxEntity(Level level, byte kind, Entity linked, Vec3 position, int duration) {
        this(ModEntities.SAKURA_JUTSU_FX.get(), level);
        entityData.set(KIND, kind);
        entityData.set(LINKED_ENTITY_ID, linked == null ? -1 : linked.getId());
        entityData.set(DURATION, Math.max(1, duration));
        setPos(position.x, position.y, position.z);
    }

    public static void spawnImpact(ServerLevel level, byte kind, Vec3 position) {
        level.addFreshEntity(new SakuraJutsuFxEntity(level, kind, null, position, 20));
    }

    public static void spawnAura(ServerLevel level, NarutoNpcEntity caster, int duration) {
        level.addFreshEntity(new SakuraJutsuFxEntity(
                level, MITOTIC_AURA, caster, bodyPosition(caster), Math.max(24, duration)));
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, GROUND_SMASH);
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
        if (kind() != MITOTIC_AURA) return;
        Entity linked = linkedEntity();
        if (linked == null || !linked.isAlive()) return;
        Vec3 body = bodyPosition(linked);
        setPos(body.x, body.y, body.z);
    }

    public byte kind() {
        return entityData.get(KIND);
    }

    public int duration() {
        return entityData.get(DURATION);
    }

    private Entity linkedEntity() {
        return level().getEntity(entityData.get(LINKED_ENTITY_ID));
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
