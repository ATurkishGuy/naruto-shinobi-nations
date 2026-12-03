package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class ShinobiDimensions {
    public static final ResourceKey<Level> SHINOBI_WORLD = ResourceKey.create(
            Registries.DIMENSION,
            new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "shinobi_world")
    );

    private static final String RETURN_X = "NarutoShinobiNationsShinobiReturnX";
    private static final String RETURN_Y = "NarutoShinobiNationsShinobiReturnY";
    private static final String RETURN_Z = "NarutoShinobiNationsShinobiReturnZ";
    private static final String RETURN_YAW = "NarutoShinobiNationsShinobiReturnYaw";
    private static final String RETURN_PITCH = "NarutoShinobiNationsShinobiReturnPitch";
    private static final String SHINOBI_X = "NarutoShinobiNationsShinobiWorldX";
    private static final String SHINOBI_Y = "NarutoShinobiNationsShinobiWorldY";
    private static final String SHINOBI_Z = "NarutoShinobiNationsShinobiWorldZ";
    private static final String SHINOBI_YAW = "NarutoShinobiNationsShinobiWorldYaw";
    private static final String SHINOBI_PITCH = "NarutoShinobiNationsShinobiWorldPitch";
    private static final String SHINOBI_RESET_EPOCH = "NarutoShinobiNationsShinobiWorldResetEpoch";
    private static final int MAP_SPAWN_X = 550;
    private static final int MAP_SPAWN_Z = -1613;

    private ShinobiDimensions() {
    }

    public static boolean isShinobiWorld(Level level) {
        return level.dimension().equals(SHINOBI_WORLD);
    }

    public static void toggle(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }

        if (player.level().dimension().location().getNamespace().equals("naruto_shinobi_nations_story")) {   // a story memory (Yankı) has its own way out
            player.sendSystemMessage(ModText.text("message.shinobi_world_memory"));
            return;
        }
        if (isShinobiWorld(player.level())) {
            rememberShinobiPosition(player);
            returnToOverworld(player, server.overworld());
            return;
        }

        ServerLevel shinobiWorld = server.getLevel(SHINOBI_WORLD);
        if (shinobiWorld == null) {
            player.sendSystemMessage(ModText.text("message.shinobi_world_unavailable"));
            return;
        }

        rememberOverworldPosition(player, server.overworld());
        enterShinobiWorld(player, shinobiWorld);
        player.sendSystemMessage(ModText.text("message.entered_shinobi_world"));
    }

    private static void rememberShinobiPosition(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.putDouble(SHINOBI_X, player.getX());
        data.putDouble(SHINOBI_Y, player.getY());
        data.putDouble(SHINOBI_Z, player.getZ());
        data.putFloat(SHINOBI_YAW, player.getYRot());
        data.putFloat(SHINOBI_PITCH, player.getXRot());
    }

    private static void enterShinobiWorld(ServerPlayer player, ServerLevel shinobiWorld) {
        CompoundTag data = player.getPersistentData();
        long currentEpoch = ShinobiWorldSettingsData.get(shinobiWorld).shinobiWorldResetEpoch();
        if (data.getLong(SHINOBI_RESET_EPOCH) == currentEpoch
                && data.contains(SHINOBI_X) && data.contains(SHINOBI_Y) && data.contains(SHINOBI_Z)) {
            teleport(player, shinobiWorld,
                    data.getDouble(SHINOBI_X),
                    data.getDouble(SHINOBI_Y),
                    data.getDouble(SHINOBI_Z),
                    data.getFloat(SHINOBI_YAW),
                    data.getFloat(SHINOBI_PITCH));
            return;
        }

        BlockPos arrival = surfacePosition(shinobiWorld, MAP_SPAWN_X, MAP_SPAWN_Z);
        data.putLong(SHINOBI_RESET_EPOCH, currentEpoch);
        teleport(player, shinobiWorld,
                arrival.getX() + 0.5D,
                arrival.getY(),
                arrival.getZ() + 0.5D,
                player.getYRot(),
                player.getXRot());
    }

    static void evacuateForReset(ServerPlayer player, ServerLevel overworld) {
        if (!isShinobiWorld(player.level())) return;
        BlockPos spawn = overworld.getSharedSpawnPos();
        BlockPos safeSpawn = surfacePosition(overworld, spawn.getX(), spawn.getZ());
        teleport(player, overworld, safeSpawn.getX() + 0.5D, safeSpawn.getY(), safeSpawn.getZ() + 0.5D,
                overworld.getSharedSpawnAngle(), 0.0F);
    }

    private static void rememberOverworldPosition(ServerPlayer player, ServerLevel overworld) {
        CompoundTag data = player.getPersistentData();
        if (player.level().dimension().equals(Level.OVERWORLD)) {
            data.putDouble(RETURN_X, player.getX());
            data.putDouble(RETURN_Y, player.getY());
            data.putDouble(RETURN_Z, player.getZ());
            data.putFloat(RETURN_YAW, player.getYRot());
            data.putFloat(RETURN_PITCH, player.getXRot());
            return;
        }

        BlockPos spawn = overworld.getSharedSpawnPos();
        BlockPos safeSpawn = surfacePosition(overworld, spawn.getX(), spawn.getZ());
        data.putDouble(RETURN_X, safeSpawn.getX() + 0.5D);
        data.putDouble(RETURN_Y, safeSpawn.getY());
        data.putDouble(RETURN_Z, safeSpawn.getZ() + 0.5D);
        data.putFloat(RETURN_YAW, overworld.getSharedSpawnAngle());
        data.putFloat(RETURN_PITCH, 0.0F);
    }

    private static void returnToOverworld(ServerPlayer player, ServerLevel overworld) {
        CompoundTag data = player.getPersistentData();
        double x;
        double y;
        double z;
        float yaw;
        float pitch;

        if (data.contains(RETURN_X) && data.contains(RETURN_Y) && data.contains(RETURN_Z)) {
            x = data.getDouble(RETURN_X);
            y = data.getDouble(RETURN_Y);
            z = data.getDouble(RETURN_Z);
            yaw = data.getFloat(RETURN_YAW);
            pitch = data.getFloat(RETURN_PITCH);
        } else {
            BlockPos spawn = overworld.getSharedSpawnPos();
            BlockPos safeSpawn = surfacePosition(overworld, spawn.getX(), spawn.getZ());
            x = safeSpawn.getX() + 0.5D;
            y = safeSpawn.getY();
            z = safeSpawn.getZ() + 0.5D;
            yaw = overworld.getSharedSpawnAngle();
            pitch = 0.0F;
        }

        teleport(player, overworld, x, y, z, yaw, pitch);
        player.sendSystemMessage(ModText.text("message.returned_to_overworld"));
    }

    private static BlockPos surfacePosition(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, Math.max(level.getMinBuildHeight() + 1, y), z);
    }

    private static void teleport(ServerPlayer player, ServerLevel destination,
                                 double x, double y, double z, float yaw, float pitch) {
        player.stopRiding();
        player.teleportTo(destination, x, y, z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        player.clearFire();
    }
}
