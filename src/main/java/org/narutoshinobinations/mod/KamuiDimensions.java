package org.narutoshinobinations.mod;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class KamuiDimensions {
    public static final ResourceKey<Level> KAMUI_DIMENSION = ResourceKey.create(
            Registries.DIMENSION,
            new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "kamui_dimension")
    );

    private static final String RETURN_DIMENSION = "NarutoShinobiNationsKamuiReturnDimension";
    private static final String RETURN_X = "NarutoShinobiNationsKamuiReturnX";
    private static final String RETURN_Y = "NarutoShinobiNationsKamuiReturnY";
    private static final String RETURN_Z = "NarutoShinobiNationsKamuiReturnZ";
    private static final String RETURN_YAW = "NarutoShinobiNationsKamuiReturnYaw";
    private static final String RETURN_PITCH = "NarutoShinobiNationsKamuiReturnPitch";
    private static final String KAMUI_X = "NarutoShinobiNationsKamuiX";
    private static final String KAMUI_Y = "NarutoShinobiNationsKamuiY";
    private static final String KAMUI_Z = "NarutoShinobiNationsKamuiZ";
    private static final String KAMUI_YAW = "NarutoShinobiNationsKamuiYaw";
    private static final String KAMUI_PITCH = "NarutoShinobiNationsKamuiPitch";
    private static final double SPAWN_X = 7.5D;
    private static final double SPAWN_Y = 9.0D;
    private static final double SPAWN_Z = 7.5D;

    private KamuiDimensions() {
    }

    public static boolean isKamuiDimension(Level level) {
        return level.dimension().equals(KAMUI_DIMENSION);
    }

    public static boolean toggle(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return false;
        }

        if (isKamuiDimension(player.level())) {
            return returnToSource(player, server);
        }

        ServerLevel kamui = server.getLevel(KAMUI_DIMENSION);
        if (kamui == null) {
            player.displayClientMessage(ModText.text("message.kamui_unavailable"), true);
            return false;
        }

        rememberSourcePosition(player);
        enterKamui(player, kamui);
        player.displayClientMessage(ModText.text("message.entered_kamui_dimension"), true);
        return true;
    }

    public static void rememberSourcePosition(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.putString(RETURN_DIMENSION, player.level().dimension().location().toString());
        data.putDouble(RETURN_X, player.getX());
        data.putDouble(RETURN_Y, player.getY());
        data.putDouble(RETURN_Z, player.getZ());
        data.putFloat(RETURN_YAW, player.getYRot());
        data.putFloat(RETURN_PITCH, player.getXRot());
    }

    private static void rememberKamuiPosition(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.putDouble(KAMUI_X, player.getX());
        data.putDouble(KAMUI_Y, player.getY());
        data.putDouble(KAMUI_Z, player.getZ());
        data.putFloat(KAMUI_YAW, player.getYRot());
        data.putFloat(KAMUI_PITCH, player.getXRot());
    }

    private static void enterKamui(ServerPlayer player, ServerLevel kamui) {
        CompoundTag data = player.getPersistentData();
        double x = data.contains(KAMUI_X) ? data.getDouble(KAMUI_X) : SPAWN_X;
        double y = data.contains(KAMUI_Y) ? data.getDouble(KAMUI_Y) : SPAWN_Y;
        double z = data.contains(KAMUI_Z) ? data.getDouble(KAMUI_Z) : SPAWN_Z;
        float yaw = data.contains(KAMUI_YAW) ? data.getFloat(KAMUI_YAW) : player.getYRot();
        float pitch = data.contains(KAMUI_PITCH) ? data.getFloat(KAMUI_PITCH) : player.getXRot();

        kamui.getChunk(((int)Math.floor(x)) >> 4, ((int)Math.floor(z)) >> 4);
        teleport(player, kamui, x, y, z, yaw, pitch);
    }

    public static boolean returnToSource(ServerPlayer player, MinecraftServer server) {
        if (isKamuiDimension(player.level())) {
            rememberKamuiPosition(player);
        }
        CompoundTag data = player.getPersistentData();
        ServerLevel destination = resolveReturnLevel(server, data.getString(RETURN_DIMENSION));
        if (destination == null || destination.dimension().equals(KAMUI_DIMENSION)) {
            destination = server.overworld();
        }

        double x = data.contains(RETURN_X) ? data.getDouble(RETURN_X) : destination.getSharedSpawnPos().getX() + 0.5D;
        double y = data.contains(RETURN_Y) ? data.getDouble(RETURN_Y) : destination.getSharedSpawnPos().getY() + 1.0D;
        double z = data.contains(RETURN_Z) ? data.getDouble(RETURN_Z) : destination.getSharedSpawnPos().getZ() + 0.5D;
        float yaw = data.contains(RETURN_YAW) ? data.getFloat(RETURN_YAW) : destination.getSharedSpawnAngle();
        float pitch = data.contains(RETURN_PITCH) ? data.getFloat(RETURN_PITCH) : 0.0F;

        teleport(player, destination, x, y, z, yaw, pitch);
        player.displayClientMessage(ModText.text("message.left_kamui_dimension"), true);
        return true;
    }

    private static ServerLevel resolveReturnLevel(MinecraftServer server, String dimensionId) {
        ResourceLocation location = ResourceLocation.tryParse(dimensionId);
        if (location == null) {
            return null;
        }

        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, location);
        return server.getLevel(key);
    }

    private static void teleport(ServerPlayer player, ServerLevel destination,
                                 double x, double y, double z, float yaw, float pitch) {
        player.stopRiding();
        player.teleportTo(destination, x, y, z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        player.clearFire();
        destination.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.72F);
    }
}
