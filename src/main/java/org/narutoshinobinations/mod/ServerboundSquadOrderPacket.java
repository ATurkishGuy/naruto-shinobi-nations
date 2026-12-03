package org.narutoshinobinations.mod;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundSquadOrderPacket(SquadManager.SquadOrder order, List<UUID> selected,
                                          List<Long> selectedChunks) {
    public static void encode(ServerboundSquadOrderPacket packet, FriendlyByteBuf buffer) {
        buffer.writeEnum(packet.order);
        buffer.writeCollection(packet.selected, FriendlyByteBuf::writeUUID);
        buffer.writeCollection(packet.selectedChunks, FriendlyByteBuf::writeLong);
    }
    public static ServerboundSquadOrderPacket decode(FriendlyByteBuf buffer) {
        SquadManager.SquadOrder order = buffer.readEnum(SquadManager.SquadOrder.class);
        List<UUID> selected = buffer.readList(FriendlyByteBuf::readUUID);
        return new ServerboundSquadOrderPacket(order, selected, buffer.readList(FriendlyByteBuf::readLong));
    }
    public static void handle(ServerboundSquadOrderPacket packet, Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null && packet.selected.size() <= 512 && packet.selectedChunks.size() <= 8192)
            context.get().enqueueWork(() -> SquadManager.applyOrder(
                    player, packet.order, packet.selected, packet.selectedChunks));
        context.get().setPacketHandled(true);
    }
}
