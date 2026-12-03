package org.narutoshinobinations.mod;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundAffiliationConfirmationPacket(UUID requestId, String applicantName,
                                                        String targetName, boolean accept) {
    public static void encode(ClientboundAffiliationConfirmationPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.requestId);
        buffer.writeUtf(packet.applicantName, 32);
        buffer.writeUtf(packet.targetName, 64);
        buffer.writeBoolean(packet.accept);
    }

    public static ClientboundAffiliationConfirmationPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundAffiliationConfirmationPacket(buffer.readUUID(), buffer.readUtf(32),
                buffer.readUtf(64), buffer.readBoolean());
    }

    public static void handle(ClientboundAffiliationConfirmationPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientHandler.open(packet));
        context.setPacketHandled(true);
    }
    private static final class ClientHandler {
        static void open(ClientboundAffiliationConfirmationPacket packet) {
            net.minecraft.client.Minecraft.getInstance().setScreen(
                    new org.narutoshinobinations.mod.client.AffiliationRequestConfirmationScreen(packet));
        }
    }
}
