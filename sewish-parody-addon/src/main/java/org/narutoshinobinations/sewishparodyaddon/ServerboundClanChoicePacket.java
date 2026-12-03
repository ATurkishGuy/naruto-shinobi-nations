package org.narutoshinobinations.sewishparodyaddon;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundClanChoicePacket(int response) {
    public static void encode(ServerboundClanChoicePacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.response);
    }

    public static ServerboundClanChoicePacket decode(FriendlyByteBuf buffer) {
        return new ServerboundClanChoicePacket(buffer.readVarInt());
    }

    public static void handle(ServerboundClanChoicePacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer player = context.getSender();
        context.enqueueWork(() -> {
            if (player == null) return;
            if (packet.response == 1) ClanSelectionManager.firstAccepted(player);
            else if (packet.response == 2) ClanSelectionManager.confirm(player);
            else ClanSelectionManager.rejectAndReroll(player);
        });
        context.setPacketHandled(true);
    }
}
