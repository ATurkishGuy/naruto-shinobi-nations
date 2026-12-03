package org.narutoshinobinations.mod;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Repair zones. A snapshot is the exact state of every block in the zone's box when it was taken, saved in the
 * world folder ({@code naruto_shinobi_nations/repair/<zone>/<name>.nbt}). Workers bring the area back to the
 * chosen snapshot: wrong or extra blocks are broken (their drops kept), missing blocks put back with items from
 * the bag or the village depot (solid blocks first, then torches, doors and the like), never inside untouchable
 * boxes. A chest that comes back comes back empty: its contents are never copied.
 */
public final class RepairJob {
    /** Most blocks one snapshot may cover; a bigger zone needs a smaller wand box. */
    public static final int MAX_VOLUME = 2_000_000;
    private static final int CHECKS_PER_TICK = 16384;

    record Snapshot(BoundingBox box, List<BlockState> palette, int[] blocks) {
        /** The saved block at a place in the box's order (x fastest, then z, then y). */
        BlockState at(int index) {
            return index < blocks.length ? palette.get(blocks[index]) : Blocks.AIR.defaultBlockState();
        }

        BlockState at(BlockPos pos) {
            int width = box.getXSpan(), depth = box.getZSpan();
            int index = ((pos.getY() - box.minY()) * depth + (pos.getZ() - box.minZ())) * width + (pos.getX() - box.minX());
            // the box is the whole height; layers above the highest block are not stored: they are air
            return index >= 0 && index < blocks.length ? palette.get(blocks[index]) : Blocks.AIR.defaultBlockState();
        }
    }

    private static final Map<String, Snapshot> CACHE = new HashMap<>();
    /** Which repairer is on which block. */
    private static final Map<BlockPos, java.util.UUID> CLAIMS = new HashMap<>();

    private RepairJob() {
    }

    static File folder(ServerLevel level, WorkZoneData.Zone zone) {
        Path root = level.getServer().getWorldPath(LevelResource.ROOT);
        return root.resolve("naruto_shinobi_nations").resolve("repair").resolve(Integer.toString(zone.id)).toFile();
    }

    /** The village's three repair saves: "slot1", "slot2", "slot3" in each piece's folder. */
    static String slot(int slot) {
        return "slot" + slot;
    }

    /** The older way (one "current" save and its "backup") becomes slots 1 and 2, once; true if it did. */
    static boolean toSlots(ServerLevel level, WorkZoneData.Zone zone) {
        File dir = folder(level, zone);
        File one = new File(dir, "slot1.nbt"), two = new File(dir, "slot2.nbt"), current = new File(dir, "current.nbt"), backup = new File(dir, "backup.nbt");
        if (one.isFile() || two.isFile() || !current.isFile() && !backup.isFile()) return false;
        for (File file : new File[] {one, two, current, backup}) CACHE.remove(file.getPath());
        if (current.isFile()) current.renameTo(one);
        if (backup.isFile()) backup.renameTo(two);
        if (zone.snapshot.equals("current")) zone.snapshot = slot(1);
        else if (zone.snapshot.equals("backup")) zone.snapshot = slot(2);
        return true;
    }

    static List<String> snapshots(ServerLevel level, WorkZoneData.Zone zone) {
        List<String> names = new ArrayList<>();
        String[] files = folder(level, zone).list();
        if (files != null) for (String file : files) if (file.endsWith(".nbt")) names.add(file.substring(0, file.length() - 4));
        names.sort(String::compareTo);
        return names;
    }

