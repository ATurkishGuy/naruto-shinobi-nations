package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundAdjustSquadPacket(String rank, int delta) {
    public static void encode(ServerboundAdjustSquadPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.rank, 24);
        buffer.writeByte(Integer.signum(packet.delta));
    }
    public static ServerboundAdjustSquadPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundAdjustSquadPacket(buffer.readUtf(24), buffer.readByte());
    }
    public static void handle(ServerboundAdjustSquadPacket packet, Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) context.get().enqueueWork(() ->
                SquadManager.adjust(player, NinjaRank.fromKey(packet.rank), packet.delta));
        context.get().setPacketHandled(true);
    }
}
