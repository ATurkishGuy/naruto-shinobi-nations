package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundOpenVillageStoragePacket(boolean accessManager, int tier) {
    public static void encode(ServerboundOpenVillageStoragePacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.accessManager);
        buffer.writeVarInt(packet.tier);
    }
    public static ServerboundOpenVillageStoragePacket decode(FriendlyByteBuf buffer) {
        return new ServerboundOpenVillageStoragePacket(buffer.readBoolean(), buffer.readVarInt());
    }
    public static void handle(ServerboundOpenVillageStoragePacket packet,
                              Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        context.get().enqueueWork(() -> {
            if (player == null) return;
            if (packet.accessManager) VillageStorageManager.openAccessManager(player);
            else VillageStorageManager.openStorage(player, packet.tier);
        });
        context.get().setPacketHandled(true);
    }
}
