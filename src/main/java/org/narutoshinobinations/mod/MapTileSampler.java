package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * Turns one chunk into a 16x16 map tile in vanilla map colours, shaded by slope and water depth. The same code
 * draws the bundled Shinobi World base map (from the template, offline) and every chunk a player's own client
 * sees, so both look exactly alike.
 */
public final class MapTileSampler {
    public static final int SAMPLES = 16;
    public static final int PIXELS = SAMPLES * SAMPLES;
    /** The bundled Shinobi World map (its 48 template regions), in blocks; the base map covers exactly this. */
    public static final int BASE_MIN_X = -1536, BASE_MAX_X = 2559, BASE_MIN_Z = -3072, BASE_MAX_Z = -1;

    /** Reads one block of the chunk by in-chunk x/z and world y. */
    public interface BlockSource {
        BlockState at(int x, int y, int z);
    }

    /** Packed map colours (one byte each) and heights (two bytes each), row by row. */
    public record Tile(byte[] colors, byte[] heights) {
        public int height(int index) {
            return (short) ((heights[index * 2] & 255) << 8 | heights[index * 2 + 1] & 255);
        }
    }

    private MapTileSampler() {
    }

    /** The first block with a map colour from {@code start[column]} down, coloured as a vanilla map would. */
    public static Tile sample(int minY, BlockGetter getter, ChunkPos chunkPos, int[] start, BlockSource blocks) {
        byte[] colors = new byte[PIXELS];
        byte[] heights = new byte[PIXELS * 2];
        int[] sampledHeights = new int[PIXELS];
        int[] waterDepths = new int[PIXELS];
        MapColor[] mapColors = new MapColor[PIXELS];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int z = 0; z < SAMPLES; z++) {
            for (int x = 0; x < SAMPLES; x++) {
                int index = z * SAMPLES + x;
                int y = Math.max(minY, start[index]);
                pos.set(chunkPos.getMinBlockX() + x, y, chunkPos.getMinBlockZ() + z);
                BlockState state = blocks.at(x, y, z);
                while (y > minY && state.getMapColor(getter, pos) == MapColor.NONE) {
                    pos.setY(--y);
                    state = blocks.at(x, y, z);
                }
                int fluidDepth = 0;
                if (y > minY && !state.getFluidState().isEmpty()) {
                    int scanY = y - 1;
                    BlockState lower;
                    do {
                        lower = blocks.at(x, scanY--, z);
                        fluidDepth++;
                    } while (scanY > minY && !lower.getFluidState().isEmpty());
                    if (!state.isFaceSturdy(getter, pos, Direction.UP)) state = state.getFluidState().createLegacyBlock();
                }
                sampledHeights[index] = y;
                waterDepths[index] = fluidDepth;
                mapColors[index] = state.is(Blocks.GRASS_BLOCK) ? MapColor.GRASS : state.getMapColor(getter, pos);
                heights[index * 2] = (byte) (y >> 8);
                heights[index * 2 + 1] = (byte) y;
            }
        }

        for (int z = 0; z < SAMPLES; z++) {
            for (int x = 0; x < SAMPLES; x++) {
                int index = z * SAMPLES + x;
                MapColor color = mapColors[index];
                MapColor.Brightness brightness;
                if (color == MapColor.WATER) {
                    double depthShade = waterDepths[index] * 0.1D + ((x + z) & 1) * 0.2D;
                    brightness = depthShade < 0.5D ? MapColor.Brightness.HIGH
                            : depthShade > 0.9D ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
                } else {
                    int neighbors = 0, neighborHeight = 0;
                    if (x > 0) {
                        neighborHeight += sampledHeights[index - 1];
                        neighbors++;
                    }
                    if (z > 0) {
                        neighborHeight += sampledHeights[index - SAMPLES];
                        neighbors++;
                    }
                    double slope = neighbors == 0 ? 0.0D : sampledHeights[index] - neighborHeight / (double) neighbors;
                    slope += (((x + z) & 1) - 0.5D) * 0.4D;
                    brightness = slope > 0.6D ? MapColor.Brightness.HIGH
                            : slope < -0.6D ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
                }
                colors[index] = color.getPackedId(brightness);
            }
        }
        return new Tile(colors, heights);
    }
}
