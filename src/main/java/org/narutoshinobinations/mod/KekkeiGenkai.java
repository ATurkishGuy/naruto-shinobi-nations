package org.narutoshinobinations.mod;

import net.minecraft.network.chat.MutableComponent;

public enum KekkeiGenkai {
    SHARINGAN("sharingan", "Sharingan"),
    MANGEKYOU_SHARINGAN("mangekyou_sharingan", "Mangekyou Sharingan"),
    RINNEGAN("rinnegan", "Rinnegan"),
    MOKUTON("mokuton", "Mokuton No Jutsu"),
    HYOTON("hyoton", "Hyoton (Ice Release)");

    private final String key;
    private final String displayName;

    KekkeiGenkai(String key, String displayName) {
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
        return "kekkei.naruto_shinobi_nations." + key;
    }

    public MutableComponent displayComponent() {
        return ModText.kekkei(this);
    }

    public static KekkeiGenkai fromKey(String key) {
        for (KekkeiGenkai kekkeiGenkai : values()) {
            if (kekkeiGenkai.key.equals(key)) {
                return kekkeiGenkai;
            }
        }

        return null;
    }
}