    /** The box a snapshot covers: the wand box, or the chunks from a bit under the lowest ground to well above the highest. */
    static BoundingBox snapshotBox(ServerLevel level, WorkZoneData.Zone zone) {
        if (zone.box != null) return zone.box;
        BoundingBox flat = zone.bounds(0, 0);
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int x = flat.minX(); x <= flat.maxX(); x += 4) {
            for (int z = flat.minZ(); z <= flat.maxZ(); z += 4) {
                if (!zone.contains(new BlockPos(x, 0, z))) continue;
                int y = level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        if (low == Integer.MAX_VALUE) return null;
        return zone.bounds(level.getMinBuildHeight(), level.getMaxBuildHeight() - 1); // from bedrock to the build limit
    }

    /** Saves the zone as it is now; returns null, or why not ("too_big", "empty"). */
    static String save(ServerLevel level, WorkZoneData.Zone zone, String name) {
        BoundingBox box = snapshotBox(level, zone);
        if (box == null) return "empty";
        long volume = (long) box.getXSpan() * box.getYSpan() * box.getZSpan();
        if (volume > MAX_VOLUME) return "too_big";
        List<BlockState> palette = new ArrayList<>();
        Map<BlockState, Integer> index = new HashMap<>();
        int[] blocks = new int[(int) volume];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int i = 0, stored = 0;
        for (int y = box.minY(); y <= box.maxY(); y++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                for (int x = box.minX(); x <= box.maxX(); x++) {
                    BlockState state = zone.contains(pos.set(x, y, z)) ? level.getBlockState(pos) : Blocks.STRUCTURE_VOID.defaultBlockState();
                    if (!state.isAir() && !state.is(Blocks.STRUCTURE_VOID)) stored = i + 1;
                    blocks[i++] = index.computeIfAbsent(state, s -> {
                        palette.add(s);
                        return palette.size() - 1;
                    });
                }
            }
        }
        // only up to the highest block is kept (whole layers); the empty sky above it costs nothing
        int layer = box.getXSpan() * box.getZSpan();
        blocks = java.util.Arrays.copyOf(blocks, Math.min(blocks.length, (stored + layer - 1) / layer * layer));
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Box", WorkZoneData.box(box));
        ListTag paletteTag = new ListTag();
        for (BlockState state : palette) paletteTag.add(NbtUtils.writeBlockState(state));
        tag.put("Palette", paletteTag);
        tag.putIntArray("Blocks", blocks);
        File file = new File(folder(level, zone), safe(name) + ".nbt");
        try {
            file.getParentFile().mkdirs();
            NbtIo.writeCompressed(tag, file);
        } catch (Exception error) {
            NarutoShinobiNationsMod.LOGGER.error("Could not save repair snapshot {}", file, error);
            return "io";
        }
        CACHE.put(file.getPath(), new Snapshot(box, palette, blocks));
        return null;
    }

    static boolean delete(ServerLevel level, WorkZoneData.Zone zone, String name) {
        File file = new File(folder(level, zone), safe(name) + ".nbt");
        CACHE.remove(file.getPath());
        return file.delete();
    }

    static String safe(String name) {
        String cleaned = name.replaceAll("[^A-Za-z0-9 _.-]", "_").trim();
        return cleaned.isEmpty() ? "save" : cleaned.length() > 40 ? cleaned.substring(0, 40) : cleaned;
    }

    static Snapshot load(ServerLevel level, WorkZoneData.Zone zone, String name) {
        File file = new File(folder(level, zone), safe(name) + ".nbt");
        Snapshot cached = CACHE.get(file.getPath());
        if (cached != null) return cached;
        if (!file.isFile()) return null;
        try {
            CompoundTag tag = NbtIo.readCompressed(file);
            BoundingBox box = WorkZoneData.box(tag.getIntArray("Box"));
            List<BlockState> palette = new ArrayList<>();
            var blocks = level.holderLookup(Registries.BLOCK);
            for (Tag raw : tag.getList("Palette", Tag.TAG_COMPOUND)) palette.add(NbtUtils.readBlockState(blocks, (CompoundTag) raw));
            Snapshot snapshot = new Snapshot(box, palette, tag.getIntArray("Blocks"));
            CACHE.put(file.getPath(), snapshot);
            return snapshot;
        } catch (Exception error) {
            NarutoShinobiNationsMod.LOGGER.error("Could not read repair snapshot {}", file, error);
            return null;
        }
    }

    /** True if the block there differs from the snapshot in a way workers fix. */
    static boolean wrong(ServerLevel level, WorkZoneData.Zone zone, Snapshot snapshot, BlockPos pos) {
        BlockState want = snapshot.at(pos);
        if (want.is(Blocks.STRUCTURE_VOID) || zone.untouchable(pos)) return false;
        // only the zone's own chunks, and never a column the village marked untouchable
        if (zone.box == null && !zone.contains(pos)) return false;
        if (WorkZoneData.get(level.getServer()).untouchableColumn(zone.village, pos.getX(), pos.getZ())) return false;
        BlockState have = level.getBlockState(pos);
        // the same block in another state (a door opened, farmland wet, a crop grown, a furnace lit) is not damage:
        // the repairer used to break it and put it back, again and again; nor is what nature does (see kind)
        Block wantKind = kind(want), haveKind = kind(have);
        if (haveKind == wantKind) return false;
        // something put there since the save that does a job (a chest, a furnace, a crafting table, a work block, a
        // bed...) is the village's, not damage: a repairer broke a crafter's five tables and two work blocks
        if (station(have)) return false;
        // what other jobs change on purpose (a field tilled, a mine dug, a forest cut, a ranch fenced, a crafter's
        // workshop) is theirs
        for (WorkZoneData.Zone other : WorkZoneData.get(level.getServer()).zonesOf(zone.village)) {
            if (other.job != WorkZoneData.Job.REPAIR && !other.job.roaming() && other.dimension.equals(zone.dimension) && other.contains(pos)) return false;
        }
        return !(wantKind == Blocks.AIR && !have.getFluidState().isEmpty() && !have.getFluidState().isSource());
    }

