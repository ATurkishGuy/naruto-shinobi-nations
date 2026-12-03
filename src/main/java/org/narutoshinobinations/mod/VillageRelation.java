package org.narutoshinobinations.mod;

public enum VillageRelation {
    WAR,
    PEACE,
    NON_AGGRESSION,
    ALLIANCE;

    public static VillageRelation fromName(String name) {
        try {
            return valueOf(name);
        } catch (IllegalArgumentException exception) {
            return PEACE;
        }
    }
}
