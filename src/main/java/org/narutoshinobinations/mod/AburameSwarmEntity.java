package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * An Aburame swarm out of the body, as the client sees it; the logic lives in {@link AburameClanJutsuManager}.
 * {@link #WAVE} is a wall the server keeps moving to where the caster looks, facing their look; called back,
 * both sides fly it home from where it turned, by the time. {@link #RAM} and {@link #MEDIC} ride on their
 * target. Synced: mode, caster, target, insects, start, facing, the look settings, and once it turns back, when
 * and where.
 */
public final class AburameSwarmEntity extends Entity {
    public static final int WAVE = 0, RAM = 1, MEDIC = 2;
    /** Ticks for a ram or medic swarm to fly from the caster to its target, or back. */
    public static final int TRAVEL_TICKS = 10;
    /** Blocks a tick the wave flies home at. */
    public static final double WAVE_SPEED = 1.4D;
    /** A ram strikes once per cycle, at its end. */
    public static final int RAM_CYCLE = 10;
    private static final EntityDataAccessor<CompoundTag> STATE =
            SynchedEntityData.defineId(AburameSwarmEntity.class, EntityDataSerializers.COMPOUND_TAG);

    public AburameSwarmEntity(EntityType<? extends AburameSwarmEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    void start(int mode, Entity owner, Entity target, Vec3 origin, Vec3 direction, int bugs) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("m", mode);
        tag.putInt("o", owner.getId());
        tag.putInt("t", target == null ? -1 : target.getId());
        tag.putInt("b", bugs);
        tag.putLong("s", level().getGameTime());
        tag.putLong("r", -1L);
        putVec(tag, "a", origin);
        putVec(tag, "d", direction);
        entityData.set(STATE, tag);
    }

    private CompoundTag state() {
        return entityData.get(STATE);
    }

    private static void putVec(CompoundTag tag, String key, Vec3 v) {
        tag.putDouble(key + "x", v.x);
        tag.putDouble(key + "y", v.y);
        tag.putDouble(key + "z", v.z);
    }

    private static Vec3 getVec(CompoundTag tag, String key) {
        return new Vec3(tag.getDouble(key + "x"), tag.getDouble(key + "y"), tag.getDouble(key + "z"));
    }

    void setBugs(int bugs) {
        if (bugs() == bugs) return;
        CompoundTag tag = state().copy();
        tag.putInt("b", bugs);
        entityData.set(STATE, tag);
    }

    /** Turns back toward the caster from where it is now. */
    void recall() {
        if (recalled()) return;
        CompoundTag tag = state().copy();
        tag.putLong("r", level().getGameTime());
        putVec(tag, "p", position());
        entityData.set(STATE, tag);
    }

    /** The wave's facing; only re-sent once it turns more than a few degrees. */
    void face(Vec3 direction) {
        if (direction.dot(direction()) > 0.998D) return;
        CompoundTag tag = state().copy();
        putVec(tag, "d", direction);
        entityData.set(STATE, tag);
    }

    /** Share of the insects drawn, in percent of the original count: the Game Optimization setting, look only. */
    public int shownPercent() {
        return state().contains("v") ? state().getInt("v") : 100;
    }

    /** Insect size in percent of the original: the Game Optimization setting, look only. */
    /** The wave's size step: 1, 1.5 or 2 times its base size, chosen with Shift. */
    public float scale() {
        return state().contains("k") ? state().getFloat("k") : 1.0F;
    }

    void setScale(float scale) {
        CompoundTag tag = state().copy();
        tag.putFloat("k", scale);
        entityData.set(STATE, tag);
    }

    public int sizePercent() {
        return state().contains("z") ? state().getInt("z") : 100;
    }

    void setLook(int shown, int size) {
        if (shownPercent() == shown && sizePercent() == size) return;
        CompoundTag tag = state().copy();
        tag.putInt("v", shown);
        tag.putInt("z", size);
        entityData.set(STATE, tag);
    }

    public int mode() { return state().getInt("m"); }

    public int ownerId() { return state().getInt("o"); }

    public int targetId() { return state().getInt("t"); }

    public int bugs() { return state().getInt("b"); }

    public long startTime() { return state().getLong("s"); }

    public long recallTime() { return state().getLong("r"); }

    public boolean recalled() { return recallTime() >= 0; }

    public Vec3 direction() { return getVec(state(), "d"); }

    /** Where the wave turned back; only once recalled. */
    public Vec3 turnPoint() { return getVec(state(), "p"); }

    /** 0 while out, rising to 1 as the swarm gets back to {@code home}. */
    public double homeward(double time, Vec3 home) {
        if (!recalled()) return 0.0D;
        double ticks = mode() == WAVE ? Math.max(4.0D, turnPoint().distanceTo(home) / WAVE_SPEED) : TRAVEL_TICKS;
        return Mth.clamp((time - recallTime()) / ticks, 0.0D, 1.0D);
    }

    /** The called-back wave's centre at this time, flying home to {@code home}. */
    public Vec3 homePosition(double time, Vec3 home) {
        return turnPoint().lerp(home, homeward(time, home));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (level().getEntity(ownerId()) == null) discard();
    }

    @Override protected void defineSynchedData() { entityData.define(STATE, new CompoundTag()); }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 128.0D * 128.0D; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
