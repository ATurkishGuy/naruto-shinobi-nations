package org.narutoshinobinations.mod.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public final class ClientChakraWalkVisualData {
    private static final Map<UUID, Direction> WALL_DIRECTIONS = new HashMap<>();

    private ClientChakraWalkVisualData() {
    }

    public static void set(UUID playerId, Direction direction) {
        if (direction == null) {
            WALL_DIRECTIONS.remove(playerId);
        } else {
            WALL_DIRECTIONS.put(playerId, direction);
        }
    }

    public static Direction get(UUID playerId) {
        return WALL_DIRECTIONS.get(playerId);
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }

        for (AbstractClientPlayer player : minecraft.level.players()) {
            if (!WALL_DIRECTIONS.containsKey(player.getUUID())) {
                continue;
            }

            Vec3 movement = player.getDeltaMovement();
            Direction surface = WALL_DIRECTIONS.get(player.getUUID());
            Vec3 normal = new Vec3(surface.getStepX(), surface.getStepY(), surface.getStepZ());
            Vec3 tangent = movement.subtract(normal.scale(movement.dot(normal)));
            boolean moving = tangent.lengthSqr() > 0.0016D;
            player.walkAnimation.update(moving ? player.isSprinting() ? 1.0F : 0.8F : 0.0F, 0.45F);
        }
    }

    public static void clear() {
        WALL_DIRECTIONS.clear();
    }
}
