package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The village's repair: always the whole village land, saved as it stands into one of three slots (kept in pieces
 * of 4 x 4 chunks); the village's repairers put it back that way, never inside the untouchable areas.
 */
final class RepairAreas {
    private RepairAreas() {
    }

    static String handle(ServerPlayer player, WorkZones.Action action, int number) {
        if (!WorkZones.canManageWork(player)) return "not_allowed";
        ServerLevel level = player.serverLevel();
        WorkZoneData data = WorkZoneData.get(level.getServer());
        String village = ShinobiWorkforceData.villageKey(player);
        switch (action) {
            case REPAIR_SLOT_SAVE -> {
                return saveVillage(player, Math.max(1, Math.min(3, number)));
            }
            case REPAIR_SLOT_USE -> {
                String name = RepairJob.slot(Math.max(1, Math.min(3, number)));
                int used = 0;
                for (WorkZoneData.Zone zone : repairZones(data, village, level)) {
                    if (!zone.villageLand || !RepairJob.snapshots(level, zone).contains(name)) continue;
                    zone.snapshot = name;
                    used++;
                }
                data.changed();
                return used > 0 ? "repair_slot_used" : "no_snapshot";
            }
            case UNTOUCHABLE_CLEAR_ALL -> {
                data.untouchableAreas(village).clear();
                data.changed();
                return "untouchable_removed";
            }
            case REPAIR_TOGGLE -> {
                boolean off = !data.repairOff(village);
                data.setRepairOff(village, off);
                return off ? "repair_off" : "repair_on";
            }
            case REPAIR_NOW -> {
                boolean land = false;
                Set<Integer> ids = new HashSet<>();
                for (WorkZoneData.Zone zone : repairZones(data, village, level)) {
                    ids.add(zone.id);
                    land |= zone.villageLand && !zone.snapshot.isEmpty();
                }
                if (!land) return "repair_save_first";
                data.setRepairOff(village, false);
                for (ServerLevel world : level.getServer().getAllLevels()) {
                    for (Entity entity : world.getAllEntities()) {
                        if (entity instanceof NarutoNpcEntity npc && ids.contains(npc.workZone())) return "repair_started";
                    }
                }
                return "repair_no_workers";
            }
            default -> {
                return null;
            }
        }
    }

    private static List<WorkZoneData.Zone> repairZones(WorkZoneData data, String village, ServerLevel level) {
        List<WorkZoneData.Zone> zones = new ArrayList<>();
        for (WorkZoneData.Zone zone : data.zonesOf(village)) {
            if (zone.job == WorkZoneData.Job.REPAIR && zone.dimension.equals(level.dimension())) zones.add(zone);
        }
        return zones;
    }

    /**
     * The village's three saves: when each was last written (0: empty) into {@code times}; returns the one in use
     * (1-3), or 0 when none or a mix is in use. Older saves become slots on the way.
     */
    static int slots(ServerLevel level, String village, long[] times) {
        WorkZoneData data = WorkZoneData.get(level.getServer());
        int active = -1;
        boolean moved = false;
        for (WorkZoneData.Zone zone : repairZones(data, village, level)) {
            if (!zone.villageLand) {   // an old separate area (repair wand, repair work block): repair is the whole village now
                WorkZones.deleteZone(level, zone.id);
                moved = true;
                continue;
            }
            moved |= RepairJob.toSlots(level, zone);
            java.io.File dir = RepairJob.folder(level, zone);
            for (int slot = 1; slot <= 3; slot++) {
                java.io.File file = new java.io.File(dir, RepairJob.slot(slot) + ".nbt");
                if (file.isFile()) times[slot - 1] = Math.max(times[slot - 1], file.lastModified());
            }
            if (zone.snapshot.isEmpty()) continue;
            int slot = zone.snapshot.startsWith("slot") && zone.snapshot.length() == 5 ? zone.snapshot.charAt(4) - '0' : 0;
            active = active == -1 || active == slot ? slot : 0;
        }
        if (moved) data.changed();
        return Math.max(0, active);
    }

    /** Saves the whole land of the player's village into one of its three saves: one repair zone for each 4 x 4 chunks. */
    static String saveVillage(ServerPlayer player, int slot) {
        ServerLevel level = player.serverLevel();
        String village = ShinobiWorkforceData.villageKey(player);
        Set<Long> land = VillageLandData.get(level).all(village);
        if (land.isEmpty()) return "not_village_land";
        Map<Long, Set<Long>> tiles = new HashMap<>();
        for (long chunk : land) {
            int x = ChunkPos.getX(chunk), z = ChunkPos.getZ(chunk);
            tiles.computeIfAbsent(ChunkPos.asLong(x >> 2, z >> 2), ignored -> new HashSet<>()).add(chunk);
        }
        WorkZoneData data = WorkZoneData.get(level.getServer());
        Map<Long, WorkZoneData.Zone> existing = new HashMap<>();
        for (WorkZoneData.Zone zone : repairZones(data, village, level)) {
            if (!zone.villageLand) continue;
            Long tile = zone.chunks.isEmpty() ? null : tileOf(zone.chunks.iterator().next());
            if (tile != null && tiles.containsKey(tile) && !existing.containsKey(tile)) existing.put(tile, zone);
            else WorkZones.deleteZone(level, zone.id); // land the village no longer holds
        }
        int saved = 0, failed = 0, number = 0;
        for (Map.Entry<Long, Set<Long>> tile : tiles.entrySet()) {
            number++;
            WorkZoneData.Zone zone = existing.get(tile.getKey());
            if (zone == null) {
                zone = data.create("", WorkZoneData.Job.REPAIR, village, player.getUUID(), level.dimension());
                zone.villageLand = true;
                zone.name = ModText.text("work.repair_village").getString() + " " + number;
            }
            zone.box = null;
            zone.chunks.clear();
            zone.chunks.addAll(tile.getValue());
            RepairJob.toSlots(level, zone);
            RepairNeeds.saved(zone, RepairJob.slot(slot));
            if (RepairJob.save(level, zone, RepairJob.slot(slot)) == null) {
                zone.snapshot = RepairJob.slot(slot);
                saved++;
            } else failed++;
        }
        data.changed();
        return saved == 0 ? "snapshot_too_big" : failed > 0 ? "repair_village_saved_some" : "repair_village_saved";
    }

    private static long tileOf(long chunk) {
        return ChunkPos.asLong(ChunkPos.getX(chunk) >> 2, ChunkPos.getZ(chunk) >> 2);
    }

    /** Marks an x-z area the village's repairers never touch. */
    static String addUntouchable(ServerPlayer player, int[] area) {
        if (!WorkZones.canManageWork(player)) return "not_allowed";
        WorkZoneData data = WorkZoneData.get(player.getServer());
        data.untouchableAreas(ShinobiWorkforceData.villageKey(player)).add(area);
        data.changed();
        return "untouchable_added";
    }

    /** Removes the untouchable areas over a block. */
    static String removeUntouchable(ServerPlayer player, BlockPos pos) {
        if (!WorkZones.canManageWork(player)) return "not_allowed";
        WorkZoneData data = WorkZoneData.get(player.getServer());
        boolean removed = data.untouchableAreas(ShinobiWorkforceData.villageKey(player))
                .removeIf(area -> pos.getX() >= area[0] && pos.getX() <= area[2] && pos.getZ() >= area[1] && pos.getZ() <= area[3]);
        data.changed();
        return removed ? "untouchable_removed" : "untouchable_none";
    }
}
