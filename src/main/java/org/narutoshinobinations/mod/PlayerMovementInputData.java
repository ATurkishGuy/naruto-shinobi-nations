package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

public final class PlayerMovementInputData {
    private static final MovementInput NONE = new MovementInput(false, false, false, false);
    private static final Map<UUID, MovementInput> INPUTS = new HashMap<>();

    private PlayerMovementInputData() {
    }

    public static void set(ServerPlayer player, boolean forward, boolean backward, boolean left, boolean right) {
        INPUTS.put(player.getUUID(), new MovementInput(forward, backward, left, right));
    }

    public static MovementInput get(ServerPlayer player) {
        return INPUTS.getOrDefault(player.getUUID(), NONE);
    }

    public static void clear(ServerPlayer player) {
        INPUTS.remove(player.getUUID());
    }

    public record MovementInput(boolean forward, boolean backward, boolean left, boolean right) {
    }
}
