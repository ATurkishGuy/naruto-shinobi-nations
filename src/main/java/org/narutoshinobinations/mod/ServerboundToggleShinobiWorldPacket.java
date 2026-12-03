package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class ServerboundToggleShinobiWorldPacket {
    public static void encode(ServerboundToggleShinobiWorldPacket packet, FriendlyByteBuf buffer) {
    }

    public static ServerboundToggleShinobiWorldPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundToggleShinobiWorldPacket();
    }

    public static void handle(ServerboundToggleShinobiWorldPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                ShinobiDimensions.toggle(player);
            }
        });
        context.setPacketHandled(true);
    }
}
