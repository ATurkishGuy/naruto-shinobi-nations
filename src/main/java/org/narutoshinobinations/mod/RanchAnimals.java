package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The kinds a ranch may keep, and its pens. Any animal kind (vanilla or another mod's) can be chosen; each chosen
 * kind gets a pen of its own: the ranch is cut into strips across its longer side, one per kind in the order chosen,
 * fenced apart, each with a gate on the outside. Kinds that fly or leap over fences (parrots, bees, goats, frogs and
 * other mods' fliers) are held in their pen only by a Fuin seal placed in the ranch (see {@link FuinSealBlock}).
 */
public final class RanchAnimals {
    public static final int MAX_CAP = 500, MAX_KINDS = 12;
    /** A pen narrower than this inside is not made: the kinds then share (the last pen takes the rest). */
    private static final int MIN_PEN = 3;
    private static final Map<String, Boolean> ANIMAL = new HashMap<>();

    private RanchAnimals() {
    }

    /** Is this entity id an animal kind (one is made once to see, then remembered)? */
    public static boolean isAnimal(Level level, String id) {
        return ANIMAL.computeIfAbsent(id, key -> {
            ResourceLocation name = ResourceLocation.tryParse(key);
            if (name == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(name)) return false;
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(name);
            try {
                Entity made = type.create(level);
                // land animals, and those of the water (dolphins, fish, squid: kept, not bred)
                boolean animal = made instanceof Animal || made instanceof net.minecraft.world.entity.animal.WaterAnimal;
                if (made != null) made.discard();
                return animal;
            } catch (RuntimeException error) {   // another mod's entity that cannot be made like this
                return false;
            }
        });
    }

    private static final Map<String, Boolean> LAND = new HashMap<>();

    /** A land animal kind (bred and tended; those of the water are only kept). */
    public static boolean landAnimal(Level level, String id) {
        return LAND.computeIfAbsent(id, key -> {
            ResourceLocation name = ResourceLocation.tryParse(key);
            if (name == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(name)) return false;
            try {
                Entity made = BuiltInRegistries.ENTITY_TYPE.get(name).create(level);
                boolean animal = made instanceof Animal;
                if (made != null) made.discard();
                return animal;
            } catch (RuntimeException error) {
                return false;
            }
        });
    }

    /** What animals of any kind are fed to breed (other mods' kinds mostly take one of these too). */
    private static final List<net.minecraft.world.item.Item> FOODS = List.of(net.minecraft.world.item.Items.WHEAT,
            net.minecraft.world.item.Items.WHEAT_SEEDS, net.minecraft.world.item.Items.CARROT, net.minecraft.world.item.Items.POTATO,
            net.minecraft.world.item.Items.BEETROOT, net.minecraft.world.item.Items.BEETROOT_SEEDS, net.minecraft.world.item.Items.MELON_SEEDS,
            net.minecraft.world.item.Items.PUMPKIN_SEEDS, net.minecraft.world.item.Items.TORCHFLOWER_SEEDS, net.minecraft.world.item.Items.DANDELION,
            net.minecraft.world.item.Items.SWEET_BERRIES, net.minecraft.world.item.Items.GLOW_BERRIES, net.minecraft.world.item.Items.GOLDEN_CARROT,
            net.minecraft.world.item.Items.GOLDEN_APPLE, net.minecraft.world.item.Items.APPLE, net.minecraft.world.item.Items.HAY_BLOCK,
            net.minecraft.world.item.Items.SEAGRASS, net.minecraft.world.item.Items.BAMBOO, net.minecraft.world.item.Items.CACTUS,
            net.minecraft.world.item.Items.SLIME_BALL, net.minecraft.world.item.Items.WARPED_FUNGUS, net.minecraft.world.item.Items.CRIMSON_FUNGUS,
            net.minecraft.world.item.Items.COD, net.minecraft.world.item.Items.SALMON, net.minecraft.world.item.Items.TROPICAL_FISH_BUCKET,
            net.minecraft.world.item.Items.BEEF, net.minecraft.world.item.Items.PORKCHOP, net.minecraft.world.item.Items.CHICKEN,
            net.minecraft.world.item.Items.MUTTON, net.minecraft.world.item.Items.RABBIT, net.minecraft.world.item.Items.POPPY,
            net.minecraft.world.item.Items.SUNFLOWER, net.minecraft.world.item.Items.SPIDER_EYE);
    private static final Map<String, Boolean> BREEDS = new HashMap<>();

    private static final Map<String, List<net.minecraft.world.item.Item>> FEEDS = new HashMap<>();

    /** What this kind is fed to breed (empty: it cannot be bred), for the screens; kind made once to see, remembered. */
    public static List<net.minecraft.world.item.Item> feeds(Level level, String id) {
        return FEEDS.computeIfAbsent(id, key -> {
            List<net.minecraft.world.item.Item> list = new ArrayList<>();
            ResourceLocation name = ResourceLocation.tryParse(key);
            if (name == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(name)) return list;
            try {
                Entity made = BuiltInRegistries.ENTITY_TYPE.get(name).create(level);
                if (made instanceof Animal animal) {
                    for (net.minecraft.world.item.Item food : FOODS) if (animal.isFood(new net.minecraft.world.item.ItemStack(food))) list.add(food);
                }
                if (made != null) made.discard();
            } catch (RuntimeException ignored) {
                // another mod's entity that cannot be made like this: no feed shown
            }
            return list;
        });
    }

    /** Can this kind be bred with something (a parrot cannot: it is only kept)? */
    public static boolean breeds(Animal animal) {
        return BREEDS.computeIfAbsent(kind(animal), ignored -> {
            for (net.minecraft.world.item.Item food : FOODS) if (animal.isFood(new net.minecraft.world.item.ItemStack(food))) return true;
            return false;
        });
    }

    public static String kind(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    /** Lives in water (dolphins, fish, squid, axolotls): a Fuin seal keeps it in its pen's water, so it does not dry out. */
    public static boolean aquatic(Entity entity) {
        return entity instanceof net.minecraft.world.entity.animal.WaterAnimal || entity instanceof net.minecraft.world.entity.animal.axolotl.Axolotl;
    }

    /** Flies or leaps over a fence: only a Fuin seal keeps it in. */
    public static boolean escaper(Animal animal) {
        return animal instanceof FlyingAnimal || animal instanceof net.minecraft.world.entity.animal.goat.Goat
                || animal instanceof net.minecraft.world.entity.animal.frog.Frog;
    }

    /** The ranch's pens (footprints, the zone's full height), one per chosen kind as far as they fit; one = no split. */
    public static List<BoundingBox> pens(WorkZoneData.Zone zone) {
        List<BoundingBox> pens = new ArrayList<>();
        BoundingBox b = zone.box;
        if (b == null || zone.job != WorkZoneData.Job.RANCH) {
            if (b != null) pens.add(b);
            return pens;
        }
        boolean alongX = b.getXSpan() >= b.getZSpan();
        int span = alongX ? b.getXSpan() : b.getZSpan();
        // the outer fence takes a column at each end, each divider one: n pens need n * MIN_PEN + n + 1 columns
        int n = Math.max(1, Math.min(zone.animalCaps.size(), (span - 1) / (MIN_PEN + 1)));
        int start = alongX ? b.minX() : b.minZ();
        for (int i = 0; i < n; i++) {
            int from = start + (int) Math.round((double) i * (span - 1) / n), to = start + (int) Math.round((double) (i + 1) * (span - 1) / n);
            pens.add(alongX ? new BoundingBox(from, b.minY(), b.minZ(), to, b.maxY(), b.maxZ())
                    : new BoundingBox(b.minX(), b.minY(), from, b.maxX(), b.maxY(), to));
        }
        return pens;
    }

    /** The pen of a kind (null: not a chosen kind, or the ranch has no box). Pens share an edge: the divider fence. */
    public static BoundingBox penOf(WorkZoneData.Zone zone, String kind) {
        int index = new ArrayList<>(zone.animalCaps.keySet()).indexOf(kind);
        if (index < 0) return null;
        List<BoundingBox> pens = pens(zone);
        return pens.isEmpty() ? null : pens.get(Math.min(index, pens.size() - 1));
    }

    /**
     * Where to set an animal down in a pen's column: the highest open spot over solid ground within the pen's height
     * (under a roof too; the world's top was used, a roofed or sunken pen put animals on its roof).
     */
    public static BlockPos ground(Level level, BoundingBox pen, int x, int z) {
        for (int y = pen.maxY(); y >= pen.minY(); y--) {
            BlockPos at = new BlockPos(x, y, z);
            if (level.getBlockState(at).getCollisionShape(level, at).isEmpty() && !level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()) return at;
        }
        return level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
    }

    /** A water block in the pen, within its height (null: none). */
    public static BlockPos water(Level level, BoundingBox pen) {
        for (int x = pen.minX() + 1; x < pen.maxX(); x++) {
            for (int z = pen.minZ() + 1; z < pen.maxZ(); z++) {
                for (int y = pen.maxY(); y >= pen.minY(); y--) {
                    BlockPos at = new BlockPos(x, y, z);
                    if (level.getFluidState(at).is(net.minecraft.tags.FluidTags.WATER)) return at;
                }
            }
        }
        return null;
    }

    /** Strictly inside a pen (not on its fence line), at any height. */
    public static boolean inPen(BoundingBox pen, BlockPos pos) {
        return pos.getX() > pen.minX() && pos.getX() < pen.maxX() && pos.getZ() > pen.minZ() && pos.getZ() < pen.maxZ();
    }

    /** The fence columns between pens (y unused). */
    public static java.util.Set<BlockPos> dividers(WorkZoneData.Zone zone) {
        java.util.Set<BlockPos> result = new java.util.LinkedHashSet<>();
        List<BoundingBox> pens = pens(zone);
        BoundingBox b = zone.box;
        if (b == null || pens.size() < 2) return result;
        boolean alongX = b.getXSpan() >= b.getZSpan();
        for (int i = 0; i < pens.size() - 1; i++) {
            BoundingBox pen = pens.get(i);
            if (alongX) for (int z = b.minZ() + 1; z < b.maxZ(); z++) result.add(new BlockPos(pen.maxX(), 0, z));
            else for (int x = b.minX() + 1; x < b.maxX(); x++) result.add(new BlockPos(x, 0, pen.maxZ()));
        }
        return result;
    }

    /**
     * The columns where a divider stood when the ranch had another number of kinds (and pens), and stands no more:
     * their fences are taken down (the old lines cut across the new pens, and animals set down there looked to be in
     * the wrong one).
     */
    public static java.util.Set<BlockPos> oldDividers(WorkZoneData.Zone zone) {
        java.util.Set<BlockPos> result = new java.util.LinkedHashSet<>();
        BoundingBox b = zone.box;
        if (b == null || zone.job != WorkZoneData.Job.RANCH) return result;
        boolean alongX = b.getXSpan() >= b.getZSpan();
        int start = alongX ? b.minX() : b.minZ(), span = alongX ? b.getXSpan() : b.getZSpan();
        java.util.Set<Integer> now = new java.util.HashSet<>(), before = new java.util.TreeSet<>();
        int pens = pens(zone).size();
        for (int i = 1; i < pens; i++) now.add(start + (int) Math.round((double) i * (span - 1) / pens));
        int most = Math.max(1, Math.min(MAX_KINDS, (span - 1) / (MIN_PEN + 1)));
        for (int n = 2; n <= most; n++) {
            for (int i = 1; i < n; i++) before.add(start + (int) Math.round((double) i * (span - 1) / n));
        }
        before.removeAll(now);
        for (int line : before) {
            if (alongX) for (int z = b.minZ() + 1; z < b.maxZ(); z++) result.add(new BlockPos(line, 0, z));
            else for (int x = b.minX() + 1; x < b.maxX(); x++) result.add(new BlockPos(x, 0, line));
        }
        return result;
    }

    /** Each pen's gate: the middle of its outer side towards +z (or +x when cut along z). */
    public static java.util.Set<BlockPos> gates(WorkZoneData.Zone zone) {
        java.util.Set<BlockPos> result = new java.util.LinkedHashSet<>();
        BoundingBox b = zone.box;
        if (b == null) return result;
        boolean alongX = b.getXSpan() >= b.getZSpan();
        for (BoundingBox pen : pens(zone)) {
            result.add(alongX ? new BlockPos((pen.minX() + pen.maxX()) / 2, 0, b.maxZ()) : new BlockPos(b.maxX(), 0, (pen.minZ() + pen.maxZ()) / 2));
        }
        return result;
    }
}
