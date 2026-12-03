package org.narutoshinobinations.mod;

import net.minecraft.network.chat.MutableComponent;

public enum NatureRelease {
    FIRE("fire", "Fire"),
    WATER("water", "Water"),
    EARTH("earth", "Earth"),
    WIND("wind", "Wind"),
    LIGHTNING("lightning", "Lightning");

    private final String key;
    private final String displayName;

    NatureRelease(String key, String displayName) {
        this.key = key;
        this.displayName = displayName;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public String translationKey() {
        return "nature.naruto_shinobi_nations." + key;
    }

    public MutableComponent displayComponent() {
        return ModText.nature(this);
    }

    public static NatureRelease fromKey(String key) {
        for (NatureRelease release : values()) {
            if (release.key.equals(key)) {
                return release;
            }
        }

        return null;
    }
}
