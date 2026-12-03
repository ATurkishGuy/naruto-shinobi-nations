package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Insect Dome as the client sees it; the logic lives in {@link AburameClanJutsuManager}. It carries the
 * caster, how many insects are in the dome, when they poured out or were called back, and the latest wounds
 * (a direction from the caster and the game time it was hit) so the renderer can open and refill the gaps.
 */
public final class AburameInsectDomeEntity extends Entity {
    /** Ticks for the insects to pour out to the dome, or back into the body. */
    public static final int TRAVEL_TICKS = 15;
    private static final int MAX_WOUNDS = 8;
    private static final EntityDataAccessor<CompoundTag> STATE =
            SynchedEntityData.defineId(AburameInsectDomeEntity.class, EntityDataSerializers.COMPOUND_TAG);

    public AburameInsectDomeEntity(EntityType<? extends AburameInsectDomeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    void start(ServerPlayer owner, int bugs) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("o", owner.getId());
        tag.putInt("b", bugs);
        tag.putLong("s", level().getGameTime());
        tag.putLong("r", -1L);
        tag.putIntArray("w", new int[0]);
        entityData.set(STATE, tag);
    }

    private CompoundTag state() {
        return entityData.get(STATE);
    }

    private void update(java.util.function.Consumer<CompoundTag> change) {
        CompoundTag tag = state().copy();
        change.accept(tag);
        entityData.set(STATE, tag);
    }

    void follow(ServerPlayer owner, int bugs) {
        setPos(owner.position());
        if (state().getInt("b") != bugs) update(tag -> tag.putInt("b", bugs));
    }

    /** A hit from this direction (relative to the caster) tore a gap in the dome. */
    void wound(Vec3 direction) {
        Vec3 d = direction.lengthSqr() < 1.0E-6D ? new Vec3(1, 0.3D, 0) : direction.normalize();
        long now = level().getGameTime();
        update(tag -> {
            int[] old = tag.getIntArray("w");
            int keep = Math.min(old.length / 4, MAX_WOUNDS - 1);
            int[] wounds = new int[(keep + 1) * 4];
            System.arraycopy(old, old.length - keep * 4, wounds, 0, keep * 4);
            int at = keep * 4;
            wounds[at] = (int)Math.round(d.x * 1000);
            wounds[at + 1] = (int)Math.round(Math.max(0.15D, d.y) * 1000);
            wounds[at + 2] = (int)Math.round(d.z * 1000);
            wounds[at + 3] = (int)now;
            tag.putIntArray("w", wounds);
        });
    }

    void recall() {
        if (recalled()) return;
        long now = level().getGameTime();
        update(tag -> tag.putLong("r", now));
    }

    public boolean recalled() {
        return state().getLong("r") >= 0;
    }

    /** Share of the insects drawn, in percent of the original count: the Game Optimization setting, look only. */
    public int shownPercent() {
        return state().contains("v") ? state().getInt("v") : 100;
    }

    /** Insect size in percent of the original: the Game Optimization setting, look only. */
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

    /** How many times the base size the dome is: 1, or 2, 3... after each Shift cast. */
    public int scale() {
        return Math.max(1, state().getInt("k"));
    }

    void setScale(int scale) {
        if (scale() == scale) return;
        CompoundTag tag = state().copy();
        tag.putInt("k", scale);
        entityData.set(STATE, tag);
    }

    public int ownerId() { return state().getInt("o"); }

    public int bugs() { return state().getInt("b"); }

    public long startTime() { return state().getLong("s"); }

    public long recallTime() { return state().getLong("r"); }

    /** Wounds as {x, y, z, gameTime} quadruples, the direction in thousandths. */
    public int[] wounds() { return state().getIntArray("w"); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        Entity owner = level().getEntity(ownerId());
        // gone with its caster, or once the recalled insects are back in the body
        if (owner == null || !owner.isAlive() || recalled() && level().getGameTime() - recallTime() > TRAVEL_TICKS) discard();
    }

    @Override protected void defineSynchedData() { entityData.define(STATE, new CompoundTag()); }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 128.0D * 128.0D; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
