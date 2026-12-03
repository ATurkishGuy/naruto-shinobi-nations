package org.narutoshinobinations.mod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/** Schedules an offline-safe full replacement of the bundled Shinobi World. */
public final class ShinobiWorldResetManager {
    private ShinobiWorldResetManager() {
    }

    public static void requestReset(ServerPlayer requester) {
        if (!requester.hasPermissions(2)) {
            requester.sendSystemMessage(ModText.text("message.reset_shinobi_world.no_permission"));
            return;
        }

        MinecraftServer server = requester.getServer();
        if (server == null) return;
        ServerLevel shinobiWorld = server.getLevel(ShinobiDimensions.SHINOBI_WORLD);
        if (shinobiWorld == null) {
            requester.sendSystemMessage(ModText.text("message.shinobi_world_unavailable"));
            return;
        }

        Path worldRoot = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Path requestFile = worldRoot.resolve(ShinobiWorldTemplateInstaller.RESET_REQUEST_FILE).normalize();
        if (!requestFile.startsWith(worldRoot)) return;
        try {
            Files.writeString(requestFile, "Operator requested an atomic Shinobi World reset.\n");
            if (!ShinobiWorldTemplateInstaller.templateAvailable()) {
                Files.deleteIfExists(requestFile);
                requester.sendSystemMessage(ModText.text("message.reset_shinobi_world.failed"));
                return;
            }
        } catch (IOException exception) {
            NarutoShinobiNationsMod.LOGGER.error("Could not schedule the Shinobi World reset.", exception);
            requester.sendSystemMessage(ModText.text("message.reset_shinobi_world.failed"));
            return;
        }

        ShinobiWorldSettingsData.get(shinobiWorld).beginShinobiWorldReset();
        NarutoNpcPopulationData.get(server).beginAdministrativeReset();
        NarutoWorldData.get(shinobiWorld).resetUniqueCharacters();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ShinobiDimensions.evacuateForReset(player, server.overworld());
            player.sendSystemMessage(ModText.text("message.reset_shinobi_world.scheduled"));
        }
        java.util.List<net.minecraft.world.entity.Entity> entities = new java.util.ArrayList<>();
        shinobiWorld.getAllEntities().forEach(entities::add);
        for (var entity : entities) if (!(entity instanceof ServerPlayer)) entity.discard();
        NarutoWorldData.get(shinobiWorld).resetNpcTracking();
        NarutoShinobiNationsMod.LOGGER.info("Atomic Shinobi World reset scheduled by {}; server remains online.",
                requester.getGameProfile().getName());
    }
}
