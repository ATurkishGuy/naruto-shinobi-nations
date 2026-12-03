package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class ServerboundAddRandomNaturePacket {
    public static void encode(ServerboundAddRandomNaturePacket packet, FriendlyByteBuf buffer) {
    }

    public static ServerboundAddRandomNaturePacket decode(FriendlyByteBuf buffer) {
        return new ServerboundAddRandomNaturePacket();
    }

    public static void handle(ServerboundAddRandomNaturePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();

            if (player != null) {
                PlayerShinobiData.addRandomNatureForCost(player);
            }
        });
        context.setPacketHandled(true);
    }
}
