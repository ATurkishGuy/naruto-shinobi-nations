package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class PlayerJutsuData {
    public static final int STARTING_SLOT_COUNT = 3;
    public static final int MAX_SLOT_COUNT = 20;
    public static final String GATE_RAISE_ACTION = "action:eight_gates_raise";
    public static final String GATE_LOWER_ACTION = "action:eight_gates_lower";
    public static final String BIJUU_STAGE_ACTION = "action:bijuu_stage_control";
    private static final String BIJUU_STAGE_ACTION_PREFIX = BIJUU_STAGE_ACTION + ":";
    private static final String ROOT_KEY = "NarutoShinobiNationsJutsuBar";
    private static final String SELECTED_SLOT_KEY = "selected_slot";
    private static final String UNLOCKED_SLOTS_KEY = "unlocked_slots";
    private static final String SLOTS_KEY = "slots";

    private PlayerJutsuData() {
    }

    public static int getSelectedSlot(ServerPlayer player) {
        return getOrCreateData(player).getInt(SELECTED_SLOT_KEY);
    }

    public static int getUnlockedSlotCount(ServerPlayer player) {
        return getOrCreateData(player).getInt(UNLOCKED_SLOTS_KEY);
    }

    public static List<String> getSlots(ServerPlayer player) {
        List<String> slots = new ArrayList<>();
        ListTag list = getOrCreateData(player).getList(SLOTS_KEY, Tag.TAG_STRING);

        for (int i = 0; i < MAX_SLOT_COUNT; i++) {
            slots.add(i < list.size() ? list.getString(i) : "");
        }

        return slots;
    }

    public static int getNextSlotCost(ServerPlayer player) {
        return slotCostForCount(getUnlockedSlotCount(player));
    }

    /** Selects one slot outright; ignored when out of range. */
    public static void selectSlot(ServerPlayer player, int slot) {
        CompoundTag data = getOrCreateData(player);
        if (slot < 0 || slot >= data.getInt(UNLOCKED_SLOTS_KEY)) return;
        if (slot != data.getInt(SELECTED_SLOT_KEY)) DeidaraClanJutsuManager.cancelRain(player);
        data.putInt(SELECTED_SLOT_KEY, slot);
        sync(player);
    }

    public static void moveSelectedSlot(ServerPlayer player, int direction) {
        CompoundTag data = getOrCreateData(player);
        int unlockedSlots = data.getInt(UNLOCKED_SLOTS_KEY);
        int selectedSlot = Math.floorMod(data.getInt(SELECTED_SLOT_KEY) + direction, unlockedSlots);
        if (selectedSlot != data.getInt(SELECTED_SLOT_KEY)) DeidaraClanJutsuManager.cancelRain(player);
        data.putInt(SELECTED_SLOT_KEY, selectedSlot);
        sync(player);
    }

    public static void assignSelectedSlot(ServerPlayer player, JutsuType jutsuType) {
        if (jutsuType == null) {
            return;
        }

        if (jutsuType.isEyeAbility() || jutsuType == JutsuType.UCHIHA_SUSANOO) {
            player.displayClientMessage(ModText.text("message.eye_no_jutsu_slot"), true);
            return;
        }

        CompoundTag data = getOrCreateData(player);
        int selectedSlot = data.getInt(SELECTED_SLOT_KEY);

        if (selectedSlot >= data.getInt(UNLOCKED_SLOTS_KEY)) {
            player.displayClientMessage(ModText.text("message.jutsu_slot_locked"), true);
            return;
        }

        ListTag slots = getSlotList(data);
        String currentJutsuKey = slots.getString(selectedSlot);

        if (currentJutsuKey.equals(jutsuType.key())) {
            slots.set(selectedSlot, StringTag.valueOf(""));
            data.put(SLOTS_KEY, slots);
            player.displayClientMessage(ModText.text("message.jutsu_slot_cleared", selectedSlot + 1), true);
            sync(player);
            return;
        }

        slots.set(selectedSlot, StringTag.valueOf(jutsuType.key()));
        data.put(SLOTS_KEY, slots);
        player.displayClientMessage(ModText.text("message.jutsu_slot_assigned", jutsuType.displayComponent(), selectedSlot + 1), true);
        sync(player);
    }

    public static void assignSelectedAction(ServerPlayer player, String actionKey, Component displayName) {
        if (!isSlotAction(actionKey)) return;
        CompoundTag data = getOrCreateData(player);
        int selectedSlot = data.getInt(SELECTED_SLOT_KEY);
        if (selectedSlot >= data.getInt(UNLOCKED_SLOTS_KEY)) {
            player.displayClientMessage(ModText.text("message.jutsu_slot_locked"), true);
            return;
        }
        ListTag slots = getSlotList(data);
        if (actionKey.equals(slots.getString(selectedSlot))) {
            slots.set(selectedSlot, StringTag.valueOf(""));
            player.displayClientMessage(ModText.text("message.jutsu_slot_cleared", selectedSlot + 1), true);
        } else {
            slots.set(selectedSlot, StringTag.valueOf(actionKey));
            player.displayClientMessage(ModText.text("message.jutsu_slot_assigned", displayName, selectedSlot + 1), true);
        }
        data.put(SLOTS_KEY, slots);
        sync(player);
    }

    public static boolean addSlot(ServerPlayer player) {
        CompoundTag data = getOrCreateData(player);
        int unlockedSlots = data.getInt(UNLOCKED_SLOTS_KEY);

        if (unlockedSlots >= MAX_SLOT_COUNT) {
            player.displayClientMessage(ModText.text("message.maximum_jutsu_slots"), true);
            return false;
        }

        int cost = slotCostForCount(unlockedSlots);

        if (PlayerSkillData.getAvailablePoints(player) < cost || PlayerShinobiData.getJutsuPoints(player) < cost) {
            player.displayClientMessage(ModText.text("message.slot_points_required", cost, cost), true);
            return false;
        }

        PlayerSkillData.spendAvailablePoints(player, cost);
        PlayerShinobiData.spendJutsuPoints(player, cost);
        data.putInt(UNLOCKED_SLOTS_KEY, unlockedSlots + 1);
        player.displayClientMessage(ModText.text("message.jutsu_slot_unlocked", unlockedSlots + 1, MAX_SLOT_COUNT), true);
        sync(player);
        return true;
    }

    public static boolean castSelectedSlot(ServerPlayer player) {
        return castSelectedSlot(player, false);
    }

    public static boolean castSelectedSlot(ServerPlayer player, boolean controlDown) {
        return castSelectedSlot(player, controlDown, player.isShiftKeyDown());
    }

    public static boolean castSelectedSlot(ServerPlayer player, boolean controlDown, boolean shiftDown) {
        String selectedKey = getSelectedSlotKey(player);
        if (HandSealManager.blockBarPress(player, selectedKey)) return true;
        if (GATE_RAISE_ACTION.equals(selectedKey)) {
            return LegacySkillJutsuManager.changeGate(player, 1, player.isShiftKeyDown());
        }
        if (GATE_LOWER_ACTION.equals(selectedKey)) {
            return LegacySkillJutsuManager.changeGate(player, -1, false);
        }
        if (isBijuuStageAction(selectedKey)) {
            return BijuuManager.castStageControl(player, bijuuStageType(selectedKey), shiftDown);
        }
        if (ShinobiAddonRegistry.isSlotAction(selectedKey)) {
            return ShinobiAddonRegistry.castSlotAction(player, selectedKey, controlDown);
        }
        JutsuType jutsuType = getSelectedJutsu(player);

        if (jutsuType == null) {
            if (selectedKey.isEmpty() && PlayerBijuuData.activeStage(player) >= 3) {
                return BijuuManager.startBombCharge(player);
            }
            player.displayClientMessage(ModText.text("message.no_jutsu_assigned"), true);
            return false;
        }

        if (controlDown && jutsuType == JutsuType.WOOD_TRUE_SEVERAL_THOUSAND_HANDS
                && AdminContentPolicy.checkJutsu(player,jutsuType.key(),true)
                && TrueSeveralThousandHandsManager.toggleAttackMode(player)) {
            return true;
        }

        // letting go of or widening a shadow needs no hand seals
        if (NaraClanJutsuManager.recast(player, jutsuType)) return true;
        if (YamanakaClanJutsuManager.recast(player, jutsuType)) return true; // coming back needs no hand seals
        Boolean preparation=HandSealManager.intercept(player,jutsuType,controlDown,shiftDown);
        return preparation!=null ? preparation : castPrepared(player,jutsuType,controlDown);
    }

    static boolean castPrepared(ServerPlayer player,JutsuType jutsuType,boolean controlDown) {
        if (ShinobiAddonRegistry.isAddonJutsu(jutsuType))
            return ShinobiAddonRegistry.castAddonJutsu(player,jutsuType,controlDown);
        SageExtras.CASTING.put(player.getUUID(), jutsuType);   // what is being cast, for the Senju sage's Wood Release discount
        boolean cast;
        try {
            cast = jutsuType.cast(player);
        } finally {
            SageExtras.CASTING.remove(player.getUUID());
        }
        if (cast) Senjutsu.jutsuUsed(player);
        return cast;
    }

    public static void releaseCast(ServerPlayer player) {
        DeidaraClanJutsuManager.releaseRain(player);
        HandSealManager.release(player);
        BijuuManager.releaseBombCharge(player);
        HeritageClanJutsuManager.releaseCharge(player);
        WoodReleaseManager.stopNativity(player);
        NaraClanJutsuManager.releasePress(player);
    }

    public static JutsuType getSelectedJutsu(ServerPlayer player) {
        List<String> slots = getSlots(player);
        int selectedSlot = getSelectedSlot(player);

        if (selectedSlot >= getUnlockedSlotCount(player)) {
            return null;
        }

        JutsuType selected = JutsuType.fromKey(slots.get(selectedSlot));
        return selected != null && (selected.isEyeAbility() || selected == JutsuType.UCHIHA_SUSANOO)
                ? null
                : selected;
    }

    private static String getSelectedSlotKey(ServerPlayer player) {
        int selectedSlot = getSelectedSlot(player);
        return selectedSlot < getUnlockedSlotCount(player) ? getSlots(player).get(selectedSlot) : "";
    }

    public static boolean isSlotAction(String key) {
        return GATE_RAISE_ACTION.equals(key) || GATE_LOWER_ACTION.equals(key)
                || isBijuuStageAction(key)
                || ShinobiAddonRegistry.isSlotAction(key);
    }

    public static String bijuuStageAction(BijuuType type) {
        return type == null ? BIJUU_STAGE_ACTION : BIJUU_STAGE_ACTION_PREFIX + type.key();
    }

    public static boolean isBijuuStageAction(String key) {
        return BIJUU_STAGE_ACTION.equals(key) || (key != null && key.startsWith(BIJUU_STAGE_ACTION_PREFIX)
                && BijuuType.byKey(key.substring(BIJUU_STAGE_ACTION_PREFIX.length())) != null);
    }

    public static BijuuType bijuuStageType(String key) {
        if (key == null || !key.startsWith(BIJUU_STAGE_ACTION_PREFIX)) return null;
        return BijuuType.byKey(key.substring(BIJUU_STAGE_ACTION_PREFIX.length()));
    }

    public static Component bijuuStageDisplayName(String key) {
        BijuuType type = bijuuStageType(key);
        return type == null
                ? Component.translatable("item.naruto_shinobi_nations.bijuu_transformation_seal")
                : Component.translatable("item.naruto_shinobi_nations." + type.key() + "_transformation_seal");
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        newPlayer.getPersistentData().put(ROOT_KEY, getOrCreateData(oldPlayer).copy());
        sync(newPlayer);
    }

    public static void sync(ServerPlayer player) {
        ModNetworking.syncJutsuBar(player);
    }

    private static CompoundTag getOrCreateData(ServerPlayer player) {
        CompoundTag persistentData = player.getPersistentData();

        if (!persistentData.contains(ROOT_KEY)) {
            CompoundTag data = new CompoundTag();
            data.putInt(SELECTED_SLOT_KEY, 0);
            data.putInt(UNLOCKED_SLOTS_KEY, STARTING_SLOT_COUNT);
            data.put(SLOTS_KEY, emptySlots());
            persistentData.put(ROOT_KEY, data);
        }

        CompoundTag data = persistentData.getCompound(ROOT_KEY);

        if (!data.contains(SELECTED_SLOT_KEY)) {
            data.putInt(SELECTED_SLOT_KEY, 0);
        }

        if (!data.contains(UNLOCKED_SLOTS_KEY)) {
            data.putInt(UNLOCKED_SLOTS_KEY, STARTING_SLOT_COUNT);
        }

        int unlockedSlots = Math.max(STARTING_SLOT_COUNT, Math.min(MAX_SLOT_COUNT, data.getInt(UNLOCKED_SLOTS_KEY)));
        data.putInt(UNLOCKED_SLOTS_KEY, unlockedSlots);
        data.putInt(SELECTED_SLOT_KEY, Math.floorMod(data.getInt(SELECTED_SLOT_KEY), unlockedSlots));

        if (!data.contains(SLOTS_KEY, Tag.TAG_LIST)) {
            data.put(SLOTS_KEY, emptySlots());
        }

        ListTag slots = getSlotList(data);

        if (slots.size() != MAX_SLOT_COUNT) {
            ListTag fixedSlots = emptySlots();

            for (int i = 0; i < Math.min(slots.size(), MAX_SLOT_COUNT); i++) {
                fixedSlots.set(i, StringTag.valueOf(slots.getString(i)));
            }

            data.put(SLOTS_KEY, fixedSlots);
            slots = fixedSlots;
        }

        for (int i = 0; i < slots.size(); i++) {
            String storedKey = slots.getString(i);
            JutsuType stored = JutsuType.fromKey(storedKey);

            JutsuType russianReplacement = stored == null ? null : switch (stored) {
                case RUSSIA_RIMEGLASS_SHARDFALL -> JutsuType.RUSSIA_MOROZ_NEEDLE;
                case RUSSIA_BIRCH_BARK_SECOND_SKIN -> JutsuType.RUSSIA_SNOW_VEIL;
                case RUSSIA_DEEP_BELL_INTERVAL -> JutsuType.RUSSIA_SIBERIAN_STORM;
                case RUSSIA_AURORA_RAIL -> JutsuType.RUSSIA_SIBERIAN_BEAST;
                case RUSSIA_WHITE_SILENCE -> JutsuType.RUSSIA_ETERNAL_WINTER;
                case RUSSIA_FROZEN_RIVER_MEMORY, RUSSIA_FORBIDDEN_ART_NORTHERN_SKY_LOOM -> JutsuType.RUSSIA_TSAR_MOROZ;
                default -> null;
            };
            if (russianReplacement != null && PlayerJutsuUnlockData.hasUnlocked(player, russianReplacement)) {
                slots.set(i, StringTag.valueOf(russianReplacement.key()));
                stored = russianReplacement;
            }

            if (stored != null && (stored.isEyeAbility() || stored == JutsuType.UCHIHA_SUSANOO)) {
                slots.set(i, StringTag.valueOf(""));
            } else if (!storedKey.isEmpty() && stored == null && !isSlotAction(storedKey)) {
                slots.set(i, StringTag.valueOf(""));
            }
        }

        data.put(SLOTS_KEY, slots);

        return data;
    }

    private static ListTag getSlotList(CompoundTag data) {
        return data.getList(SLOTS_KEY, Tag.TAG_STRING);
    }

    private static int slotCostForCount(int unlockedSlots) {
        if (unlockedSlots >= MAX_SLOT_COUNT) {
            return 0;
        }

        if (unlockedSlots >= 10) {
            return 200;
        }

        if (unlockedSlots >= 5) {
            return 100;
        }

        return 50;
    }

    private static ListTag emptySlots() {
        ListTag slots = new ListTag();

        for (int i = 0; i < MAX_SLOT_COUNT; i++) {
            slots.add(StringTag.valueOf(""));
        }

        return slots;
    }
}
