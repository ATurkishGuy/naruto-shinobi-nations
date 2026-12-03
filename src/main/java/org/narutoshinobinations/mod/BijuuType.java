package org.narutoshinobinations.mod;

import java.util.Locale;
import net.minecraft.util.RandomSource;

/** The 1.7.10 tailed beasts in their original numeric order. Jūbi remains outside natural chart encounters. */
public enum BijuuType {
    SHUKAKU(1, "shukaku", 1.0F),
    MATATABI(2, "matatabi", 1.0F),
    ISOBU(3, "isobu", 1.0F),
    SON_GOKU(4, "son_goku", 1.0F),
    KOKUO(5, "kokuo", 1.5F),
    SAIKEN(6, "saiken", 1.0F),
    CHOMEI(7, "chomei", 0.5F),
    GYUKI(8, "gyuki", 1.0F),
    KURAMA(9, "kurama", 1.5F),
    JUUBI(10, "juubi", 3.0F);

    private final int legacyId;
    private final String key;
    private final float renderScale;

    BijuuType(int legacyId, String key, float renderScale) {
        this.legacyId = legacyId;
        this.key = key;
        this.renderScale = renderScale;
    }

    public int legacyId() { return legacyId; }
    public String key() { return key; }
    public float renderScale() { return renderScale; }

    public static BijuuType byLegacyId(int id) {
        for (BijuuType type : values()) if (type.legacyId == id) return type;
        return SHUKAKU;
    }

    public static BijuuType byKey(String key) {
        if (key == null) return null;
        String normalized = key.toLowerCase(Locale.ROOT);
        for (BijuuType type : values()) if (type.key.equals(normalized)) return type;
        return null;
    }

    public static BijuuType random(RandomSource random) {
        return values()[random.nextInt(KURAMA.ordinal() + 1)];
    }
}
