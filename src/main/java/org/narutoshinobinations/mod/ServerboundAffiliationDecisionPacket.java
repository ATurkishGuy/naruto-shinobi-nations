package org.narutoshinobinations.mod;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundAffiliationDecisionPacket(UUID requestId, boolean accept) {
    public static void encode(ServerboundAffiliationDecisionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.requestId);
        buffer.writeBoolean(packet.accept);
    }
    public static ServerboundAffiliationDecisionPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundAffiliationDecisionPacket(buffer.readUUID(), buffer.readBoolean());
    }
    public static void handle(ServerboundAffiliationDecisionPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) AffiliationManager.applyRequestDecision(player, packet.requestId, packet.accept);
        });
        context.setPacketHandled(true);
    }
}
