package org.narutoshinobinations.story;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.narutoshinobinations.mod.*;

/**
 * Where the story happens (HIKAYE_TAM_METIN.md): named places. Shinobi-world places lie around the memory shrines, the
 * cave and the old mine camp; places starting with "y_" lie in Yankı, the past built from the memories the seal keeps
 * (a dimension of its own: flat, quiet, seen through a sepia veil). Every place builds itself the first time it is used.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = StoryMod.MOD_ID)
public final class StoryPlaces {
    public static final ResourceKey<Level> YANKI = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(StoryMod.MOD_ID, "yanki"));
    /**
     * Yankı is real land (hills, trees, grass, generated like the overworld); each memory stands in a clearing levelled
     * into it. The memories in groups (x of the group's middle, z, radius); a place's height is its group's level.
     */
    private static final int[][] GROUPS = {{0, 0, 85}, {200, 0, 24}, {400, 35, 58}, {600, 0, 22}, {800, 30, 56}, {1000, 0, 30},
            {1200, 20, 46}, {1400, 0, 32}, {1600, 8, 30}, {1800, 10, 62}};
    private static final java.util.Map<String, int[]> YANKI_AT = java.util.Map.ofEntries(
            java.util.Map.entry("y_home", new int[]{0, 0}), java.util.Map.entry("y_akari", new int[]{0, 8}),
            java.util.Map.entry("y_road", new int[]{0, -46}), java.util.Map.entry("y_inside", new int[]{0, 0}),
            java.util.Map.entry("y_clue1", new int[]{-3, -2}), java.util.Map.entry("y_clue2", new int[]{3, 1}), java.util.Map.entry("y_clue3", new int[]{0, 5}),
            java.util.Map.entry("y_shore", new int[]{0, 40}), java.util.Map.entry("y_sayo", new int[]{-3, 6}),
            java.util.Map.entry("y_office", new int[]{200, 2}), java.util.Map.entry("y_vial", new int[]{201, -2}), java.util.Map.entry("y_kage", new int[]{200, -3}),
            java.util.Map.entry("y_camp", new int[]{400, 0}), java.util.Map.entry("y_toru", new int[]{402, 2}), java.util.Map.entry("y_valley", new int[]{400, 70}),
            java.util.Map.entry("y_grave", new int[]{600, 2}),
            java.util.Map.entry("y_maproom", new int[]{800, 3}), java.util.Map.entry("y_hawk1", new int[]{796, -2}), java.util.Map.entry("y_hawk2", new int[]{798, -4}),
            java.util.Map.entry("y_hawk3", new int[]{800, -5}), java.util.Map.entry("y_hawk4", new int[]{802, -4}), java.util.Map.entry("y_hawk5", new int[]{804, -2}),
            java.util.Map.entry("y_tower", new int[]{800, 62}), java.util.Map.entry("y_roll", new int[]{800, 60}),
            java.util.Map.entry("y_bridge", new int[]{1000, -10}), java.util.Map.entry("y_pier", new int[]{1000, -5}),
            java.util.Map.entry("y_hill", new int[]{1200, 0}), java.util.Map.entry("y_temple", new int[]{1200, 40}),
            java.util.Map.entry("y_lab", new int[]{1400, 3}), java.util.Map.entry("y_cell", new int[]{1400, -3}),
            java.util.Map.entry("y_field", new int[]{1600, 12}), java.util.Map.entry("y_body1", new int[]{1592, 2}),
            java.util.Map.entry("y_body2", new int[]{1609, -3}), java.util.Map.entry("y_body3", new int[]{1600, -9}),
            // the five lights' memories (frag_*): where the player stands; the leaf's and stone's are Yankı's grave and bridge
            java.util.Map.entry("y_mem_leaf", new int[]{600, 2}), java.util.Map.entry("y_mem_stone", new int[]{1000, 1}),
            java.util.Map.entry("y_mem_sand", new int[]{1800, -24}), java.util.Map.entry("y_mem_mist", new int[]{1800, 31}),
            java.util.Map.entry("y_mem_cloud", new int[]{1830, -2}),
            // who stands in each memory: the voice behind you, the builder at the bridge's head, the child, Ryūsei, the old man
            java.util.Map.entry("y_mem_leaf_npc", new int[]{600, 5}), java.util.Map.entry("y_mem_stone_npc", new int[]{1000, 12}),
            java.util.Map.entry("y_mem_sand_npc", new int[]{1799, -31}), java.util.Map.entry("y_mem_mist_npc", new int[]{1800, 36}),
            java.util.Map.entry("y_mem_cloud_npc", new int[]{1830, -8}));
    /** What each memory's player looks at when it opens (x, z): the grave, the far end of the bridge, the workshop, the pier's end, the cell. */
    static final java.util.Map<String, int[]> MEMORY_LOOK = java.util.Map.of("leaf", new int[]{600, 0}, "stone", new int[]{1000, 12},
            "sand", new int[]{1800, -30}, "mist", new int[]{1800, 38}, "cloud", new int[]{1830, -8});

    private StoryPlaces() {
    }

    static boolean isYanki(Level level) {
        return level.dimension().equals(YANKI);
    }

    static ServerLevel level(ServerPlayer player, String place) {
        if (place.equals("here")) return player.serverLevel();
        return player.getServer().getLevel(place.startsWith("y_") ? YANKI : ShinobiDimensions.SHINOBI_WORLD);
    }

    static boolean sameLevel(ServerPlayer player, String place) {
        if (place.equals("here")) return true;
        return place.startsWith("y_") == isYanki(player.level()) && (place.startsWith("y_") || ShinobiDimensions.isShinobiWorld(player.level()));
    }

    /** Where a place is, built if it is not yet; null when it cannot be (a shrine its Kage has not marked). */
    static BlockPos pos(ServerPlayer player, String place) {
        ServerLevel level = level(player, place);
        if (level == null) return null;
        if (place.equals("here")) return before(player);
        if (place.startsWith("y_")) {
            int[] at = YANKI_AT.get(place);
            if (at == null) return null;
            buildYanki(level, Math.round(at[0] / 200.0F));
            return new BlockPos(at[0], ground(level, at[0]) + (place.equals("y_vial") ? 1 : 0), at[1]);
        }
        StoryManager.World w = StoryManager.World.get(player.getServer());
        if (place.equals("wit_leaf")) place = "leaf_wit";
        String[] p = place.split("_", 2);
        String key = p.length > 1 ? p[1] : "";
        if (p[0].equals("camp") && !key.isEmpty() && !key.equals("tent") && !key.equals("child")) {
            ShinobiMapZones.Zone zone = StoryManager.zone(ShinobiVillage.fromKey(key));
            return zone == null ? null : nightCamp(level, w, place, zone, player.blockPosition());
        }
        if (key.equals("office") || key.equals("guide2") || (p[0].equals("leaf") && key.equals("kakashi"))) {   // the way in to the Kage (gate -> higher ninja -> office)
            ShinobiMapZones.Zone zone = StoryManager.zone(ShinobiVillage.fromKey(p[0]));
            if (zone == null) return null;
            BlockPos c = zone.horizontalCenter(), from = player.blockPosition();
            return key.equals("office") ? street(level, w, place, c.getX(), c.getZ())
                    : street(level, w, place, (c.getX() + from.getX()) / 2, (c.getZ() + from.getZ()) / 2);   // halfway in from where he came
        }
        BlockPos frag = w.fragments.get(p[0]);
        if (frag != null) {   // a village's memory shrine and its witness's errands
            if (p[0].equals("leaf") && (key.equals("wit") || key.equals("grave")) && w.places.add("leaf_graveyard")) {
                leafGraveyard(level, frag);
                w.setDirty();
            }
            return switch (key) {
                case "wit" -> spot(level, w, place, frag, 3, 3, null);
                case "grave" -> frag;
                case "dig1" -> spot(level, w, place, frag, 9, 5, StoryPlaces::digSite);
                case "dig2" -> spot(level, w, place, frag, -8, 7, StoryPlaces::digSite);
                case "dig3" -> spot(level, w, place, frag, -6, -9, StoryPlaces::digSite);
                case "dig4" -> spot(level, w, place, frag, 7, -8, StoryPlaces::digSite);
                case "island" -> spot(level, w, place, frag, 34, -12, StoryPlaces::dock);
                case "pass" -> spot(level, w, place, frag, -30, 18, null);
                case "records" -> spot(level, w, place, frag, 24, 24, StoryPlaces::recordHut);
                case "mio" -> {
                    ShinobiMapZones.Zone zone = StoryManager.zone(ShinobiVillage.fromKey(p[0]));
                    yield zone == null ? null : street(level, w, "heart_" + p[0], zone.horizontalCenter().getX(), zone.horizontalCenter().getZ());
                }
                default -> null;
            };
        }
        BlockPos cave = w.cave;
        if (cave == null) return null;
        return switch (place) {
            case "cave_room" -> {
                if (w.places.add("cave_room2")) caveRoom(level, cave);   // "2": rebuilt without the old seven nails
                yield cave.offset(0, 0, -4);
            }
            case "cave_camp" -> spot(level, w, place, cave, 7, 14, StoryPlaces::watchersCamp);   // who waited outside (chapter 0)
            case "cave_mirror" -> {
                pos(player, "cave_room");
                yield cave.offset(0, 1, -11);
            }
            case "cave_break1", "cave_break2", "cave_break3" -> {   // chapter 5: the table, the mirror, the flowers
                pos(player, "cave_room");
                yield switch (place.charAt(10)) {
                    case '1' -> cave.offset(2, 0, -10);
                    case '2' -> cave.offset(0, 1, -12);
                    default -> cave.offset(3, 0, -10);
                };
            }
            case "camp", "camp_tent", "camp_child" -> {   // before the leaders' tent, mother and child side by side
                BlockPos camp = w.camp(level);
                yield place.equals("camp") ? camp : StoryManager.World.surface(level, camp.getX() + (place.equals("camp_child") ? 1 : 0), camp.getZ() - 4);
            }
            case "field" -> {   // the Red Plain, east of the shelter: a plain, never a mountainside
                BlockPos known = w.spots.get(place);
                if (known != null) yield known;
                BlockPos camp = w.camp(level), flat = StoryManager.World.clearing(level, camp.getX() + 70, camp.getZ() + 10, 16, camp);
                yield flat == null ? spot(level, w, place, camp, 70, 10, StoryPlaces::redPlain) : spot(level, w, place, flat, 0, 0, StoryPlaces::redPlain);
            }
            case "field_grave" -> spot(level, w, place, pos(player, "field"), -14, -12, StoryPlaces::massGrave);
            case "home" -> {   // the player's village (or the first one they walked to)
                ShinobiVillage v = PlayerNinjaProgressData.village(player);
                if (v == null) v = ShinobiVillage.fromKey(StoryManager.data(player).getString("Target"));
                if (v == null) v = ShinobiVillage.LEAF;
                ShinobiMapZones.Zone zone = StoryManager.zone(v);
                yield street(level, w, "heart_" + v.key(), zone.horizontalCenter().getX(), zone.horizontalCenter().getZ());
            }
            case "stalls", "stall_leaf", "stall_cloud", "stall_pot" -> {   // the soup sellers' stalls beside the crossroads (StoryTale "soup")
                int[] d = w.spots.containsKey("stalls") ? new int[2] : dry(level, w.crossroads);
                BlockPos at = spot(level, w, "stalls", w.crossroads, d[0], d[1], StoryPlaces::stalls);
                yield switch (place) {
                    case "stall_leaf" -> at.offset(-4, 0, 1);
                    case "stall_cloud" -> at.offset(4, 0, 1);
                    case "stall_pot" -> at.offset(5, 0, -2);
                    default -> at;
                };
            }
            case "camp_work" -> StoryManager.World.surface(level, w.camp(level).getX() + 7, w.camp(level).getZ() - 2);
            case "field_grave2", "field_grave3" -> {   // beside the first: a second mourner, the gravedigger
                BlockPos grave = pos(player, "field_grave");
                yield StoryManager.World.surface(level, grave.getX() + (place.endsWith("2") ? 3 : 1), grave.getZ() + (place.endsWith("2") ? 0 : 3));
            }
            case "mine_clue1" -> spot(level, w, place, w.camp(level), -11, -13, (l, at) -> set(l, at, Blocks.BARREL.defaultBlockState()));   // the empty bread barrel
            case "mine_clue2" -> spot(level, w, place, w.camp(level), -21, -5, (l, at) -> set(l, at, Blocks.LANTERN.defaultBlockState()));   // dropped on the path
            case "mine_clue3" -> spot(level, w, place, w.camp(level), -29, 5, StoryPlaces::trackEnd);
            case "mine_den" -> spot(level, w, place, w.camp(level), -40, 12, StoryPlaces::mineDen);   // the old gallery (StoryTale "deserter")
            case "vigil" -> spot(level, w, place, pos(player, "field"), 2, -1, StoryPlaces::vigil);   // the interlude: forty-two posts beside the mound
            case "vigil_camp" -> spot(level, w, place, pos(player, "field"), 38, 4, StoryPlaces::peddlerTent);
            case "vigil_l1" -> post(level, pos(player, "vigil"), 5);
            case "vigil_l2" -> post(level, pos(player, "vigil"), 23);
            case "vigil_l3" -> post(level, pos(player, "vigil"), 17);
            case "field_rel1" -> spot(level, w, place, pos(player, "field"), 9, -13, (l, at) -> set(l, at, Blocks.CHEST.defaultBlockState()));   // what the dead carried (StoryTale "mothers")
            case "field_rel2" -> spot(level, w, place, pos(player, "field"), 15, 6, (l, at) -> set(l, at, Blocks.DECORATED_POT.defaultBlockState()));
            case "field_rel3" -> spot(level, w, place, pos(player, "field"), -6, 14, (l, at) -> set(l, at, Blocks.BARREL.defaultBlockState()));
            case "field_boy" -> spot(level, w, place, pos(player, "field_grave"), 9, 0, StoryPlaces::boyGrave);
            case "summit" -> {   // the White Road's summit: the seat at the head of the table
                BlockPos seat = w.spots.get(place);
                if (seat == null && w.crossroads != null) {
                    seat = summitTable(level, StoryManager.World.surface(level, w.crossroads.getX(), w.crossroads.getZ()));
                    w.spots.put(place, seat);
                    w.setDirty();
                }
                yield seat;
            }
            case "rec" -> {   // where the recruit being sought was last seen (StoryRecruits.start)
                CompoundTag data = StoryManager.data(player);
                yield data.contains(StoryRecruits.AT) ? BlockPos.of(data.getLong(StoryRecruits.AT)) : null;
            }
            case "chase" -> {   // where the watcher was last seen: set when the chase begins
                CompoundTag data = StoryManager.data(player);
                yield data.contains("Chase") ? BlockPos.of(data.getLong("Chase")) : null;
            }
            default -> {
                int[] stand = VIGIL.get(place);
                if (stand != null) {
                    BlockPos vigil = pos(player, "vigil");
                    yield StoryManager.World.surface(level, vigil.getX() + stand[0], vigil.getZ() + stand[1]);
                }
                if (place.startsWith("vil_") && place.length() > 6) {   // vil_<village>_<n>: a spot in that village (the White Road's tasks)
                    String[] vp = place.split("_");
                    ShinobiMapZones.Zone zone = StoryManager.zone(ShinobiVillage.fromKey(vp[1]));
                    if (zone == null) yield null;
                    int n = vp.length > 2 ? Integer.parseInt(vp[2]) : 0;
                    double a = n * 2.1D;
                    BlockPos at = street(level, w, place, zone.horizontalCenter().getX() + (int) (Math.cos(a) * (10 + n * 6)),
                            zone.horizontalCenter().getZ() + (int) (Math.sin(a) * (10 + n * 6)));
                    if (place.equals("vil_sand_1") && w.places.add("sand_well")) {   // the task "sand_well" is kept beside it
                        well(level, at);
                        w.setDirty();
                    }
                    yield at;
                }
                yield null;
            }
        };
    }

    /** A few steps before the player, on the floor the player stands on and in plain sight (never the roof or tree overhead). */
    static BlockPos before(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (int turn : new int[]{0, 30, -30, 60, -60, 90, -90, 135, -135, 180}) {
            double yaw = Math.toRadians(player.getYRot() + turn);
            for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3}) {
                BlockPos at = BlockPos.containing(player.getX() - Math.sin(yaw) * 3, player.getY() + dy, player.getZ() + Math.cos(yaw) * 3);
                if (level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()
                        || !level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                        || !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) continue;
                if (level.clip(new net.minecraft.world.level.ClipContext(player.getEyePosition(), net.minecraft.world.phys.Vec3.atCenterOf(at.above()),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getType()
                        == net.minecraft.world.phys.HitResult.Type.MISS) return at;
            }
        }
        return player.blockPosition();
    }

    /** The street nearest to a point in a village: low, flat and dry, never a roof. Found once. */
    static BlockPos street(ServerLevel level, StoryManager.World w, String name, int cx, int cz) {
        BlockPos known = w.spots.get(name);
        if (known != null) return known;
        int reach = 48, size = reach * 2 + 7;   // the Mist's centre is one huge building
        int[][] height = new int[size][size];
        for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) height[x][z] = StoryManager.World.surface(level, cx + x - size / 2, cz + z - size / 2).getY();
        BlockPos best = StoryManager.World.surface(level, cx, cz);
        double bestScore = Double.MAX_VALUE;
        for (int x = 3; x < size - 3; x++) for (int z = 3; z < size - 3; z++) {
            int y = height[x][z];
            double score = y * 3 + Math.hypot(x - size / 2, z - size / 2);   // a roof is worse than a walk
            if (score >= bestScore) continue;
            boolean flat = true;
            for (int dx = -3; flat && dx <= 3; dx++) for (int dz = -3; flat && dz <= 3; dz++) {
                flat = Math.abs(height[x + dx][z + dz] - y) <= 1
                        && level.getFluidState(new BlockPos(cx + x + dx - size / 2, height[x + dx][z + dz] - 1, cz + z + dz - size / 2)).isEmpty();
            }
            if (!flat) continue;
            bestScore = score;
            best = new BlockPos(cx + x - size / 2, y, cz + z - size / 2);
        }
        w.spots.put(name, best);
        w.setDirty();
        return best;
    }

    /** A spot at an offset from a shrine, on the ground, outside the walls; built once with its builder. */
    private static BlockPos spot(ServerLevel level, StoryManager.World w, String name, BlockPos base, int dx, int dz,
                                 java.util.function.BiConsumer<ServerLevel, BlockPos> builder) {
        BlockPos known = w.spots.get(name);
        if (known != null) return known;
        BlockPos at = StoryManager.World.surface(level, base.getX() + dx, base.getZ() + dz);
        for (int r = 1; r < 8 && (ShinobiMapZones.at(at) != null || !level.getFluidState(at.below()).isEmpty()) && !name.endsWith("island"); r++) {
            at = StoryManager.World.surface(level, base.getX() + dx + r * 3, base.getZ() + dz - r * 2);
        }
        if (builder != null) builder.accept(level, at);
        w.spots.put(name, at);
        w.setDirty();
        return at;
    }

    /** The nearest offset with room for the stalls on dry, level ground (the crossroads lie by the shore). */
    private static int[] dry(ServerLevel level, BlockPos base) {
        for (int r = 12; r <= 60; r += 4) for (int i = 0; i < 16; i++) {
            int dx = (int) Math.round(Math.cos(i * Math.PI / 8) * r), dz = (int) Math.round(Math.sin(i * Math.PI / 8) * r);
            BlockPos at = StoryManager.World.surface(level, base.getX() + dx, base.getZ() + dz);
            boolean fits = ShinobiMapZones.at(at) == null;
            for (int x = -7; x <= 7 && fits; x += 7) for (int z = -4; z <= 6 && fits; z += 5) {
                BlockPos p = StoryManager.World.surface(level, at.getX() + x, at.getZ() + z);
                fits = Math.abs(p.getY() - at.getY()) <= 1 && level.getFluidState(p.below()).isEmpty() && level.getFluidState(p).isEmpty();
            }
            if (fits) return new int[]{dx, dz};
        }
        return new int[]{13, -5};
    }

    /** Before a goal begins, its places exist (and the chase gets its spot). */
    static void prepare(ServerPlayer player, String goal) {
        String[] a = goal.split("\\|", -1);
        if (a[0].equals("touchall")) for (int i = 1; i <= Integer.parseInt(a[2]); i++) pos(player, a[1] + i);
        else if (a.length > 1 && !a[1].isEmpty()) pos(player, switch (a[0]) {
            case "escort", "day", "lead" -> a[2];
            default -> a[1];
        });
    }

    /** The test's and the time-skip's way of moving: to a place, facing on. */
    static void teleport(ServerPlayer player, String place) {
        BlockPos at = pos(player, place);
        ServerLevel level = level(player, place);
        if (at == null || level == null) return;
        if (place.startsWith("y_")) StoryManager.data(player).putString("YankiAt", place);
        level.getChunk(at.getX() >> 4, at.getZ() >> 4);
        while (at.getY() < level.getMaxBuildHeight() - 2 && (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                || !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty())) at = at.above();   // never inside the ground
        player.teleportTo(level, at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, player.getYRot(), 5.0F);
    }

    /** Yankı ends in mist: walk too far from the memory being lived and the mist turns you back. */
    static void fog(ServerPlayer player) {
        String at = StoryManager.data(player).getString("YankiAt");
        BlockPos center = at.isEmpty() ? null : pos(player, at);
        if (center == null) return;
        double dx = player.getX() - center.getX(), dz = player.getZ() - center.getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < 90) return;
        double k = 80 / d;
        player.teleportTo(center.getX() + dx * k, center.getY() + 1, center.getZ() + dz * k);
        player.displayClientMessage(ModText.text("story.y.fog").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
    }

    // ---------------------------------------------------------------- small builders in the shinobi world

    private static void set(ServerLevel l, BlockPos at, BlockState s) {
        l.setBlock(at, s, 2);
    }

    private static void box(ServerLevel l, BlockPos o, int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) set(l, o.offset(x, y, z), s);
    }

    /** A walled box: floor, walls and roof of one block, air inside. */
    private static void room(ServerLevel l, BlockPos o, int x1, int z1, int x2, int z2, int h, BlockState wall, BlockState floor) {
        box(l, o, x1, -1, z1, x2, -1, z2, floor);
        box(l, o, x1, 0, z1, x2, h, z2, wall);
        box(l, o, x1 + 1, 0, z1 + 1, x2 - 1, h - 1, z2 - 1, Blocks.AIR.defaultBlockState());
    }

    private static BlockState facing(BlockState s, Direction d) {
        return s.hasProperty(HorizontalDirectionalBlock.FACING) ? s.setValue(HorizontalDirectionalBlock.FACING, d) : s;
    }

    private static BlockPos nightCamp(ServerLevel l, StoryManager.World w, String name, ShinobiMapZones.Zone zone, BlockPos from) {
        BlockPos known = w.spots.get(name);
        if (known != null) return known;
        Direction edge = nearestEdge(zone, from);
        int x = Math.max(zone.minX(), Math.min(zone.maxX(), from.getX()));
        int z = Math.max(zone.minZ(), Math.min(zone.maxZ(), from.getZ()));
        if (edge == Direction.WEST) x = zone.minX();
        if (edge == Direction.EAST) x = zone.maxX();
        if (edge == Direction.NORTH) z = zone.minZ();
        if (edge == Direction.SOUTH) z = zone.maxZ();
        BlockPos border = new BlockPos(x, 0, z);
        for (int r = 0; r <= 16; r++) for (int along = -r; along <= r; along++) {
            BlockPos near = border.relative(edge, 8 + (r - Math.abs(along)) * 4).relative(edge.getClockWise(), along * 4);
            BlockPos at = campGround(l, near);
            if (at == null) continue;
            buildNightCamp(l, at);
            w.spots.put(name, at);
            w.setDirty();
            return at;
        }
        return null;
    }

    private static Direction nearestEdge(ShinobiMapZones.Zone zone, BlockPos at) {
        int[] distances = {Math.abs(at.getX() - zone.minX()), Math.abs(at.getX() - zone.maxX()),
                Math.abs(at.getZ() - zone.minZ()), Math.abs(at.getZ() - zone.maxZ())};
        Direction[] edges = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};
        int best = 0;
        for (int i = 1; i < edges.length; i++) if (distances[i] < distances[best]) best = i;
        return edges[best];
    }

    private static BlockPos campGround(ServerLevel l, BlockPos near) {
        int low = l.getMaxBuildHeight(), high = l.getMinBuildHeight();
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            BlockPos at = outdoorGround(l, near.getX() + x, near.getZ() + z);
            if (at == null) return null;
            low = Math.min(low, at.getY());
            high = Math.max(high, at.getY());
            if (high - low > 1) return null;
            for (int y = 0; y <= 4; y++) if (!clearable(l.getBlockState(at.above(y)))) return null;
        }
        return new BlockPos(near.getX(), high, near.getZ());
    }

    private static void buildNightCamp(ServerLevel l, BlockPos at) {
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            BlockPos floor = at.offset(x, -1, z);
            if (clearable(l.getBlockState(floor))) set(l, floor, Blocks.COARSE_DIRT.defaultBlockState());
            clearPlants(l, floor.above(), 4);
        }
        box(l, at, -2, -1, -3, 2, -1, -1, Blocks.SPRUCE_PLANKS.defaultBlockState());
        for (int x = -2; x <= 2; x++) {
            int roof = 3 - Math.abs(x);
            box(l, at, x, roof, -3, x, roof, -1, Blocks.GRAY_WOOL.defaultBlockState());
            box(l, at, x, 0, -3, x, roof - 1, -3, Blocks.GRAY_WOOL.defaultBlockState());
        }
        box(l, at, -2, 0, -2, -2, 0, -1, Blocks.SPRUCE_PLANKS.defaultBlockState());
        box(l, at, 2, 0, -2, 2, 0, -1, Blocks.SPRUCE_PLANKS.defaultBlockState());
        set(l, at.offset(0, 0, -2), Blocks.BROWN_CARPET.defaultBlockState());
        set(l, at.offset(-2, 0, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));   // a spent fire gives off no smoke
        set(l, at.offset(2, 0, 2), Blocks.SPRUCE_LOG.defaultBlockState()
                .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
    }

    private static BlockPos outdoorGround(ServerLevel l, int x, int z) {
        BlockPos column = new BlockPos(x, 0, z);
        if (ShinobiMapZones.at(column) != null) return null;
        BlockPos at = StoryManager.World.surface(l, x, z), floor = at.below();
        BlockState state = l.getBlockState(floor);
        return state.isFaceSturdy(l, floor, Direction.UP) && !state.is(Blocks.BEDROCK) && !state.is(BlockTags.LOGS)
                && state.getFluidState().isEmpty() && l.getFluidState(at).isEmpty() ? at : null;
    }

    private static boolean clearable(BlockState state) {
        return state.getFluidState().isEmpty() && (state.canBeReplaced() || state.is(BlockTags.LEAVES));
    }

    private static void clearPlants(ServerLevel l, BlockPos at, int height) {
        for (int y = 0; y < height; y++) {
            BlockPos p = at.above(y);
            BlockState state = l.getBlockState(p);
            if (!state.isAir() && clearable(state)) set(l, p, Blocks.AIR.defaultBlockState());
        }
    }

    // Keep the shrine and the four stones at its foot out of the construction.
    static BlockPos graveyardGround(ServerLevel l, BlockPos grave, int x, int z) {
        if (Math.abs(grave.getX() - x) + Math.abs(grave.getZ() - z) <= 1) return null;
        return outdoorGround(l, x, z);
    }

    private static void leafGraveyard(ServerLevel l, BlockPos grave) {
        Direction front = nearestEdge(ShinobiMapZones.Zone.KONOHA, grave).getOpposite();
        BlockPos[][] ground = new BlockPos[21][21];
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            BlockPos column = grave.relative(front, z).relative(front.getClockWise(), x);
            BlockPos at = graveyardGround(l, grave, column.getX(), column.getZ());
            ground[x + 10][z + 10] = at;
            if (at == null) continue;
            clearPlants(l, at, 5);
            if (Math.abs(x) <= 1 && z >= 2) {
                set(l, at.below(), Blocks.GRAVEL.defaultBlockState());
            }
            if (Math.abs(x) == 10 || Math.abs(z) == 10) {
                BlockState wall = (Math.floorMod(x + z, 4) == 0 ? Blocks.MOSSY_COBBLESTONE_WALL : Blocks.COBBLESTONE_WALL).defaultBlockState();
                set(l, at, x == 0 && z == 10 ? facing(Blocks.DARK_OAK_FENCE_GATE.defaultBlockState(), front) : wall);
            }
        }
        for (int x : new int[]{-7, -4, 4, 7}) for (int z = -7; z <= 5; z += 3) {
            BlockPos head = ground[x + 10][z + 10];
            if (head == null) continue;
            int wear = Math.floorMod(x + z, 4);
            Block stone = switch (wear) {
                case 0 -> Blocks.MOSSY_STONE_BRICK_WALL;
                case 1 -> Blocks.CRACKED_STONE_BRICKS;
                default -> Blocks.STONE_BRICK_WALL;
            };
            set(l, head, stone.defaultBlockState());
            if (wear == 1) set(l, head.above(), Blocks.STONE_BRICK_SLAB.defaultBlockState());
            for (int foot = 1; foot <= 2; foot++) {
                BlockPos mound = ground[x + 10][z + foot + 10];
                if (mound == null) continue;
                set(l, mound, Blocks.COARSE_DIRT.defaultBlockState());
                if (wear == 0 && foot == 2) set(l, mound.above(), Blocks.POPPY.defaultBlockState());
            }
        }
        for (int[] post : new int[][]{{-2, 8}, {2, 8}, {-2, -4}}) {
            BlockPos at = ground[post[0] + 10][post[1] + 10];
            if (at == null) continue;
            set(l, at, Blocks.DARK_OAK_FENCE.defaultBlockState());
            set(l, at.above(), Blocks.DARK_OAK_FENCE.defaultBlockState());
            set(l, at.above(2), Blocks.LANTERN.defaultBlockState());
        }
        for (int x = 4; x <= 6; x++) {
            BlockPos at = ground[x + 10][18];
            if (at != null) set(l, at, facing(Blocks.DARK_OAK_STAIRS.defaultBlockState(), front.getOpposite()));
        }
        graveyardTree(l, ground, -6);
        graveyardTree(l, ground, 6);
        for (int x = 0; x < 21; x++) for (int z = 0; z < 21; z++) {
            if (x != 0 && x != 20 && z != 0 && z != 20) continue;
            BlockPos at = ground[x][z];
            if (at != null) set(l, at, Block.updateFromNeighbourShapes(l.getBlockState(at), l, at));
        }
    }

    private static void graveyardTree(ServerLevel l, BlockPos[][] ground, int x) {
        BlockPos trunk = ground[x + 10][2];
        if (trunk == null) return;
        for (int y = 0; y <= 3; y++) set(l, trunk.above(y), Blocks.DARK_OAK_LOG.defaultBlockState());
        BlockState leaves = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            BlockPos column = ground[x + dx + 10][2 + dz];
            if (column == null || Math.abs(dx) + Math.abs(dz) > 3) continue;
            for (int y = 3; y <= 4; y++) {
                BlockPos at = new BlockPos(column.getX(), trunk.getY() + y, column.getZ());
                if (at.getY() >= column.getY() && l.isEmptyBlock(at)) set(l, at, leaves);
            }
        }
    }

    private static void digSite(ServerLevel l, BlockPos at) {
        set(l, at.below(), Blocks.SUSPICIOUS_SAND.defaultBlockState());
        set(l, at, Blocks.DEAD_BUSH.defaultBlockState());
        set(l, at.offset(1, -1, 0), Blocks.COARSE_DIRT.defaultBlockState());
        set(l, at.offset(-1, -1, 1), Blocks.COARSE_DIRT.defaultBlockState());
    }

    private static void dock(ServerLevel l, BlockPos at) {
        box(l, at, -1, -1, -1, 1, -1, 1, Blocks.SPRUCE_PLANKS.defaultBlockState());
        set(l, at.offset(-1, 0, -1), Blocks.SPRUCE_FENCE.defaultBlockState());
        set(l, at.offset(-1, 1, -1), Blocks.LANTERN.defaultBlockState());
        set(l, at.offset(1, 0, 1), Blocks.BARREL.defaultBlockState());
    }

    /** The Sand's old well, on the evenest ground a few steps from a spot: a ring of stone, a pulley under a roof, water jars. */
    private static void well(ServerLevel l, BlockPos near) {
        BlockPos best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int r = 4; r <= 8; r++) for (int i = 0; i < 12; i++) {
            BlockPos c = StoryManager.World.surface(l, near.getX() + (int) Math.round(Math.cos(i * Math.PI / 6) * r), near.getZ() + (int) Math.round(Math.sin(i * Math.PI / 6) * r));
            int low = c.getY(), high = c.getY();
            for (int dx = -1; dx <= 2; dx++) for (int dz = -1; dz <= 1; dz++) {
                int y = StoryManager.World.surface(l, c.getX() + dx, c.getZ() + dz).getY();
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
            int score = (high - low) * 4 + Math.abs(high - near.getY());
            if (score < bestScore) {
                bestScore = score;
                best = c.atY(high);
            }
        }
        for (int dx = -1; dx <= 2; dx++) for (int dz = -1; dz <= 1; dz++) {
            for (int dy = 1; dy <= 8 && l.getBlockState(best.offset(dx, -dy, dz)).canBeReplaced(); dy++) set(l, best.offset(dx, -dy, dz), Blocks.SANDSTONE.defaultBlockState());
        }
        box(l, best, -1, 0, -1, 1, 0, 1, Blocks.STONE_BRICKS.defaultBlockState());
        set(l, best, Blocks.WATER.defaultBlockState());
        for (int dx = -1; dx <= 1; dx += 2) box(l, best, dx, 1, 0, dx, 2, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        box(l, best, -1, 3, -1, 1, 3, 1, Blocks.SPRUCE_SLAB.defaultBlockState());
        set(l, best.above(2), Blocks.GRINDSTONE.defaultBlockState().setValue(net.minecraft.world.level.block.GrindstoneBlock.FACE,
                net.minecraft.world.level.block.state.properties.AttachFace.CEILING));   // the pulley
        set(l, best.above(), Blocks.CHAIN.defaultBlockState());
        set(l, best.offset(2, 0, 0), Blocks.DECORATED_POT.defaultBlockState());   // the Stone's two water jars
        set(l, best.offset(2, 0, 1), Blocks.DECORATED_POT.defaultBlockState());
    }

    private static void recordHut(ServerLevel l, BlockPos at) {
        room(l, at, -3, -3, 3, 3, 4, Blocks.STONE_BRICKS.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState());
        box(l, at, 0, 0, 3, 0, 1, 3, Blocks.AIR.defaultBlockState());
        set(l, at, facing(Blocks.LECTERN.defaultBlockState(), Direction.SOUTH));
        set(l, at.offset(-2, 0, -2), Blocks.BOOKSHELF.defaultBlockState());
        set(l, at.offset(2, 0, -2), Blocks.BOOKSHELF.defaultBlockState());
        set(l, at.offset(0, 3, 0), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    /** The Red Plain (chapter 3): torn earth, rusted blades stuck in it, a half-buried banner; one block high at most. */
    private static void redPlain(ServerLevel l, BlockPos at) {
        for (int i = 0; i < 40; i++) {
            int dx = Math.floorMod(i * 37, 25) - 12, dz = Math.floorMod(i * 53, 25) - 12;
            BlockPos p = StoryManager.World.surface(l, at.getX() + dx, at.getZ() + dz);
            if (!l.getFluidState(p.below()).isEmpty()) continue;
            set(l, p.below(), i % 3 == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.PODZOL.defaultBlockState());
            if (i % 5 == 0) set(l, p, Blocks.IRON_BARS.defaultBlockState());   // a sword left standing
            else if (i % 7 == 0) set(l, p, Blocks.SKELETON_SKULL.defaultBlockState());
            else if (i % 4 == 0) set(l, p, Blocks.DEAD_BUSH.defaultBlockState());
        }
        set(l, at, Blocks.RED_BANNER.defaultBlockState());
    }

    /** Where people stand before the forty-two posts, from the "vigil" spot (the posts begin two blocks north of it). */
    private static final java.util.Map<String, int[]> VIGIL = java.util.Map.ofEntries(
            java.util.Map.entry("vigil_1", new int[]{-5, 3}), java.util.Map.entry("vigil_2", new int[]{0, 6}), java.util.Map.entry("vigil_3", new int[]{6, 3}),
            java.util.Map.entry("vigil_w1", new int[]{-9, 7}), java.util.Map.entry("vigil_w2", new int[]{-4, 9}), java.util.Map.entry("vigil_w3", new int[]{4, 9}),
            java.util.Map.entry("vigil_w4", new int[]{9, 7}), java.util.Map.entry("vigil_w5", new int[]{11, 3}),
            java.util.Map.entry("vigil_emi", new int[]{-9, 1}), java.util.Map.entry("vigil_nanami", new int[]{-8, 1}), java.util.Map.entry("vigil_shiro", new int[]{-10, -1}),
            java.util.Map.entry("vigil_kenji", new int[]{2, 0}), java.util.Map.entry("vigil_kenta", new int[]{4, 0}), java.util.Map.entry("vigil_far", new int[]{0, -17}));

    /** The ground of post n (1-42 in six rows of seven, 43 apart), whether or not the post stands. */
    private static BlockPos post(ServerLevel l, BlockPos vigil, int n) {
        int i = n - 1, dx = n > 42 ? -9 : -6 + 2 * (i % 7), dz = n > 42 ? -5 : -2 - 2 * (i / 7);
        BlockPos p = StoryManager.World.surface(l, vigil.getX() + dx, vigil.getZ() + dz);
        while (l.getBlockState(p.below()).is(Blocks.OAK_FENCE) || l.getBlockState(p.below()).is(Blocks.LANTERN)) p = p.below();
        return p;
    }

    private static void vigil(ServerLevel l, BlockPos at) {
        for (int dx = -10; dx <= 7; dx++) for (int dz = -13; dz <= 6; dz++) {   // the plain's litter is cleared away for the night
            BlockPos p = StoryManager.World.surface(l, at.getX() + dx, at.getZ() + dz);
            for (BlockPos q : new BlockPos[]{p, p.below()}) {
                BlockState s = l.getBlockState(q);
                if (s.is(Blocks.IRON_BARS) || s.is(Blocks.SKELETON_SKULL) || s.is(Blocks.DEAD_BUSH)) set(l, q, Blocks.AIR.defaultBlockState());
            }
        }
        for (int n = 1; n <= 43; n++) set(l, post(l, at, n), Blocks.OAK_FENCE.defaultBlockState());
    }

    static void light(ServerLevel l, BlockPos post) {
        l.setBlock(post, Blocks.OAK_FENCE.defaultBlockState(), 3);
        l.setBlock(post.above(), Blocks.LANTERN.defaultBlockState(), 3);
    }

    static void lanterns(ServerPlayer player, int count) {
        BlockPos vigil = pos(player, "vigil");
        ServerLevel level = level(player, "vigil");
        if (vigil == null || level == null) return;
        for (int n = 1; n <= count; n++) light(level, post(level, vigil, n));
    }

    /** Renzo's tent: brown cloth over a ridge, open to the south, where he keeps his goods and his three children sleep. */
    private static void peddlerTent(ServerLevel l, BlockPos c) {
        for (int dx = -5; dx <= 5; dx++) for (int dz = -8; dz <= 2; dz++) {
            for (int dy = 0; dy <= 6; dy++) if (!l.getBlockState(c.offset(dx, dy, dz)).isAir()) set(l, c.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
            set(l, c.offset(dx, -1, dz), Blocks.COARSE_DIRT.defaultBlockState());
            for (int dy = 2; dy <= 8 && l.getBlockState(c.offset(dx, -dy, dz)).canBeReplaced(); dy++) set(l, c.offset(dx, -dy, dz), Blocks.DIRT.defaultBlockState());
        }
        for (int dz = -7; dz <= -3; dz++) for (int dx = -4; dx <= 4; dx++) {
            int top = 4 - Math.abs(dx);
            set(l, c.offset(dx, top, dz), (dx == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.BROWN_WOOL).defaultBlockState());
            if (dz == -7) for (int dy = 0; dy < top; dy++) set(l, c.offset(dx, dy, dz), Blocks.BROWN_WOOL.defaultBlockState());
        }
        box(l, c, 0, 0, -3, 0, 3, -3, Blocks.SPRUCE_FENCE.defaultBlockState());
        for (int dx = -2; dx <= 0; dx++) set(l, c.offset(dx, 0, -6), Blocks.HAY_BLOCK.defaultBlockState());
        set(l, c.offset(2, 0, -6), Blocks.BARREL.defaultBlockState());
        set(l, c.offset(1, 0, -6), Blocks.CHEST.defaultBlockState());
        set(l, c.offset(3, 0, -1), Blocks.CAMPFIRE.defaultBlockState());
    }

    /** Where the five Kage sit, from the seat at the head: three on one side of the table, two on the other. */
    static final int[][] SUMMIT_SEATS = {{4, -2}, {6, -2}, {8, -2}, {5, 2}, {7, 2}};

    /** The summit's table on a paved floor (the crossroads lie by the shore, so it also stands over water); the seat at its head. */
    private static BlockPos summitTable(ServerLevel l, BlockPos c) {
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) {
            if (dx * dx + dz * dz > 81) continue;
            for (int dy = 0; dy <= 6; dy++) if (!l.getBlockState(c.offset(dx, dy, dz)).isAir()) set(l, c.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
            set(l, c.offset(dx, -1, dz), (dx * dx + dz * dz > 64 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState());
            for (int dy = 2; dy <= 12 && l.getBlockState(c.offset(dx, -dy, dz)).canBeReplaced(); dy++) set(l, c.offset(dx, -dy, dz), Blocks.STONE_BRICKS.defaultBlockState());
        }
        BlockState chair = Blocks.DARK_OAK_STAIRS.defaultBlockState();
        for (int dx = -4; dx <= 4; dx++) set(l, c.offset(dx, 0, 0), Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
        for (int dx = -4; dx <= 4; dx += 2) set(l, c.offset(dx, 1, 0), Blocks.WHITE_CARPET.defaultBlockState());   // the five documents
        for (int[] s : SUMMIT_SEATS) set(l, c.offset(s[0] - 6, 0, s[1] * 3 / 2), chair.setValue(net.minecraft.world.level.block.StairBlock.FACING, s[1] < 0 ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.SOUTH));
        for (int[] p : new int[][]{{-6, -5}, {-6, 5}, {6, -5}, {6, 5}}) {
            box(l, c, p[0], 0, p[1], p[0], 1, p[1], Blocks.DARK_OAK_FENCE.defaultBlockState());
            set(l, c.offset(p[0], 2, p[1]), Blocks.LANTERN.defaultBlockState());
        }
        return c.offset(-6, 0, 0);
    }

    /** A dead fire, a stone to sit on, and a rock face scored all over: someone waited here a long time. */
    private static void watchersCamp(ServerLevel l, BlockPos c) {
        set(l, c, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
        for (int[] o : new int[][]{{1, 0}, {-1, 1}, {0, -1}}) set(l, StoryManager.World.surface(l, c.getX() + o[0], c.getZ() + o[1]).below(), Blocks.GRAVEL.defaultBlockState());
        set(l, StoryManager.World.surface(l, c.getX() - 1, c.getZ() + 2), Blocks.STONE_SLAB.defaultBlockState());
        for (int dx = 2; dx <= 3; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos p = StoryManager.World.surface(l, c.getX() + dx, c.getZ() + dz);
            for (int dy = 0; dy <= (dz == 0 ? 2 : 1); dy++) set(l, p.above(dy), dx == 2 && dy < 2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.STONE.defaultBlockState());
        }
    }

    /** The mass grave at the plain's edge: a long mound of fresh earth, a row of plain stakes, the digger's shovel. */
    private static void massGrave(ServerLevel l, BlockPos at) {
        for (int dx = -5; dx <= 5; dx++) for (int dz = -2; dz <= 2; dz++) {
            BlockPos p = StoryManager.World.surface(l, at.getX() + dx, at.getZ() + dz);
            set(l, p.below(), Blocks.COARSE_DIRT.defaultBlockState());
            if (Math.abs(dz) <= 1 && Math.abs(dx) <= 4) set(l, p, Blocks.ROOTED_DIRT.defaultBlockState());
        }
        for (int dx = -4; dx <= 4; dx += 2) set(l, StoryManager.World.surface(l, at.getX() + dx, at.getZ() - 4), Blocks.OAK_FENCE.defaultBlockState());
    }

    /** Two soup stalls facing the road and one bench between them, on ground levelled to the spot. */
    private static void stalls(ServerLevel l, BlockPos c) {
        for (int dx = -7; dx <= 7; dx++) for (int dz = -4; dz <= 4; dz++) {
            for (int dy = 0; dy <= 5; dy++) if (!l.getBlockState(c.offset(dx, dy, dz)).isAir()) set(l, c.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
            set(l, c.offset(dx, -1, dz), (Math.floorMod(dx * 7 + dz * 3, 5) == 0 ? Blocks.GRAVEL : Blocks.DIRT_PATH).defaultBlockState());
            for (int dy = 2; dy <= 8 && l.getBlockState(c.offset(dx, -dy, dz)).canBeReplaced(); dy++) set(l, c.offset(dx, -dy, dz), Blocks.DIRT.defaultBlockState());
        }
        for (int side : new int[]{-1, 1}) {   // the Leaf's under green cloth, the Cloud's under yellow
            int x = side * 4;
            BlockState cloth = (side < 0 ? Blocks.GREEN_WOOL : Blocks.YELLOW_WOOL).defaultBlockState();
            for (int dx : new int[]{-2, 2}) for (int dz : new int[]{-3, 0}) box(l, c, x + dx, 0, dz, x + dx, 2, dz, Blocks.SPRUCE_FENCE.defaultBlockState());
            for (int dx = -2; dx <= 2; dx++) for (int dz = -3; dz <= 0; dz++) set(l, c.offset(x + dx, 3, dz), Math.floorMod(dx, 2) == 0 ? cloth : Blocks.WHITE_WOOL.defaultBlockState());
            box(l, c, x - 1, 0, 0, x + 1, 0, 0, Blocks.SPRUCE_PLANKS.defaultBlockState());   // the counter
            set(l, c.offset(x + side, 0, -2), Blocks.CAULDRON.defaultBlockState());
            set(l, c.offset(x, 0, -2), Blocks.SMOKER.defaultBlockState());
            set(l, c.offset(x - side, 0, -2), Blocks.BARREL.defaultBlockState());
            set(l, c.offset(x, 2, -1), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
        box(l, c, -1, 0, 2, 1, 0, 2, Blocks.SPRUCE_SLAB.defaultBlockState());   // the one bench both share
    }

    /** Where the camp's old track ends: a few rails and a heap of ore. */
    private static void trackEnd(ServerLevel l, BlockPos at) {
        set(l, at, Blocks.IRON_ORE.defaultBlockState());
        for (int dx = 1; dx <= 3; dx++) {
            BlockPos p = StoryManager.World.surface(l, at.getX() + dx, at.getZ());
            if (p.getY() == at.getY() && l.getBlockState(p.below()).isSolid()) set(l, p, Blocks.RAIL.defaultBlockState().setValue(
                    net.minecraft.world.level.block.RailBlock.SHAPE, net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST));
        }
    }

    /** The mine's old gallery: a rough stone vault held up by oak, open to the south; someone sleeps in it. */
    private static void mineDen(ServerLevel l, BlockPos c) {
        for (int dx = -5; dx <= 5; dx++) for (int dz = -6; dz <= 4; dz++) {
            for (int dy = 0; dy <= 5; dy++) {
                boolean shell = dy <= 5 - Math.max(0, Math.abs(dx) - 2) && (Math.abs(dx) >= 4 || dz <= -5 || dy >= 4);
                boolean inside = Math.abs(dx) < 4 && dz > -5 && dy < 4;
                if (inside) set(l, c.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                else if (shell) set(l, c.offset(dx, dy, dz), (switch (Math.floorMod(dx * 31 + dy * 17 + dz * 7, 4)) {
                    case 0 -> Blocks.COBBLESTONE;
                    case 1 -> Blocks.MOSSY_COBBLESTONE;
                    default -> Blocks.STONE;
                }).defaultBlockState());
            }
            for (int dy = 1; dy <= 8 && (dy == 1 || l.getBlockState(c.offset(dx, -dy, dz)).canBeReplaced()); dy++) set(l, c.offset(dx, -dy, dz), Blocks.COBBLESTONE.defaultBlockState());
        }
        for (int dz : new int[]{-3, 0, 4}) {   // the props
            for (int dx : new int[]{-3, 3}) box(l, c, dx, 0, dz, dx, 2, dz, Blocks.OAK_LOG.defaultBlockState());
            box(l, c, -3, 3, dz, 3, 3, dz, Blocks.OAK_PLANKS.defaultBlockState());
        }
        set(l, c.offset(-2, 0, -4), Blocks.HAY_BLOCK.defaultBlockState());
        set(l, c.offset(-1, 0, -4), Blocks.HAY_BLOCK.defaultBlockState());
        set(l, c.offset(2, 0, -3), Blocks.CAMPFIRE.defaultBlockState());
        set(l, c.offset(2, 0, -4), Blocks.BARREL.defaultBlockState());
        set(l, c.offset(0, 2, 0), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    /** One grave taken out of the mound: a stone, flowers from both sides, a lantern. */
    private static void boyGrave(ServerLevel l, BlockPos at) {
        for (int dz = 0; dz <= 2; dz++) set(l, StoryManager.World.surface(l, at.getX(), at.getZ() + dz).below(), Blocks.COARSE_DIRT.defaultBlockState());
        set(l, at, Blocks.STONE_BRICK_WALL.defaultBlockState());
        set(l, at.above(), Blocks.LANTERN.defaultBlockState());
        for (int dx : new int[]{-1, 1}) {
            BlockPos p = StoryManager.World.surface(l, at.getX() + dx, at.getZ());
            if (l.getBlockState(p.below()).isSolid()) set(l, p, (dx < 0 ? Blocks.POTTED_POPPY : Blocks.POTTED_OXEYE_DAISY).defaultBlockState());
        }
    }

    /** Behind the stone the player woke on: a narrow way, then a small room with a broken mirror and a table. */
    /** Chapter 5: the player breaks the hidden room's things (1 the table, 2 the mirror, 3 the flowers); they stay broken. */
    static void smash(ServerPlayer player, int which) {
        BlockPos c = StoryManager.World.get(player.getServer()).cave;
        if (c == null || !sameLevel(player, "cave_room")) return;   // the cave stands in the shinobi world
        ServerLevel l = player.serverLevel();
        switch (which) {
            case 1 -> {   // thrown over: the board on the floor, the letters scattered beside it
                set(l, c.offset(2, 1, -10), Blocks.AIR.defaultBlockState());
                set(l, c.offset(2, 0, -10), Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
                set(l, c.offset(1, 0, -9), Blocks.SPRUCE_PRESSURE_PLATE.defaultBlockState());
            }
            case 2 -> {   // the mirror: only the dark frame's edge is left
                for (int x = -1; x <= 1; x++) for (int y = 1; y <= 2; y++) set(l, c.offset(x, y, -12), Blocks.AIR.defaultBlockState());
                set(l, c.offset(-1, 2, -12), Blocks.TINTED_GLASS.defaultBlockState());
            }
            default -> set(l, c.offset(3, 0, -10), Blocks.AIR.defaultBlockState());   // the flowers gone to dust, the pot with them
        }
    }

    private static void caveRoom(ServerLevel l, BlockPos c) {
        for (int x = -7; x <= 7; x++) for (int z = -15; z <= -5; z++) {   // a hill of rock over the room first
            int top = 6 - Math.max(0, Math.abs(x) - 4) - Math.max(0, -10 - z - 3);
            for (int y = -1; y <= top; y++) {
                if (l.getBlockState(c.offset(x, y, z)).isAir() || !l.getFluidState(c.offset(x, y, z)).isEmpty() || l.getBlockState(c.offset(x, y, z)).canBeReplaced()) {
                    set(l, c.offset(x, y, z), Math.floorMod(x * 7 + y * 3 + z, 4) == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState());
                }
            }
        }
        box(l, c, -1, 0, -7, 1, 2, -5, Blocks.AIR.defaultBlockState());
        room(l, c, -4, -13, 4, -7, 4, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState());
        box(l, c, -1, 0, -7, 1, 2, -7, Blocks.AIR.defaultBlockState());
        box(l, c, -1, 1, -12, 1, 2, -12, Blocks.TINTED_GLASS.defaultBlockState());   // the mirror, dark and cracked
        set(l, c.offset(0, 1, -12), Blocks.GLASS.defaultBlockState());
        set(l, c.offset(2, 0, -10), Blocks.SPRUCE_FENCE.defaultBlockState());   // the table: flowers, the kunai, the letter
        set(l, c.offset(2, 1, -10), Blocks.SPRUCE_PRESSURE_PLATE.defaultBlockState());
        set(l, c.offset(3, 0, -10), Blocks.POTTED_DEAD_BUSH.defaultBlockState());
        set(l, c.offset(-2, 3, -10), Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    // ---------------------------------------------------------------- Yankı: the past, built once

    /** The level a place's memory group was cleared to (each group's x is a multiple of 200). */
    static int ground(ServerLevel l, int x) {
        BlockPos known = StoryManager.World.get(l.getServer()).spots.get("y_level" + Math.round(x / 200.0F));
        return known == null ? 70 : known.getY();
    }

    /** One memory group, built the first time the story goes there (a clearing in the land, then its buildings). */
    private static void buildYanki(ServerLevel l, int group) {
        StoryManager.World w = StoryManager.World.get(l.getServer());
        if (group < 0 || group >= GROUPS.length || w.places.contains("yanki3_" + group)) return;   // "3": the 25 Nov canon rebuilds
        clearing(l, w, group, Long.MAX_VALUE);   // all that warm() has not levelled yet
        w.places.add("yanki3_" + group);
        w.setDirty();
        int y = ground(l, GROUPS[group][0]);
        switch (group) {
            case 0 -> home(l, new BlockPos(0, y, 0), false);
            case 1 -> office(l, new BlockPos(200, y, 0));
            case 2 -> {
                camp(l, new BlockPos(400, y, 0));
                valley(l, new BlockPos(400, y, 70));
            }
            case 3 -> graveyard(l, new BlockPos(600, y, 0));
            case 4 -> {
                mapRoom(l, new BlockPos(800, y, 0));
                tower(l, new BlockPos(800, y, 62));
            }
            case 5 -> bridge(l, new BlockPos(1000, y, 0));
            case 6 -> temple(l, new BlockPos(1200, y, 40));
            case 7 -> lab(l, new BlockPos(1400, y, 0));
            case 8 -> battlefield(l, new BlockPos(1600, y, 0));
            default -> {   // the lights' memories that Yankı has no place for
                workshop(l, new BlockPos(1800, y, -30));
                pier(l, new BlockPos(1800, y, 20));
                corridor(l, new BlockPos(1830, y, 0));
            }
        }
    }

    /**
     * Levels a round clearing to height y: flat in the middle, then easing back to the land's own height at the rim, so
     * the memory sits in its landscape instead of on a plate. Trees and water inside are cleared. Goes on where it
     * stopped; false when the time ran out first.
     */
    private static boolean clearing(ServerLevel l, StoryManager.World w, int group, long until) {
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        int cx = GROUPS[group][0], cz = GROUPS[group][1], r = GROUPS[group][2];
        if (!w.spots.containsKey("y_level" + group)) {
            w.spots.put("y_level" + group, new BlockPos(cx, Math.max(l.getSeaLevel() + 3, Math.min(l.getSeaLevel() + 24, StoryManager.World.surface(l, cx, cz).getY())), cz));
            w.setDirty();
        }
        int y = ground(l, cx);
        for (int x = cx - r + w.levelled.getOrDefault(group, 0); x <= cx + r; x++) {
            if (System.nanoTime() > until) return false;
            w.levelled.put(group, x - cx + r + 1);
            for (int z = cz - r; z <= cz + r; z++) {
                double t = Math.sqrt((double) (x - cx) * (x - cx) + (double) (z - cz) * (z - cz)) / r;
                if (t > 1) continue;
                l.getChunk(x >> 4, z >> 4);
                int natural = l.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, new BlockPos(x, 0, z)).getY() - 1;
                double k = t < 0.62 ? 0 : (t - 0.62) / 0.38;
                k = k * k * (3 - 2 * k);
                int target = (int) Math.round(y - 1 + (natural - (y - 1)) * k);
                for (int h = target + 1; h <= Math.max(natural, target) + 18; h++) set(l, new BlockPos(x, h, z), air);
                for (int h = Math.min(natural, target) - 2; h < target; h++) set(l, new BlockPos(x, h, z), dirt);
                set(l, new BlockPos(x, target, z), grass);
            }
        }
        return true;
    }

    /** In the order the story goes there: the lights' memories (chapter 2) before the interlude's. */
    private static final int[] WARM_ORDER = {3, 5, 9, 0, 1, 2, 4, 6, 7, 8};
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> WARM = net.minecraft.server.level.TicketType.create(
            "nsn_yanki", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void warm(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END && event.getServer().getPlayerList().getPlayers().stream().anyMatch(
                p -> StoryManager.mode(p) == StoryManager.STORY && StoryManager.data(p).getString("Ended").isEmpty())) warm(event.getServer());
    }

    /** Yankı readied while the player is still elsewhere, one memory at a time: its land generated off the server thread, levelled a few ms a tick. Built all at once it froze the game up to 20 s. */
    static void warm(net.minecraft.server.MinecraftServer server) {
        ServerLevel l = server.getLevel(YANKI);
        if (l == null) return;
        StoryManager.World w = StoryManager.World.get(server);
        for (int group : WARM_ORDER) {
            if (w.places.contains("yanki3_" + group)) continue;
            int[] g = GROUPS[group];
            net.minecraft.world.level.ChunkPos middle = new net.minecraft.world.level.ChunkPos(new BlockPos(g[0], 0, g[1]));
            int reach = g[2] / 16 + 2;
            l.getChunkSource().addRegionTicket(WARM, middle, reach, middle);
            for (int x = g[0] - g[2] >> 4; x <= g[0] + g[2] >> 4; x++) for (int z = g[1] - g[2] >> 4; z <= g[1] + g[2] >> 4; z++) {
                if (l.getChunkSource().getChunkNow(x, z) == null) return;
            }
            if (!clearing(l, w, group, System.nanoTime() + 8_000_000L)) return;
            buildYanki(l, group);
            l.getChunkSource().removeRegionTicket(WARM, middle, reach, middle);
            return;
        }
    }

    /** The house by the river: or, the night it was found empty, its door broken and three things left behind. */
    static void home(ServerLevel l, BlockPos o, boolean broken) {
        BlockState air = Blocks.AIR.defaultBlockState();
        room(l, o, -4, -4, 4, 4, 4, Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState());
        for (int[] c : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) box(l, o, c[0], 0, c[1], c[0], 4, c[1], Blocks.STRIPPED_OAK_LOG.defaultBlockState());
        box(l, o, -5, 5, -5, 5, 5, 5, Blocks.DARK_OAK_SLAB.defaultBlockState());
        box(l, o, -1, 1, -4, 1, 2, -4, Blocks.GLASS_PANE.defaultBlockState());
        box(l, o, -4, 1, -1, -4, 2, 1, Blocks.GLASS_PANE.defaultBlockState());
        set(l, o.offset(0, 0, 4), broken ? air : Blocks.SPRUCE_DOOR.defaultBlockState());
        set(l, o.offset(0, 1, 4), broken ? air : Blocks.SPRUCE_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        set(l, o.offset(-2, 0, -2), Blocks.SPRUCE_FENCE.defaultBlockState());
        set(l, o.offset(-2, 1, -2), broken ? air : Blocks.FLOWER_POT.defaultBlockState());
        set(l, o.offset(2, 0, -3), Blocks.CRAFTING_TABLE.defaultBlockState());
        set(l, o.offset(3, 0, -3), broken ? Blocks.COBWEB.defaultBlockState() : Blocks.BARREL.defaultBlockState());
        box(l, o, 1, 0, 1, 3, 0, 3, Blocks.RED_CARPET.defaultBlockState());
        set(l, o.offset(0, 3, 0), broken ? air : Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        if (broken) {   // the clues: a scratched Mist headband, a puppet's thread, Akari's broken wooden kunai
            set(l, o.offset(-3, 1, -3), Blocks.LIGHT_BLUE_WALL_BANNER.defaultBlockState().setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, Direction.SOUTH));
            set(l, o.offset(3, 0, 1), Blocks.TRIPWIRE.defaultBlockState());
            set(l, o.offset(0, 0, 5), Blocks.OAK_BUTTON.defaultBlockState().setValue(net.minecraft.world.level.block.ButtonBlock.FACE,
                    net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
            box(l, o, 2, 1, 4, 3, 2, 4, air);   // the wall, smashed
            return;
        }
        // the garden, the training post and the river
        for (int x = -6; x <= 6; x++) for (int z = 5; z <= 11; z++) if (Math.floorMod(x * 7 + z * 3, 5) == 0) set(l, o.offset(x, 0, z), Blocks.POPPY.defaultBlockState());
        set(l, o.offset(3, 0, 8), Blocks.OAK_LOG.defaultBlockState());
        set(l, o.offset(3, 1, 8), Blocks.HAY_BLOCK.defaultBlockState());
        box(l, o, -40, -1, 13, 40, -1, 15, Blocks.WATER.defaultBlockState());
        box(l, o, -1, 0, 13, 1, 0, 15, Blocks.OAK_SLAB.defaultBlockState());
        // the shore to the south: sand, then the lake the boat goes into the mist on
        box(l, o, -16, -1, 36, 16, -1, 42, Blocks.SAND.defaultBlockState());
        box(l, o, -24, -2, 43, 24, -1, 80, Blocks.WATER.defaultBlockState());
        // the road north, where the messenger leads
        box(l, o, 0, -1, -46, 1, -1, -5, Blocks.DIRT_PATH.defaultBlockState());
        set(l, o.offset(2, 0, -46), Blocks.OAK_FENCE.defaultBlockState());
        set(l, o.offset(2, 1, -46), Blocks.LANTERN.defaultBlockState());
    }

    private static void office(ServerLevel l, BlockPos o) {
        room(l, o, -6, -5, 6, 5, 5, Blocks.STONE_BRICKS.defaultBlockState(), Blocks.POLISHED_ANDESITE.defaultBlockState());
        box(l, o, -5, -1, -1, 5, -1, 1, Blocks.RED_WOOL.defaultBlockState());
        box(l, o, -2, 0, -2, 2, 0, -2, Blocks.SPRUCE_PLANKS.defaultBlockState());
        set(l, o.offset(1, 1, -2), Blocks.BREWING_STAND.defaultBlockState());   // a sealed vial on the desk: "Sample 14"
        set(l, o.offset(-1, 1, -2), Blocks.LECTERN.defaultBlockState());
        for (int x = -5; x <= 5; x += 2) set(l, o.offset(x, 0, -4), Blocks.BOOKSHELF.defaultBlockState());
        box(l, o, 0, 0, 5, 0, 1, 5, Blocks.AIR.defaultBlockState());
        set(l, o.offset(0, 4, 0), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    private static void tree(ServerLevel l, BlockPos at, int h) {
        box(l, at, -2, h - 2, -2, 2, h, 2, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        box(l, at, -1, h + 1, -1, 1, h + 1, 1, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        box(l, at, 0, 0, 0, 0, h, 0, Blocks.SPRUCE_LOG.defaultBlockState());
    }

    private static void camp(ServerLevel l, BlockPos o) {
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * i / 14;
            int r = 11 + (i * 5) % 6;
            tree(l, o.offset((int) (Math.cos(a) * r), 0, (int) (Math.sin(a) * r)), 6 + i % 3);
        }
        set(l, o, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));   // put out by the rain: no smoke
        set(l, o.offset(2, 0, 0), Blocks.SPRUCE_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z));
        set(l, o.offset(-2, 0, 0), Blocks.SPRUCE_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z));
        box(l, o, -1, -1, 3, 1, -1, 70, Blocks.COARSE_DIRT.defaultBlockState());   // the path to the valley
    }

    private static void valley(ServerLevel l, BlockPos o) {
        for (int x = -30; x <= 30; x++) {
            int h = 5 + Math.floorMod(x * 13, 4);
            box(l, o, x, 0, -8, x, h, -7, Blocks.STONE.defaultBlockState());
            box(l, o, x, 0, 7, x, h + 1, 8, Blocks.ANDESITE.defaultBlockState());
        }
        box(l, o, -30, -1, -6, 30, -1, 6, Blocks.GRAVEL.defaultBlockState());
        for (int x = -25; x <= 25; x += 10) set(l, o.offset(x, 0, (x / 10) % 2 == 0 ? 4 : -4), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
    }

    private static void graveyard(ServerLevel l, BlockPos o) {
        for (int i = -2; i <= 2; i++) {
            for (int j = -1; j <= 1; j++) {
                if (i == 0 && j == 0) continue;
                BlockPos g = o.offset(i * 3, 0, j * 4);
                set(l, g, Blocks.STONE_BRICK_WALL.defaultBlockState());
                set(l, g.above(), Blocks.STONE_BRICK_SLAB.defaultBlockState());
                set(l, g.south(), Blocks.POPPY.defaultBlockState());
            }
        }
        set(l, o, Blocks.COBBLESTONE_WALL.defaultBlockState());   // his stone: no name
        set(l, o.south(), Blocks.AIR.defaultBlockState());
        box(l, o, -9, 0, -7, 9, 0, -7, Blocks.SPRUCE_FENCE.defaultBlockState());
    }

    private static void mapRoom(ServerLevel l, BlockPos o) {
        room(l, o, -7, -7, 7, 6, 5, Blocks.DARK_OAK_PLANKS.defaultBlockState(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        box(l, o, -2, 0, -3, 2, 0, -1, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE,
                net.minecraft.world.level.block.state.properties.SlabType.TOP));
        set(l, o.offset(0, 1, -2), Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        for (int[] h : new int[][]{{-4, -2}, {-2, -4}, {0, -5}, {2, -4}, {4, -2}}) set(l, o.offset(h[0], 0, h[1]), facing(Blocks.LECTERN.defaultBlockState(), Direction.SOUTH));
        box(l, o, 0, 0, 6, 0, 1, 6, Blocks.AIR.defaultBlockState());
        set(l, o.offset(0, 4, -2), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    private static void tower(ServerLevel l, BlockPos o) {
        room(l, o.offset(0, 0, -2), -3, -3, 3, 3, 9, Blocks.COBBLESTONE.defaultBlockState(), Blocks.STONE.defaultBlockState());
        box(l, o.offset(0, 0, -2), 0, 0, 3, 0, 1, 3, Blocks.AIR.defaultBlockState());
        set(l, o.offset(0, 0, -2), Blocks.CARTOGRAPHY_TABLE.defaultBlockState());   // the messenger hawks' scrolls
        for (int i = 0; i < 3; i++) set(l, o.offset(-2 + i * 2, 0, -4), Blocks.BARREL.defaultBlockState());
    }

    private static void bridge(ServerLevel l, BlockPos o) {
        box(l, o, -25, -7, -4, 25, -1, 4, Blocks.AIR.defaultBlockState());
        box(l, o, -25, -8, -4, 25, -8, 4, Blocks.WATER.defaultBlockState());
        box(l, o, -1, -1, -9, 1, -1, 9, Blocks.STONE_BRICKS.defaultBlockState());
        for (int z : new int[]{-9, 9}) box(l, o, -1, 0, z, 1, 0, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
        box(l, o, 0, -7, -4, 0, -2, -4, Blocks.STONE_BRICKS.defaultBlockState());   // the piers, against the ravine's walls
        box(l, o, 0, -7, 4, 0, -2, 4, Blocks.STONE_BRICKS.defaultBlockState());
    }

    private static void temple(ServerLevel l, BlockPos o) {
        box(l, o, -6, -1, -6, 6, -1, 6, Blocks.SMOOTH_STONE.defaultBlockState());
        for (int[] c : new int[][]{{-5, -5}, {5, -5}, {-5, 5}, {5, 5}, {0, -5}, {0, 5}, {-5, 0}, {5, 0}}) box(l, o, c[0], 0, c[1], c[0], 9, c[1], Blocks.QUARTZ_PILLAR.defaultBlockState());
        box(l, o, -6, 10, -6, 6, 10, 6, Blocks.RED_TERRACOTTA.defaultBlockState());
        box(l, o, -4, 11, -4, 4, 11, 4, Blocks.RED_TERRACOTTA.defaultBlockState());
        box(l, o, -2, 12, -2, 2, 13, 2, Blocks.GOLD_BLOCK.defaultBlockState());
        box(l, o, -3, 0, -3, 3, 0, 3, Blocks.WHITE_CARPET.defaultBlockState());
    }

    private static void lab(ServerLevel l, BlockPos o) {
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 24) continue;
            set(l, o.offset(x, -1, z), d < 10 ? Blocks.SAND.defaultBlockState() : Blocks.WATER.defaultBlockState());
        }
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            boolean wall = Math.abs(x) == 5 || Math.abs(z) == 5;
            if (wall) box(l, o, x, 0, z, x, Math.floorMod(x * 11 + z * 7, 4), z, Blocks.BLACKSTONE.defaultBlockState());
            else set(l, o.offset(x, -1, z), Math.floorMod(x + z, 3) == 0 ? Blocks.COAL_BLOCK.defaultBlockState() : Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        }
        box(l, o, -1, 0, -5, 1, 3, -5, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        // the last cell at the back: iron bars in front, a thin mattress (white carpet) with Sayo on it, the record board
        box(l, o, -2, 0, -2, 2, 2, -2, Blocks.IRON_BARS.defaultBlockState());
        set(l, o.offset(0, 0, -2), Blocks.AIR.defaultBlockState());
        set(l, o.offset(0, 1, -2), Blocks.AIR.defaultBlockState());
        box(l, o, -1, 0, -4, 1, 0, -3, Blocks.WHITE_CARPET.defaultBlockState());
        set(l, o.offset(-1, 1, -4), Blocks.DARK_OAK_WALL_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.WallSignBlock.FACING, Direction.SOUTH));
        if (l.getBlockEntity(o.offset(-1, 1, -4)) instanceof SignBlockEntity sign) {   // the last entry no one had time to wipe
            sign.setText(sign.getFrontText().setMessage(1, ModText.text("story.y.cell")), true);
            sign.setWaxed(true);
        }
        set(l, o.offset(3, 0, 2), Blocks.IRON_BARS.defaultBlockState());
        set(l, o.offset(-3, 0, 1), Blocks.CAULDRON.defaultBlockState());
    }

    /** The Sand's memory: a puppet workshop on fire at night, its roof broken, a table a child could hide under. */
    private static void workshop(ServerLevel l, BlockPos o) {
        BlockState air = Blocks.AIR.defaultBlockState();
        room(l, o, -5, -4, 5, 4, 4, Blocks.SANDSTONE.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        box(l, o, -1, 0, 4, 1, 2, 4, air);   // the doorway, wide open
        box(l, o, -2, 4, -1, 0, 4, 1, air);   // the roof, burnt through
        set(l, o.offset(3, 4, -3), air);
        for (int[] c : new int[][]{{-5, 1, -2}, {-5, 2, -1}, {5, 1, 1}, {5, 3, 0}, {2, 2, -4}, {-3, 3, -4}, {-2, 1, 4}, {2, 2, 4}}) {
            set(l, o.offset(c[0], c[1], c[2]), Blocks.BLACKSTONE.defaultBlockState());   // soot on the walls
        }
        set(l, o.offset(-3, 0, -2), Blocks.SANDSTONE_WALL.defaultBlockState());   // the table the child hides under
        set(l, o.offset(-1, 0, -2), Blocks.SANDSTONE_WALL.defaultBlockState());
        box(l, o, -3, 1, -2, -1, 1, -2, Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE,
                net.minecraft.world.level.block.state.properties.SlabType.TOP));
        for (int x : new int[]{2, 3}) set(l, o.offset(x, 3, -2), Blocks.CHAIN.defaultBlockState());   // a puppet's strings, hanging
        set(l, o.offset(3, 0, 1), Blocks.ANVIL.defaultBlockState());
        box(l, o, -2, 0, 0, 1, 0, 0, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,
                Direction.Axis.X));   // the roof beam, already fallen
        for (int[] c : new int[][]{{4, -3}, {-4, 2}, {2, 2}, {-4, -3}, {0, -3}}) set(l, o.offset(c[0], 0, c[1]), Blocks.CAMPFIRE.defaultBlockState());   // it burns
    }

    /** The Mist's memory: the old pier at night, lanterns on its posts, the water dark all round. */
    private static void pier(ServerLevel l, BlockPos o) {
        box(l, o, -12, -4, -2, 12, -1, 26, Blocks.WATER.defaultBlockState());
        box(l, o, -1, -1, -4, 1, -1, 18, Blocks.SPRUCE_PLANKS.defaultBlockState());
        for (int z : new int[]{4, 10, 16}) for (int x : new int[]{-2, 2}) {
            box(l, o, x, -4, z, x, -1, z, Blocks.SPRUCE_LOG.defaultBlockState());
            set(l, o.offset(x, 0, z), Blocks.SPRUCE_FENCE.defaultBlockState());
            set(l, o.offset(x, 1, z), Blocks.LANTERN.defaultBlockState());
        }
        box(l, o, -1, 0, 18, 1, 0, 18, Blocks.SPRUCE_FENCE.defaultBlockState());   // the end, where Ryūsei waits
    }

    /** The Cloud's memory: a stone corridor with the wind in its barred windows, the old man's cell at the end, its door open. */
    private static void corridor(ServerLevel l, BlockPos o) {
        BlockState air = Blocks.AIR.defaultBlockState();
        room(l, o, -3, -10, 3, 10, 4, Blocks.STONE_BRICKS.defaultBlockState(), Blocks.POLISHED_ANDESITE.defaultBlockState());
        box(l, o, -1, 0, 10, 1, 2, 10, air);
        for (int z : new int[]{-3, 1, 5}) for (int x : new int[]{-3, 3}) set(l, o.offset(x, 2, z), Blocks.IRON_BARS.defaultBlockState());
        box(l, o, -2, 0, -6, 2, 2, -6, Blocks.IRON_BARS.defaultBlockState());
        box(l, o, 0, 0, -6, 0, 1, -6, air);   // the cell door, open
        box(l, o, -1, 0, -9, 1, 0, -8, Blocks.WHITE_CARPET.defaultBlockState());
        box(l, o, -1, 1, -10, 1, 2, -10, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());   // the face he keeps drawing
        for (int z : new int[]{-3, 3}) set(l, o.offset(0, 3, z), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    /** The Red Plain a week after the peace: torn earth and the dead lying in it, each a cloak and a head on the grass. */
    private static void battlefield(ServerLevel l, BlockPos o) {
        for (int x = -22; x <= 22; x++) for (int z = -22; z <= 22; z++) {
            if (x * x + z * z > 22 * 22) continue;
            int n = Math.floorMod(x * 31 + z * 17, 9);
            set(l, o.offset(x, -1, z), n < 3 ? Blocks.COARSE_DIRT.defaultBlockState() : n < 5 ? Blocks.PODZOL.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
        }
        int[][] dead = {{-8, 5}, {-4, 9}, {5, 7}, {11, -1}, {-12, -4}, {3, -14}, {-6, -12}, {14, 8}, {-15, 6}, {8, -10},
                {-8, 2}, {9, -3}, {0, -9}};   // the last three are the ones the player searches (y_body1..3)
        for (int[] d : dead) {
            BlockPos at = o.offset(d[0], 0, d[1]);
            set(l, at, Blocks.PLAYER_HEAD.defaultBlockState());
            set(l, at.east(), Blocks.BROWN_CARPET.defaultBlockState());
            set(l, at.east(2), Blocks.BROWN_CARPET.defaultBlockState());
        }
        set(l, o.offset(-1, 0, -9), Blocks.MOSSY_COBBLESTONE.defaultBlockState());   // the rock Daiki wrote behind
        set(l, o.offset(-1, 1, -9), Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState());
        for (int[] s : new int[][]{{-3, 3}, {6, -6}, {-10, -8}, {12, 4}, {2, 12}}) set(l, o.offset(s[0], 0, s[1]), Blocks.IRON_BARS.defaultBlockState());
        for (int[] s : new int[][]{{-14, -14}, {15, -12}, {-2, 16}}) set(l, o.offset(s[0], 0, s[1]), Blocks.RED_BANNER.defaultBlockState());
    }
}
