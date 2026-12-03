package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Where every village's depot chests stand, and at which tier. A tier may hold at most {@link #CHESTS_PER_TIER}
 * chests: 29 × 27 = 783 slots, the old 800-slot tier page rounded down to whole chests. The village storage
 * screen shows the chests of a tier as one storage.
 */
public final class VillageDepotData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_village_depots";
    /** Chests a tier may have (28: their 756 slots plus the old storage's waiting slots fit the storage screen). */
    public static final int CHESTS_PER_TIER = 28;

    public record Depot(ResourceKey<Level> dimension, BlockPos pos, int tier) {}

    private final Map<String, List<Depot>> depots = new LinkedHashMap<>();

    public static VillageDepotData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(VillageDepotData::load, VillageDepotData::new, DATA_NAME);
    }

    public List<Depot> depots(String village) {
        return depots.getOrDefault(village, List.of());
    }

    /** A tier's chests in a fixed order (by position), the order the storage screen lists them in. */
    public List<Depot> depots(String village, int tier) {
        List<Depot> result = new ArrayList<>();
        for (Depot depot : depots(village)) if (depot.tier == tier) result.add(depot);
        result.sort(Comparator.comparing((Depot d) -> d.dimension.location().toString()).thenComparingLong(d -> d.pos.asLong()));
        return result;
    }

    public int count(String village, int tier) {
        return depots(village, tier).size();
    }

    void put(String village, ResourceKey<Level> dimension, BlockPos pos, int tier) {
        remove(dimension, pos);
        depots.computeIfAbsent(village, ignored -> new ArrayList<>()).add(new Depot(dimension, pos.immutable(), tier));
        setDirty();
    }

    void remove(ResourceKey<Level> dimension, BlockPos pos) {
        for (List<Depot> list : depots.values()) {
            if (list.removeIf(d -> d.dimension.equals(dimension) && d.pos.equals(pos))) setDirty();
        }
    }

    /** The chest itself, if it is still there; a chest that is gone is forgotten. */
    public VillageDepotBlockEntity chest(MinecraftServer server, Depot depot) {
        ServerLevel level = server.getLevel(depot.dimension);
        if (level == null) return null;
        if (!level.isLoaded(depot.pos)) return null;
        if (level.getBlockEntity(depot.pos) instanceof VillageDepotBlockEntity chest) return chest;
        remove(depot.dimension, depot.pos);
        return null;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag villages = new CompoundTag();
        depots.forEach((village, list) -> {
            ListTag entries = new ListTag();
            for (Depot depot : list) {
                CompoundTag entry = new CompoundTag();
                entry.putString("Dimension", depot.dimension.location().toString());
                entry.putLong("Pos", depot.pos.asLong());
                entry.putInt("Tier", depot.tier);
                entries.add(entry);
            }
            villages.put(village, entries);
        });
        tag.put("Villages", villages);
        return tag;
    }

    private static VillageDepotData load(CompoundTag tag) {
        VillageDepotData data = new VillageDepotData();
        CompoundTag villages = tag.getCompound("Villages");
        for (String village : villages.getAllKeys()) {
            List<Depot> list = new ArrayList<>();
            for (Tag raw : villages.getList(village, Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) raw;
                ResourceLocation dimension = ResourceLocation.tryParse(entry.getString("Dimension"));
                if (dimension == null) continue;
                list.add(new Depot(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(entry.getLong("Pos")),
                        Math.max(1, entry.getInt("Tier"))));
            }
            data.depots.put(village, list);
        }
        return data;
    }
}
