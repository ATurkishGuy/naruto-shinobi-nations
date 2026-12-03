package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Requests a server-authoritative Susanoo stage change. */
public record ServerboundSusanooActionPacket(boolean deactivate) {
    public static void encode(ServerboundSusanooActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.deactivate);
    }

    public static ServerboundSusanooActionPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundSusanooActionPacket(buffer.readBoolean());
    }

    public static void handle(
            ServerboundSusanooActionPacket packet,
            Supplier<NetworkEvent.Context> contextSupplier
    ) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                SusanooManager.handleKey(player, packet.deactivate);
            }
        });
        context.setPacketHandled(true);
    }
}
