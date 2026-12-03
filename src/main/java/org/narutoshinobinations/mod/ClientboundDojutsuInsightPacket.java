package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundDojutsuInsightPacket(String targetName, int selectedSlot, String jutsuKey) {
    public static void encode(ClientboundDojutsuInsightPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.targetName);
        buffer.writeVarInt(packet.selectedSlot);
        buffer.writeUtf(packet.jutsuKey);
    }

    public static ClientboundDojutsuInsightPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundDojutsuInsightPacket(buffer.readUtf(), buffer.readVarInt(), buffer.readUtf());
    }

    public static void handle(ClientboundDojutsuInsightPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> org.narutoshinobinations.mod.client.ClientDojutsuInsightData.set(
                packet.targetName, packet.selectedSlot, packet.jutsuKey));
        context.setPacketHandled(true);
    }
}
