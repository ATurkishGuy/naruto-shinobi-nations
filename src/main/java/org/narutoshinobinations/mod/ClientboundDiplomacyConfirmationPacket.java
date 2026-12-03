package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundDiplomacyConfirmationPacket(String sourceKey, String relation, boolean accept) {
    public static void encode(ClientboundDiplomacyConfirmationPacket p, FriendlyByteBuf b) {
        b.writeUtf(p.sourceKey,16); b.writeUtf(p.relation,24); b.writeBoolean(p.accept);
    }
    public static ClientboundDiplomacyConfirmationPacket decode(FriendlyByteBuf b) {
        return new ClientboundDiplomacyConfirmationPacket(b.readUtf(16),b.readUtf(24),b.readBoolean());
    }
    public static void handle(ClientboundDiplomacyConfirmationPacket p, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(()->ClientHandler.open(p));
        c.get().setPacketHandled(true);
    }
    private static final class ClientHandler {
        static void open(ClientboundDiplomacyConfirmationPacket p) {
            net.minecraft.client.Minecraft.getInstance().setScreen(
                    new org.narutoshinobinations.mod.client.DiplomacyConfirmationScreen(
                            ShinobiVillage.fromKey(p.sourceKey), VillageRelation.fromName(p.relation), p.accept));
        }
    }
}
