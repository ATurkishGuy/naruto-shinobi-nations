package org.narutoshinobinations.mod.client;

import net.minecraft.util.Mth;

public final class ClientMangekyouBlindnessData {
    private static float progress;

    private ClientMangekyouBlindnessData() {
    }

    public static float progress() {
        return progress;
    }

    public static void set(float value) {
        progress = Mth.clamp(value, 0.0F, 1.0F);
    }

    public static void clear() {
        progress = 0.0F;
    }
}
