package org.narutoshinobinations.mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class ChakraWalkManager {
    private static final int CHAKRA_PER_SECOND = 5;
    private static final Set<UUID> ACTIVE = new HashSet<>();
    private static final Map<UUID, Direction> WALL_DIRECTIONS = new HashMap<>();

    private ChakraWalkManager() {
    }

    public static void toggle(ServerPlayer player) {
        UUID id = player.getUUID();

        if (ACTIVE.remove(id)) {
            ChakraWalkPhysics.reset(player);
            sync(player, false);
            player.displayClientMessage(ModText.text("message.chakra_walk_off"), true);
            return;
        }

        if (PlayerSkillData.getChakra(player) <= 0) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra", CHAKRA_PER_SECOND), true);
            sync(player, false);
            return;
        }

        ACTIVE.add(id);
        sync(player, true);
        player.displayClientMessage(ModText.text("message.chakra_walk_on"), true);
    }

    public static void tick(ServerPlayer player) {
        if (!ACTIVE.contains(player.getUUID())) {
            return;
        }

        ChakraWalkPhysics.MovementMode mode = ChakraWalkPhysics.apply(player);
        updateWallVisual(player, mode);
        if (mode == ChakraWalkPhysics.MovementMode.NONE) {
            return;
        }

        if (PlayerSkillData.getChakra(player) <= 0
                || (player.tickCount % 20 == 0 && !PlayerSkillData.consumeChakra(player, CHAKRA_PER_SECOND))) {
            deactivate(player, true);
        }
    }

    public static void jump(ServerPlayer player) {
        if (ACTIVE.contains(player.getUUID())) {
            int jumpLevel = PlayerSkillData.get(player, SkillType.JUMP);
            double multiplier = (1.0D + jumpLevel * 0.025D)
                    * LegacySkillJutsuManager.gateJumpMultiplier(player);
            ChakraWalkPhysics.beginSurfaceJump(player, multiplier);
        }
    }

    public static void deactivate(ServerPlayer player, boolean notify) {
        ACTIVE.remove(player.getUUID());
        updateWallVisual(player, ChakraWalkPhysics.MovementMode.NONE);
        ChakraWalkPhysics.reset(player);
        sync(player, false);

        if (notify) {
            player.displayClientMessage(ModText.text("message.chakra_walk_exhausted"), true);
        }
    }

    public static void sync(ServerPlayer player, boolean active) {
        ModNetworking.CHANNEL.send(
                net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                new ClientboundChakraWalkStatePacket(active)
        );
    }

    private static void updateWallVisual(ServerPlayer player, ChakraWalkPhysics.MovementMode mode) {
        UUID id = player.getUUID();
        Direction direction = switch (mode) {
            case WALL, CEILING, AIRBORNE -> ChakraWalkPhysics.visualDirection(player);
            default -> null;
        };
        Direction previous = WALL_DIRECTIONS.get(id);

        if (direction == previous) {
            return;
        }

        if (direction == null) {
            WALL_DIRECTIONS.remove(id);
        } else {
            WALL_DIRECTIONS.put(id, direction);
        }

        ModNetworking.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new ClientboundChakraWalkVisualPacket(id, direction)
        );
    }
}
