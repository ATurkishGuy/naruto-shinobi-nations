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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.narutoshinobinations.mod.*;

/**
 * Where the story happens (HIKAYE_TAM_METIN.md): named places. Shinobi-world places lie around the memory shrines, the
 * cave and the old mine camp; places starting with "y_" lie in Yankı, the past built from the memories the seal keeps
 * (a dimension of its own: flat, quiet, seen through a sepia veil). Every place builds itself the first time it is used.
 */
public final class StoryPlaces {
    public static final ResourceKey<Level> YANKI = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(StoryMod.MOD_ID, "yanki"));
    /**
     * Yankı is real land (hills, trees, grass, generated like the overworld); each memory stands in a clearing levelled
     * into it. The memories in groups (x of the group's middle, z, radius); a place's height is its group's level.
     */
    private static final int[][] GROUPS = {{0, 0, 85}, {200, 0, 24}, {400, 35, 58}, {600, 0, 22}, {800, 30, 56}, {1000, 0, 30},
            {1200, 20, 46}, {1400, 0, 32}, {1600, 8, 30}};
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
            java.util.Map.entry("y_body2", new int[]{1609, -3}), java.util.Map.entry("y_body3", new int[]{1600, -9}));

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
        String[] p = place.split("_", 2);
        String key = p.length > 1 ? p[1] : "";
        BlockPos frag = w.fragments.get(p[0]);
        if (frag != null) {   // a village's memory shrine and its witness's errands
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
            case "summit" -> StoryManager.World.get(player.getServer()).crossroads;   // the White Road's summit
            case "rec" -> {   // where the recruit being sought was last seen (StoryRecruits.start)
                CompoundTag data = StoryManager.data(player);
                yield data.contains(StoryRecruits.AT) ? BlockPos.of(data.getLong(StoryRecruits.AT)) : null;
            }
            case "chase" -> {   // where the watcher was last seen: set when the chase begins
                CompoundTag data = StoryManager.data(player);
                yield data.contains("Chase") ? BlockPos.of(data.getLong("Chase")) : null;
            }
            default -> {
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

    /** Before a goal begins, its places exist (and the chase gets its spot). */
    static void prepare(ServerPlayer player, String goal) {
        String[] a = goal.split("\\|", -1);
        if (a[0].equals("touchall")) for (int i = 1; i <= Integer.parseInt(a[2]); i++) pos(player, a[1] + i);
        else if (a.length > 1 && !a[1].isEmpty()) pos(player, a[0].equals("escort") ? a[2] : a[1]);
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

    /** The mass grave at the plain's edge: a long mound of fresh earth, a row of plain stakes, the digger's shovel. */
    private static void massGrave(ServerLevel l, BlockPos at) {
        for (int dx = -5; dx <= 5; dx++) for (int dz = -2; dz <= 2; dz++) {
            BlockPos p = StoryManager.World.surface(l, at.getX() + dx, at.getZ() + dz);
            set(l, p.below(), Blocks.COARSE_DIRT.defaultBlockState());
            if (Math.abs(dz) <= 1 && Math.abs(dx) <= 4) set(l, p, Blocks.ROOTED_DIRT.defaultBlockState());
        }
        for (int dx = -4; dx <= 4; dx += 2) set(l, StoryManager.World.surface(l, at.getX() + dx, at.getZ() - 4), Blocks.OAK_FENCE.defaultBlockState());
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
        if (group < 0 || group >= GROUPS.length || !w.places.add("yanki3_" + group)) return;   // "3": the 25 Nov canon rebuilds
        w.setDirty();
        int[] g = GROUPS[group];
        int y = Math.max(l.getSeaLevel() + 3, Math.min(l.getSeaLevel() + 24, StoryManager.World.surface(l, g[0], g[1]).getY()));
        clearing(l, g[0], g[1], g[2], y);
        w.spots.put("y_level" + group, new BlockPos(g[0], y, g[1]));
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
            default -> battlefield(l, new BlockPos(1600, y, 0));
        }
    }

    /**
     * Levels a round clearing to height y: flat in the middle, then easing back to the land's own height at the rim, so
     * the memory sits in its landscape instead of on a plate. Trees and water inside are cleared.
     */
    private static void clearing(ServerLevel l, int cx, int cz, int r, int y) {
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int x = cx - r; x <= cx + r; x++) {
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
