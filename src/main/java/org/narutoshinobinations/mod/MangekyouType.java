package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/** The part of the key before the first "_" also names its Susanoo (SusanooLook). */
public enum MangekyouType {
    OBITO_KAMUI("obito_kamui", "Obito's Mangekyou Sharingan",
            JutsuType.UCHIHA_KAMUI_TOUCH, JutsuType.UCHIHA_KAMUI_INTANGIBILITY, JutsuType.UCHIHA_KAMUI_LONG_RANGE),
    SASUKE_AMATERASU("sasuke_amaterasu", "Sasuke's Mangekyou Sharingan",
            JutsuType.UCHIHA_AMATERASU_GROUND, JutsuType.UCHIHA_AMATERASU_TARGET, JutsuType.UCHIHA_KAGUTSUCHI),
    MADARA_IZANAGI("madara_izanagi", "Madara's Mangekyou Sharingan", JutsuType.UCHIHA_YASAKA_MAGATAMA),
    ITACHI_TSUKUYOMI("itachi_tsukuyomi", "Itachi's Mangekyou Sharingan",
            JutsuType.UCHIHA_TSUKUYOMI, JutsuType.UCHIHA_AMATERASU_GROUND, JutsuType.UCHIHA_AMATERASU_TARGET),
    SHISUI("shisui", "Shisui's Mangekyou Sharingan", JutsuType.UCHIHA_KOTOAMATSUKAMI),
    IZUNA("izuna", "Izuna's Mangekyou Sharingan", JutsuType.UCHIHA_BROTHERS_BOND),
    FUGAKU("fugaku", "Fugaku's Mangekyou Sharingan", JutsuType.UCHIHA_SUPPRESSION),
    INDRA("indra", "Indra's Mangekyou Sharingan", JutsuType.UCHIHA_HINOKAGUTSUCHI),
    SHIN("shin", "Shin's Mangekyou Sharingan", JutsuType.UCHIHA_MARKED_WEAPONS),
    SARADA("sarada", "Sarada's Mangekyou Sharingan", JutsuType.UCHIHA_GRAVITY_ORBS),
    NAORI("naori", "Naori's Mangekyou Sharingan", JutsuType.UCHIHA_IZANAMI),
    NAKA("naka", "Naka's Mangekyou Sharingan", JutsuType.UCHIHA_FORESIGHT),
    RAI("rai", "Rai's Mangekyou Sharingan", JutsuType.UCHIHA_EYE_LIGHTNING),
    BARU("baru", "Baru's Mangekyou Sharingan", JutsuType.UCHIHA_BLOOD_WRATH),
    HAGOROMO("hagoromo", "Hagoromo Uchiha's Mangekyou Sharingan", JutsuType.UCHIHA_QUELL);

    private final String key;
    private final String fallbackName;
    private final List<JutsuType> jutsus;

    MangekyouType(String key, String fallbackName, JutsuType... jutsus) {
        this.key = key;
        this.fallbackName = fallbackName;
        this.jutsus = List.of(jutsus);
    }

    public String key() {
        return key;
    }

    /** Whose eye it is: "obito", "shisui"... */
    public String user() {
        return key.split("_")[0];
    }

    public Component displayComponent() {
        return Component.translatableWithFallback(
                "mangekyou_type.naruto_shinobi_nations." + key,
                fallbackName
        );
    }

    public String eyeTextureKey(boolean eternal) {
        return "mangekyou_" + key + (eternal ? "_eternal" : "");
    }

    /** The later eyes open the same plain Rinnegan. */
    public String rinneganTextureKey() {
        return "rinnegan_" + (ordinal() > ITACHI_TSUKUYOMI.ordinal() ? MADARA_IZANAGI.key : key);
    }

    public List<JutsuType> mangekyouJutsus() {
        return jutsus;
    }

    public List<JutsuType> rinneganJutsus() {
        return switch (this) {
            case SASUKE_AMATERASU -> PlayerJutsuUnlockData.SASUKE_RINNEGAN_JUTSUS;
            case MADARA_IZANAGI -> PlayerJutsuUnlockData.MADARA_RINNEGAN_JUTSUS;
            default -> PlayerJutsuUnlockData.RINNEGAN_JUTSUS;
        };
    }

    public boolean owns(JutsuType type) {
        return mangekyouJutsus().contains(type)
                || type == JutsuType.UCHIHA_SUSANOO;
    }

    public static MangekyouType random(RandomSource random) {
        MangekyouType[] values = values();
        return values[random.nextInt(values.length)];
    }

    public static MangekyouType fromKey(String key) {
        for (MangekyouType type : values()) {
            if (type.key.equals(key)) {
                return type;
            }
        }
        return null;
    }
}
