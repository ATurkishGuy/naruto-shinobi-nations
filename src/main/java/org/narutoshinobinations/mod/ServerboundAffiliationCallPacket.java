package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundAffiliationCallPacket(Type type, String target) {
    public enum Type { PLAYER, NPC }
    public static void encode(ServerboundAffiliationCallPacket packet, FriendlyByteBuf buffer) {
        buffer.writeEnum(packet.type); buffer.writeUtf(packet.target, 64);
    }
    public static ServerboundAffiliationCallPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundAffiliationCallPacket(buffer.readEnum(Type.class), buffer.readUtf(64));
    }
    public static void handle(ServerboundAffiliationCallPacket packet, Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) context.get().enqueueWork(() -> AffiliationRosterManager.call(player, packet));
        context.get().setPacketHandled(true);
    }
}
