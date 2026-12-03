package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class ServerboundResetShinobiWorldPacket {
    public static void encode(ServerboundResetShinobiWorldPacket packet, FriendlyByteBuf buffer) {
    }

    public static ServerboundResetShinobiWorldPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundResetShinobiWorldPacket();
    }

    public static void handle(ServerboundResetShinobiWorldPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) ShinobiWorldResetManager.requestReset(player);
        });
        context.setPacketHandled(true);
    }
}
