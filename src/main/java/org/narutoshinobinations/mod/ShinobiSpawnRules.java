package org.narutoshinobinations.mod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.registries.ForgeRegistries;

public final class ShinobiSpawnRules {
    private static final String MANUAL_SPAWN_TAG = "NarutoShinobiNationsManualSpawn";

    private ShinobiSpawnRules() {
    }

    public static boolean isManualSpawn(MobSpawnType spawnType) {
        return spawnType == MobSpawnType.SPAWN_EGG
                || spawnType == MobSpawnType.COMMAND
                || spawnType == MobSpawnType.DISPENSER
                || spawnType == MobSpawnType.BUCKET;   // a fish or axolotl let out of a bucket (it vanished at once, 11-21)
    }

    public static void markManualSpawn(Entity entity) {
        entity.getPersistentData().putBoolean(MANUAL_SPAWN_TAG, true);
    }

    public static boolean wasManuallySpawned(Entity entity) {
        return entity.getPersistentData().getBoolean(MANUAL_SPAWN_TAG);
    }

    public static boolean belongsToThisMod(Entity entity) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id != null && NarutoShinobiNationsMod.MOD_ID.equals(id.getNamespace());
    }
}
