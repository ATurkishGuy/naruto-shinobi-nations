package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class ServerboundMoveJutsuSlotPacket {
    private final int direction;

    public ServerboundMoveJutsuSlotPacket(int direction) {
        this.direction = direction;
    }

    public static void encode(ServerboundMoveJutsuSlotPacket packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.direction);
    }

    public static ServerboundMoveJutsuSlotPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundMoveJutsuSlotPacket(buffer.readInt());
    }

    public static void handle(ServerboundMoveJutsuSlotPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();

            if (player != null && !YamanakaClanJutsuManager.isControlled(player)) {
                WoodReleaseManager.stopNativity(player);
                PlayerJutsuData.moveSelectedSlot(player, packet.direction);
            }
        });
        context.setPacketHandled(true);
    }
}
