package org.narutoshinobinations.mod;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.ClientChakraWalkVisualData;

public record ClientboundChakraWalkVisualPacket(UUID playerId, Direction wallDirection) {
    public static void encode(ClientboundChakraWalkVisualPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerId);
        buffer.writeByte(packet.wallDirection == null ? -1 : packet.wallDirection.get3DDataValue());
    }

    public static ClientboundChakraWalkVisualPacket decode(FriendlyByteBuf buffer) {
        UUID playerId = buffer.readUUID();
        int directionId = buffer.readByte();
        Direction direction = directionId < 0 ? null : Direction.from3DDataValue(directionId);
        return new ClientboundChakraWalkVisualPacket(playerId, direction);
    }

    public static void handle(ClientboundChakraWalkVisualPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientChakraWalkVisualData.set(packet.playerId, packet.wallDirection));
        context.setPacketHandled(true);
    }
}
