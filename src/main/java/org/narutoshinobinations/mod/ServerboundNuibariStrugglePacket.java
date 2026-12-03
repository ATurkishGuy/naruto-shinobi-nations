package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Sent every tick a player sewn on Nuibari's thread holds right-click: one tick of working it out. */
public final class ServerboundNuibariStrugglePacket {
    public static void encode(ServerboundNuibariStrugglePacket packet, FriendlyByteBuf buffer) {
    }

    public static ServerboundNuibariStrugglePacket decode(FriendlyByteBuf buffer) {
        return new ServerboundNuibariStrugglePacket();
    }

    public static void handle(ServerboundNuibariStrugglePacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            if (context.get().getSender() != null) NuibariNeedleEntity.struggle(context.get().getSender());
        });
        context.get().setPacketHandled(true);
    }
}
