package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundRequestSquadPacket() {
    public static void encode(ServerboundRequestSquadPacket packet, FriendlyByteBuf buffer) { }
    public static ServerboundRequestSquadPacket decode(FriendlyByteBuf buffer) { return new ServerboundRequestSquadPacket(); }
    public static void handle(ServerboundRequestSquadPacket packet, Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) context.get().enqueueWork(() -> SquadManager.sync(player, true));
        context.get().setPacketHandled(true);
    }
}
