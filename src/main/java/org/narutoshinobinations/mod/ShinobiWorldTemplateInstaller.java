package org.narutoshinobinations.mod;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ShinobiWorldTemplateInstaller {
    private static final String TEMPLATE_RESOURCE = "/naruto_shinobi_nations/shinobi_world_template.zip";
    private static final String MARKER_FILE = ".naruto_shinobi_nations_shinobi_map_v11";
    private static final List<String> PREVIOUS_BUNDLED_MARKERS = List.of(
            ".naruto_shinobi_nations_shinobi_map_v10",
            ".naruto_shinobi_nations_shinobi_map_v9",
            ".naruto_shinobi_nations_shinobi_map_v8",
            ".naruto_shinobi_nations_shinobi_map_v7",
            ".naruto_shinobi_nations_shinobi_map_v6",
            ".naruto_shinobi_nations_shinobi_map_v5",
            ".naruto_shinobi_nations_shinobi_map_v4",
            ".naruto_shinobi_nations_shinobi_map_v3",
            ".naruto_shinobi_nations_shinobi_map_v2",
            ".naruto_shinobi_nations_shinobi_map_v1"
    );
    private static final String STAGING_FOLDER = ".shinobi-template-staging";
    static final String RESET_REQUEST_FILE = ".naruto_shinobi_nations_reset_shinobi_world";
    private static final int EXPECTED_REGION_FILES = 48;

    private ShinobiWorldTemplateInstaller() {
    }

    static boolean templateAvailable() {
        try (InputStream resource = ShinobiWorldTemplateInstaller.class.getResourceAsStream(TEMPLATE_RESOURCE)) {
            return resource != null;
        } catch (IOException ignored) {
            return false;
        }
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        Path worldRoot = event.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Path dimensionRoot = worldRoot.resolve("dimensions")
                .resolve(NarutoShinobiNationsMod.MOD_ID)
                .resolve("shinobi_world")
                .normalize();

        if (!dimensionRoot.startsWith(worldRoot)) {
            NarutoShinobiNationsMod.LOGGER.error("Refusing to install the Shinobi World map outside the active save folder.");
            return;
        }

        try {
            Path resetRequest = worldRoot.resolve(RESET_REQUEST_FILE).normalize();
            if (Files.isRegularFile(resetRequest)) {
                // Keep the current region intact until all 48 replacement
                // files have been extracted and verified in staging.
                Files.deleteIfExists(dimensionRoot.resolve(MARKER_FILE));
                for (String previousMarker : PREVIOUS_BUNDLED_MARKERS) {
                    Files.deleteIfExists(dimensionRoot.resolve(previousMarker));
                }
                Files.deleteIfExists(resetRequest);
                NarutoShinobiNationsMod.LOGGER.info("Preparing an atomic operator-requested Shinobi World reset.");
            }
            installIfNeeded(dimensionRoot);
        } catch (IOException exception) {
            NarutoShinobiNationsMod.LOGGER.error("Could not install the Shinobi World map template.", exception);
        }
    }

    private static void installIfNeeded(Path dimensionRoot) throws IOException {
        Path marker = dimensionRoot.resolve(MARKER_FILE);
        if (Files.isRegularFile(marker)) {
            return;
        }

        Path regionFolder = dimensionRoot.resolve("region");
        Path entitiesFolder = dimensionRoot.resolve("entities");
        Path poiFolder = dimensionRoot.resolve("poi");

        try (InputStream resource = ShinobiWorldTemplateInstaller.class.getResourceAsStream(TEMPLATE_RESOURCE)) {
            if (resource == null) {
                NarutoShinobiNationsMod.LOGGER.warn("Shinobi World template archive is not bundled; normal terrain will be used.");
                return;
            }

            Path stagingRoot = dimensionRoot.resolve(STAGING_FOLDER);
            deleteTree(stagingRoot);
            Path stagingRegion = stagingRoot.resolve("region");
            Files.createDirectories(stagingRegion);

            int installedFiles = extractRegions(resource, stagingRegion);
            if (installedFiles != EXPECTED_REGION_FILES) {
                deleteTree(stagingRoot);
                throw new IOException("Shinobi World template is incomplete: expected "
                        + EXPECTED_REGION_FILES + " region files, found " + installedFiles + ".");
            }

            Files.createDirectories(dimensionRoot);
            if (Files.exists(regionFolder)) {
                deleteTree(regionFolder);
            }
            deleteTree(entitiesFolder);
            deleteTree(poiFolder);
            try {
                Files.move(stagingRegion, regionFolder, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException ignored) {
                Files.move(stagingRegion, regionFolder);
            }
            Files.writeString(marker, "Installed " + installedFiles + " map region files.\n");
            for (String previousMarker : PREVIOUS_BUNDLED_MARKERS) {
                Files.deleteIfExists(dimensionRoot.resolve(previousMarker));
            }
            deleteTree(stagingRoot);
            NarutoShinobiNationsMod.LOGGER.info("Installed {} Shinobi World map region files.", installedFiles);
        }
    }

    private static int extractRegions(InputStream resource, Path stagingRegion) throws IOException {
        int installedFiles = 0;
        try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(resource))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName().replace('\\', '/');
                if (entry.isDirectory() || !name.startsWith("region/") || !name.endsWith(".mca")) {
                    zip.closeEntry();
                    continue;
                }

                String fileName = name.substring("region/".length());
                if (fileName.contains("/") || fileName.contains("\\")) {
                    zip.closeEntry();
                    continue;
                }

                Path destination = stagingRegion.resolve(fileName).normalize();
                if (!destination.getParent().equals(stagingRegion)) {
                    throw new IOException("Unsafe path in Shinobi World template: " + name);
                }
                Files.copy(zip, destination, StandardCopyOption.REPLACE_EXISTING);
                installedFiles++;
                zip.closeEntry();
            }
        }
        return installedFiles;
    }

    private static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }
}
