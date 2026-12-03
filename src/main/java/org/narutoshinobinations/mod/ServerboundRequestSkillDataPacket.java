package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class ServerboundRequestSkillDataPacket {
    public static void encode(ServerboundRequestSkillDataPacket packet, FriendlyByteBuf buffer) {
    }

    public static ServerboundRequestSkillDataPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundRequestSkillDataPacket();
    }

    public static void handle(ServerboundRequestSkillDataPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();

            if (player != null) {
                PlayerSkillData.sync(player);
                PlayerJutsuData.sync(player);
            }
        });
        context.setPacketHandled(true);
    }
}
