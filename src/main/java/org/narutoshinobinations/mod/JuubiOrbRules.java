package org.narutoshinobinations.mod;

/** Shared server/render geometry and pure rules. Local forward is positive Z. */
public final class JuubiOrbRules {
    public static final double RANGE_SQUARED = 4900;
    private JuubiOrbRules() {}
    public static boolean inRange(double distanceSquared, boolean sameDimension) {
        return sameDimension && Double.isFinite(distanceSquared) && distanceSquared <= RANGE_SQUARED;
    }
    public static double remainingFactor(int rods) { return Math.max(0, 5 - Math.max(0, rods)) / 5.0; }
    public static int lockedReserve(int stored, int reserve, int oldCapacity, int newCapacity) {
        if (newCapacity < oldCapacity) reserve += Math.max(0, stored - reserve - newCapacity);
        else if (newCapacity > oldCapacity) reserve = Math.max(0, reserve - (newCapacity - oldCapacity));
        return Math.max(0, Math.min(stored, reserve));
    }
    public static double protection(int count) { return Math.max(0, Math.min(1, (count - 1) * .2)); }
    public static float extractionDamage(float actualHit) { return Math.max(0, actualHit) * .5f; }
    public static boolean covered(int count, double x, double y, double z) {
        if (count <= 0) return false;
        if (count >= 6) return true;
        // Front face, then crown, legs, rear, then sides become openings.
        if (z > .65 && Math.abs(y) < .70) return false;
        if (count <= 4 && y > .45) return false;
        if (count <= 3 && y < -.25 && z > .15) return false;
        if (count <= 2 && z < -.45) return false;
        if (count <= 1 && Math.abs(x) > .45) return false;
        return true;
    }
}
