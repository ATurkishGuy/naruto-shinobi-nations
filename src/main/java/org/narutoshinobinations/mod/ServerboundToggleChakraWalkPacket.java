package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class ServerboundToggleChakraWalkPacket {
    public static void encode(ServerboundToggleChakraWalkPacket packet, FriendlyByteBuf buffer) {
    }

    public static ServerboundToggleChakraWalkPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundToggleChakraWalkPacket();
    }

    public static void handle(ServerboundToggleChakraWalkPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                ChakraWalkManager.toggle(player);
            }
        });
        context.setPacketHandled(true);
    }
}
