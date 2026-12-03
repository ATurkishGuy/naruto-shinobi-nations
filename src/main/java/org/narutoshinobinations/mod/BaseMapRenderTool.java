package org.narutoshinobinations.mod;

import java.awt.image.BufferedImage;
import java.io.DataInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.imageio.ImageIO;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Developer tool, never used in play: when a server starts with a file {@code render_base_map.request} in its
 * folder, it draws the bundled Shinobi World template (all 48 regions) at one pixel per block in vanilla map
 * colours, with {@link MapTileSampler}, to {@code base_map_out/base_map.png} plus a heights file. The shipped base
 * map textures are made from that by {@code assets-source/map/make_base_map.py}.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BaseMapRenderTool {
    private static final String REQUEST = "render_base_map.request";

    private BaseMapRenderTool() {
    }

    @SubscribeEvent
    public static void started(ServerStartedEvent event) {
        Path root = event.getServer().getServerDirectory().toPath();
        if (!Files.isRegularFile(root.resolve(REQUEST))) return;
        try {
            render(event.getServer().overworld(), root.resolve("base_map_out"));
            NarutoShinobiNationsMod.LOGGER.info("Base map rendered to {}", root.resolve("base_map_out"));
        } catch (Exception error) {
            NarutoShinobiNationsMod.LOGGER.error("Base map render failed", error);
        }
    }

    static void render(ServerLevel level, Path out) throws Exception {
        Files.createDirectories(out);
        Path regions = Files.createTempDirectory("shinobi_regions");
        try (InputStream resource = BaseMapRenderTool.class.getResourceAsStream("/naruto_shinobi_nations/shinobi_world_template.zip");
             ZipInputStream zip = new ZipInputStream(resource)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.getName().startsWith("region/") && entry.getName().endsWith(".mca")) {
                    Files.copy(zip, regions.resolve(entry.getName().substring(7)), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        int minX = MapTileSampler.BASE_MIN_X, minZ = MapTileSampler.BASE_MIN_Z;
        int width = MapTileSampler.BASE_MAX_X - minX + 1, height = MapTileSampler.BASE_MAX_Z - minZ + 1;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        short[] heights = new short[width * height];
        var codec = PalettedContainer.codecRW(Block.BLOCK_STATE_REGISTRY, BlockState.CODEC,
                PalettedContainer.Strategy.SECTION_STATES, Blocks.AIR.defaultBlockState());
        var chunkMap = level.getChunkSource().chunkMap;
        int drawn = 0;
        try (var files = Files.list(regions)) {
            for (Path file : files.toList()) {
                String[] parts = file.getFileName().toString().split("\\.");
                int regionX = Integer.parseInt(parts[1]), regionZ = Integer.parseInt(parts[2]);
                try (RegionFile region = new RegionFile(file, regions, false)) {
                    for (int dz = 0; dz < 32; dz++) {
                        for (int dx = 0; dx < 32; dx++) {
                            ChunkPos pos = new ChunkPos(regionX * 32 + dx, regionZ * 32 + dz);
                            CompoundTag tag;
                            try (DataInputStream stream = region.getChunkDataInputStream(pos)) {
                                if (stream == null) continue;
                                tag = NbtIo.read(stream);
                            }
                            tag = chunkMap.upgradeChunkTag(Level.OVERWORLD, () -> level.getServer().overworld().getDataStorage(),
                                    tag, Optional.empty());
                            Map<Integer, PalettedContainer<BlockState>> sections = new HashMap<>();
                            int top = level.getMinBuildHeight();
                            for (Tag value : tag.getList("sections", Tag.TAG_COMPOUND)) {
                                CompoundTag section = (CompoundTag) value;
                                if (!section.contains("block_states", Tag.TAG_COMPOUND)) continue;
                                var states = codec.parse(NbtOps.INSTANCE, section.getCompound("block_states")).result();
                                if (states.isEmpty() || !states.get().maybeHas(state -> !state.isAir())) continue;
                                sections.put((int) section.getByte("Y"), states.get());
                                top = Math.max(top, section.getByte("Y") * 16 + 15);
                            }
                            if (sections.isEmpty()) continue;
                            int[] start = new int[MapTileSampler.PIXELS];
                            Arrays.fill(start, top);
                            BlockState air = Blocks.AIR.defaultBlockState();
                            MapTileSampler.Tile tile = MapTileSampler.sample(level.getMinBuildHeight(), EmptyBlockGetter.INSTANCE, pos, start,
                                    (x, y, z) -> {
                                        PalettedContainer<BlockState> section = sections.get(Math.floorDiv(y, 16));
                                        return section == null ? air : section.get(x, Math.floorMod(y, 16), z);
                                    });
                            for (int z = 0; z < 16; z++) {
                                for (int x = 0; x < 16; x++) {
                                    int px = pos.getMinBlockX() + x - minX, pz = pos.getMinBlockZ() + z - minZ;
                                    if (px < 0 || pz < 0 || px >= width || pz >= height) continue;
                                    int abgr = MapColor.getColorFromPackedId(tile.colors()[z * 16 + x] & 255);
                                    int argb = 0xFF000000 | (abgr & 0xFF) << 16 | (abgr & 0xFF00) | (abgr >> 16 & 0xFF);
                                    image.setRGB(px, pz, argb);
                                    heights[pz * width + px] = (short) tile.height(z * 16 + x);
                                }
                            }
                            drawn++;
                        }
                    }
                }
            }
        }
        ImageIO.write(image, "png", out.resolve("base_map.png").toFile());
        try (var stream = new java.io.DataOutputStream(Files.newOutputStream(out.resolve("base_map_heights.bin")))) {
            stream.writeInt(width);
            stream.writeInt(height);
            for (short h : heights) stream.writeShort(h);
        }
        NarutoShinobiNationsMod.LOGGER.info("Base map: {} chunks drawn", drawn);
    }
}
