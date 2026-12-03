package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class PlayerDisguiseData {
    private static final String ROOT = "NarutoShinobiNationsDisguise";
    private PlayerDisguiseData() {}

    private static CompoundTag data(ServerPlayer player) {
        if (!player.getPersistentData().contains(ROOT, Tag.TAG_COMPOUND)) {
            player.getPersistentData().put(ROOT, new CompoundTag());
        }
        return player.getPersistentData().getCompound(ROOT);
    }

    public static State state(ServerPlayer player) {
        CompoundTag tag = data(player);
        return new State(tag.getByte("Mode"), tag.getInt("BlockState"), tag.getInt("TargetEntity"),
                tag.getString("TargetType"));
    }

    public static void setBlock(ServerPlayer player, BlockState state) {
        CompoundTag tag = data(player);
        tag.putByte("Mode", (byte) 1);
        tag.putInt("BlockState", Block.getId(state));
        tag.remove("TargetEntity");
        tag.remove("TargetType");
        sync(player);
    }

    public static void setEntity(ServerPlayer player, net.minecraft.world.entity.Entity target) {
        CompoundTag tag = data(player);
        tag.putByte("Mode", (byte) 2);
        tag.putInt("TargetEntity", target.getId());
        tag.putString("TargetType", net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getKey(target.getType()).toString());
        sync(player);
    }

    public static void clear(ServerPlayer player) {
        player.getPersistentData().remove(ROOT);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        State state = state(player);
        ModNetworking.CHANNEL.send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new ClientboundDisguisePacket(player.getId(), state.mode, state.blockStateId,
                        state.targetEntityId, state.targetType));
    }

    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
        State state = state(target);
        ModNetworking.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> viewer),
                new ClientboundDisguisePacket(target.getId(), state.mode, state.blockStateId,
                        state.targetEntityId, state.targetType));
    }

    public record State(byte mode, int blockStateId, int targetEntityId, String targetType) {}
}
