package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class ServerboundAddRandomKekkeiGenkaiPacket {
    public static void encode(ServerboundAddRandomKekkeiGenkaiPacket packet, FriendlyByteBuf buffer) {
    }

    public static ServerboundAddRandomKekkeiGenkaiPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundAddRandomKekkeiGenkaiPacket();
    }

    public static void handle(ServerboundAddRandomKekkeiGenkaiPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();

            if (player != null) {
                PlayerShinobiData.addRandomKekkeiGenkaiForCost(player);
            }
        });
        context.setPacketHandled(true);
    }
}
