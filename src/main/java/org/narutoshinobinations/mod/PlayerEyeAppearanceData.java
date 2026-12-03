package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class PlayerEyeAppearanceData {
    private static final String ROOT = "NarutoShinobiNationsEyeAppearance";

    private PlayerEyeAppearanceData() {
    }

    public static void set(ServerPlayer player, int x, int y, int size) {
        CompoundTag data = player.getPersistentData().getCompound(ROOT);
        data.putInt("X", clamp(x, -24, 24));
        data.putInt("Y", clamp(y, -24, 24));
        data.putInt("Size", clamp(size, -6, 24));
        player.getPersistentData().put(ROOT, data);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        CompoundTag data = player.getPersistentData().getCompound(ROOT);
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new ClientboundEyeAppearancePacket(player.getUUID(), data.getInt("X"),
                        data.getInt("Y"), data.getInt("Size")));
    }

    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
        CompoundTag data = target.getPersistentData().getCompound(ROOT);
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                new ClientboundEyeAppearancePacket(target.getUUID(), data.getInt("X"),
                        data.getInt("Y"), data.getInt("Size")));
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        if (oldPlayer.getPersistentData().contains(ROOT))
            newPlayer.getPersistentData().put(ROOT, oldPlayer.getPersistentData().getCompound(ROOT).copy());
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
