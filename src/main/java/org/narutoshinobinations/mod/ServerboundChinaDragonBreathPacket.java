package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundChinaDragonBreathPacket(boolean active) {
    public static void encode(ServerboundChinaDragonBreathPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.active);
    }

    public static ServerboundChinaDragonBreathPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundChinaDragonBreathPacket(buffer.readBoolean());
    }

    public static void handle(ServerboundChinaDragonBreathPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) HeritageClanJutsuManager.setChinaDragonBreathing(player, packet.active());
        });
        context.setPacketHandled(true);
    }
}
