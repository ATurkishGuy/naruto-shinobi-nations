package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Work zone actions from the work screen: create a zone from the map selection or the wand box (only on the
 * village's own land), delete it, send selected shinobi to it or call them back, choose where goods go, and the
 * job settings (worker limit, ranch cap and culling, repair snapshots and untouchable boxes).
 */
public final class WorkZones {
    public enum Action {
        REQUEST, CREATE_FROM_CHUNKS, CREATE_FROM_BOX, DELETE, ASSIGN, RECALL, OUTPUT_DEPOT, OUTPUT_CHEST, MAX_WORKERS,
        ANIMAL_CAP, TOGGLE_CULL, ADD_UNTOUCHABLE, CLEAR_UNTOUCHABLE, SNAPSHOT_SAVE, SNAPSHOT_USE, SNAPSHOT_DELETE, RENAME,
        TOGGLE_CROP, TOGGLE_BUILD, ANIMAL_TYPE_CAP, TOTAL_CAP, UNASSIGN, TOGGLE_WATCH, SPLIT_WATCH, RESIZE, RENAME_WORKER, AUTO_WATCH,
        REPAIR_TOGGLE, REPAIR_NOW,
        REPAIR_SLOT_SAVE, REPAIR_SLOT_USE, UNTOUCHABLE_CLEAR_ALL,
        TOGGLE_ANIMAL, SET_ANIMAL_CAP
    }

    private WorkZones() {
    }

    /** The Kage (or group owner), members the Kage gave the right, and operators run a village's workers. */
    static boolean canManageWork(ServerPlayer player) {
        VillageStorageData.Context context = VillageStorageData.context(player);
        // a player with no village runs their own few workers
        return player.hasPermissions(2) || context == null || VillageStorageData.canManageWork(player, context);
    }

    /** Tells the village's Kage and those who run its workers (online), e.g. what a worker lacks. */
    static void tellManagers(MinecraftServer server, String village, net.minecraft.network.chat.Component message) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (village.equals(ShinobiWorkforceData.villageKey(player)) && canManageWork(player)) {
                player.displayClientMessage(message, true);
            }
        }
    }

    static boolean canManage(ServerPlayer player, WorkZoneData.Zone zone) {
        if (player.hasPermissions(2)) return true;
        return zone.village.equals(ShinobiWorkforceData.villageKey(player)) && canManageWork(player);
    }

    /** May this player put this NPC to work: their own, or (for those who run the workers) one of the village's. */
    /** The Kage, or someone the Kage allows, of the shinobi's own village: may open its things (and take its armour). */
    static boolean canOpenGear(ServerPlayer player, NarutoNpcEntity npc) {
        if (npc.getVariant().hostile() || !canManageWork(player)) return false;
        String village = ShinobiWorkforceData.villageKey(player);
        if (village == null || village.isEmpty()) return false;
        if (village.equals(npc.villageKey())) return true;
        ShinobiVillage own = PlayerNinjaProgressData.village(player);
        return own != null && own == VillageAffiliation.of(npc.getVariant());
    }

    static boolean canDirect(ServerPlayer player, NarutoNpcEntity npc) {
        if (npc.isOwnedBy(player)) return true;
        if (!canManageWork(player)) return false;
        String village = ShinobiWorkforceData.villageKey(player);
        if (village.equals(npc.homeVillage())) return true;
        ShinobiVillage own = PlayerNinjaProgressData.village(player);
        return npc.getCommanderUuid() == null && own != null && own == VillageAffiliation.of(npc.getVariant());
    }

    /** Every chunk must be the village's own land; null if so, else why not. */
    static String landProblem(ServerLevel level, String village, Set<Long> chunks) {
        if (chunks.isEmpty()) return "empty";
        VillageLandData land = VillageLandData.get(level);
        for (long chunk : chunks) if (!village.equals(land.owner(chunk))) return "not_village_land";
        return null;
    }

    static String handle(ServerPlayer player, Action action, int id, int number, String text, List<Long> chunks, List<UUID> members) {
        ServerLevel level = player.serverLevel();
        MinecraftServer server = level.getServer();
        WorkZoneData data = WorkZoneData.get(server);
        String village = ShinobiWorkforceData.villageKey(player);
        switch (action) {
            case REQUEST -> {
                return null;
            }
            case REPAIR_TOGGLE, REPAIR_NOW,
                 REPAIR_SLOT_SAVE, REPAIR_SLOT_USE, UNTOUCHABLE_CLEAR_ALL -> {
                return RepairAreas.handle(player, action, number);
            }
            case RENAME_WORKER -> {
                // from the list of all workers: any of the village's, at work or not
                if (!canManageWork(player)) return "not_allowed";
                String name = text.strip();
                if (name.isEmpty() || members.isEmpty()) return "none_assigned";
                if (name.length() > 32) name = name.substring(0, 32);
                NarutoNpcEntity npc = findOwned(server, player, members.get(0));
                VillageRosterData roster = VillageRosterData.get(server);
                VillageRosterData.Entry far = npc == null ? directable(player, members.get(0)) : null;
                if (npc == null && far == null) return "none_assigned";
                if (npc != null) npc.setCustomName(net.minecraft.network.chat.Component.literal(name));
                else {
                    roster.order(far.id).name = name;
                    far.name = name;
                }
                return "renamed";
            }
            case AUTO_WATCH -> {
                if (!canManageWork(player)) return "not_allowed";
                ShinobiWorkforceData workforce = ShinobiWorkforceData.get(server);
                boolean on = !workforce.autoWatch(village);
                workforce.setAutoWatch(village, on);
                if (on) workforce.balanceWatches(server);
                return on ? "watch_auto_on" : "watch_auto_off";
            }
            case TOGGLE_WATCH, SPLIT_WATCH -> {
                if (!canManageWork(player)) return "not_allowed";
                if (ShinobiWorkforceData.get(server).autoWatch(village)) return "watch_auto_locked";
                List<NarutoNpcEntity> guards = guards(player);
                VillageRosterData roster = VillageRosterData.get(server);
                java.util.Set<UUID> near = new java.util.HashSet<>();
                for (NarutoNpcEntity guard : guards) near.add(guard.getUUID());
                if (action == Action.SPLIT_WATCH) {
                    // every other one on the night watch, near or far
                    int i = 0;
                    for (VillageRosterData.Entry entry : roster.of(village)) {
                        if (!entry.guard) continue;
                        boolean night = i++ % 2 == 1;
                        NarutoNpcEntity guard = findOwned(server, player, entry.id);
                        if (guard != null) guard.setNightWatch(night);
                        else roster.order(entry.id).watch = night ? 2 : 1;
                        entry.night = night;
                    }
                    return "watch_split";
                }
                for (NarutoNpcEntity guard : guards) if (members.contains(guard.getUUID())) guard.setNightWatch(!guard.nightWatch());
                for (UUID member : members) {
                    VillageRosterData.Entry entry = near.contains(member) ? null : roster.entry(member);
                    if (entry == null || !entry.guard || !entry.village.equals(village)) continue;
                    entry.night = !entry.night;
                    roster.order(member).watch = entry.night ? 2 : 1;
                }
                return "watch_changed";
            }
            case CREATE_FROM_CHUNKS, CREATE_FROM_BOX -> {
                if (!canManageWork(player)) return "not_allowed";
                WorkZoneData.Job job = WorkZoneData.Job.values()[Math.floorMod(number, WorkZoneData.Job.values().length)];
                java.util.Set<Long> area = new java.util.HashSet<>();
                BoundingBox box = null;
                if (!job.roaming()) {
                    if (action == Action.CREATE_FROM_BOX) {
                        box = WorkWandItem.box(player);
                        if (box == null) return "no_box";
                        for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
                            for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) area.add(ChunkPos.asLong(x, z));
                        }
                    } else {
                        area.addAll(chunks);
                    }
                    if (area.size() > 1024) return "too_big";
                    String problem = landProblem(level, village, area);
                    if (problem != null) return problem;
                }
                WorkZoneData.Zone zone = data.create(text.isBlank() ? "" : text.strip(), job, village, player.getUUID(), level.dimension());
                if (zone.name.isEmpty()) zone.name = ModText.text("work.job." + job.key()).getString() + " #" + zone.id;
                zone.chunks.addAll(area);
                zone.box = box;
                data.changed();
                return "created";
            }
            default -> { }
        }
        WorkZoneData.Zone zone = data.zone(id);
        if (zone == null) return "no_zone";
        if (!canManage(player, zone)) return "not_allowed";
        switch (action) {
            case DELETE -> {
                // a zone made by a work block goes with the block
                if (zone.site != null && level.getBlockState(zone.site).getBlock() instanceof WorkSiteBlock) {
                    level.destroyBlock(zone.site, true); // the block drops, to be placed again
                }
                deleteZone(level, id);
                return "deleted";
            }
            case ASSIGN -> {
                int sent = 0;
                for (UUID member : members) {
                    if (zone.workers.size() >= zone.maxWorkers && !zone.workers.contains(member)) return sent > 0 ? "assigned_some" : "full";
                    NarutoNpcEntity npc = findOwned(server, player, member);
                    if (npc == null) {
                        VillageRosterData.Entry far = directable(player, member);
                        if (far == null) continue;
                        WorkZoneData.Zone old = far.zone == 0 ? null : data.zone(far.zone);
                        if (old != null) old.workers.remove(member);
                        VillageRosterData.get(server).order(member).zone = zone.id;
                        VillageRosterData.get(server).order(member).since = level.getGameTime();
                        zone.workers.add(member);
                        far.zone = zone.id;
                        far.status = "on_the_way";
                        summon(server, far);
                        sent++;
                        continue;
                    }
                    // anyone put to work becomes a local worker of the village
                    npc.makeVillageWorker(village);
                    leave(npc);
                    npc.setWorkZone(zone.id);
                    shunshin(npc, zone);
                    zone.workers.add(npc.getUUID());
                    VillageRosterData.note(level, npc);   // the list knows at once (the zone's count is checked against it)
                    sent++;
                }
                data.changed();
                return sent > 0 ? "assigned" : "none_assigned";
            }
            case UNASSIGN -> {
                for (UUID member : members) {
                    NarutoNpcEntity npc = findOwned(server, player, member);
                    if (npc != null && npc.workZone() == zone.id) {
                        leave(npc);
                        npc.setWorkZone(0);
                        VillageRosterData.note(level, npc);
                    } else if (npc == null) {
                        VillageRosterData.Entry far = directable(player, member);
                        if (far == null || far.zone != zone.id) continue;
                        zone.workers.remove(member);
                        VillageRosterData.get(server).order(member).zone = 0;
                        far.zone = 0;
                        far.status = "";
                    }
                }
                data.changed();
                return "recalled";
            }
            case TOGGLE_CROP -> {
                // text: a seed's item id; only real seeds, and at least one stays chosen
                net.minecraft.resources.ResourceLocation seed = net.minecraft.resources.ResourceLocation.tryParse(text);
                if (seed == null || !WorkerJobs.isSeed(new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(seed)))) return "not_seed";
                if (!zone.cropItems.remove(seed.toString())) zone.cropItems.add(seed.toString());
                if (zone.cropItems.isEmpty()) zone.cropItems.add(seed.toString());
            }
            case TOGGLE_BUILD -> zone.buildFarm = !zone.buildFarm;
            case ANIMAL_TYPE_CAP -> {
                if (zone.animalCaps.containsKey(text)) {
                    zone.animalCaps.put(text, Math.max(1, Math.min(RanchAnimals.MAX_CAP, zone.animalCaps.get(text) + Integer.signum(number))));
                }
                raiseTotal(zone);
            }
            case TOGGLE_ANIMAL -> {
                // (the total limit is raised to what the kinds add up to after any of these: it held 500 cows back at 100)
                // text: an entity id; only animals (vanilla or other mods'); at least one kind stays chosen
                if (!RanchAnimals.isAnimal(level, text)) return "not_animal";
                if (zone.animalCaps.containsKey(text)) {
                    if (zone.animalCaps.size() > 1) zone.animalCaps.remove(text);
                } else if (zone.animalCaps.size() < RanchAnimals.MAX_KINDS) {
                    zone.animalCaps.put(text, 12);
                } else return "too_many_kinds";
                raiseTotal(zone);
            }
            case SET_ANIMAL_CAP -> {   // typed in: 1 .. MAX_CAP
                if (zone.animalCaps.containsKey(text)) zone.animalCaps.put(text, Math.max(1, Math.min(RanchAnimals.MAX_CAP, number)));
                raiseTotal(zone);
            }
            case TOTAL_CAP -> zone.totalCap = Math.max(2, Math.min(RanchAnimals.MAX_CAP * RanchAnimals.MAX_KINDS,
                    zone.totalCap + Integer.signum(number) * (zone.totalCap >= 200 ? 50 : 10)));
            case RESIZE -> {
                // a work block's zone grows or shrinks around the block, on the village's land only
                if (zone.site == null || zone.box == null) return "not_site";
                int radius = Math.max(2, Math.min(32, (zone.box.maxX() - zone.box.minX()) / 2 + Integer.signum(number) * 2));
                BoundingBox box = siteBox(zone.job, zone.site, radius);
                java.util.Set<Long> area = chunksOf(box);
                String problem = player.hasPermissions(2) ? null : landProblem(level, zone.village, area);
                if (problem != null) return problem;
                zone.box = box;
                zone.chunks.clear();
                zone.chunks.addAll(area);
            }
            case RENAME_WORKER -> {
                String name = text.strip();
                if (name.isEmpty() || members.isEmpty()) return "no_zone";
                NarutoNpcEntity npc = findOwned(server, player, members.get(0));
                if (npc == null) return "none_assigned";
                npc.setCustomName(net.minecraft.network.chat.Component.literal(name.length() > 32 ? name.substring(0, 32) : name));
                return "renamed";
            }
            case RECALL -> {
                for (NarutoNpcEntity npc : loadedWorkers(server, zone)) {
                    npc.setWorkZone(0);
                    CourierService.get(server).release(npc.getUUID());
                }
                zone.workers.clear();
                data.changed();
                return "recalled";
            }
            case OUTPUT_DEPOT -> zone.outputChest = null;
            case OUTPUT_CHEST -> {
                BlockPos chest = WorkWandItem.chest(player);
                if (chest == null) return "no_chest";
                // workers also take tools and seeds from it: only a chest on the village's own land
                if (!player.hasPermissions(2) && !zone.village.equals(VillageLandData.get(level).ownerAt(chest))) return "not_village_land";
                zone.outputChest = chest;
            }
            case MAX_WORKERS -> {
                zone.maxWorkers = Math.max(1, Math.min(32, zone.maxWorkers + Integer.signum(number)));
                // lowered below those working: the last ones added come off work (near ones now, far ones when they load)
                List<UUID> over = new ArrayList<>(zone.workers);
                VillageRosterData roster = VillageRosterData.get(server);
                for (int i = over.size() - 1; i >= zone.maxWorkers; i--) {
                    UUID extra = over.get(i);
                    zone.workers.remove(extra);
                    NarutoNpcEntity npc = findOwned(server, player, extra);
                    if (npc != null) {
                        npc.setWorkZone(0);
                        VillageRosterData.note(level, npc);
                    } else if (roster.entry(extra) != null) {
                        roster.order(extra).zone = 0;
                        roster.entry(extra).zone = 0;
                    }
                }
            }
            case ANIMAL_CAP -> zone.animalCap = Math.max(2, Math.min(64, zone.animalCap + Integer.signum(number) * 2));
            case TOGGLE_CULL -> zone.cull = !zone.cull;
            case ADD_UNTOUCHABLE -> {
                BoundingBox box = WorkWandItem.box(player);
                if (box == null) return "no_box";
                zone.untouchable.add(box);
            }
            case CLEAR_UNTOUCHABLE -> zone.untouchable.clear();
            case SNAPSHOT_SAVE -> {
                String problem = RepairJob.save(level, zone, text.isBlank() ? "v" + (RepairJob.snapshots(level, zone).size() + 1) : text);
                if (problem != null) return "snapshot_" + problem;
                return "snapshot_saved";
            }
            case SNAPSHOT_USE -> {
                if (!RepairJob.snapshots(level, zone).contains(RepairJob.safe(text))) return "no_snapshot";
                zone.snapshot = RepairJob.safe(text);
                for (NarutoNpcEntity npc : loadedWorkers(server, zone)) npc.setWorkZone(zone.id);
            }
            case SNAPSHOT_DELETE -> {
                RepairJob.delete(level, zone, text);
                if (zone.snapshot.equals(RepairJob.safe(text))) zone.snapshot = "";
            }
            case RENAME -> {
                if (!text.isBlank()) zone.name = text.strip().length() > 32 ? text.strip().substring(0, 32) : text.strip();
            }
            default -> { }
        }
        data.changed();
        return "updated";
    }

    /** A ranch's total limit at least what its kinds' numbers add up to. */
    private static void raiseTotal(WorkZoneData.Zone zone) {
        zone.totalCap = Math.max(zone.totalCap, zone.animalCaps.values().stream().mapToInt(Integer::intValue).sum());
    }

    /** Ends a zone: its workers stop, its repair saves go. */
    static void deleteZone(ServerLevel level, int id) {
        MinecraftServer server = level.getServer();
        WorkZoneData data = WorkZoneData.get(server);
        WorkZoneData.Zone zone = data.zone(id);
        if (zone == null) return;
        for (NarutoNpcEntity npc : loadedWorkers(server, zone)) npc.setWorkZone(0);
        for (String name : RepairJob.snapshots(level, zone)) RepairJob.delete(level, zone, name);
        data.remove(id);
    }

    /** A work block's area: {@code radius} blocks round it; mines reach 16 down, the rest 4 down and 8 up. */
    static BoundingBox siteBox(WorkZoneData.Job job, BlockPos site, int radius) {
        int down = job == WorkZoneData.Job.MINE ? 16 : 4;
        return new BoundingBox(site.getX() - radius, site.getY() - down, site.getZ() - radius,
                site.getX() + radius, site.getY() + 8, site.getZ() + radius);
    }

    /** A work block put inside the box marked with the work wand: that box (its floor and ceiling at least the usual). */
    static BoundingBox wandSiteBox(WorkZoneData.Job job, BlockPos site, BoundingBox wand) {
        BoundingBox usual = siteBox(job, site, 0);
        return new BoundingBox(wand.minX(), Math.min(wand.minY(), usual.minY()), wand.minZ(),
                wand.maxX(), Math.max(wand.maxY(), usual.maxY()), wand.maxZ());
    }

    static java.util.Set<Long> chunksOf(BoundingBox box) {
        java.util.Set<Long> area = new java.util.HashSet<>();
        for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
            for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) area.add(ChunkPos.asLong(x, z));
        }
        return area;
    }

    /** The NPC stops working its zone (any order, or a new zone). */
    static void leave(NarutoNpcEntity npc) {
        if (npc.workZone() == 0 || !(npc.level() instanceof ServerLevel level)) return;
        WorkZoneData data = WorkZoneData.get(level.getServer());
        WorkZoneData.Zone zone = data.zone(npc.workZone());
        if (zone != null && zone.workers.remove(npc.getUUID())) data.changed();
        CourierService.get(level.getServer()).release(npc.getUUID());
    }

    /** One of the player's village that is far away (not loaded) and that they may direct, from the roster; or null. */
    static VillageRosterData.Entry directable(ServerPlayer player, UUID id) {
        VillageRosterData.Entry entry = VillageRosterData.get(player.getServer()).entry(id);
        if (entry == null || !canManageWork(player)) return null;
        return entry.village.equals(ShinobiWorkforceData.villageKey(player)) ? entry : null;
    }

    /**
     * Stale places (dead, moved to other work, taken off while away) made a zone look full: the roster says who is
     * there. True if any went. (One wrongly dropped takes its place back when it next loads: VillageRosterData.note.)
     */
    static boolean cleanWorkers(MinecraftServer server, WorkZoneData.Zone zone) {
        VillageRosterData people = VillageRosterData.get(server);
        ServerLevel zoneLevel = server.getLevel(zone.dimension);
        return zone.workers.removeIf(id -> {
            VillageRosterData.Entry e = people.entry(id);
            if (e != null) return e.zone != zone.id;
            // not on the list and not here: dead (a worker coming back after death has a new id) or gone
            return zoneLevel != null && zoneLevel.getEntity(id) == null;
        });
    }

    /** Loads the chunk where someone far away was last seen, for ten seconds: long enough to take its order and go. */
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> SUMMON_TICKET =
            net.minecraft.server.level.TicketType.create("naruto_summon", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong), 200);

    static void summon(MinecraftServer server, VillageRosterData.Entry far) {
        ServerLevel level = server.getLevel(far.dimension);
        if (level == null) return;
        net.minecraft.world.level.ChunkPos chunk = new net.minecraft.world.level.ChunkPos(far.pos);
        // radius 3: the chunk and the eight round it run their entities (it may have walked a little since it was noted)
        level.getChunkSource().addRegionTicket(SUMMON_TICKET, chunk, 3, chunk);
    }

    /** Far from its new zone (over 64 blocks, same world): it is there at once in a puff of smoke, as shinobi do. */
    static void shunshin(NarutoNpcEntity npc, WorkZoneData.Zone zone) {
        if (!(npc.level() instanceof ServerLevel level) || !level.dimension().equals(zone.dimension) || zone.job.roaming()) return;
        BlockPos center = zone.center();
        if (npc.blockPosition().distSqr(center) < 64 * 64) return;
        NarutoJutsuFxEntity.spawnSmoke(level, npc.position());
        BlockPos to = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center);
        npc.teleportTo(to.getX() + 0.5D, to.getY(), to.getZ() + 0.5D);
        npc.getNavigation().stop();
        NarutoJutsuFxEntity.spawnSmoke(level, npc.position());
    }

    /** What was ordered while it was far away, now that it is back: its name, its watch, its job. */
    static void carryOut(ServerLevel level, NarutoNpcEntity npc, VillageRosterData.Order order) {
        if (order.name != null) npc.setCustomName(net.minecraft.network.chat.Component.literal(order.name));
        if (order.watch != 0) npc.setNightWatch(order.watch == 2);
        if (order.zone < 0) return;
        WorkZoneData data = WorkZoneData.get(level.getServer());
        WorkZoneData.Zone zone = order.zone == 0 ? null : data.zone(order.zone);
        leave(npc);
        if (zone == null) {
            npc.setWorkZone(0);
        } else {
            npc.makeVillageWorker(zone.village);
            npc.setWorkZone(zone.id);
            zone.workers.add(npc.getUUID());
            shunshin(npc, zone);
        }
        data.changed();
    }

    static NarutoNpcEntity findOwned(MinecraftServer server, ServerPlayer player, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof NarutoNpcEntity npc && npc.isAlive() && canDirect(player, npc)) return npc;
        }
        return null;
    }

    /** The village's guards that are loaded: its shinobi with no work and no player commanding them. */
    static List<NarutoNpcEntity> guards(ServerPlayer player) {
        String village = ShinobiWorkforceData.villageKey(player);
        List<NarutoNpcEntity> result = new ArrayList<>();
        for (ServerLevel level : player.getServer().getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof NarutoNpcEntity npc && npc.isAlive() && npc.villageGuard() && village.equals(npc.villageKey())) result.add(npc);
                if (result.size() >= 200) return result;
            }
        }
        result.sort(java.util.Comparator.comparing(npc -> npc.getUUID().toString()));
        return result;
    }

    static List<NarutoNpcEntity> loadedWorkers(MinecraftServer server, WorkZoneData.Zone zone) {
        List<NarutoNpcEntity> result = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof NarutoNpcEntity npc && npc.workZone() == zone.id) result.add(npc);
            }
        }
        return result;
    }

    /**
     * Sends a player the zones they may see: all of their village's for its Kage and those who run its workers, and
     * any zone (of any village) they have walked near; with what the workers are doing.
     */
    static void sync(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        List<ClientboundWorkZonesPacket.View> views = new ArrayList<>();
        WorkZoneData all = WorkZoneData.get(server);
        java.util.LinkedHashSet<WorkZoneData.Zone> visible = new java.util.LinkedHashSet<>();
        if (canManageWork(player)) visible.addAll(all.zonesOf(ShinobiWorkforceData.villageKey(player)));
        for (int id : ZoneDiscovery.get(server).seen(player.getUUID())) {
            WorkZoneData.Zone zone = all.zone(id);
            if (zone != null) visible.add(zone);
        }
        boolean cleaned = false;
        for (WorkZoneData.Zone zone : visible) cleaned |= cleanWorkers(server, zone);
        if (cleaned) all.changed();
        for (WorkZoneData.Zone zone : visible) {
            Map<String, Integer> statuses = new HashMap<>();
            for (NarutoNpcEntity npc : loadedWorkers(server, zone)) statuses.merge(npc.workState().status, 1, Integer::sum);
            StringBuilder summary = new StringBuilder();
            statuses.forEach((status, count) -> summary.append(summary.length() == 0 ? "" : ",").append(status).append('=').append(count));
            List<Long> chunks = new ArrayList<>(zone.chunks);
            if (chunks.size() > 2048) chunks = chunks.subList(0, 2048);
            views.add(new ClientboundWorkZonesPacket.View(zone.id, zone.name, zone.job.key(), zone.workers.size(), zone.maxWorkers,
                    chunks, zone.box == null ? new int[0] : WorkZoneData.box(zone.box), zone.outputChest == null, zone.animalCap,
                    zone.cull, zone.untouchable.size(), zone.snapshot, RepairJob.snapshots(player.serverLevel(), zone),
                    summary.toString(), canManage(player, zone), new ArrayList<>(zone.cropItems), zone.buildFarm,
                    new ArrayList<>(zone.animalCaps.keySet()), zone.animalCaps.values().stream().mapToInt(Integer::intValue).toArray(),
                    zone.totalCap, zone.localChest != null));
        }
        // everyone of the village, near or far (the roster); the loaded ones noted themselves within the last seconds
        List<ClientboundWorkZonesPacket.Worker> workers = new ArrayList<>();
        List<ClientboundWorkZonesPacket.Guard> guards = new ArrayList<>();
        String village = ShinobiWorkforceData.villageKey(player);
        VillageRosterData roster = VillageRosterData.get(server);
        long now = server.overworld().getGameTime();
        boolean manager = canManageWork(player);
        for (VillageRosterData.Entry e : roster.of(village)) {
            boolean away = now - e.seen > 200;
            if (away && e.zone != 0 && roster.waiting(e.id) && manager) {
                VillageRosterData.Order order = roster.order(e.id);
                if (order.since == 0) order.since = now;
                if (now - order.since > 600) {
                    // called for thirty seconds and it never came: dead, or somewhere it cannot load. Off the list and the
                    // zone; if it is ever seen again it lists itself (and takes its place back) on its own
                    WorkZoneData.Zone stuck = all.zone(e.zone);
                    if (stuck != null) stuck.workers.remove(e.id);
                    roster.forget(e.id);
                    continue;
                }
                summon(server, e);
            }
            String status = roster.waiting(e.id) && e.zone != 0 ? "on_the_way" : e.zone == 0 ? "" : away && e.status.isEmpty() ? "away" : e.status;
            workers.add(new ClientboundWorkZonesPacket.Worker(e.id, e.name, e.zone, status, e.rank, e.villager, e.guard, e.night,
                    e.squad, e.fixed, away, e.pos.asLong()));
            if (e.guard && manager) guards.add(new ClientboundWorkZonesPacket.Guard(e.id, e.name, e.night));
        }
        long[] slots = new long[3];
        int activeSlot = RepairAreas.slots(player.serverLevel(), village, slots);
        VillageStorageData.Context storage = VillageStorageData.context(player);
        BoundingBox box = WorkWandItem.box(player);
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ClientboundWorkZonesPacket(views, box == null ? new int[0] : WorkZoneData.box(box), WorkWandItem.chest(player) != null,
                        workers, guards, canManageWork(player), storage != null,
                        storage != null && VillageStorageData.get(player.serverLevel()).canAccess(player, storage),
                        storage != null && VillageStorageData.isManager(player, storage),
                        ShinobiWorkforceData.get(server).autoWatch(ShinobiWorkforceData.villageKey(player)),
                        canManageWork(player) ? new ArrayList<>(all.untouchableAreas(ShinobiWorkforceData.villageKey(player))) : List.of(),
                        !all.repairOff(ShinobiWorkforceData.villageKey(player)),
                        ShinobiWorkforceData.get(server).returning(village), slots, activeSlot,
                        BedData.get(server).count(player.serverLevel(), village), BedData.get(server).taken(player.serverLevel(), village)));
    }

    public record ActionPacket(Action action, int zone, int number, String text, List<Long> chunks, List<UUID> members) {
        public static void encode(ActionPacket packet, FriendlyByteBuf buffer) {
            buffer.writeEnum(packet.action);
            buffer.writeVarInt(packet.zone);
            buffer.writeVarInt(packet.number);
            buffer.writeUtf(packet.text, 64);
            buffer.writeVarInt(packet.chunks.size());
            packet.chunks.forEach(buffer::writeLong);
            buffer.writeVarInt(packet.members.size());
            packet.members.forEach(buffer::writeUUID);
        }

        public static ActionPacket decode(FriendlyByteBuf buffer) {
            Action action = buffer.readEnum(Action.class);
            int zone = buffer.readVarInt(), number = buffer.readVarInt();
            String text = buffer.readUtf(64);
            int chunkCount = Math.min(buffer.readVarInt(), 4096);
            List<Long> chunks = new ArrayList<>(chunkCount);
            for (int i = 0; i < chunkCount; i++) chunks.add(buffer.readLong());
            int memberCount = Math.min(buffer.readVarInt(), 256);
            List<UUID> members = new ArrayList<>(memberCount);
            for (int i = 0; i < memberCount; i++) members.add(buffer.readUUID());
            return new ActionPacket(action, zone, number, text, chunks, members);
        }

        public static void handle(ActionPacket packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null) return;
                String result = WorkZones.handle(player, packet.action, packet.zone, packet.number, packet.text, packet.chunks, packet.members);
                if (result != null && packet.action != Action.REQUEST) {
                    player.displayClientMessage(ModText.text("message.work_zone." + result), true);
                }
                sync(player);
            });
            context.get().setPacketHandled(true);
        }
    }
}
