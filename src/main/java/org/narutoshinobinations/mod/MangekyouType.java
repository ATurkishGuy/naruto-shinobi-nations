package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

public enum MangekyouType {
    OBITO_KAMUI("obito_kamui", "Obito's Mangekyou Sharingan"),
    SASUKE_AMATERASU("sasuke_amaterasu", "Sasuke's Mangekyou Sharingan"),
    MADARA_IZANAGI("madara_izanagi", "Madara's Mangekyou Sharingan"),
    ITACHI_TSUKUYOMI("itachi_tsukuyomi", "Itachi's Mangekyou Sharingan");

    private final String key;
    private final String fallbackName;

    MangekyouType(String key, String fallbackName) {
        this.key = key;
        this.fallbackName = fallbackName;
    }

    public String key() {
        return key;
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

    public String rinneganTextureKey() {
        return "rinnegan_" + key;
    }

    public List<JutsuType> mangekyouJutsus() {
        return switch (this) {
            case OBITO_KAMUI -> PlayerJutsuUnlockData.OBITO_MANGEKYOU_JUTSUS;
            case SASUKE_AMATERASU -> PlayerJutsuUnlockData.SASUKE_MANGEKYOU_JUTSUS;
            case MADARA_IZANAGI -> PlayerJutsuUnlockData.MADARA_MANGEKYOU_JUTSUS;
            case ITACHI_TSUKUYOMI -> PlayerJutsuUnlockData.ITACHI_MANGEKYOU_JUTSUS;
        };
    }

    public List<JutsuType> rinneganJutsus() {
        return switch (this) {
            case SASUKE_AMATERASU -> PlayerJutsuUnlockData.SASUKE_RINNEGAN_JUTSUS;
            case MADARA_IZANAGI -> PlayerJutsuUnlockData.MADARA_RINNEGAN_JUTSUS;
            case OBITO_KAMUI, ITACHI_TSUKUYOMI -> PlayerJutsuUnlockData.RINNEGAN_JUTSUS;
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
