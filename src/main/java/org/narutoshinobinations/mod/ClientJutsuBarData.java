package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;

public class ClientJutsuBarData {
    private static int selectedSlot;
    private static int unlockedSlotCount = PlayerJutsuData.STARTING_SLOT_COUNT;
    private static int nextSlotCost = 50;
    private static final List<String> SLOTS = new ArrayList<>();

    static {
        for (int i = 0; i < PlayerJutsuData.MAX_SLOT_COUNT; i++) {
            SLOTS.add("");
        }
    }

    private ClientJutsuBarData() {
    }

    public static void set(int newSelectedSlot, int newUnlockedSlotCount, int newNextSlotCost, List<String> newSlots) {
        unlockedSlotCount = Math.max(PlayerJutsuData.STARTING_SLOT_COUNT, Math.min(PlayerJutsuData.MAX_SLOT_COUNT, newUnlockedSlotCount));
        nextSlotCost = newNextSlotCost;
        selectedSlot = Math.floorMod(newSelectedSlot, unlockedSlotCount);
        SLOTS.clear();

        for (int i = 0; i < PlayerJutsuData.MAX_SLOT_COUNT; i++) {
            SLOTS.add(i < newSlots.size() ? newSlots.get(i) : "");
        }
    }

    public static int getSelectedSlot() {
        return selectedSlot;
    }

    public static int getUnlockedSlotCount() {
        return unlockedSlotCount;
    }

    public static int getNextSlotCost() {
        return nextSlotCost;
    }

    public static String getSlot(int index) {
        return index >= 0 && index < SLOTS.size() ? SLOTS.get(index) : "";
    }

    public static JutsuType getSlotJutsu(int index) {
        return JutsuType.fromKey(getSlot(index));
    }

    public static boolean isSlotUsable(int index) {
        String key = getSlot(index);
        return getSlotJutsu(index) != null || PlayerJutsuData.isSlotAction(key);
    }
}
