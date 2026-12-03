package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundOpenDimensionGatePacket(List<String> dimensions) {
    public static void encode(ClientboundOpenDimensionGatePacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.dimensions().size());
        for (String dimension : packet.dimensions()) {
            buffer.writeUtf(dimension, 256);
        }
    }

    public static ClientboundOpenDimensionGatePacket decode(FriendlyByteBuf buffer) {
        int count = Math.min(256, buffer.readVarInt());
        List<String> dimensions = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            dimensions.add(buffer.readUtf(256));
        }
        return new ClientboundOpenDimensionGatePacket(List.copyOf(dimensions));
    }

    public static void handle(ClientboundOpenDimensionGatePacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientHandler.open(packet));
        context.setPacketHandled(true);
    }
    private static final class ClientHandler {
        static void open(ClientboundOpenDimensionGatePacket packet) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new org.narutoshinobinations.mod.client.DimensionGateScreen(packet.dimensions()));
        }
    }
}
