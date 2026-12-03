package org.narutoshinobinations.mod;

import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The gatherer: takes a kit of tools from the stores (several pickaxes, axes and shovels), walks out into land that
 * was already explored (it never makes new chunks), well away from every village (at least 100 blocks from any
 * village's land, its own included), and gathers every kind of natural material it can reach and has the tool
 * for: logs, stone of all kinds, ores, sand, gravel, clay, terracotta, sandstone, ice... the rarer first. It walks
 * home to hand it in when its bag is full or after a while. It never digs on or near village land.
 */
final class GathererJob {
    /** How far from any village land it may gather. */
    static final int AWAY = 100;
    private static final long TRIP_TICKS = 12000L;
    /** The tool kit for a trip: how many of each it takes when the stores have them. */
    private static final int PICKAXES = 3, AXES = 2, SHOVELS = 1;

    private GathererJob() {
    }

    /** Is this spot at least {@link #AWAY} blocks from every village's land? */
    static boolean farFromVillages(ServerLevel level, BlockPos pos) {
        Set<Long> claimed = VillageLandData.get(level).claimedChunks();
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4, reach = (AWAY >> 4) + 1;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (claimed.contains(VillageLandRules.pack(cx + dx, cz + dz))) return false;
            }
        }
        return true;
    }

    /** What it gathers, and how much it is worth to it (0: not at all; higher is taken first). */
    static int value(BlockState state) {
        if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                || state.getBlock().defaultDestroyTime() < 0) return 0;
        if (state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.EMERALD_ORES) || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockTags.LAPIS_ORES) || state.is(BlockTags.REDSTONE_ORES) || state.is(Blocks.ANCIENT_DEBRIS)
                || state.is(Blocks.NETHER_QUARTZ_ORE) || state.is(Blocks.AMETHYST_CLUSTER)) return 5;
        if (state.is(BlockTags.IRON_ORES) || state.is(BlockTags.COPPER_ORES) || state.is(BlockTags.COAL_ORES)
                || state.is(Blocks.RAW_IRON_BLOCK) || state.is(Blocks.RAW_COPPER_BLOCK) || state.is(Blocks.OBSIDIAN)) return 4;
        if (state.is(BlockTags.LOGS) || state.is(BlockTags.TERRACOTTA) || state.is(Blocks.CLAY) || state.is(Blocks.AMETHYST_BLOCK)
                || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE) || state.is(Blocks.GLOWSTONE) || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.MUD) || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.CALCITE) || state.is(Blocks.DRIPSTONE_BLOCK)
                || state.is(Blocks.POINTED_DRIPSTONE)) return 3;
        if (state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL) || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE)
                || state.is(Blocks.ICE) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL)
                || state.is(Blocks.BASALT) || state.is(Blocks.BLACKSTONE) || state.is(Blocks.END_STONE)) return 2;
        if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER) || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.MOSSY_COBBLESTONE) || state.is(Blocks.SMOOTH_BASALT)) return 1;
        return 0; // dirt, grass, plants, leaves and anything built: left alone
    }

    /** What it gathers. */
    static boolean wanted(BlockState state) {
        return value(state) > 0;
    }

    /** A tool it carries that drops this block (or speeds it up when no tool is needed); null when bare hands do. */
    private static Predicate<ItemStack> toolFor(BlockState state) {
        return stack -> !stack.isEmpty() && (stack.isCorrectToolForDrops(state) || stack.getDestroySpeed(state) > 1.0F);
    }

    /** Can it take this block with what it carries? Blocks that need a tool are skipped without one. */
    private static boolean canTake(NarutoNpcEntity npc, BlockState state) {
        return !state.requiresCorrectToolForDrops() || WorkerJobs.has(npc, stack -> !stack.isEmpty() && stack.isCorrectToolForDrops(state));
    }

    static void tick(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state) {
        BlockPos home = MobilizationData.center(level, zone.village);
        if (home == null) home = npc.blockPosition();
        // home with a full bag (or after ten minutes out): hand it all in
        if (state.delivering || WorkerJobs.bagFull(npc) || state.tripStart > 0 && level.getGameTime() - state.tripStart > TRIP_TICKS) {
            state.delivering = true;
            state.status = "delivering";
            state.roamTarget = null;
            if (npc.distanceToSqr(home.getCenter()) > 48.0D * 48.0D) {
                npc.travelTo(level, home);
                return;
            }
            if (WorkerJobs.deliver(level, npc, zone, state)) {
                state.delivering = false;
                state.tripStart = 0;
                state.spotFrom = null;
                npc.endTravel();
            }
            return;
        }
        // the tool kit for the trip, from what the stores have
        if (state.tripStart == 0) {
            if (!kit(level, npc, zone, state, WorkerJobs::isPickaxe, PICKAXES, "message.work.need_pickaxe")) return;
            if (!kit(level, npc, zone, state, WorkerJobs::isAxe, AXES, "message.work.need_axe")) return;
            if (!kit(level, npc, zone, state, WorkerJobs::isShovel, SHOVELS, "message.work.need_shovel")) return;
            // not one tool: it waits for the crafter's (one walked the wild empty-handed for minutes, finding nothing)
            if (!WorkerJobs.has(npc, stack -> WorkerJobs.isPickaxe(stack) || WorkerJobs.isAxe(stack) || WorkerJobs.isShovel(stack))) {
                WorkerJobs.complain(level, npc, state, "message.work.need_pickaxe");
                state.cooldown = 600;
                return;
            }
            state.tripStart = level.getGameTime();
        }
        if (state.roamTarget == null) {
            state.status = "looking";
            state.roamTarget = exploredSpot(level, state, home);
            state.roamLeft = Double.MAX_VALUE;
            if (state.roamTarget == null) {
                if (state.spotTries > 60) {
                    // no explored wild land in reach: wait and try again later
                    state.status = "no_wild";
                    state.spotTries = 0;
                    state.cooldown = 600;
                }
                return;
            }
        }
        state.status = "gathering";
        // a spot picked in land not loaded then has no height yet (it read as the bottom of the world, y -64, and the
        // gatherer walked for ever towards a point under the ground): its ground once there, and arrival by x and z
        if (state.roamTarget.getY() <= level.getMinBuildHeight() && level.hasChunkAt(state.roamTarget)) {
            state.roamTarget = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, state.roamTarget);
        }
        double dx = npc.getX() - state.roamTarget.getX() - 0.5D, dz = npc.getZ() - state.roamTarget.getZ() - 0.5D;
        if (dx * dx + dz * dz > 10.0D * 10.0D && state.target == null) {
            // already in the wild on the way: what is here first (one walked for minutes up a mountain towards its
            // spot, gathering nothing)
            if (level.getGameTime() % 20 == 0 && farFromVillages(level, npc.blockPosition())) state.target = find(level, npc);
            if (state.target == null) {
                // no headway for five seconds (water, a cliff): another spot from here (one stood two minutes on a shore)
                if (level.getGameTime() % 100 == 0) {
                    double left = dx * dx + dz * dz;
                    if (Math.sqrt(state.roamLeft) - Math.sqrt(left) < 2) {
                        state.roamTarget = null;
                        state.spotFrom = npc.blockPosition();
                        state.roamLeft = Double.MAX_VALUE;
                        return;
                    }
                    state.roamLeft = left;
                }
                npc.travelTo(level, state.roamTarget);
                return;
            }
            state.chop = 0;
        }
        // out there: the best thing worth taking nearby
        if (state.target == null || !wanted(level.getBlockState(state.target)) || !canTake(npc, level.getBlockState(state.target))) {
            state.target = find(level, npc);
            state.chop = 0;
            if (state.target == null) {
                state.roamTarget = null; // nothing here: on to another explored spot
                state.spotFrom = npc.blockPosition();
                return;
            }
        }
        if (!WorkerJobs.goTo(level, npc, state.target, state)) return;
        BlockState block = level.getBlockState(state.target);
        boolean tool = WorkerJobs.equip(npc, toolFor(block));
        // as long as a player would take, cracks showing: hardness against the tool, much slower with the wrong one
        if (!WorkerJobs.dig(level, npc, state.target, state, WorkerJobs.breakTicks(level, state.target, npc.getMainHandItem()))) return;
        if (tool) WorkerJobs.wearTool(npc);
        state.target = null;
        state.cooldown = 6;
    }

    /** Tops the bag up to {@code want} of a tool if the stores have more; true when done (or there are none). */
    private static boolean kit(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state,
                               Predicate<ItemStack> tool, int want, String missing) {
        int have = WorkerJobs.count(npc, tool);
        if (have >= want) return true;
        if (!WorkerJobs.storeHas(level, zone, tool)) {
            if (have == 0) CrafterJob.requestFor(zone.village, missing);   // none at all: the crafter makes one
            return true;
        }
        state.status = "fetching";
        WorkerJobs.take(level, npc, zone, state, tool, want - have, missing);
        return false; // walking there, or took some: look again next time
    }

    /**
     * A spot 120-240 blocks out, far enough from every village, in land that was already made: a loaded chunk, or
     * one the chunk store holds complete (read off the disk in the background, never generated). Null while it
     * is still checking or this try missed.
     */
    private static BlockPos exploredSpot(ServerLevel level, WorkerJobs.State state, BlockPos home) {
        if (state.spotCheck != null) {
            if (!state.spotCheck.isDone()) return null;
            boolean made = state.spotCheck.getNow(false);
            BlockPos column = state.spotColumn;
            state.spotCheck = null;
            state.spotColumn = null;
            if (made) return surface(level, column, state);
        }
        state.spotTries++;
        BlockPos from = state.spotFrom != null ? state.spotFrom : home;
        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        // from home a long walk out; from the last spot only a short hop on
        int distance = state.spotFrom != null ? 24 + level.random.nextInt(40) : 120 + level.random.nextInt(120);
        BlockPos column = new BlockPos(from.getX() + (int) (Math.cos(angle) * distance), 0, from.getZ() + (int) (Math.sin(angle) * distance));
        // a big village's land reaches past the first try: on out the same way until clear of it (a village with
        // sixty pieces of land left its gatherers standing at home, "no wild land")
        for (int more = 0; !farFromVillages(level, column) && more < 15; more++) {
            distance += 32;
            column = new BlockPos(from.getX() + (int) (Math.cos(angle) * distance), 0, from.getZ() + (int) (Math.sin(angle) * distance));
        }
        if (!farFromVillages(level, column)) return null;
        ChunkPos chunk = new ChunkPos(column);
        if (level.hasChunk(chunk.x, chunk.z)) return surface(level, column, state);
        state.spotColumn = column;
        state.spotCheck = level.getChunkSource().chunkMap.read(chunk)
                .thenApply(tag -> tag.isPresent() && ChunkSerializer.getChunkTypeFromTag(tag.get()) == ChunkStatus.ChunkType.LEVELCHUNK)
                .exceptionally(error -> false);
        return null;
    }

    private static BlockPos surface(ServerLevel level, BlockPos column, WorkerJobs.State state) {
        state.spotTries = 0;
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
    }

    /** The most valuable block within 10 blocks that is open to the air and that it has the tool for; nearest first. */
    private static BlockPos find(ServerLevel level, NarutoNpcEntity npc) {
        BlockPos center = npc.blockPosition();
        BlockPos best = null;
        int bestValue = 0;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-10, -6, -10), center.offset(10, 6, 10))) {
            if (!level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            int value = value(state);
            if (value == 0 || value < bestValue || !canTake(npc, state)) continue;
            boolean open = false;
            for (Direction side : Direction.values()) if (level.getBlockState(pos.relative(side)).isAir()) open = true;
            if (!open) continue;
            double distance = pos.distSqr(center);
            if (value > bestValue || distance < bestDistance) {
                bestValue = value;
                bestDistance = distance;
                best = pos.immutable();
            }
        }
        // the spot was picked far from villages; this checks the block itself once
        return best != null && farFromVillages(level, best) ? best : null;
    }
}
