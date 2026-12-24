package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundOpenDimensionGatePacket(String dimensionId) {
    public static void encode(ServerboundOpenDimensionGatePacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.dimensionId(), 256);
    }

    public static ServerboundOpenDimensionGatePacket decode(FriendlyByteBuf buffer) {
        return new ServerboundOpenDimensionGatePacket(buffer.readUtf(256));
    }

    public static void handle(ServerboundOpenDimensionGatePacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && !OtsutsukiPortal.choose(player, packet.dimensionId())) {
                DimensionGateManager.open(player, packet.dimensionId(), JutsuType.RINNEGAN_DIMENSION_GATE);
            }
        });
        context.setPacketHandled(true);
    }
}
