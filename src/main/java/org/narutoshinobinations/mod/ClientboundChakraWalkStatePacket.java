package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.ClientChakraWalkData;

public record ClientboundChakraWalkStatePacket(boolean active) {
    public static void encode(ClientboundChakraWalkStatePacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.active);
    }

    public static ClientboundChakraWalkStatePacket decode(FriendlyByteBuf buffer) {
        return new ClientboundChakraWalkStatePacket(buffer.readBoolean());
    }

    public static void handle(ClientboundChakraWalkStatePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientChakraWalkData.setActive(packet.active));
        context.setPacketHandled(true);
    }
}
