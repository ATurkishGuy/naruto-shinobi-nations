package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Beds of the villages' shinobi and workers. Each shinobi of a village gets one bed on the village's land as its
 * own (found by itself, or given with the bed scroll); a broken bed is let go and another found. A bed may be
 * closed so nobody is given it. Beds are remembered by their head block; beds placed on village land are listed so
 * modded beds (the bunk bed) are found too, and vanilla beds also through the game's points of interest.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class BedData extends SavedData {
    private static final String NAME = "naruto_shinobi_nations_beds";
    private final Map<Long, UUID> owners = new HashMap<>();
    private final Map<UUID, Long> beds = new HashMap<>();
    private final Set<Long> closed = new HashSet<>();
    private final Map<String, Set<Long>> placed = new HashMap<>();

    public static BedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(BedData::load, BedData::new, NAME);
    }

    /** The head block of a bed (from either half), or null if it is no bed. */
    static BlockPos head(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) return null;
        return state.getValue(BedBlock.PART) == BedPart.HEAD ? pos.immutable() : pos.relative(state.getValue(BedBlock.FACING)).immutable();
    }

    /** Client side of the bed scroll: is a bed clicked (so the click is not a try to sleep)? */
    static boolean headClient(net.minecraft.world.item.context.UseOnContext context) {
        return context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof BedBlock;
    }

    static boolean isBedHead(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD;
    }

    public BlockPos bedOf(UUID npc) {
        Long pos = beds.get(npc);
        return pos == null ? null : BlockPos.of(pos);
    }

    public UUID ownerOf(BlockPos head) {
        return owners.get(head.asLong());
    }

    public boolean closed(BlockPos head) {
        return closed.contains(head.asLong());
    }

    /** Gives a bed to a shinobi (taking it from whoever had it, and the shinobi's old bed back). */
    void assign(BlockPos head, UUID npc) {
        free(head);
        release(npc);
        closed.remove(head.asLong());
        owners.put(head.asLong(), npc);
        beds.put(npc, head.asLong());
        setDirty();
    }

    void release(UUID npc) {
        Long old = beds.remove(npc);
        if (old != null) {
            owners.remove(old);
            setDirty();
        }
    }

    void free(BlockPos head) {
        UUID old = owners.remove(head.asLong());
        if (old != null) beds.remove(old);
        setDirty();
    }

    boolean toggleClosed(BlockPos head) {
        free(head);
        boolean now = closed.add(head.asLong()) || !closed.remove(head.asLong());
        setDirty();
        return now;
    }

    void clear(BlockPos head) {
        free(head);
        closed.remove(head.asLong());
        setDirty();
    }

    /**
     * Finds a free bed on the village's land near a spot (beds placed there, and vanilla beds within 96 blocks),
     * gives it to the shinobi and returns it; null if there is none.
     */
    BlockPos findFor(ServerLevel level, String village, UUID npc, BlockPos near) {
        VillageLandData land = VillageLandData.get(level);
        Set<BlockPos> candidates = new LinkedHashSet<>();
        for (long pos : placed.getOrDefault(village, Set.of())) candidates.add(BlockPos.of(pos));
        level.getPoiManager().getInRange(type -> type.is(PoiTypes.HOME), near, 96, PoiManager.Occupancy.ANY)
                .forEach(poi -> candidates.add(poi.getPos()));
        BlockPos best = null;
        for (BlockPos pos : candidates) {
            if (!level.isLoaded(pos) || !isBedHead(level, pos) || !village.equals(land.ownerAt(pos))) continue;
            if (owners.containsKey(pos.asLong()) || closed.contains(pos.asLong())) continue;
            if (best == null || pos.distSqr(near) < best.distSqr(near)) best = pos;
        }
        if (best != null) assign(best, npc);
        return best;
    }

    /** The village's known beds: placed on its land or given to one of its shinobi (a bed still there, or not loaded). */
    private Set<Long> known(ServerLevel level, String village) {
        VillageLandData land = VillageLandData.get(level);
        Set<Long> result = new HashSet<>(placed.getOrDefault(village, Set.of()));
        for (long pos : owners.keySet()) if (village.equals(land.ownerAt(BlockPos.of(pos)))) result.add(pos);
        result.removeIf(pos -> level.isLoaded(BlockPos.of(pos)) && !isBedHead(level, BlockPos.of(pos)));
        result.removeIf(closed::contains);
        return result;
    }

    /** How many beds the village has (for the N screen). */
    public int count(ServerLevel level, String village) {
        return village == null ? 0 : known(level, village).size();
    }

    /** How many of them someone sleeps in. */
    public int taken(ServerLevel level, String village) {
        if (village == null) return 0;
        int n = 0;
        for (long pos : known(level, village)) if (owners.containsKey(pos)) n++;
        return n;
    }

    /** Beds placed on a village's land are listed for it (vanilla beds are found anyway; modded ones only so). */
    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getPlacedBlock().getBlock() instanceof BedBlock)) return;
        BlockState state = event.getPlacedBlock();
        BlockPos head = state.getValue(BedBlock.PART) == BedPart.HEAD ? event.getPos() : event.getPos().relative(state.getValue(BedBlock.FACING));
        String village = VillageLandData.get(level).ownerAt(head);
        if (village == null) return;
        BedData data = get(level.getServer());
        if (data.placed.computeIfAbsent(village, ignored -> new LinkedHashSet<>()).add(head.asLong())) data.setDirty();
    }

    /** A broken bed lets its sleeper go (it looks for another). */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos head = head(level, event.getPos());
        if (head != null) get(level.getServer()).clear(head);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        owners.forEach((pos, npc) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Pos", pos);
            entry.putUUID("Npc", npc);
            list.add(entry);
        });
        tag.put("Owners", list);
        tag.put("Closed", new LongArrayTag(closed.stream().mapToLong(Long::longValue).toArray()));
        CompoundTag villages = new CompoundTag();
        placed.forEach((village, set) -> villages.put(village, new LongArrayTag(set.stream().mapToLong(Long::longValue).toArray())));
        tag.put("Placed", villages);
        return tag;
    }

    private static BedData load(CompoundTag tag) {
        BedData data = new BedData();
        for (Tag raw : tag.getList("Owners", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            if (!entry.hasUUID("Npc")) continue;
            data.owners.put(entry.getLong("Pos"), entry.getUUID("Npc"));
            data.beds.put(entry.getUUID("Npc"), entry.getLong("Pos"));
        }
        for (long pos : tag.getLongArray("Closed")) data.closed.add(pos);
        CompoundTag villages = tag.getCompound("Placed");
        for (String village : villages.getAllKeys()) {
            Set<Long> set = new LinkedHashSet<>();
            for (long pos : villages.getLongArray(village)) set.add(pos);
            data.placed.put(village, set);
        }
        return data;
    }
}
