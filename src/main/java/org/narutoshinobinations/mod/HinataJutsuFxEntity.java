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

/** The paired chakra lions attached to Hinata while Twin Lion Fists is prepared. */
public final class HinataJutsuFxEntity extends Entity {
    private static final EntityDataAccessor<Integer> LINKED_ENTITY_ID = SynchedEntityData.defineId(
            HinataJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(
            HinataJutsuFxEntity.class, EntityDataSerializers.INT);

    public HinataJutsuFxEntity(EntityType<? extends HinataJutsuFxEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    private HinataJutsuFxEntity(Level level, Entity linked, int duration) {
        this(ModEntities.HINATA_JUTSU_FX.get(), level);
        entityData.set(LINKED_ENTITY_ID, linked.getId());
        entityData.set(DURATION, Math.max(12, duration));
        Vec3 position = handCenter(linked);
        setPos(position.x, position.y, position.z);
    }

    public static void spawnTwinLions(ServerLevel level, NarutoNpcEntity caster, int duration) {
        level.addFreshEntity(new HinataJutsuFxEntity(level, caster, duration + 8));
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(LINKED_ENTITY_ID, -1);
        entityData.define(DURATION, 24);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= duration()) {
            discard();
            return;
        }
        Entity linked = linkedEntity();
        if (linked == null || !linked.isAlive()) return;
        Vec3 position = handCenter(linked);
        setPos(position.x, position.y, position.z);
    }

    public int duration() {
        return entityData.get(DURATION);
    }

    private Entity linkedEntity() {
        return level().getEntity(entityData.get(LINKED_ENTITY_ID));
    }

    private static Vec3 handCenter(Entity owner) {
        Vec3 look = owner.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 0.001D) horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        horizontal = horizontal.normalize();
        return owner.position().add(0.0D, owner.getBbHeight() * 0.57D, 0.0D)
                .add(horizontal.scale(0.58D));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(LINKED_ENTITY_ID, tag.getInt("LinkedEntityId"));
        entityData.set(DURATION, tag.getInt("Duration"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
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
