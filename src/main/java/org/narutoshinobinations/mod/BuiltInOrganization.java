package org.narutoshinobinations.mod;

import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import static org.narutoshinobinations.mod.NarutoNpcVariant.*;

public enum BuiltInOrganization {
    AKATSUKI("akatsuki", Faction.AKATSUKI, List.of(
            ITACHI, KISAME, DEIDARA, SASORI, HIDAN,
            KAKUZU, PAIN, KONAN, OBITO, ZETSU,
            YAHIKO)),
    SEVEN_SWORDSMEN("seven_swordsmen", Faction.SEVEN_SWORDSMEN, List.of(
            ZABUZA, KISAME, MANGETSU_HOZUKI, FUGUKI_SUIKAZAN, RAIGA_KUROSUKI,
            AMEYURI_RINGO, KUSHIMARU_KURIARARE, JININ_AKEBINO, JINPACHI_MUNASHI, CHOJURO,
            SUIGETSU)),
    SOUND("sound", Faction.SOUND, List.of(
            OROCHIMARU, KABUTO, KIMIMARO, DOSU_KINUTA, ZAKU_ABUMI,
            KIN_TSUCHI, YOROI_AKADO, MISUMI_TSURUGI, GUREN, GOZU,
            RINJI, YUKIMARU, KARIN, JUGO, SUIGETSU));

    private final String key;
    private final Faction faction;
    private final List<NarutoNpcVariant> roster;

    BuiltInOrganization(String key, Faction faction, List<NarutoNpcVariant> roster) {
        this.key = key;
        this.faction = faction;
        this.roster = roster;
    }

    public String key() { return key; }
    public Faction faction() { return faction; }
    public List<NarutoNpcVariant> roster() { return roster; }
    public Component displayComponent() { return ModText.text("organization." + key); }
    public boolean contains(NarutoNpcVariant variant) { return variant != null && roster.contains(variant); }

    public static BuiltInOrganization fromKey(String key) {
        if (key == null) return null;
        String canonical = key.toLowerCase(Locale.ROOT);
        for (BuiltInOrganization organization : values()) {
            if (organization.key.equals(canonical)) return organization;
        }
        return null;
    }

    static boolean shareRoster(NarutoNpcVariant first, NarutoNpcVariant second) {
        for (BuiltInOrganization organization : values()) {
            if (organization.contains(first) && organization.contains(second)) return true;
        }
        return false;
    }
}
