package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;

public final class ClientVillageManagementData {
    private static final List<Target> TARGETS = new ArrayList<>();
    private static boolean activeKage;
    private static String selectedKey = "";
    private static boolean hasStorage;
    private static boolean canAccessStorage;
    private static boolean canManageStorage;

    private ClientVillageManagementData() { }

    public static void set(boolean isActiveKage, String[] keys, String[] names, String[] relations,
                           int[] scores, int[] treatyDays, boolean[] self, String requestedKey,
                           boolean storageAvailable, boolean storageAccess, boolean storageManager) {
        activeKage = isActiveKage;
        hasStorage = storageAvailable;
        canAccessStorage = storageAccess;
        canManageStorage = storageManager;
        TARGETS.clear();
        int size = Math.min(keys.length, Math.min(names.length, Math.min(relations.length,
                Math.min(scores.length, Math.min(treatyDays.length, self.length)))));
        for (int i = 0; i < size; i++) {
            TARGETS.add(new Target(keys[i], names[i], VillageRelation.fromName(relations[i]),
                    scores[i], treatyDays[i], self[i]));
        }
        if (requestedKey != null && !requestedKey.isBlank()
                && TARGETS.stream().anyMatch(target -> target.key.equals(requestedKey))) {
            selectedKey = requestedKey;
        } else if (TARGETS.stream().noneMatch(target -> target.key.equals(selectedKey))) {
            selectedKey = TARGETS.isEmpty() ? "" : TARGETS.get(0).key;
        }
    }

    public static boolean isActiveKage() { return activeKage; }
    public static boolean hasStorage() { return hasStorage; }
    public static boolean canAccessStorage() { return canAccessStorage; }
    public static boolean canManageStorage() { return canManageStorage; }
    public static List<Target> targets() { return List.copyOf(TARGETS); }
    public static Target target(String key) {
        return TARGETS.stream().filter(target -> target.key.equals(key)).findFirst().orElse(null);
    }
    public static VillageRelation relation(ShinobiVillage village) {
        Target target = target(village.key());
        return target == null ? VillageRelation.PEACE : target.relation;
    }
    public static String selectedKey() { return selectedKey; }
    public static void setSelectedKey(String key) { selectedKey = key == null ? "" : key; }

    public record Target(String key, String name, VillageRelation relation, int score, int treatyDays,
                         boolean self) { }

    private static boolean mobilized;

    public static void setMobilized(boolean value) {
        mobilized = value;
    }

    public static boolean mobilized() {
        return mobilized;
    }
}
