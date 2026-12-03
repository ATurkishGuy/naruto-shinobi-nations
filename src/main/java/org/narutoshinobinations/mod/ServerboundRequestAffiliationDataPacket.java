package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class ServerboundRequestAffiliationDataPacket {
    public static void encode(ServerboundRequestAffiliationDataPacket packet, FriendlyByteBuf buffer) { }
    public static ServerboundRequestAffiliationDataPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundRequestAffiliationDataPacket();
    }
    public static void handle(ServerboundRequestAffiliationDataPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) AffiliationManager.openScreen(player);
        });
        context.setPacketHandled(true);
    }
}
