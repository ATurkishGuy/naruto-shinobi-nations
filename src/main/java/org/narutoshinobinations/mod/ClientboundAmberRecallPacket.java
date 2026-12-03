package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundAmberRecallPacket(boolean active) {
    public static void encode(ClientboundAmberRecallPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.active);
    }

    public static ClientboundAmberRecallPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundAmberRecallPacket(buffer.readBoolean());
    }

    public static void handle(ClientboundAmberRecallPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() ->
                org.narutoshinobinations.mod.client.ClientAmberRecallData.setActive(packet.active));
        context.get().setPacketHandled(true);
    }
}
