package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Work zones a player has seen with their own eyes: walking within {@link #RANGE} blocks of one puts it on their
 * B map (it then stays there, kept up to date). A village's own zones are on its Kage's and managers' maps anyway.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class ZoneDiscovery extends SavedData {
    private static final String NAME = "naruto_shinobi_nations_zone_discovery";
    static final int RANGE = 48;
    private final Map<UUID, Set<Integer>> seen = new HashMap<>();

    public static ZoneDiscovery get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ZoneDiscovery::load, ZoneDiscovery::new, NAME);
    }

    Set<Integer> seen(UUID player) {
        return seen.getOrDefault(player, Set.of());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 40 != 0) return;
        MinecraftServer server = player.getServer();
        ZoneDiscovery data = get(server);
        for (WorkZoneData.Zone zone : WorkZoneData.get(server).zones()) {
            if (!zone.dimension.equals(player.level().dimension())) continue;
            BoundingBox bounds = zone.bounds(0, 0);
            double dx = Math.max(0, Math.max(bounds.minX() - player.getX(), player.getX() - bounds.maxX() - 1));
            double dz = Math.max(0, Math.max(bounds.minZ() - player.getZ(), player.getZ() - bounds.maxZ() - 1));
            if (dx * dx + dz * dz > RANGE * RANGE) continue;
            if (data.seen.computeIfAbsent(player.getUUID(), ignored -> new HashSet<>()).add(zone.id)) data.setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag players = new CompoundTag();
        seen.forEach((uuid, ids) -> players.put(uuid.toString(), new IntArrayTag(ids.stream().mapToInt(Integer::intValue).toArray())));
        tag.put("Players", players);
        return tag;
    }

    private static ZoneDiscovery load(CompoundTag tag) {
        ZoneDiscovery data = new ZoneDiscovery();
        CompoundTag players = tag.getCompound("Players");
        for (String key : players.getAllKeys()) {
            try {
                Set<Integer> ids = new HashSet<>();
                for (int id : players.getIntArray(key)) ids.add(id);
                data.seen.put(UUID.fromString(key), ids);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return data;
    }
}
