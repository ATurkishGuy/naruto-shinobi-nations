package org.narutoshinobinations.mod.client;

public final class ClientDojutsuInsightData {
    private static String targetName = "";
    private static int selectedSlot = -1;
    private static String jutsuKey = "";

    private ClientDojutsuInsightData() {
    }

    public static void set(String name, int slot, String key) {
        targetName = name == null ? "" : name;
        selectedSlot = slot;
        jutsuKey = key == null ? "" : key;
    }

    public static String targetName() { return targetName; }
    public static int selectedSlot() { return selectedSlot; }
    public static String jutsuKey() { return jutsuKey; }
    public static void clear() { set("", -1, ""); }
}
