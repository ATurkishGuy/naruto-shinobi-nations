package org.narutoshinobinations.mod;

import net.minecraft.server.level.ServerPlayer;

public final class JutsuCooldownManager {
    private JutsuCooldownManager() {
    }

    public static boolean canUse(ServerPlayer player, JutsuType type, boolean showMessage) {
        return true;
    }

    public static void start(ServerPlayer player, JutsuType type) {
        // Cooldowns are intentionally disabled for release and Rinnegan jutsus.
    }

    public static int cooldownTicks(ServerPlayer player, JutsuType type) {
        return 0;
    }

    public static int standardCooldownTicks(ServerPlayer player) {
        return 0;
    }
}
