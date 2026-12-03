package org.narutoshinobinations.mod;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.ClientEightGatesData;

public record ClientboundEightGatesPacket(UUID playerId, int stage) {
    public static void encode(ClientboundEightGatesPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerId);
        buffer.writeByte(packet.stage);
    }

    public static ClientboundEightGatesPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundEightGatesPacket(buffer.readUUID(), buffer.readUnsignedByte());
    }

    public static void handle(ClientboundEightGatesPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientEightGatesData.set(packet.playerId, packet.stage));
        context.setPacketHandled(true);
    }
}
