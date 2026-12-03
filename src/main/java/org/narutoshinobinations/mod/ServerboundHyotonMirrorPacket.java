package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Demonic Ice Mirrors: the caster's click inside the dome (0 = Ctrl+right-click, jump; 1 = left-click, throw senbon). */
public record ServerboundHyotonMirrorPacket(byte action) {
    public static void encode(ServerboundHyotonMirrorPacket packet, FriendlyByteBuf buffer) {
        buffer.writeByte(packet.action);
    }

    public static ServerboundHyotonMirrorPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundHyotonMirrorPacket(buffer.readByte());
    }

    public static void handle(ServerboundHyotonMirrorPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && (packet.action == 0 || packet.action == 1)) HyotonManager.mirrorAction(player, packet.action);
        });
        context.setPacketHandled(true);
    }
}
