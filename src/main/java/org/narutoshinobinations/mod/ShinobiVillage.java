package org.narutoshinobinations.mod;

import net.minecraft.network.chat.Component;

public enum ShinobiVillage {
    LEAF("leaf"),
    SAND("sand"),
    MIST("mist"),
    CLOUD("cloud"),
    STONE("stone");

    private final String key;

    ShinobiVillage(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public Component displayComponent() {
        return ModText.text("village." + key);
    }

    public static ShinobiVillage fromKey(String key) {
        for (ShinobiVillage village : values()) {
            if (village.key.equals(key)) {
                return village;
            }
        }
        return null;
    }
}
