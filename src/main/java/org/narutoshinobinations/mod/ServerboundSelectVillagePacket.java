package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundSelectVillagePacket(String villageKey) {
    public static void encode(ServerboundSelectVillagePacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.villageKey, 16);
    }

    public static ServerboundSelectVillagePacket decode(FriendlyByteBuf buffer) {
        return new ServerboundSelectVillagePacket(buffer.readUtf(16));
    }

    public static void handle(ServerboundSelectVillagePacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            ShinobiVillage village = ShinobiVillage.fromKey(packet.villageKey);
            if (player != null && village != null && PlayerNinjaProgressData.selectVillageOnce(player, village)) {
                player.getInventory().clearOrCountMatchingItems(
                        stack -> stack.is(ModItems.VILLAGE_SELECTION_SCROLL.get()), 1, player.inventoryMenu.getCraftSlots()
                );
                player.sendSystemMessage(ModText.text("message.village_selected", village.displayComponent()));
            } else if (player != null && PlayerNinjaProgressData.village(player) != null) {
                player.sendSystemMessage(ModText.text("message.village_already_selected"));
            }
        });
        context.setPacketHandled(true);
    }
}
