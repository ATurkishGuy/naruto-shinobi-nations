package org.narutoshinobinations.mod;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundEyeStatePacket(UUID playerId, String eyeKey) {
    public static void encode(ClientboundEyeStatePacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerId);
        buffer.writeUtf(packet.eyeKey);
    }

    public static ClientboundEyeStatePacket decode(FriendlyByteBuf buffer) {
        return new ClientboundEyeStatePacket(buffer.readUUID(), buffer.readUtf());
    }

    public static void handle(ClientboundEyeStatePacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> org.narutoshinobinations.mod.client.ClientEyeStateData.set(
                packet.playerId, packet.eyeKey
        ));
        context.setPacketHandled(true);
    }
}
