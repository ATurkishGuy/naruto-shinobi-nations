package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class ServerboundResetNarutoNpcsPacket {
    public static void encode(ServerboundResetNarutoNpcsPacket packet, FriendlyByteBuf buffer) {
    }

    public static ServerboundResetNarutoNpcsPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundResetNarutoNpcsPacket();
    }

    public static void handle(ServerboundResetNarutoNpcsPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) NarutoNpcPopulationManager.resetAll(player);
        });
        context.setPacketHandled(true);
    }
}
