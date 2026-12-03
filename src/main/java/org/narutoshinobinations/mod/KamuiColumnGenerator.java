package org.narutoshinobinations.mod;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

public final class KamuiColumnGenerator {
    private static final int CELL_WIDTH = 32;
    private static final int CELL_DEPTH = 32;
    private static final int MIN_COLUMN_SIZE = 5;
    private static final int MAX_COLUMN_SIZE = 30;
    private static final int MAX_SIDE_DIFFERENCE = 3;
    private static final BlockState OBSIDIAN = Blocks.OBSIDIAN.defaultBlockState();

    private KamuiColumnGenerator() {
    }

    public static void generate(ServerLevel level, LevelChunk chunk) {
        KamuiGenerationData generationData = KamuiGenerationData.get(level);
        ChunkPos chunkPos = chunk.getPos();
        if (generationData.isGenerated(chunkPos)) {
            return;
        }

        int baseY = Math.max(-255, level.getMinBuildHeight() + 1);
        int chunkMinX = chunkPos.getMinBlockX();
        int chunkMaxX = chunkPos.getMaxBlockX();
        int chunkMinZ = chunkPos.getMinBlockZ();
        int chunkMaxZ = chunkPos.getMaxBlockZ();
        boolean[] touchedSections = new boolean[chunk.getSections().length];
        boolean generatedColumn = fillIntersection(
                chunk, touchedSections, baseY, 8,
                -7, -7, 30, 30
        );

        int minCellX = Math.floorDiv(chunkMinX, CELL_WIDTH);
        int maxCellX = Math.floorDiv(chunkMaxX, CELL_WIDTH);
        int minCellZ = Math.floorDiv(chunkMinZ, CELL_DEPTH);
        int maxCellZ = Math.floorDiv(chunkMaxZ, CELL_DEPTH);

        for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
            for (int cellZ = minCellZ; cellZ <= maxCellZ; cellZ++) {
                if (cellX == 0 && cellZ == 0) {
                    continue;
                }

                ColumnLayout layout = layout(level.getSeed(), cellX, cellZ);
                generatedColumn |= fillIntersection(
                        chunk, touchedSections, baseY, layout.topY,
                        layout.startX, layout.startZ, layout.width, layout.depth
                );
            }
        }

        if (generatedColumn) {
            LevelChunkSection[] sections = chunk.getSections();
            for (int i = 0; i < touchedSections.length; i++) {
                if (touchedSections[i]) {
                    sections[i].recalcBlockCounts();
                }
            }
            Heightmap.primeHeightmaps(chunk, EnumSet.allOf(Heightmap.Types.class));
            chunk.setUnsaved(true);
        }

        generationData.markGenerated(chunkPos);
    }

    private static ColumnLayout layout(long worldSeed, int cellX, int cellZ) {
        long seed = worldSeed
                ^ ((long)cellX * 341873128712L)
                ^ ((long)cellZ * 132897987541L)
                ^ 0x4B414D55494CL;
        RandomSource random = RandomSource.create(seed);
        // Every cell receives a column. Taking the larger of two rolls keeps the
        // dimension dense while every size from 5 through 30 remains possible.
        int width = MIN_COLUMN_SIZE + Math.max(
                random.nextInt(MAX_COLUMN_SIZE - MIN_COLUMN_SIZE + 1),
                random.nextInt(MAX_COLUMN_SIZE - MIN_COLUMN_SIZE + 1)
        );
        int minDepth = Math.max(MIN_COLUMN_SIZE, width - MAX_SIDE_DIFFERENCE);
        int maxDepth = Math.min(MAX_COLUMN_SIZE, width + MAX_SIDE_DIFFERENCE);
        int depth = minDepth + random.nextInt(maxDepth - minDepth + 1);
        int startX = cellX * CELL_WIDTH + random.nextInt(CELL_WIDTH - width + 1);
        int startZ = cellZ * CELL_DEPTH + random.nextInt(CELL_DEPTH - depth + 1);
        int topY = 3 + random.nextInt(18);
        return new ColumnLayout(startX, startZ, width, depth, topY);
    }

    private static boolean fillIntersection(LevelChunk chunk, boolean[] touchedSections,
                                            int baseY, int topY, int startX, int startZ,
                                            int width, int depth) {
        int minX = Math.max(startX, chunk.getPos().getMinBlockX());
        int maxX = Math.min(startX + width - 1, chunk.getPos().getMaxBlockX());
        int minZ = Math.max(startZ, chunk.getPos().getMinBlockZ());
        int maxZ = Math.min(startZ + depth - 1, chunk.getPos().getMaxBlockZ());
        if (minX > maxX || minZ > maxZ) {
            return false;
        }

        for (int y = baseY; y <= topY; y++) {
            int sectionIndex = chunk.getSectionIndex(y);
            LevelChunkSection section = chunk.getSection(sectionIndex);
            touchedSections[sectionIndex] = true;
            int localY = y & 15;

            for (int x = minX; x <= maxX; x++) {
                int localX = x & 15;
                for (int z = minZ; z <= maxZ; z++) {
                    section.setBlockState(localX, localY, z & 15, OBSIDIAN, false);
                }
            }
        }
        return true;
    }

    private record ColumnLayout(int startX, int startZ, int width, int depth, int topY) {
    }
}
