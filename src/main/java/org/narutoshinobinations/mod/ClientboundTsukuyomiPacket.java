package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundTsukuyomiPacket(boolean active, int durationTicks) {
    public static void encode(ClientboundTsukuyomiPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.active);
        buffer.writeVarInt(packet.durationTicks);
    }

    public static ClientboundTsukuyomiPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundTsukuyomiPacket(buffer.readBoolean(), buffer.readVarInt());
    }

    public static void handle(ClientboundTsukuyomiPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> org.narutoshinobinations.mod.client.ClientTsukuyomiData.set(
                packet.active, packet.durationTicks
        ));
        context.setPacketHandled(true);
    }
}
