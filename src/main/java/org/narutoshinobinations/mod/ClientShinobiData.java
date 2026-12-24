package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

public class ClientShinobiData {
    private static String clanKey = "";
    private static String lineageKey = "";
    /** The server wakes the Mangekyou by loss: no price. */
    static boolean eyeByLoss;
    private static int jutsuPoints;
    private static int missionPoints;
    private static NinjaRank ninjaRank = NinjaRank.ACADEMY_STUDENT;
    private static boolean hostileNinjaSpawns = true;
    private static ShinobiVillage village;
    private static final List<ShinobiClan> CLANS = new ArrayList<>();
    private static final List<NatureRelease> NATURE_RELEASES = new ArrayList<>();
    private static final List<KekkeiGenkai> KEKKEI_GENKAI = new ArrayList<>();
    private static final List<JutsuType> UNLOCKED_JUTSUS = new ArrayList<>();

    private ClientShinobiData() {
    }

    public static void setLineage(String key) {
        lineageKey = key == null ? "" : key;
    }

    /** The local player's Ōtsutsuki line key, or "". */
    public static String lineageKey() {
        return lineageKey;
    }


    public static void set(
            String newClanKey,
            List<ShinobiClan> newClans,
            int newJutsuPoints,
            List<NatureRelease> newNatureReleases,
            List<KekkeiGenkai> newKekkeiGenkai,
            List<JutsuType> newUnlockedJutsus,
            int newMissionPoints,
            String newRankKey,
            boolean newHostileNinjaSpawns,
            String newVillageKey
    ) {
        clanKey = newClanKey;
        jutsuPoints = newJutsuPoints;
        CLANS.clear();
        CLANS.addAll(newClans);
        NATURE_RELEASES.clear();
        NATURE_RELEASES.addAll(newNatureReleases);
        KEKKEI_GENKAI.clear();
        KEKKEI_GENKAI.addAll(newKekkeiGenkai);
        UNLOCKED_JUTSUS.clear();
        UNLOCKED_JUTSUS.addAll(newUnlockedJutsus);
        missionPoints = newMissionPoints;
        ninjaRank = NinjaRank.fromKey(newRankKey);
        hostileNinjaSpawns = newHostileNinjaSpawns;
        village = ShinobiVillage.fromKey(newVillageKey);
    }

    public static ShinobiClan getClan() {
        return ShinobiClan.fromKey(clanKey);
    }

    public static String getClanKey() {
        return clanKey;
    }

    public static String getClanDisplayName() {
        if (CLANS.isEmpty()) {
            return "Not revealed";
        }

        List<String> names = new ArrayList<>();

        for (ShinobiClan clan : CLANS) {
            names.add(clan.displayName());
        }

        return String.join(", ", names);
    }

    public static Component getClanDisplayComponent() {
        return ModText.clans(CLANS);
    }

    public static int getJutsuPoints() {
        return jutsuPoints;
    }

    public static int getMissionPoints() {
        return missionPoints;
    }

    public static NinjaRank getNinjaRank() {
        return ninjaRank;
    }

    public static boolean hostileNinjaSpawnsEnabled() {
        return hostileNinjaSpawns;
    }

    public static ShinobiVillage getVillage() {
        return village;
    }

    public static List<NatureRelease> getNatureReleases() {
        return List.copyOf(NATURE_RELEASES);
    }

    public static boolean hasClan(ShinobiClan clan) {
        return CLANS.contains(clan);
    }

    public static List<ShinobiClan> getClans() {
        return List.copyOf(CLANS);
    }

    public static boolean hasNatureRelease(NatureRelease release) {
        return NATURE_RELEASES.contains(release);
    }

    public static boolean hasKekkeiGenkai(KekkeiGenkai kekkeiGenkai) {
        return KEKKEI_GENKAI.contains(kekkeiGenkai);
    }

    public static List<KekkeiGenkai> getKekkeiGenkai() {
        return List.copyOf(KEKKEI_GENKAI);
    }

    public static boolean hasUnlockedJutsu(JutsuType jutsuType) {
        return UNLOCKED_JUTSUS.contains(jutsuType);
    }

    public static boolean hasEligibleMissingKekkeiGenkai() {
        if (hasClan(ShinobiClan.UCHIHA)
                && (!hasKekkeiGenkai(KekkeiGenkai.SHARINGAN)
                || !hasKekkeiGenkai(KekkeiGenkai.MANGEKYOU_SHARINGAN)
                || !hasKekkeiGenkai(KekkeiGenkai.RINNEGAN))) {
            return true;
        }

        for (KekkeiGenkai kekkei : KekkeiGenkai.values())
            if (kekkei.blendedFrom(NATURE_RELEASES) && !hasKekkeiGenkai(kekkei)) return true;

        return hasClan(ShinobiClan.SENJU)
                && hasNatureRelease(NatureRelease.EARTH)
                && hasNatureRelease(NatureRelease.WATER)
                && !hasKekkeiGenkai(KekkeiGenkai.MOKUTON);
    }

    public static boolean hasAllNatureReleases() {
        return NATURE_RELEASES.size() >= NatureRelease.values().length;
    }

    public static String natureDisplayName() {
        if (NATURE_RELEASES.isEmpty()) {
            return "None";
        }

        List<String> names = new ArrayList<>();

        for (NatureRelease release : NATURE_RELEASES) {
            names.add(release.displayName());
        }

        return String.join(", ", names);
    }

    public static Component natureDisplayComponent() {
        return ModText.natures(NATURE_RELEASES);
    }
}
