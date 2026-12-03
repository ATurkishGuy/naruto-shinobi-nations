package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundPhantomInvasionPacket(int duration) {
    public static void encode(ClientboundPhantomInvasionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.duration);
    }

    public static ClientboundPhantomInvasionPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundPhantomInvasionPacket(buffer.readVarInt());
    }

    public static void handle(ClientboundPhantomInvasionPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> org.narutoshinobinations.mod.client.ClientPhantomInvasion.spawn(packet.duration));
        context.setPacketHandled(true);
    }
}
