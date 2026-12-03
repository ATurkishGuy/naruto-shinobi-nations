package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * The Yamanaka caster's spirit on its way to a body, moved by {@link YamanakaClanJutsuManager}. It is invisible:
 * nothing is drawn, and it exists so the caster's camera can ride along with it.
 */
public final class YamanakaSpiritEntity extends Entity {
    public YamanakaSpiritEntity(EntityType<? extends YamanakaSpiritEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvisible(true);
    }

    @Override protected void defineSynchedData() {}
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
