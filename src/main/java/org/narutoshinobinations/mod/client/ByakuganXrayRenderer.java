package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;

/**
 * Lightweight client state used by the world-render mixins. The old ore and
 * block-entity highlighting implementation intentionally no longer exists.
 */
public final class ByakuganXrayRenderer {
    private ByakuganXrayRenderer() {
    }

    public static int transparencyLevel() {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null) {
            return 0;
        }

        return switch (ClientEyeStateData.localEyeKey()) {
            case "byakugan_2", "byakugan_two" -> 2;
            case "byakugan_3", "byakugan_three" -> 3;
            default -> 0;
        };
    }

    public static void clear() {
        // Render state is derived directly from ClientEyeStateData each frame.
    }
}
