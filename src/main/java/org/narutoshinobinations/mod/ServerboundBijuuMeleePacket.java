package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Requests the transformed player's extended, server-validated melee ray cast. */
public record ServerboundBijuuMeleePacket() {
    public static void encode(ServerboundBijuuMeleePacket packet, FriendlyByteBuf buffer) {}
    public static ServerboundBijuuMeleePacket decode(FriendlyByteBuf buffer) {
        return new ServerboundBijuuMeleePacket();
    }
    public static void handle(ServerboundBijuuMeleePacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) context.enqueueWork(() -> BijuuManager.performFullFormMelee(player));
        context.setPacketHandled(true);
    }
}
