package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundFlyingRaijinPacket(int slot) {
    public static void encode(ServerboundFlyingRaijinPacket packet, FriendlyByteBuf buffer) {
        buffer.writeByte(packet.slot);
    }

    public static ServerboundFlyingRaijinPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundFlyingRaijinPacket(buffer.readUnsignedByte());
    }

    public static void handle(ServerboundFlyingRaijinPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer sender = context.getSender();
        if (sender != null && packet.slot >= 0 && packet.slot < FlyingRaijinManager.SLOT_COUNT) {
            FlyingRaijinManager.activate(sender, packet.slot);
        }
        context.setPacketHandled(true);
    }
}
