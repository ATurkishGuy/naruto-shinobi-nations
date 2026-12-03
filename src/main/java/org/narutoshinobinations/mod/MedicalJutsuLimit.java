package org.narutoshinobinations.mod;

/** Shared server/client cap calculation for Medical Jutsu progression. */
public final class MedicalJutsuLimit {
    private MedicalJutsuLimit() {}

    public static int maximum(int base, int sealedBijuuCount, boolean juubiSealed) {
        if (base == Integer.MAX_VALUE) return base;
        long ordinaryBijuu = Math.max(0, sealedBijuuCount - (juubiSealed ? 1 : 0));
        long maximum = (long)base + ordinaryBijuu * 3_000L + (juubiSealed ? 35_000L : 0L);
        return (int)Math.min(Integer.MAX_VALUE, maximum);
    }
}
