package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundRequestAffiliationRosterPacket() {
    public static void encode(ServerboundRequestAffiliationRosterPacket packet, FriendlyByteBuf buffer) { }
    public static ServerboundRequestAffiliationRosterPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundRequestAffiliationRosterPacket();
    }
    public static void handle(ServerboundRequestAffiliationRosterPacket packet,
                              Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) context.get().enqueueWork(() -> AffiliationRosterManager.sync(player));
        context.get().setPacketHandled(true);
    }
}
