package org.narutoshinobinations.mod;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;

public enum ShinobiClan {
    OUTSUSUKI("outsusuki", "Otsutsuki"),
    UCHIHA("uchiha", "Uchiha"),
    SENJU("senju", "Senju"),
    UZUMAKI("uzumaki", "Uzumaki"),
    HYUGA("hyuga", "Hyuga"),
    LEE("lee", "Lee"),
    NAMIKAZE("namikaze", "Namikaze"),
    KURAMA("kurama", "Kurama"),
    PALESTINE("palestine_clan", "Palestine"),
    CHINA("china_clan", "China"),
    TURK("turk_clan", "Turk"),
    ENGLISH("english_clan", "English"),
    GERMANY("germany_clan", "German Clan"),
    RUSSIA("russia_clan", "Russian Clan"),
    SPAIN("spain_clan", "Spanish Clan"),
    NARA("nara_clan", "Nara Clan"),
    ABURAME("aburame_clan", "Aburame Clan"),
    YAMANAKA("yamanaka_clan", "Yamanaka Clan"),
    SEWISH_PARODY("sewish_parody_clan", "Sewish Parody Clan"),
    /** Explosion Release as Deidara uses it (PLAN_DEIDARA_KLANI.md). */
    DEIDARA("deidara_clan", "Deidara Clan"),
    EGYPT("egypt_clan", "Egyptian Clan"),
    IRAN("iran_clan", "Iranian Clan"),
    MEXICO("mexico_clan", "Mexican Clan"),
    GREECE("greece_clan", "Greek Clan"),
    KOREA("korea_clan", "Korean Clan"),
    IRAQ("iraq_clan", "Iraqi Clan"),
    FINLAND("finland_clan", "Finnish Clan"),
    GHANA("ghana_clan", "Ghanaian Clan");

    private final String key;
    private final String displayName;

    ShinobiClan(String key, String displayName) {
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
        return "clan.naruto_shinobi_nations." + key;
    }

    public MutableComponent displayComponent() {
        return ModText.clan(this);
    }

    public static ShinobiClan random(RandomSource random) {
        // The former uniform chance was 1/7. One chance in 35 is exactly 80% lower.
        if (random.nextInt(35) == 0) {
            return OUTSUSUKI;
        }
        ShinobiClan[] common = {
                UCHIHA, SENJU, UZUMAKI, HYUGA, LEE, NAMIKAZE, KURAMA,
                PALESTINE, CHINA, TURK, ENGLISH, GERMANY, RUSSIA, SPAIN, EGYPT, IRAN, MEXICO, GREECE, KOREA, IRAQ, FINLAND, GHANA, NARA, ABURAME, YAMANAKA, DEIDARA
        };
        if (ShinobiAddonRegistry.isClanAvailable(SEWISH_PARODY)
                && random.nextInt(common.length + 1) == common.length) {
            return SEWISH_PARODY;
        }
        return common[random.nextInt(common.length)];
    }

    public static ShinobiClan randomWithoutOptionalAddons(RandomSource random) {
        if (random.nextInt(35) == 0) return OUTSUSUKI;
        ShinobiClan[] common = {
                UCHIHA, SENJU, UZUMAKI, HYUGA, LEE, NAMIKAZE, KURAMA,
                PALESTINE, CHINA, TURK, ENGLISH, GERMANY, RUSSIA, SPAIN, EGYPT, IRAN, MEXICO, GREECE, KOREA, IRAQ, FINLAND, GHANA, NARA, ABURAME, YAMANAKA, DEIDARA
        };
        return common[random.nextInt(common.length)];
    }

    public static ShinobiClan fromKey(String key) {
        for (ShinobiClan clan : values()) {
            if (clan.key.equals(key)) {
                return clan;
            }
        }

        return null;
    }
}
