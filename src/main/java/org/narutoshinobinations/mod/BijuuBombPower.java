package org.narutoshinobinations.mod;

/** Shared server-side charge steps; percentages are never rounded into the next step. */
public final class BijuuBombPower {
    private BijuuBombPower() {}
    public static int step(double progress) {
        return Math.min(19, Math.max(0, (int)Math.floor(Math.max(0, Math.min(1, progress)) * 20 + 1e-6)));
    }
    public static double radius(double progress, boolean juubi) {
        return (16.0 + 240.0 * step(progress) / 19.0) / (juubi ? 1.0 : 3.0);
    }
    public static double strength(double progress) { return (32.0 + 480.0 * step(progress) / 19.0) / 512.0; }
    public static float damage(double progress, boolean juubi) {
        return (float)((juubi ? 90000.0 : 9000.0) * strength(progress));
    }
}
