package org.narutoshinobinations.mod.client;

public final class ClientTsukuyomiData {
    private static int remainingTicks;

    private ClientTsukuyomiData() {
    }

    public static void set(boolean active, int durationTicks) {
        remainingTicks = active ? Math.max(1, durationTicks) : 0;
    }

    public static void tick() {
        if (remainingTicks > 0) {
            remainingTicks--;
        }
    }

    public static boolean active() {
        return remainingTicks > 0;
    }

    public static void clear() {
        remainingTicks = 0;
    }
}
