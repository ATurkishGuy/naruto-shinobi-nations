package org.narutoshinobinations.mod;

import java.util.Locale;
import net.minecraft.network.chat.MutableComponent;

public enum SkillType {
    NINJUTSU("ninjutsu", "Ninjutsu", 200_000),
    TAIJUTSU("taijutsu", "Taijutsu", 1000),
    DOJUTSU("dojutsu", "Dojutsu", 200_000),
    GENJUTSU("genjutsu", "Genjutsu", 200_000),
    FUINJUTSU("fuinjutsu", "Fuinjutsu", 200_000),
    SENJUTSU("senjutsu", "Senjutsu", 200_000),
    MEDICAL_JUTSU("medical_jutsu", "Medical Jutsu", 12000),
    SPEED("speed", "Speed", 300),
    JUMP("jump", "Jump", 100),
    TRANSFORMATION_SPEED("transformation_speed", "Transformation Speed", 300),
    TRANSFORMATION_JUMP("transformation_jump", "Transformation Jump", 250),
    /** Trained on top of the clan's inborn genetic resistance (alchemy, PLAN_SIMYA_DNA.md); 4 SP + 4 JP a level. */
    GENETIC_RESISTANCE("genetic_resistance", "Genetic Resistance", 200),
    BUG_CAPACITY("bug_capacity", "Insect Capacity", 200_000),
    BUG_REGEN("bug_regen", "Insect Regeneration", 2000);

    private final String key;
    private final String displayName;
    private final int maximum;

    SkillType(String key, String displayName, int maximum) {
        this.key = key;
        this.displayName = displayName;
        this.maximum = maximum;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public int maximum() {
        return maximum;
    }

    public boolean hasMaximum() {
        return maximum != Integer.MAX_VALUE;
    }

    public boolean canDecrease() {
        return this == SPEED || this == JUMP || this == TRANSFORMATION_SPEED || this == TRANSFORMATION_JUMP;
    }

    /** The Aburame hive's own stats: shown and trainable only with the Aburame clan. */
    public boolean aburameOnly() {
        return this == BUG_CAPACITY || this == BUG_REGEN;
    }

    public String translationKey() {
        return "skill.naruto_shinobi_nations." + key;
    }

    public MutableComponent displayComponent() {
        return ModText.skill(this);
    }

    public static SkillType fromKey(String key) {
        String normalizedKey = key.toLowerCase(Locale.ROOT);

        for (SkillType skillType : values()) {
            if (skillType.key.equals(normalizedKey)) {
                return skillType;
            }
        }

        return NINJUTSU;
    }
}