    /** A block that does a job (holds things, is worked at, is slept in, is this mod's): never broken by a repair. */
    static boolean station(BlockState state) {
        Block block = state.getBlock();
        return state.hasBlockEntity() || block instanceof net.minecraft.world.level.block.CraftingTableBlock
                || block instanceof net.minecraft.world.level.block.StonecutterBlock || block instanceof net.minecraft.world.level.block.GrindstoneBlock
                || block instanceof net.minecraft.world.level.block.LoomBlock || block instanceof net.minecraft.world.level.block.CartographyTableBlock
                || block instanceof net.minecraft.world.level.block.AnvilBlock || block instanceof net.minecraft.world.level.block.ComposterBlock
                || NarutoShinobiNationsMod.MOD_ID.equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getNamespace());
    }

    /**
     * What a block counts as for repair. Fire, leaves and plants (grass, flowers, saplings, crops, vines, snow,
     * amethyst buds...) come and go by themselves (they burn, decay, grow, spread): they count as air, so they are
     * never missed and never put back. Ground of one kind (dirt, grass, path, farmland, podzol...) is all dirt: grass
     * spreads and is trampled. Seen in a real village: of 1077 differences, almost all were burnt leaves, fire saved
     * while it burnt, grass spreading and flowers; the count moved every second.
     */
    static Block kind(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof net.minecraft.world.level.block.BaseFireBlock || block instanceof net.minecraft.world.level.block.LeavesBlock
                || block instanceof net.minecraft.world.level.block.BushBlock || block instanceof net.minecraft.world.level.block.VineBlock
                || block instanceof net.minecraft.world.level.block.SugarCaneBlock || block instanceof net.minecraft.world.level.block.CactusBlock
                || block instanceof net.minecraft.world.level.block.BambooStalkBlock || block instanceof net.minecraft.world.level.block.BambooSaplingBlock
                || block instanceof net.minecraft.world.level.block.SnowLayerBlock || block instanceof net.minecraft.world.level.block.GrowingPlantBlock
                || block instanceof net.minecraft.world.level.block.AmethystClusterBlock || block instanceof net.minecraft.world.level.block.CocoaBlock
                || block instanceof net.minecraft.world.level.block.MultifaceBlock || state.is(net.minecraft.tags.BlockTags.REPLACEABLE_BY_TREES)) {
            return Blocks.AIR;
        }
        if (block == Blocks.GRASS_BLOCK || block == Blocks.DIRT_PATH || block == Blocks.FARMLAND || block == Blocks.PODZOL
                || block == Blocks.MYCELIUM || block == Blocks.ROOTED_DIRT || block == Blocks.COARSE_DIRT) return Blocks.DIRT;
        return block;
    }

    /**
     * Repair work for an NPC of a repair zone: its own zone first; a round with nothing left to do there, it goes on
     * to the village's next repair zone (so a few repairers keep the whole village land). Nothing while repair is off.
     */
    static void work(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone home, WorkerJobs.State state) {
        WorkZoneData data = WorkZoneData.get(level.getServer());
        if (data.repairOff(home.village)) {
            state.status = "repair_off";
            state.cooldown = 200;
            return;
        }
        WorkZoneData.Zone zone = state.repairZone == 0 ? home : data.zone(state.repairZone);
        if (zone == null || zone.job != WorkZoneData.Job.REPAIR || !zone.village.equals(home.village)) {
            zone = home;
            state.repairZone = 0;
        }
        // a piece far from every player (the world stands still there) is passed over for now
        boolean far = state.found.isEmpty() && !level.isPositionEntityTicking(zone.center());
        if (!far) {
            tick(level, npc, zone, state);
            // a piece done, unsaved, or waiting for blocks the stores lack: on to the next, so no piece is left behind
            if (!state.found.isEmpty() || !(state.status.equals("repaired") || state.status.equals("no_snapshot")
                    || state.status.equals("need_blocks"))) return;
        } else {
            state.cooldown = 40;
        }
        // the nearest piece not yet done this round, among those the world is running (a repairer that walked off to a
        // piece no player was near stood frozen there with its blocks, while the land round the player went unrepaired)
        state.repairSeen.add(zone.id);
        if (!far && state.status.equals("need_blocks")) state.roundMissing = true;
        List<WorkZoneData.Zone> zones = new ArrayList<>();
        for (WorkZoneData.Zone other : data.zonesOf(home.village)) {
            if (other.job == WorkZoneData.Job.REPAIR && other.dimension.equals(home.dimension) && other.id != zone.id
                    && level.isPositionEntityTicking(other.center())) zones.add(other);
        }
        if (zones.isEmpty()) return;
        if (zones.stream().allMatch(other -> state.repairSeen.contains(other.id))) {
            // every piece near the players gone over: says what it is waiting for (it showed "checking" for good)
            state.repairSeen.clear();
            state.status = state.roundMissing ? "need_blocks" : "repaired";
            state.roundMissing = false;
            state.cooldown = 200;
            return;
        }
        // a piece another repairer is going over now is left to it (three went over the same pieces in step)
        java.util.Set<Integer> taken = new java.util.HashSet<>();
        for (WorkZoneData.Zone other : data.zonesOf(home.village)) {
            if (other.job != WorkZoneData.Job.REPAIR) continue;
            for (java.util.UUID id : other.workers) {
                if (!id.equals(npc.getUUID()) && level.getEntity(id) instanceof NarutoNpcEntity mate) {
                    taken.add(mate.workState().repairZone == 0 ? other.id : mate.workState().repairZone);
                }
            }
        }
        if (zones.stream().anyMatch(other -> !state.repairSeen.contains(other.id) && !taken.contains(other.id))) {
            zones.removeIf(other -> taken.contains(other.id));
        }
        WorkZoneData.Zone next = zones.stream().filter(other -> !state.repairSeen.contains(other.id))
                .min(java.util.Comparator.comparingDouble(other -> npc.blockPosition().distSqr(other.center()))).orElse(zones.get(0));
        state.repairZone = next.id == home.id ? 0 : next.id;
        state.scanIndex = 0;
        state.layer = Integer.MIN_VALUE;
        state.repairSkip.clear();
        state.status = "checking";
        state.cooldown = Math.min(state.cooldown, 4);   // on to the next piece now; the pause is for the end of a round
    }

    /** One step of repair work for an NPC. */
    static void tick(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state) {
        if (zone.snapshot.isEmpty()) {
            state.status = "no_snapshot";
            state.cooldown = 100;
            return;
        }
        Snapshot snapshot = load(level, zone, zone.snapshot);
        if (snapshot == null) {
            state.status = "no_snapshot";
            state.cooldown = 100;
            return;
        }
        BoundingBox box = snapshot.box;
        // the village count already knows which blocks differ: those are taken as they are (going over a whole piece,
        // a million blocks, took a repairer several seconds a piece, minutes a round, and three did it side by side)
        java.util.Collection<Long> known = state.found.isEmpty() ? RepairNeeds.known(zone) : null;
        if (known != null) {
            for (long key : known) {
                if (state.found.size() >= 32) break;
                if (!state.repairSkip.contains(key)) state.found.add(BlockPos.of(key));
            }
            if (state.found.isEmpty()) {
                state.status = state.repairMissing || !known.isEmpty() ? "need_blocks" : "repaired";
                state.repairMissing = false;
                state.repairSkip.clear();
                state.cooldown = 200;
                return;
            }
        }
        if (state.found.isEmpty()) {
            // two passes over the box: first solid blocks and removals, then the rest
            int volume = box.getXSpan() * box.getYSpan() * box.getZSpan();
            int pass = state.layer == Integer.MIN_VALUE ? 0 : state.layer;
            for (int i = 0; i < CHECKS_PER_TICK && state.found.size() < 32; i++) {
                if (state.scanIndex >= volume) {
                    state.scanIndex = 0;
                    pass = (pass + 1) % 2;
                    if (pass == 0 && state.found.isEmpty()) {
                        // a round is over: only "all repaired" if nothing was left for want of blocks
                        state.status = state.repairMissing ? "need_blocks" : "repaired";
                        state.repairMissing = false;
                        state.cooldown = 200;
                    }
                    break;
                }
                int index = state.scanIndex++;
                int width = box.getXSpan(), depth = box.getZSpan();
                BlockPos pos = new BlockPos(box.minX() + index % width, box.minY() + index / (width * depth), box.minZ() + index / width % depth);
                // most of the box is as saved: the same block there is skipped before the slower checks
                if (!level.isLoaded(pos) || level.getBlockState(pos).getBlock() == snapshot.at(index).getBlock()
                        || !wrong(level, zone, snapshot, pos)) continue;
                BlockState want = snapshot.at(pos);
                boolean solid = want.isAir() || want.isCollisionShapeFullBlock(level, pos);
                if (solid == (pass == 0)) state.found.add(pos);
            }
            state.layer = pass;
            if (state.found.isEmpty()) {
                state.status = state.status.equals("repaired") || state.status.equals("need_blocks") ? state.status : "checking";
                return;
            }
        }
        BlockPos target = WorkerJobs.nearest(npc, state);
        // repairers find the same blocks: one taken by another (still on it) is left to it
        java.util.UUID owner = CLAIMS.get(target);
        if (owner != null && !owner.equals(npc.getUUID()) && level.getEntity(owner) instanceof NarutoNpcEntity other
                && other.isAlive() && other.workState().found.contains(target)) {
            state.repairSkip.add(target.asLong());
            state.found.remove(target);
            return;
        }
        if (CLAIMS.size() > 4096) CLAIMS.clear();
        CLAIMS.put(target, npc.getUUID());
        if (!wrong(level, zone, snapshot, target)) {
            state.repairSkip.add(target.asLong());   // the count may not have caught up yet: not taken again this round
            state.found.remove(target);
            return;
        }
        // what comes and goes by itself (fire, plants, leaves) is never put back: only what stands there is cleared
        BlockState want = kind(snapshot.at(target)) == Blocks.AIR ? Blocks.AIR.defaultBlockState() : snapshot.at(target);
        Item needed = want.isAir() ? Items.AIR : material(want);
        // water comes back for free; lava and other fluids are left alone
        boolean placeable = !want.isAir() && (needed != Items.AIR || want.getFluidState().is(net.minecraft.tags.FluidTags.WATER));
        if (placeable && needed != Items.AIR && !WorkerJobs.has(npc, stack -> stack.is(needed))) {
            if (!WorkerJobs.storeHas(level, zone, stack -> stack.is(needed))) {
                // missing: the crafter is asked for it if it can make it at all (cobblestone, dirt, logs must come
                // from the miners, the foresters or the player: the repair screen lists them); on to the next at
                // once (it used to stand five seconds over each missing block, and drop the block it walked off for)
                if (CrafterJob.how(level, needed) != 0) CrafterJob.request(zone.village, java.util.List.of(needed), 16);
                WorkerJobs.complain(level, npc, state, "message.work.need_blocks");
                state.repairMissing = true;
                state.repairSkip.add(target.asLong());
                state.found.remove(target);
                return;
            }
            // one trip for every kind the blocks it has found need, not one trip a kind
            java.util.Set<Item> kinds = new java.util.HashSet<>();
            kinds.add(needed);
            for (BlockPos pos : state.found) kinds.add(material(snapshot.at(pos)));
            WorkerJobs.take(level, npc, zone, state, stack -> kinds.contains(stack.getItem()), 192, "message.work.need_blocks");
            return; // walking to the store, or back with the blocks: this one is done next
        }
        state.status = "repairing";
        if (!WorkerJobs.goTo(level, npc, target, state)) return;
        if (!level.getBlockState(target).isAir()) {
            // what should not be there is broken as a player would, cracks and all
            if (level.getFluidState(target).isEmpty()) {
                if (!WorkerJobs.dig(level, npc, target, state, WorkerJobs.breakTicks(level, target, npc.getMainHandItem()))) return;
            } else level.setBlock(target, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL); // a fluid that should not be there
        }
        state.found.remove(target);
        if (placeable) {
            if (needed != Items.AIR) {
                ItemStack item = WorkerJobs.takeOne(npc, stack -> stack.is(needed));
                if (item.isEmpty()) return;
            }
            // block entities come back empty: nothing inside is ever copied
            level.setBlock(target, want, Block.UPDATE_ALL);
            npc.swing(InteractionHand.MAIN_HAND, true);
        }
        state.cooldown = 4;
    }

    /** The item a block is put back from: ground that cannot be picked up (grass, path, farmland...) comes from dirt. */
    static Item material(BlockState want) {
        if (want.is(Blocks.GRASS_BLOCK) || want.is(Blocks.DIRT_PATH) || want.is(Blocks.FARMLAND) || want.is(Blocks.PODZOL)
                || want.is(Blocks.MYCELIUM)) return Items.DIRT;
        return want.getBlock().asItem();
    }

    /** Whether an item can stand for a snapshot block (used by tests). */
    static boolean blockItem(ItemStack stack) {
        return stack.getItem() instanceof BlockItem;
    }
}
