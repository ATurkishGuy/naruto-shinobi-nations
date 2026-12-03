package org.narutoshinobinations.sewishparodyaddon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class NeutralNewsData extends SavedData {
    private static final String NAME = SewishParodyAddon.MOD_ID + "_news";
    private int cooldownSeconds = 45;
    private long nextBroadcastTick;

    public static NeutralNewsData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NeutralNewsData::load,
                NeutralNewsData::new, NAME);
    }

    private static NeutralNewsData load(CompoundTag tag) {
        NeutralNewsData data = new NeutralNewsData();
        data.cooldownSeconds = Math.max(0, tag.contains("CooldownSeconds") ? tag.getInt("CooldownSeconds") : 45);
        data.nextBroadcastTick = Math.max(0L, tag.getLong("NextBroadcastTick"));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("CooldownSeconds", cooldownSeconds);
        tag.putLong("NextBroadcastTick", nextBroadcastTick);
        return tag;
    }

    public int cooldownSeconds() {
        return cooldownSeconds;
    }

    public void setCooldownSeconds(int seconds) {
        cooldownSeconds = Math.max(0, seconds);
        setDirty();
    }

    public boolean claim(long now) {
        if (now < nextBroadcastTick) return false;
        nextBroadcastTick = now + cooldownSeconds * 20L;
        setDirty();
        return true;
    }
}
