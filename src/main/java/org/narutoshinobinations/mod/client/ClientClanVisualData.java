package org.narutoshinobinations.mod.client;

public final class ClientClanVisualData {
    private static String effect = "";
    private static int duration;
    private static int maximumDuration;
    private static float intensity;
    private static int shakeDuration;
    private static float shakeStrength;

    private ClientClanVisualData() {
    }

    public static void set(String newEffect, int newDuration, float newIntensity, int newShakeDuration, float newShakeStrength) {
        if (newDuration >= duration || newIntensity >= intensity) {
            effect = newEffect;
            duration = newDuration;
            maximumDuration = Math.max(1, newDuration);
            intensity = newIntensity;
        }

        shake(newShakeDuration, newShakeStrength);
    }

    public static void shake(int newShakeDuration, float newShakeStrength) {
        if (newShakeDuration >= shakeDuration) {
            shakeDuration = newShakeDuration;
            shakeStrength = newShakeStrength;
        }
    }

    public static void tick() {
        if (duration > 0) {
            duration--;
        } else {
            effect = "";
            intensity = 0.0F;
        }

        if (shakeDuration > 0) {
            shakeDuration--;
        } else {
            shakeStrength = 0.0F;
        }
    }

    public static String effect() {
        return effect;
    }

    public static float alpha() {
        if (duration <= 0) {
            return 0.0F;
        }

        float fade = Math.min(1.0F, duration / (float)Math.max(10, maximumDuration / 3));
        return intensity * fade;
    }

    public static int shakeDuration() {
        return shakeDuration;
    }

    public static float shakeStrength() {
        return shakeStrength;
    }
}
