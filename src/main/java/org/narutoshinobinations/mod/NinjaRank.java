package org.narutoshinobinations.mod;

import net.minecraft.network.chat.Component;

public enum NinjaRank {
    ACADEMY_STUDENT("academy_student", 0),
    GENIN("genin", 50),
    CHUNIN("chunin", 200),
    JONIN("jonin", 600),
    ANBU("anbu", 1500),
    HALF_KAGE("half_kage", 3500),
    KAGE("kage", 7000);

    private final String key;
    private final int requiredMissionPoints;

    NinjaRank(String key, int requiredMissionPoints) {
        this.key = key;
        this.requiredMissionPoints = requiredMissionPoints;
    }

    public String key() {
        return key;
    }

    public Component displayComponent() {
        return ModText.text("rank." + key);
    }

    public int requiredMissionPoints() {
        return requiredMissionPoints;
    }

    public static NinjaRank forPoints(int missionPoints) {
        NinjaRank result = ACADEMY_STUDENT;
        for (NinjaRank rank : values()) {
            if (missionPoints >= rank.requiredMissionPoints) {
                result = rank;
            }
        }
        return result;
    }

    public static NinjaRank fromKey(String key) {
        for (NinjaRank rank : values()) {
            if (rank.key.equals(key)) {
                return rank;
            }
        }
        return ACADEMY_STUDENT;
    }
}
