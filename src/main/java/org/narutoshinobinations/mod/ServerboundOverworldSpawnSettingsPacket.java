package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

public record ServerboundOverworldSpawnSettingsPacket(Action action) {
    public enum Action {
        REQUEST,
        TOGGLE_OVERWORLD_VILLAGE,
        TOGGLE_OVERWORLD_HOSTILE,
        TOGGLE_SHINOBI_WORLD_ALL,
        TOGGLE_SHINOBI_WORLD_HOSTILE,
        TOGGLE_VILLAGE_TERRAIN_PROTECTION,
        TOGGLE_MAP_TERRAIN_PROTECTION,
        TOGGLE_PERMANENT_KAGE,
        TOGGLE_NPC_RESPAWN,
        TOGGLE_WORKER_RESPAWN,
        NPC_CAP_UP,
        NPC_CAP_DOWN,
        WORKER_CAP_UP,
        WORKER_CAP_DOWN,
        TOGGLE_DEPOT_OPEN,
        TOGGLE_DEPOT_BREAKABLE,
        TOGGLE_SLEEP_SKIP,
        ARMOR_DROP_CYCLE,
        TOGGLE_VILLAGE_ARMOR,
        HOSTILE_RATE_UP,
        HOSTILE_RATE_DOWN,
        CIVILIAN_CAP_UP,
        CIVILIAN_CAP_DOWN
    }

    public static void encode(ServerboundOverworldSpawnSettingsPacket packet, FriendlyByteBuf buffer) {
        buffer.writeEnum(packet.action);
    }

    public static ServerboundOverworldSpawnSettingsPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundOverworldSpawnSettingsPacket(buffer.readEnum(Action.class));
    }

    public static void handle(ServerboundOverworldSpawnSettingsPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            ShinobiWorldSettingsData settings = ShinobiWorldSettingsData.get(player.serverLevel());
            if (packet.action != Action.REQUEST) {
                if (!player.hasPermissions(2)) {
                    player.sendSystemMessage(ModText.text("message.overworld_shinobi_spawns.no_permission"));
                    sync(player, settings);
                    return;
                }
                boolean enabled = switch (packet.action) {
                        case TOGGLE_OVERWORLD_VILLAGE -> settings.toggleOverworldShinobiSpawns();
                        case TOGGLE_OVERWORLD_HOSTILE -> settings.toggleOverworldHostileShinobiSpawns();
                        case TOGGLE_SHINOBI_WORLD_ALL -> settings.toggleShinobiWorldShinobiSpawns();
                        case TOGGLE_SHINOBI_WORLD_HOSTILE -> settings.playerToggleShinobiWorldHostileShinobiSpawns();
                        case TOGGLE_VILLAGE_TERRAIN_PROTECTION -> settings.toggleVillageTerrainProtection();
                        case TOGGLE_MAP_TERRAIN_PROTECTION -> settings.toggleMapTerrainProtection();
                        case TOGGLE_PERMANENT_KAGE -> settings.togglePermanentKage();
                        case TOGGLE_NPC_RESPAWN -> settings.toggleNpcRespawn();
                        case TOGGLE_WORKER_RESPAWN -> settings.toggleWorkerRespawn();
                        case NPC_CAP_UP, NPC_CAP_DOWN -> settings.cycleNpcVillageCap(packet.action == Action.NPC_CAP_DOWN) > 0;
                        case CIVILIAN_CAP_UP, CIVILIAN_CAP_DOWN -> settings.cycleCivilianVillageCap(packet.action == Action.CIVILIAN_CAP_DOWN) > 0;
                        case WORKER_CAP_UP, WORKER_CAP_DOWN -> settings.cycleWorkerVillageCap(packet.action == Action.WORKER_CAP_DOWN) > 0;
                        case TOGGLE_DEPOT_OPEN -> settings.toggleDepotOpenToAll();
                        case TOGGLE_DEPOT_BREAKABLE -> settings.toggleDepotBreakable();
                        case TOGGLE_SLEEP_SKIP -> settings.toggleSleepSkipsNight();
                        case ARMOR_DROP_CYCLE -> settings.cycleArmorDrop() > 0;
                        case TOGGLE_VILLAGE_ARMOR -> settings.toggleVillageArmor();
                        case HOSTILE_RATE_UP, HOSTILE_RATE_DOWN -> settings.stepHostileSpawnPercent(packet.action == Action.HOSTILE_RATE_DOWN) > 0;
                        case REQUEST -> false;
                };
                if (packet.action.name().contains("CAP") || packet.action.name().contains("RESPAWN")
                        || packet.action.name().contains("DEPOT") || packet.action.name().contains("SLEEP")
                        || packet.action.name().contains("ARMOR") || packet.action.name().contains("RATE")) {
                    // the buttons show the new value; no chat line needed
                } else if (packet.action == Action.TOGGLE_PERMANENT_KAGE) {
                    if (!enabled) VillageGovernanceData.get(player.serverLevel()).clearPermanentKage();
                    player.sendSystemMessage(ModText.text("message.permanent_kage.changed",
                            net.minecraft.network.chat.Component.translatable(enabled ? "options.on" : "options.off")));
                } else if (packet.action == Action.TOGGLE_VILLAGE_TERRAIN_PROTECTION
                        || packet.action == Action.TOGGLE_MAP_TERRAIN_PROTECTION) {
                    player.sendSystemMessage(ModText.text("message.terrain_protection.changed",
                            net.minecraft.network.chat.Component.translatable(enabled ? "options.on" : "options.off")));
                } else {
                    player.sendSystemMessage(ModText.text(enabled
                            ? "message.overworld_shinobi_spawns.on"
                            : "message.overworld_shinobi_spawns.off"));
                }
            }
            sync(player, settings);
        });
        context.setPacketHandled(true);
    }

    private static void sync(ServerPlayer player, ShinobiWorldSettingsData settings) {
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ClientboundOverworldSpawnSettingsPacket(settings.overworldShinobiSpawns(),
                        settings.overworldHostileShinobiSpawns(), settings.shinobiWorldShinobiSpawns(),
                        settings.shinobiWorldHostileShinobiSpawns(), settings.villageTerrainProtection(),
                        settings.mapTerrainProtection(), settings.permanentKage(), settings.npcRespawn(),
                        settings.workerRespawn(), settings.npcVillageCap(), settings.workerVillageCap(),
                        settings.depotOpenToAll(), settings.depotBreakable(), settings.sleepSkipsNight(),
                        settings.armorDropPercent(), settings.villageArmor(), settings.hostileSpawnPercent(),
                        settings.civilianVillageCap()));
    }
}
