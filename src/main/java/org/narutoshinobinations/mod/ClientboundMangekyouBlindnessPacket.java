package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.ClientMangekyouBlindnessData;

public record ClientboundMangekyouBlindnessPacket(float progress) {
    public static void encode(ClientboundMangekyouBlindnessPacket packet, FriendlyByteBuf buffer) {
        buffer.writeFloat(packet.progress);
    }

    public static ClientboundMangekyouBlindnessPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundMangekyouBlindnessPacket(buffer.readFloat());
    }

    public static void handle(ClientboundMangekyouBlindnessPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientMangekyouBlindnessData.set(packet.progress));
        context.setPacketHandled(true);
    }
}
