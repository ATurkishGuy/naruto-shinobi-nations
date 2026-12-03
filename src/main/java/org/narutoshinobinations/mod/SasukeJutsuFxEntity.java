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

/** Short-lived visuals attached to Sasuke, his hand, or one of his projectiles. */
public final class SasukeJutsuFxEntity extends Entity {
    public static final byte CHIDORI_HAND = 0;
    public static final byte GREAT_FIREBALL_PROJECTILE = 1;
    public static final byte SUSANOO_ARROW_PROJECTILE = 2;
    public static final byte SUSANOO_RIBCAGE = 3;

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(
            SasukeJutsuFxEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> LINKED_ENTITY_ID = SynchedEntityData.defineId(
            SasukeJutsuFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(
            SasukeJutsuFxEntity.class, EntityDataSerializers.INT);

    public SasukeJutsuFxEntity(EntityType<? extends SasukeJutsuFxEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    private SasukeJutsuFxEntity(Level level, byte kind, Entity linkedEntity, Vec3 position, int duration) {
        this(ModEntities.SASUKE_JUTSU_FX.get(), level);
        entityData.set(KIND, kind);
        entityData.set(LINKED_ENTITY_ID, linkedEntity == null ? -1 : linkedEntity.getId());
        entityData.set(DURATION, Math.max(1, duration));
        setPos(position.x, position.y, position.z);
    }

    public static void spawnChidori(ServerLevel level, Entity caster, int duration) {
        level.addFreshEntity(new SasukeJutsuFxEntity(
                level, CHIDORI_HAND, caster, handPosition(caster), Math.max(8, duration + 3)));
    }

    public static void spawnRibcage(ServerLevel level, NarutoNpcEntity caster, int duration) {
        level.addFreshEntity(new SasukeJutsuFxEntity(
                level, SUSANOO_RIBCAGE, caster, bodyPosition(caster), Math.max(12, duration)));
    }

    public static void spawnProjectile(ServerLevel level, Entity projectile, byte kind, int duration) {
        level.addFreshEntity(new SasukeJutsuFxEntity(
                level, kind, projectile, projectile.position(), Math.max(8, duration)));
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, CHIDORI_HAND);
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
        Entity linked = linkedEntity();
        if (linked == null || !linked.isAlive()) return;
        Vec3 position = switch (kind()) {
            case CHIDORI_HAND -> handPosition(linked);
            case SUSANOO_RIBCAGE -> bodyPosition(linked);
            default -> linked.position();
        };
        setPos(position.x, position.y, position.z);
    }

    public byte kind() {
        return entityData.get(KIND);
    }

    public int duration() {
        return entityData.get(DURATION);
    }

    public Entity linkedEntity() {
        return level().getEntity(entityData.get(LINKED_ENTITY_ID));
    }

    private static Vec3 handPosition(Entity owner) {
        Vec3 look = owner.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 0.001D) horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        horizontal = horizontal.normalize();
        Vec3 right = new Vec3(-horizontal.z, 0.0D, horizontal.x);
        return owner.position().add(0.0D, owner.getBbHeight() * 0.66D, 0.0D)
                .add(horizontal.scale(0.48D)).add(right.scale(0.34D));
    }

    private static Vec3 bodyPosition(Entity owner) {
        return owner.position().add(0.0D, owner.getBbHeight() * 0.58D, 0.0D);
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
