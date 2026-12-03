package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Work zones: an area of a village's land (chunks picked on the B map, or a box marked with the work wand) where
 * shinobi farm, cut trees, mine, keep animals, carry goods or repair. Each zone remembers its owner village, its
 * job, where its goods go (the village depot or one chest), how many may work it and job settings; repair zones
 * also keep untouchable boxes and the name of the saved state to restore.
 */
public final class WorkZoneData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_work_zones";

    public enum Job {
        FARM, FOREST, MINE, RANCH, REPAIR, COURIER, CRAFT, GATHER;

        /** Jobs worked away from any area of their own (couriers go to players, gatherers out into the wild). */
        public boolean roaming() {
            return this == COURIER || this == GATHER;
        }

        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public static Job of(String key) {
            for (Job job : values()) if (job.key().equals(key)) return job;
            return FARM;
        }
    }

    public static final class Zone {
        public final int id;
        public String name;
        public Job job;
        public String village;
        public UUID owner;
        public ResourceKey<Level> dimension;
        public final Set<Long> chunks = new HashSet<>();
        /** A precise box from the wand; when set, it is the zone (chunks are ignored). */
        public BoundingBox box;
        /** Null: the village depot. Else one chest. */
        public BlockPos outputChest;
        public int maxWorkers = 4;
        /** Ranch: most animals of each kind kept; more are culled only if {@link #cull}. */
        public int animalCap = 12;
        /** On by default (20 Nov: off, a full herd only stopped breeding and nothing was ever slaughtered or stored). */
        public boolean cull = true;
        /** Repair: boxes never touched, and the saved state the workers restore. */
        public final List<BoundingBox> untouchable = new ArrayList<>();
        public String snapshot = "";
        /** The shinobi working here. */
        public final Set<UUID> workers = new java.util.LinkedHashSet<>();
        /** Farm: which crops are sown (bits of {@link #CROPS}); and whether the farmer lays out the field itself. */
        public int crops = (1 << CROPS.length) - 1;
        /** Farm: the seeds sown, by item id (any seed that grows a crop or a stem: vanilla and other mods'). */
        public final List<String> cropItems = new ArrayList<>(DEFAULT_CROPS);
        public boolean buildFarm;
        /**
         * Ranch: the kinds kept, by entity id ("minecraft:cow"), in the order chosen (each gets its own pen, in this
         * order), and how many of each are bred (more are culled only if {@link #cull}); and the most animals in all.
         */
        public final Map<String, Integer> animalCaps = defaultCaps();
        public int totalCap = 100;
        /** Farm and ranch: the chest the workers set up in the zone (null until placed). */
        public BlockPos localChest;
        /** The work block the zone was made from (its box is centred on it), or null. */
        public BlockPos site;
        /** Repair: made by "save the whole village land" (one for each 4 x 4 chunks of it). */
        public boolean villageLand;

        Zone(int id) {
            this.id = id;
        }

        /** True when the block is inside this zone (in its box, or in one of its chunks at any height). */
        public boolean contains(BlockPos pos) {
            if (box != null) return box.isInside(pos);
            return chunks.contains(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
        }

        public boolean untouchable(BlockPos pos) {
            for (BoundingBox protectedBox : untouchable) if (protectedBox.isInside(pos)) return true;
            return false;
        }

        /** The zone's footprint: its box, or the bounds of its chunks over the given height range. */
        public BoundingBox bounds(int minY, int maxY) {
            if (box != null) return box;
            int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
            for (long chunk : chunks) {
                int x = ChunkPos.getX(chunk), z = ChunkPos.getZ(chunk);
                minX = Math.min(minX, x * 16);
                minZ = Math.min(minZ, z * 16);
                maxX = Math.max(maxX, x * 16 + 15);
                maxZ = Math.max(maxZ, z * 16 + 15);
            }
            if (minX == Integer.MAX_VALUE) return new BoundingBox(0, minY, 0, 0, maxY, 0);
            return new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
        }

        public BlockPos center() {
            BoundingBox bounds = bounds(0, 0);
            return new BlockPos((bounds.minX() + bounds.maxX()) / 2, 64, (bounds.minZ() + bounds.maxZ()) / 2);
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("Id", id);
            tag.putString("Name", name);
            tag.putString("Job", job.key());
            tag.putString("Village", village);
            if (owner != null) tag.putUUID("Owner", owner);
            tag.putString("Dimension", dimension.location().toString());
            tag.put("Chunks", new LongArrayTag(new ArrayList<>(chunks)));
            if (box != null) tag.putIntArray("Box", box(box));
            if (outputChest != null) tag.putLong("Output", outputChest.asLong());
            tag.putInt("MaxWorkers", maxWorkers);
            tag.putInt("AnimalCap", animalCap);
            tag.putBoolean("Cull", cull);
            tag.putBoolean("CullChosen", true);
            ListTag boxes = new ListTag();
            for (BoundingBox protectedBox : untouchable) {
                CompoundTag entry = new CompoundTag();
                entry.putIntArray("Box", box(protectedBox));
                boxes.add(entry);
            }
            tag.put("Untouchable", boxes);
            tag.putString("Snapshot", snapshot);
            ListTag people = new ListTag();
            for (UUID worker : workers) {
                CompoundTag entry = new CompoundTag();
                entry.putUUID("Id", worker);
                people.add(entry);
            }
            tag.put("Workers", people);
            tag.putInt("Crops", crops);
            ListTag cropList = new ListTag();
            for (String item : cropItems) cropList.add(net.minecraft.nbt.StringTag.valueOf(item));
            tag.put("CropItems", cropList);
            tag.putBoolean("BuildFarm", buildFarm);
            ListTag kinds = new ListTag();   // a list: the order of the kinds is the order of the pens
            animalCaps.forEach((kind, cap) -> {
                CompoundTag entry = new CompoundTag();
                entry.putString("Id", kind);
                entry.putInt("Cap", cap);
                kinds.add(entry);
            });
            tag.put("AnimalKinds", kinds);
            tag.putInt("TotalCap", totalCap);
            if (localChest != null) tag.putLong("LocalChest", localChest.asLong());
            if (site != null) tag.putLong("Site", site.asLong());
            if (villageLand) tag.putBoolean("VillageLand", true);
            return tag;
        }

        static Zone load(CompoundTag tag) {
            Zone zone = new Zone(tag.getInt("Id"));
            zone.name = tag.getString("Name");
            zone.job = Job.of(tag.getString("Job"));
            zone.village = tag.getString("Village");
            zone.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
            ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("Dimension"));
            zone.dimension = ResourceKey.create(Registries.DIMENSION, dimension == null ? Level.OVERWORLD.location() : dimension);
            for (long chunk : tag.getLongArray("Chunks")) zone.chunks.add(chunk);
            if (tag.contains("Box")) zone.box = box(tag.getIntArray("Box"));
            if (tag.contains("Output")) zone.outputChest = BlockPos.of(tag.getLong("Output"));
            zone.maxWorkers = tag.getInt("MaxWorkers");
            zone.animalCap = tag.getInt("AnimalCap");
            // saves from before 20 Nov had it off without anyone choosing that: switched on once
            zone.cull = !tag.getBoolean("CullChosen") || tag.getBoolean("Cull");
            for (Tag raw : tag.getList("Untouchable", Tag.TAG_COMPOUND)) {
                BoundingBox protectedBox = box(((CompoundTag) raw).getIntArray("Box"));
                if (protectedBox != null) zone.untouchable.add(protectedBox);
            }
            zone.snapshot = tag.getString("Snapshot");
            for (Tag raw : tag.getList("Workers", Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) raw;
                if (entry.hasUUID("Id")) zone.workers.add(entry.getUUID("Id"));
            }
            if (tag.contains("Crops")) zone.crops = tag.getInt("Crops");
            if (tag.contains("CropItems")) {
                zone.cropItems.clear();
                for (Tag raw : tag.getList("CropItems", Tag.TAG_STRING)) zone.cropItems.add(raw.getAsString());
            } else if (tag.contains("Crops")) {   // older worlds: the four bits become the list
                zone.cropItems.clear();
                for (int bit = 0; bit < DEFAULT_CROPS.size(); bit++) if ((zone.crops & (1 << bit)) != 0) zone.cropItems.add(DEFAULT_CROPS.get(bit));
            }
            if (zone.cropItems.isEmpty()) zone.cropItems.addAll(DEFAULT_CROPS);
            zone.buildFarm = tag.getBoolean("BuildFarm");
            if (tag.contains("AnimalKinds")) {
                zone.animalCaps.clear();
                for (Tag raw : tag.getList("AnimalKinds", Tag.TAG_COMPOUND)) {
                    CompoundTag entry = (CompoundTag) raw;
                    zone.animalCaps.put(entry.getString("Id"), entry.getInt("Cap"));
                }
            } else if (tag.contains("AnimalCaps")) {   // older worlds: "cow", "sheep"... become entity ids; "other" is gone
                CompoundTag caps = tag.getCompound("AnimalCaps");
                zone.animalCaps.clear();
                for (String kind : DEFAULT_ANIMALS) {
                    String old = kind.substring(kind.indexOf(':') + 1);
                    zone.animalCaps.put(kind, caps.contains(old) ? caps.getInt(old) : 12);
                }
            }
            if (tag.contains("TotalCap")) zone.totalCap = tag.getInt("TotalCap");
            if (tag.contains("LocalChest")) zone.localChest = BlockPos.of(tag.getLong("LocalChest"));
            if (tag.contains("Site")) zone.site = BlockPos.of(tag.getLong("Site"));
            zone.villageLand = tag.getBoolean("VillageLand");
            return zone;
        }
    }

    /** Farm crops, in bit order. */
    public static final String[] CROPS = {"wheat", "carrot", "potato", "beetroot"};
    public static final List<String> DEFAULT_CROPS = List.of("minecraft:wheat_seeds", "minecraft:carrot", "minecraft:potato", "minecraft:beetroot_seeds");
    /** A new ranch's kinds. */
    public static final List<String> DEFAULT_ANIMALS = List.of("minecraft:cow", "minecraft:sheep", "minecraft:pig", "minecraft:chicken");
    /** The kinds kept for food, listed first in the picker (all others below them). */
    public static final List<String> FOOD_ANIMALS = List.of("minecraft:cow", "minecraft:mooshroom", "minecraft:sheep", "minecraft:pig",
            "minecraft:chicken", "minecraft:rabbit");

    static Map<String, Integer> defaultCaps() {
        Map<String, Integer> caps = new LinkedHashMap<>();
        for (String kind : DEFAULT_ANIMALS) caps.put(kind, 12);
        return caps;
    }

    static int[] box(BoundingBox box) {
        return new int[]{box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()};
    }

    static BoundingBox box(int[] values) {
        return values.length == 6 ? new BoundingBox(values[0], values[1], values[2], values[3], values[4], values[5]) : null;
    }

    private final Map<Integer, Zone> zones = new LinkedHashMap<>();
    /** For each village: x-z areas (minX, minZ, maxX, maxZ) repair never touches, at any height. */
    private final Map<String, List<int[]>> untouchableAreas = new java.util.HashMap<>();
    /** Villages whose repair is switched off. */
    private final Set<String> repairOff = new HashSet<>();

    public List<int[]> untouchableAreas(String village) {
        return untouchableAreas.computeIfAbsent(village, ignored -> new ArrayList<>());
    }

    public boolean untouchableColumn(String village, int x, int z) {
        List<int[]> areas = untouchableAreas.get(village);
        if (areas == null) return false;
        for (int[] area : areas) if (x >= area[0] && x <= area[2] && z >= area[1] && z <= area[3]) return true;
        return false;
    }

    public boolean repairOff(String village) { return repairOff.contains(village); }

    void setRepairOff(String village, boolean off) {
        if (off ? repairOff.add(village) : repairOff.remove(village)) setDirty();
    }
    private int nextId = 1;

    public static WorkZoneData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(WorkZoneData::load, WorkZoneData::new, DATA_NAME);
    }

    public Zone zone(int id) {
        return zones.get(id);
    }

    public Collection<Zone> zones() {
        return zones.values();
    }

    public List<Zone> zonesOf(String village) {
        List<Zone> result = new ArrayList<>();
        for (Zone zone : zones.values()) if (zone.village.equals(village)) result.add(zone);
        return result;
    }

    Zone create(String name, Job job, String village, UUID owner, ResourceKey<Level> dimension) {
        Zone zone = new Zone(nextId++);
        zone.name = name;
        zone.job = job;
        zone.village = village;
        zone.owner = owner;
        zone.dimension = dimension;
        zone.maxWorkers = job == Job.COURIER ? 8 : job == Job.GATHER ? 6 : 4;
        zone.buildFarm = job == Job.RANCH;   // a ranch is fenced before any animal comes
        zones.put(zone.id, zone);
        setDirty();
        return zone;
    }

    void remove(int id) {
        if (zones.remove(id) != null) setDirty();
    }

    void changed() {
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("NextId", nextId);
        ListTag list = new ListTag();
        for (Zone zone : zones.values()) list.add(zone.save());
        tag.put("Zones", list);
        CompoundTag areas = new CompoundTag();
        untouchableAreas.forEach((village, boxes) -> {
            ListTag entries = new ListTag();
            for (int[] area : boxes) entries.add(new net.minecraft.nbt.IntArrayTag(area));
            if (!entries.isEmpty()) areas.put(village, entries);
        });
        tag.put("UntouchableAreas", areas);
        ListTag off = new ListTag();
        for (String village : repairOff) off.add(net.minecraft.nbt.StringTag.valueOf(village));
        tag.put("RepairOff", off);
        return tag;
    }

    private static WorkZoneData load(CompoundTag tag) {
        WorkZoneData data = new WorkZoneData();
        data.nextId = Math.max(1, tag.getInt("NextId"));
        for (Tag raw : tag.getList("Zones", Tag.TAG_COMPOUND)) {
            Zone zone = Zone.load((CompoundTag) raw);
            data.zones.put(zone.id, zone);
            data.nextId = Math.max(data.nextId, zone.id + 1);
        }
        CompoundTag areas = tag.getCompound("UntouchableAreas");
        for (String village : areas.getAllKeys()) {
            for (Tag raw : areas.getList(village, Tag.TAG_INT_ARRAY)) {
                int[] area = ((net.minecraft.nbt.IntArrayTag) raw).getAsIntArray();
                if (area.length == 4) data.untouchableAreas(village).add(area);
            }
        }
        for (Tag raw : tag.getList("RepairOff", Tag.TAG_STRING)) data.repairOff.add(raw.getAsString());
        return data;
    }
}
