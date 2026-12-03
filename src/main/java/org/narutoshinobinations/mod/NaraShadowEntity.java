package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The visible Nara shadows. It carries no logic of its own; the server task publishes what to draw: a flat
 * strip along a ground path ({@link #STRIP}), a flying black spike ({@link #NEEDLE}) or a black circle of a
 * given radius ({@link #CIRCLE}), with the caster, the entities held (each gets a pool and a wrap, up to the
 * throat while Neck Binding is on) and where each held one stands relative to the caster. Points are relative
 * to this entity, in 1/64 blocks.
 */
public final class NaraShadowEntity extends Entity {
    public static final int STRIP = 0, NEEDLE = 1, CIRCLE = 2;
    private static final EntityDataAccessor<CompoundTag> SHAPE =
            SynchedEntityData.defineId(NaraShadowEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final double UNIT = 64.0D;

    public NaraShadowEntity(EntityType<? extends NaraShadowEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Server: the path the client should draw. */
    void publish(int mode, Entity owner, List<? extends Entity> held, List<Vec3> path, float radius, boolean strangle) {
        publish(mode, owner, held, path, radius, strangle, 0.0F);
    }

    /** {@code turn}: how far the held ones' frame is turned from the caster's; 0 when they move the same way. */
    void publish(int mode, Entity owner, List<? extends Entity> held, List<Vec3> path, float radius, boolean strangle, float turn) {
        int[] targets = new int[held.size()];
        int[] offsets = new int[held.size() * 3];
        for (int i = 0; i < held.size(); i++) {
            Entity target = held.get(i);
            targets[i] = target.getId();
            Vec3 d = target.position().subtract(owner.position());
            offsets[i * 3] = (int)Math.round(d.x * UNIT);
            offsets[i * 3 + 1] = (int)Math.round(d.y * UNIT);
            offsets[i * 3 + 2] = (int)Math.round(d.z * UNIT);
        }
        int[] packed = new int[path.size() * 3];
        for (int i = 0; i < path.size(); i++) {
            Vec3 p = path.get(i).subtract(position());
            packed[i * 3] = (int)Math.round(p.x * UNIT);
            packed[i * 3 + 1] = (int)Math.round(p.y * UNIT);
            packed[i * 3 + 2] = (int)Math.round(p.z * UNIT);
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt("m", mode);
        tag.putInt("o", owner.getId());
        tag.putIntArray("t", targets);
        tag.putIntArray("d", offsets);
        tag.putIntArray("p", packed);
        tag.putFloat("r", radius);
        tag.putBoolean("s", strangle);
        tag.putFloat("a", turn);
        tag.putDouble("cx", owner.getX());
        tag.putDouble("cy", owner.getY());
        tag.putDouble("cz", owner.getZ());
        entityData.set(SHAPE, tag);
    }

    /** Where the caster stood on the server when the offsets were taken. */
    public Vec3 ownerAt() {
        CompoundTag tag = entityData.get(SHAPE);
        return new Vec3(tag.getDouble("cx"), tag.getDouble("cy"), tag.getDouble("cz"));
    }

    public float turn() { return entityData.get(SHAPE).getFloat("a"); }

    public int ownerId() { return entityData.get(SHAPE).getInt("o"); }

    public int mode() { return entityData.get(SHAPE).getInt("m"); }

    /** Ids of the entities held right now. */
    public int[] targetIds() { return entityData.get(SHAPE).getIntArray("t"); }

    /** Where each held entity stood relative to the caster on the server, in {@link #targetIds()} order. */
    public List<Vec3> offsets() {
        int[] packed = entityData.get(SHAPE).getIntArray("d");
        List<Vec3> offsets = new ArrayList<>(packed.length / 3);
        for (int i = 0; i + 2 < packed.length; i += 3) {
            offsets.add(new Vec3(packed[i] / UNIT, packed[i + 1] / UNIT, packed[i + 2] / UNIT));
        }
        return offsets;
    }

    public float radius() { return entityData.get(SHAPE).getFloat("r"); }

    public boolean strangling() { return entityData.get(SHAPE).getBoolean("s"); }

    /** The path relative to this entity. */
    public List<Vec3> points() {
        int[] packed = entityData.get(SHAPE).getIntArray("p");
        List<Vec3> points = new ArrayList<>(packed.length / 3);
        for (int i = 0; i + 2 < packed.length; i += 3) {
            points.add(new Vec3(packed[i] / UNIT, packed[i + 1] / UNIT, packed[i + 2] / UNIT));
        }
        return points;
    }

    @Override
    public void tick() {
        super.tick();
        // the task removes it; this only catches a task lost to a server stop mid-jutsu
        if (!level().isClientSide && tickCount % 20 == 0 && !NaraClanJutsuManager.ownsShadow(this)) discard();
    }

    @Override protected void defineSynchedData() { entityData.define(SHAPE, new CompoundTag()); }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 160.0D * 160.0D; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
