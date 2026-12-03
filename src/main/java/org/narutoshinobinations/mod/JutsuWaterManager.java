package org.narutoshinobinations.mod;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class JutsuWaterManager {
    private static final int MAX_RESTORES_PER_TICK = 192;
    private static final Map<ResourceKey<Level>, PriorityQueue<PlacedBlock>> PLACED_BLOCKS = new HashMap<>();

    private JutsuWaterManager() {
    }

    public static void register(ServerLevel level, BlockPos pos, BlockState originalState, int durationTicks) {
        register(level, pos, originalState, ModBlocks.JUTSU_WATER.get().defaultBlockState(), durationTicks);
    }

    public static void register(ServerLevel level, BlockPos pos, BlockState originalState, BlockState placedState, int durationTicks) {
        PLACED_BLOCKS.computeIfAbsent(
                level.dimension(),
                ignored -> new PriorityQueue<>(Comparator.comparingLong(PlacedBlock::expiresAt))
        ).add(new PlacedBlock(
                pos.immutable(),
                originalState,
                placedState,
                level.getGameTime() + durationTicks
        ));
    }

    public static void tick(ServerLevel level) {
        long now = level.getGameTime();
        ResourceKey<Level> dimension = level.dimension();
        PriorityQueue<PlacedBlock> queue = PLACED_BLOCKS.get(dimension);

        if (queue == null) {
            return;
        }

        int restoredThisTick = 0;

        while (!queue.isEmpty() && queue.peek().expiresAt <= now && restoredThisTick < MAX_RESTORES_PER_TICK) {
            PlacedBlock placedBlock = queue.poll();

            if (!level.hasChunkAt(placedBlock.pos)) {
                queue.add(new PlacedBlock(
                        placedBlock.pos,
                        placedBlock.originalState,
                        placedBlock.placedState,
                        now + 20L
                ));
                restoredThisTick++;
                continue;
            }

            BlockState currentState = level.getBlockState(placedBlock.pos);

            if (currentState.is(placedBlock.placedState.getBlock())
                    || (placedBlock.placedState.is(ModBlocks.JUTSU_WATER.get()) && currentState.getFluidState().is(FluidTags.WATER))) {
                BlockState restoreState = placedBlock.originalState;
                level.setBlock(placedBlock.pos, restoreState.isAir() ? Blocks.AIR.defaultBlockState() : restoreState, 3);
            }

            restoredThisTick++;
        }

        if (queue.isEmpty()) {
            PLACED_BLOCKS.remove(dimension);
        }
    }

    public static void clear(ServerLevel level) {
        PLACED_BLOCKS.remove(level.dimension());
    }

    private record PlacedBlock(BlockPos pos, BlockState originalState, BlockState placedState, long expiresAt) {
    }
}
