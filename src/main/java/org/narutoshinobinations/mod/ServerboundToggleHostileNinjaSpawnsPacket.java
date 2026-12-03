package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class ServerboundToggleHostileNinjaSpawnsPacket {
    public static void encode(ServerboundToggleHostileNinjaSpawnsPacket packet, FriendlyByteBuf buffer) {
    }

    public static ServerboundToggleHostileNinjaSpawnsPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundToggleHostileNinjaSpawnsPacket();
    }

    public static void handle(ServerboundToggleHostileNinjaSpawnsPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                if (!player.hasPermissions(2)) {
                    player.sendSystemMessage(ModText.text("message.overworld_shinobi_spawns.no_permission"));
                    return;
                }
                boolean enabled = PlayerNinjaProgressData.toggleNaturalNormalMobSpawns(player);
                player.sendSystemMessage(ModText.text(enabled
                        ? "message.normal_mob_spawns_on"
                        : "message.normal_mob_spawns_off"));
            }
        });
        context.setPacketHandled(true);
    }
}
