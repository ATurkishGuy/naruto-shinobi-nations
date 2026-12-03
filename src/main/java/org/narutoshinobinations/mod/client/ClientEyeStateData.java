package org.narutoshinobinations.mod.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

public final class ClientEyeStateData {
    private static final Map<UUID, String> ACTIVE_EYES = new HashMap<>();
    private static final Map<String, ResourceLocation> EYE_TEXTURES = new HashMap<>();
    private static String localEyeKey = "";

    private ClientEyeStateData() {
    }

    public static void set(UUID playerId, String eyeKey) {
        String normalizedKey = eyeKey == null ? "" : eyeKey;

        if (eyeKey == null || eyeKey.isBlank()) {
            ACTIVE_EYES.remove(playerId);
        } else {
            ACTIVE_EYES.put(playerId, eyeKey);
        }

        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player != null && minecraft.player.getUUID().equals(playerId)) {
            localEyeKey = normalizedKey;
            if (normalizedKey.isBlank()) ClientDojutsuInsightData.clear();
            NarutoShinobiNationsMod.LOGGER.info("Local eye state changed to '{}'", normalizedKey);
        }
    }

    public static ResourceLocation texture(UUID playerId) {
        String key = ACTIVE_EYES.get(playerId);
        String textureKey = "byakugan_3".equals(key) ? "byakugan_2" : key;

        if (textureKey == null) {
            return null;
        }

        return EYE_TEXTURES.computeIfAbsent(textureKey, value -> ResourceLocation.tryBuild(
                NarutoShinobiNationsMod.MOD_ID, "textures/entity/eyes/" + value + ".png"
        ));
    }

    public static String eyeKey(UUID playerId) {
        return ACTIVE_EYES.getOrDefault(playerId, "");
    }

    public static String localEyeKey() {
        return localEyeKey;
    }

    public static void clear() {
        ACTIVE_EYES.clear();
        localEyeKey = "";
    }
}
