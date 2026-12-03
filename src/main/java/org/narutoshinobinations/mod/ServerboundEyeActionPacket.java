package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundEyeActionPacket(boolean cycle) {
    public static void encode(ServerboundEyeActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.cycle);
    }

    public static ServerboundEyeActionPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundEyeActionPacket(buffer.readBoolean());
    }

    public static void handle(ServerboundEyeActionPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) ClanJutsuManager.handleEyeKey(player, packet.cycle);
        });
        context.setPacketHandled(true);
    }
}
