package org.narutoshinobinations.mod;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundVillageStorageAccessPacket(Action action, String name, UUID target, int tier) {
    public enum Action { ADD, REMOVE, SET_TIER, TOGGLE_WORK }

    public static void encode(ServerboundVillageStorageAccessPacket packet, FriendlyByteBuf buffer) {
        buffer.writeEnum(packet.action);
        buffer.writeUtf(packet.name == null ? "" : packet.name, 32);
        buffer.writeBoolean(packet.target != null);
        if (packet.target != null) buffer.writeUUID(packet.target);
        buffer.writeVarInt(packet.tier);
    }
    public static ServerboundVillageStorageAccessPacket decode(FriendlyByteBuf buffer) {
        Action action = buffer.readEnum(Action.class);
        String name = buffer.readUtf(32);
        UUID target = buffer.readBoolean() ? buffer.readUUID() : null;
        return new ServerboundVillageStorageAccessPacket(action, name, target, buffer.readVarInt());
    }
    public static void handle(ServerboundVillageStorageAccessPacket packet,
                              Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        context.get().enqueueWork(() -> {
            if (player == null) return;
            if (packet.action == Action.ADD) VillageStorageManager.addAccess(player, packet.name);
            else if (packet.action == Action.REMOVE) VillageStorageManager.removeAccess(player, packet.target);
            else if (packet.action == Action.TOGGLE_WORK) VillageStorageManager.toggleWork(player, packet.target);
            else VillageStorageManager.setAccessTier(player, packet.target, packet.tier);
        });
        context.get().setPacketHandled(true);
    }
}
