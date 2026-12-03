package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.ClientDisguiseData;

public record ClientboundDisguisePacket(int entityId, byte mode, int blockStateId,
                                        int targetEntityId, String targetType) {
    public static void encode(ClientboundDisguisePacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.entityId);
        buffer.writeByte(packet.mode);
        buffer.writeVarInt(packet.blockStateId);
        buffer.writeVarInt(packet.targetEntityId);
        buffer.writeUtf(packet.targetType, 256);
    }
    public static ClientboundDisguisePacket decode(FriendlyByteBuf buffer) {
        return new ClientboundDisguisePacket(buffer.readVarInt(), buffer.readByte(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readUtf(256));
    }
    public static void handle(ClientboundDisguisePacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDisguiseData.update(packet.entityId, packet.mode, packet.blockStateId,
                        packet.targetEntityId, packet.targetType)));
        context.setPacketHandled(true);
    }
}
