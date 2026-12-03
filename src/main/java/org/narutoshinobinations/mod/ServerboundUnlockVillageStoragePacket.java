package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundUnlockVillageStoragePacket(int tier) {
    public static void encode(ServerboundUnlockVillageStoragePacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.tier);
    }

    public static ServerboundUnlockVillageStoragePacket decode(FriendlyByteBuf buffer) {
        return new ServerboundUnlockVillageStoragePacket(buffer.readVarInt());
    }

    public static void handle(ServerboundUnlockVillageStoragePacket packet,
                              Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) context.get().enqueueWork(() -> VillageStorageManager.unlockTier(player, packet.tier));
        context.get().setPacketHandled(true);
    }
}
