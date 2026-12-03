package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class ServerboundAddJutsuSlotPacket {
    public ServerboundAddJutsuSlotPacket() {
    }

    public static void encode(ServerboundAddJutsuSlotPacket packet, FriendlyByteBuf buffer) {
    }

    public static ServerboundAddJutsuSlotPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundAddJutsuSlotPacket();
    }

    public static void handle(ServerboundAddJutsuSlotPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();

            if (player != null) {
                PlayerJutsuData.addSlot(player);
            }
        });
        context.setPacketHandled(true);
    }
}
