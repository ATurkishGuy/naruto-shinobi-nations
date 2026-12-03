package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.ClientBijuuData;

public record ClientboundBijuuActionPacket(int entityId, String action) {
    public static void encode(ClientboundBijuuActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.entityId);
        buffer.writeUtf(packet.action, 32);
    }

    public static ClientboundBijuuActionPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundBijuuActionPacket(buffer.readVarInt(), buffer.readUtf(32));
    }

    public static void handle(ClientboundBijuuActionPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientBijuuData.action(packet.entityId, packet.action)));
        context.setPacketHandled(true);
    }
}
