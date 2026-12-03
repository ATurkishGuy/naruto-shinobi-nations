package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class ServerboundLeaveVillagePacket {
    public static void encode(ServerboundLeaveVillagePacket packet, FriendlyByteBuf buffer) { }
    public static ServerboundLeaveVillagePacket decode(FriendlyByteBuf buffer) {
        return new ServerboundLeaveVillagePacket();
    }
    public static void handle(ServerboundLeaveVillagePacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) AffiliationManager.leaveVillage(player);
        });
        context.setPacketHandled(true);
    }
}
