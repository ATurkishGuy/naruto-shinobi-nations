package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class ServerboundRequestVillageManagementPacket {
    public static void encode(ServerboundRequestVillageManagementPacket packet, FriendlyByteBuf buffer) { }
    public static ServerboundRequestVillageManagementPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundRequestVillageManagementPacket();
    }
    public static void handle(ServerboundRequestVillageManagementPacket packet,
                              Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) ModNetworking.syncVillageManagement(player);
        });
        context.get().setPacketHandled(true);
    }
}
