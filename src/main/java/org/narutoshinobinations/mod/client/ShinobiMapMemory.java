package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.MapTileSampler;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ShinobiDimensions;

/**
 * This player's own memory of the Shinobi World, like other map mods: the bundled base map (the template, in
 * vanilla map colours) with every chunk this client has seen drawn over it as it was when last seen. A chunk is
 * drawn when it arrives and again while the player is near it, so changes made by others show only once this
 * player comes back. Kept on this computer per world or server under
 * {@code naruto_shinobi_nations/map/<world>/}, one file per 16x16-chunk page, so nothing loads again on rejoin.
 *
 * <p>Zoomed out, the map draws one 1024x768 overview (4 blocks a pixel) that always holds the base map with
 * every seen chunk patched in. Zoomed in, it draws 256x256 pages (a block a pixel), made on demand and kept for
 * the most recently used ones only.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ShinobiMapMemory {
    public static final int PAGE_CHUNKS = 16, PAGE_PIXELS = 256, OVERVIEW_SCALE = 4;
    public static final int OVERVIEW_WIDTH = (MapTileSampler.BASE_MAX_X - MapTileSampler.BASE_MIN_X + 1) / OVERVIEW_SCALE;
    public static final int OVERVIEW_HEIGHT = (MapTileSampler.BASE_MAX_Z - MapTileSampler.BASE_MIN_Z + 1) / OVERVIEW_SCALE;
    private static final int MAX_DETAIL_PAGES = 96, NEW_PAGES_PER_FRAME = 2, CAPTURES_PER_TICK = 8, OVERVIEW_UPLOAD_TICKS = 10;
    private static final int REFRESH_RADIUS = 3, REFRESH_TICKS = 40, SAVE_TICKS = 600;

    /** One page of what this player has seen: which of its 256 chunks, and their colours and heights. */
    private static final class Page {
        final BitSet known = new BitSet(PAGE_CHUNKS * PAGE_CHUNKS);
        final byte[] colors = new byte[PAGE_PIXELS * PAGE_PIXELS];
        final byte[] heights = new byte[PAGE_PIXELS * PAGE_PIXELS * 2];
        boolean dirty;
    }

    private static String worldKey = "";
    private static File folder;
    private static final Map<Long, Page> PAGES = new HashMap<>();
    /** Pages saved on disk for this world, loaded or not. */
    private static final Set<Long> SAVED = new HashSet<>();
    private static final LinkedHashMap<Long, Detail> DETAIL = new LinkedHashMap<>(16, 0.75F, true);
    private static final ArrayDeque<Long> QUEUE = new ArrayDeque<>();
    private static final Set<Long> QUEUED = new HashSet<>();
    private static NativeImage overviewImage;
    private static DynamicTexture overview;
    private static ResourceLocation overviewLocation;
    private static boolean overviewDirty;
    /** True while the pages saved for this world are still being read in the background. */
    private static boolean loadingSaved;
    private static int knownChunks, ticks, madeThisFrame;

    private ShinobiMapMemory() {
    }

    // ---- what the map screen asks ----

    /** The always-ready zoomed-out picture of the base map area, or null outside the Shinobi World. */
    public static ResourceLocation overview() {
        return overviewLocation;
    }

    public static int knownChunks() {
        return knownChunks;
    }

    /** Called once a frame by the map screen before drawing pages, to spread page making over frames. */
    public static void beginFrame() {
        madeThisFrame = 0;
    }

    /** True for a page worth drawing zoomed in: part of the base map, or one this player has seen. */
    public static boolean hasPage(int pageX, int pageZ) {
        long key = ChunkPos.asLong(pageX, pageZ);
        return !worldKey.isEmpty() && (inBase(pageX, pageZ) || PAGES.containsKey(key) || SAVED.contains(key));
    }

    /** The zoomed-in texture of a page, made now if allowed this frame, else null (the overview shows instead). */
    public static ResourceLocation page(int pageX, int pageZ) {
        if (!hasPage(pageX, pageZ)) return null;
        long key = ChunkPos.asLong(pageX, pageZ);
        Detail detail = DETAIL.get(key);
        if (detail != null) return detail.location;
        if (madeThisFrame >= NEW_PAGES_PER_FRAME) return null;
        madeThisFrame++;
        detail = new Detail(pageX, pageZ);
        DETAIL.put(key, detail);
        while (DETAIL.size() > MAX_DETAIL_PAGES) {
            var eldest = DETAIL.entrySet().iterator().next();
            eldest.getValue().close();
            DETAIL.remove(eldest.getKey());
        }
        return detail.location;
    }

    /** The surface height this player last saw at a block, or null if unknown. */
    public static Integer surfaceY(int worldX, int worldZ) {
        int chunkX = Math.floorDiv(worldX, 16), chunkZ = Math.floorDiv(worldZ, 16);
        Page page = PAGES.get(ChunkPos.asLong(Math.floorDiv(chunkX, PAGE_CHUNKS), Math.floorDiv(chunkZ, PAGE_CHUNKS)));
        if (page == null || !page.known.get(Math.floorMod(chunkZ, PAGE_CHUNKS) * PAGE_CHUNKS + Math.floorMod(chunkX, PAGE_CHUNKS))) return null;
        int index = pixel(Math.floorMod(worldX, PAGE_PIXELS), Math.floorMod(worldZ, PAGE_PIXELS));
        return (int) (short) ((page.heights[index * 2] & 255) << 8 | page.heights[index * 2 + 1] & 255);
    }

    // ---- following the game ----

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        String key = level != null && minecraft.player != null && ShinobiDimensions.isShinobiWorld(level) ? key(minecraft) : "";
        if (!key.equals(worldKey)) switchWorld(key);
        if (worldKey.isEmpty()) return;
        ticks++;
        if (ticks % REFRESH_TICKS == 0) {
            // what is near the player is drawn again, so changes show up once the player comes close
            ChunkPos center = minecraft.player.chunkPosition();
            for (int dz = -REFRESH_RADIUS; dz <= REFRESH_RADIUS; dz++) {
                for (int dx = -REFRESH_RADIUS; dx <= REFRESH_RADIUS; dx++) queue(center.x + dx, center.z + dz);
            }
        }
        // chunks wait until the saved pages are in, so nothing seen before is drawn over by an empty page
        for (int i = 0; i < CAPTURES_PER_TICK && !loadingSaved && !QUEUE.isEmpty(); i++) {
            long position = QUEUE.poll();
            QUEUED.remove(position);
            LevelChunk chunk = level.getChunkSource().getChunk(ChunkPos.getX(position), ChunkPos.getZ(position), false);
            if (chunk != null && !chunk.isEmpty()) capture(level, chunk);
        }
        // the whole overview goes to the graphics card at most twice a second, however many chunks changed
        if (overviewDirty && ticks % OVERVIEW_UPLOAD_TICKS == 0) {
            overview.upload();
            overviewDirty = false;
        }
        if (ticks % SAVE_TICKS == 0) saveDirty();
    }

    @SubscribeEvent
    public static void chunkArrived(ChunkEvent.Load event) {
        if (event.getLevel().isClientSide() && event.getChunk() instanceof LevelChunk chunk && !worldKey.isEmpty()) {
            queue(chunk.getPos().x, chunk.getPos().z);
        }
    }

    /** Saves and forgets everything of the world being left. */
    public static void leave() {
        switchWorld("");
    }

    private static void queue(int chunkX, int chunkZ) {
        long position = ChunkPos.asLong(chunkX, chunkZ);
        if (QUEUED.add(position)) QUEUE.add(position);
    }

    private static String key(Minecraft minecraft) {
        String key;
        if (minecraft.hasSingleplayerServer() && minecraft.getSingleplayerServer() != null) {
            key = "sp-" + minecraft.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        } else if (minecraft.getCurrentServer() != null) {
            key = "mp-" + minecraft.getCurrentServer().ip;
        } else {
            key = "unknown";
        }
        return key.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static void switchWorld(String key) {
        saveDirty();
        DETAIL.values().forEach(Detail::close);
        DETAIL.clear();
        PAGES.clear();
        SAVED.clear();
        QUEUE.clear();
        QUEUED.clear();
        knownChunks = 0;
        loadingSaved = false;
        if (overview != null) {
            Minecraft.getInstance().getTextureManager().release(overviewLocation);
            overview = null;
            overviewImage = null;
            overviewLocation = null;
        }
        worldKey = key;
        if (key.isEmpty()) return;
        folder = new File(Minecraft.getInstance().gameDirectory, "naruto_shinobi_nations/map/" + key);
        String[] files = folder.list();
        if (files != null) {
            for (String name : files) {
                String[] parts = name.replace(".dat", "").split("_");
                if (!name.endsWith(".dat") || parts.length != 2) continue;
                try {
                    SAVED.add(ChunkPos.asLong(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        overviewImage = readResource("textures/gui/shinobi_world_map.png", OVERVIEW_WIDTH, OVERVIEW_HEIGHT);
        // every page this player has seen inside the base map is read off the game thread, then patched in
        Map<Long, File> toRead = new HashMap<>();
        for (long saved : SAVED) {
            if (inBase(ChunkPos.getX(saved), ChunkPos.getZ(saved))) toRead.put(saved, pageFile(saved));
        }
        loadingSaved = !toRead.isEmpty();
        String loadingFor = key;
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            Map<Long, Page> read = new HashMap<>();
            toRead.forEach((pageKey, file) -> {
                Page page = read(file);
                if (page != null) read.put(pageKey, page);
            });
            return read;
        }, Util.ioPool()).thenAcceptAsync(read -> {
            if (!loadingFor.equals(worldKey)) return;
            read.forEach((pageKey, page) -> {
                if (PAGES.containsKey(pageKey)) return;
                adopt(pageKey, page);
                for (int chunk = page.known.nextSetBit(0); chunk >= 0; chunk = page.known.nextSetBit(chunk + 1)) {
                    patchOverview(page, ChunkPos.getX(pageKey) * PAGE_CHUNKS + chunk % PAGE_CHUNKS,
                            ChunkPos.getZ(pageKey) * PAGE_CHUNKS + chunk / PAGE_CHUNKS);
                }
            });
            loadingSaved = false;
        }, Minecraft.getInstance());
        overview = new DynamicTexture(overviewImage);
        overview.setFilter(false, false);
        overviewLocation = Minecraft.getInstance().getTextureManager().register(
                NarutoShinobiNationsMod.MOD_ID + "/shinobi_map_overview", overview);
    }

    // ---- drawing a chunk ----

    private static void capture(ClientLevel level, LevelChunk chunk) {
        ChunkPos pos = chunk.getPos();
        int[] start = new int[MapTileSampler.PIXELS];
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) start[z * 16 + x] = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        }
        var at = new net.minecraft.core.BlockPos.MutableBlockPos();
        MapTileSampler.Tile tile = MapTileSampler.sample(level.getMinBuildHeight(), level, pos, start,
                (x, y, z) -> chunk.getBlockState(at.set(pos.getMinBlockX() + x, y, pos.getMinBlockZ() + z)));
        int pageX = Math.floorDiv(pos.x, PAGE_CHUNKS), pageZ = Math.floorDiv(pos.z, PAGE_CHUNKS);
        long pageKey = ChunkPos.asLong(pageX, pageZ);
        Page page = PAGES.get(pageKey);
        if (page == null) {
            page = SAVED.contains(pageKey) ? load(pageKey) : null;
            if (page == null) {
                page = new Page();
                PAGES.put(pageKey, page);
            }
        }
        int chunkIndex = Math.floorMod(pos.z, PAGE_CHUNKS) * PAGE_CHUNKS + Math.floorMod(pos.x, PAGE_CHUNKS);
        int originX = Math.floorMod(pos.x, PAGE_CHUNKS) * 16, originZ = Math.floorMod(pos.z, PAGE_CHUNKS) * 16;
        boolean changed = !page.known.get(chunkIndex);
        for (int z = 0; z < 16 && !changed; z++) {
            for (int x = 0; x < 16 && !changed; x++) {
                int index = pixel(originX + x, originZ + z);
                changed = page.colors[index] != tile.colors()[z * 16 + x]
                        || page.heights[index * 2] != tile.heights()[(z * 16 + x) * 2]
                        || page.heights[index * 2 + 1] != tile.heights()[(z * 16 + x) * 2 + 1];
            }
        }
        if (!changed) return;
        if (!page.known.get(chunkIndex)) knownChunks++;
        page.known.set(chunkIndex);
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int index = pixel(originX + x, originZ + z);
                page.colors[index] = tile.colors()[z * 16 + x];
                page.heights[index * 2] = tile.heights()[(z * 16 + x) * 2];
                page.heights[index * 2 + 1] = tile.heights()[(z * 16 + x) * 2 + 1];
            }
        }
        page.dirty = true;
        Detail detail = DETAIL.get(pageKey);
        if (detail != null) detail.drawChunk(page, originX, originZ, true);
        if (inBase(pageX, pageZ)) patchOverview(page, pos.x, pos.z);
    }

    /** The overview pixel of each 4x4 blocks is the block at +2,+2, as in the shipped overview. */
    private static void patchOverview(Page page, int chunkX, int chunkZ) {
        if (overviewImage == null) return;
        int originX = Math.floorMod(chunkX, PAGE_CHUNKS) * 16, originZ = Math.floorMod(chunkZ, PAGE_CHUNKS) * 16;
        int baseX = (chunkX * 16 - MapTileSampler.BASE_MIN_X) / OVERVIEW_SCALE;
        int baseZ = (chunkZ * 16 - MapTileSampler.BASE_MIN_Z) / OVERVIEW_SCALE;
        for (int z = 0; z < 16 / OVERVIEW_SCALE; z++) {
            for (int x = 0; x < 16 / OVERVIEW_SCALE; x++) {
                int px = baseX + x, pz = baseZ + z;
                if (px < 0 || pz < 0 || px >= OVERVIEW_WIDTH || pz >= OVERVIEW_HEIGHT) continue;
                int color = page.colors[pixel(originX + x * OVERVIEW_SCALE + 2, originZ + z * OVERVIEW_SCALE + 2)] & 255;
                overviewImage.setPixelRGBA(px, pz, MapColor.getColorFromPackedId(color));
            }
        }
        overviewDirty = true;
    }

    private static int pixel(int x, int z) {
        return z * PAGE_PIXELS + x;
    }

    /** A page wholly inside the bundled base map. */
    public static boolean inBase(int pageX, int pageZ) {
        return pageX * PAGE_PIXELS >= MapTileSampler.BASE_MIN_X && (pageX + 1) * PAGE_PIXELS - 1 <= MapTileSampler.BASE_MAX_X
                && pageZ * PAGE_PIXELS >= MapTileSampler.BASE_MIN_Z && (pageZ + 1) * PAGE_PIXELS - 1 <= MapTileSampler.BASE_MAX_Z;
    }

    private static NativeImage readResource(String path, int width, int height) {
        try (InputStream stream = Minecraft.getInstance().getResourceManager()
                .open(ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, path))) {
            NativeImage image = NativeImage.read(stream);
            if (image.getWidth() == width && image.getHeight() == height) return image;
            image.close();
        } catch (Exception error) {
            NarutoShinobiNationsMod.LOGGER.warn("Missing Shinobi map texture {}", path, error);
        }
        return new NativeImage(width, height, true);
    }

    // ---- disk ----

    private static File pageFile(long key) {
        return new File(folder, ChunkPos.getX(key) + "_" + ChunkPos.getZ(key) + ".dat");
    }

    /** A saved page, read now (on the game thread: only for a single page the screen or a capture needs). */
    private static Page load(long key) {
        Page loaded = PAGES.get(key);
        if (loaded != null) return loaded;
        Page page = read(pageFile(key));
        if (page != null) adopt(key, page);
        return page;
    }

    private static void adopt(long key, Page page) {
        knownChunks += page.known.cardinality();
        PAGES.put(key, page);
    }

    /** Reads a page file; safe off the game thread. A damaged page is drawn again as the player sees it. */
    private static Page read(File file) {
        try {
            CompoundTag tag = NbtIo.readCompressed(file);
            byte[] colors = tag.getByteArray("Colors"), heights = tag.getByteArray("Heights");
            Page page = new Page();
            if (colors.length != page.colors.length || heights.length != page.heights.length) return null;
            System.arraycopy(colors, 0, page.colors, 0, colors.length);
            System.arraycopy(heights, 0, page.heights, 0, heights.length);
            page.known.or(BitSet.valueOf(tag.getLongArray("Known")));
            return page;
        } catch (Exception error) {
            NarutoShinobiNationsMod.LOGGER.warn("Ignoring unreadable Shinobi map page {}", file, error);
            return null;
        }
    }

    /** Writes changed pages off the render thread, each whole or not at all. */
    private static void saveDirty() {
        if (folder == null) return;
        File target = folder;
        PAGES.forEach((key, page) -> {
            if (!page.dirty) return;
            page.dirty = false;
            CompoundTag tag = new CompoundTag();
            tag.putLongArray("Known", page.known.toLongArray());
            tag.putByteArray("Colors", page.colors.clone());
            tag.putByteArray("Heights", page.heights.clone());
            SAVED.add(key);
            File file = new File(target, ChunkPos.getX(key) + "_" + ChunkPos.getZ(key) + ".dat");
            Util.ioPool().execute(() -> {
                try {
                    target.mkdirs();
                    File temp = new File(file.getPath() + ".tmp");
                    NbtIo.writeCompressed(tag, temp);
                    Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (Exception error) {
                    NarutoShinobiNationsMod.LOGGER.warn("Could not save Shinobi map page {}", file, error);
                }
            });
        });
    }

    /** A zoomed-in page: the base map page, with what this player has seen drawn over it. */
    private static final class Detail {
        final NativeImage image;
        final DynamicTexture texture;
        final ResourceLocation location;

        Detail(int pageX, int pageZ) {
            image = inBase(pageX, pageZ)
                    ? readResource("textures/gui/shinobi_base_map/" + pageX + "_" + pageZ + ".png", PAGE_PIXELS, PAGE_PIXELS)
                    : new NativeImage(PAGE_PIXELS, PAGE_PIXELS, true);
            long key = ChunkPos.asLong(pageX, pageZ);
            Page page = PAGES.containsKey(key) ? PAGES.get(key) : SAVED.contains(key) ? load(key) : null;
            if (page != null) {
                for (int chunk = page.known.nextSetBit(0); chunk >= 0; chunk = page.known.nextSetBit(chunk + 1)) {
                    drawChunk(page, chunk % PAGE_CHUNKS * 16, chunk / PAGE_CHUNKS * 16, false);
                }
            }
            texture = new DynamicTexture(image);
            texture.setFilter(false, false);
            location = Minecraft.getInstance().getTextureManager().register(
                    NarutoShinobiNationsMod.MOD_ID + "/shinobi_map_page/" + pageX + "_" + pageZ, texture);
        }

        void drawChunk(Page page, int originX, int originZ, boolean upload) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    image.setPixelRGBA(originX + x, originZ + z,
                            MapColor.getColorFromPackedId(page.colors[pixel(originX + x, originZ + z)] & 255));
                }
            }
            if (upload) texture.upload();
        }

        void close() {
            Minecraft.getInstance().getTextureManager().release(location);
        }
    }
}
