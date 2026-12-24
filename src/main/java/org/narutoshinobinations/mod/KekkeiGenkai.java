package org.narutoshinobinations.mod;

import net.minecraft.network.chat.MutableComponent;

public enum KekkeiGenkai {
    SHARINGAN("sharingan", "Sharingan"),
    MANGEKYOU_SHARINGAN("mangekyou_sharingan", "Mangekyou Sharingan"),
    RINNEGAN("rinnegan", "Rinnegan"),
    MOKUTON("mokuton", "Mokuton No Jutsu"),
    HYOTON("hyoton", "Hyoton (Ice Release)", NatureRelease.WATER, NatureRelease.WIND),
    YOTON("yoton", "Yoton (Lava Release)", NatureRelease.FIRE, NatureRelease.EARTH),
    FUTTON("futton", "Futton (Boil Release)", NatureRelease.FIRE, NatureRelease.WATER),
    RANTON("ranton", "Ranton (Storm Release)", NatureRelease.WATER, NatureRelease.LIGHTNING),
    BAKUTON("bakuton", "Bakuton (Explosion Release)", NatureRelease.EARTH, NatureRelease.LIGHTNING),
    SHAKUTON("shakuton", "Shakuton (Scorch Release)", NatureRelease.FIRE, NatureRelease.WIND),
    JITON("jiton", "Jiton (Magnet Release)", NatureRelease.WIND, NatureRelease.EARTH),
    SHOTON("shoton", "Shoton (Crystal Release)", NatureRelease.EARTH, NatureRelease.WATER),
    JINTON("jinton", "Jinton (Dust Release)", NatureRelease.EARTH, NatureRelease.WIND, NatureRelease.FIRE),
    SWIFT("swift", "Swift Release", NatureRelease.WIND, NatureRelease.LIGHTNING),
    /** Fire and lightning have no blend in the anime: this one is ours (user, 22 Dec 2026). */
    KOTON("koton", "Koton (Plasma Release)", NatureRelease.FIRE, NatureRelease.LIGHTNING);

    private final String key;
    private final String displayName;
    /** The natures it blends; empty for what is not a blend by nature alone (the eyes, the Senju's wood). */
    private final java.util.List<NatureRelease> natures;

    KekkeiGenkai(String key, String displayName, NatureRelease... natures) {
        this.natures = java.util.List.of(natures);
        this.key = key;
        this.displayName = displayName;
    }

    public boolean blendedFrom(java.util.Collection<NatureRelease> known) {
        return !natures.isEmpty() && known.containsAll(natures);
    }

    /** One of ReleaseManager's: every blend but Hyoton, which has its own manager. */
    public boolean isRelease() {
        return this != HYOTON && !natures.isEmpty();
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
