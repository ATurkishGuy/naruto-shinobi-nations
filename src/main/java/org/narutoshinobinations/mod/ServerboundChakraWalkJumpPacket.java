package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** The local jump event: a server-authoritative wall/ceiling jump, and a struggle against a holding Nara shadow. */
public final class ServerboundChakraWalkJumpPacket {
    public static void encode(ServerboundChakraWalkJumpPacket packet, FriendlyByteBuf buffer) { }

    public static ServerboundChakraWalkJumpPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundChakraWalkJumpPacket();
    }

    public static void handle(ServerboundChakraWalkJumpPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            context.enqueueWork(() -> {
                ChakraWalkManager.jump(player);
                NaraClanJutsuManager.struggle(player);
            });
        }
        context.setPacketHandled(true);
    }
}
