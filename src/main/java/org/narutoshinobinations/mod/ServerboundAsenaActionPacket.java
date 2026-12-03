package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundAsenaActionPacket(boolean projectile) {
    public static void encode(ServerboundAsenaActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.projectile);
    }

    public static ServerboundAsenaActionPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundAsenaActionPacket(buffer.readBoolean());
    }

    public static void handle(ServerboundAsenaActionPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) HeritageClanJutsuManager.handleAsenaAction(player, packet.projectile);
        });
        context.setPacketHandled(true);
    }
}
