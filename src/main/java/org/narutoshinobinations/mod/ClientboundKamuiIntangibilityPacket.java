package org.narutoshinobinations.mod;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.ClientKamuiIntangibilityData;

public record ClientboundKamuiIntangibilityPacket(UUID playerId, boolean active) {
    public static void encode(ClientboundKamuiIntangibilityPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerId);
        buffer.writeBoolean(packet.active);
    }

    public static ClientboundKamuiIntangibilityPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundKamuiIntangibilityPacket(buffer.readUUID(), buffer.readBoolean());
    }

    public static void handle(ClientboundKamuiIntangibilityPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientKamuiIntangibilityData.set(packet.playerId, packet.active));
        context.setPacketHandled(true);
    }
}
