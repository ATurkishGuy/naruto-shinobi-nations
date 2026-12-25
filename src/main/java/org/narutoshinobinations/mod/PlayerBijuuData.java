package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

/** Persistent, backward-compatible progression for every Tailed Beast sealed by a player. */
public final class PlayerBijuuData {
    private static final String ROOT = "NarutoShinobiNationsBijuu";
    private static final String TYPE = "type";
    private static final String OWNED = "owned";
    private static final String UNLOCKED = "unlocked_stage";
    private static final String ACTIVE = "active_stage";
    private static final String BOND = "bond";
    private static final String CONTINUOUS = "continuous_bombs";
    private static final String SEALED_DAY = "sealed_day";
    private static final String BOND_DAYS = "bond_days";
    private static final String LAST_DIALOGUE_DAY = "last_dialogue_day";
    private static final String DIALOGUES_TODAY = "dialogues_today";
    private static final String LINEAGE = "lineage";
    private static final String LOCATOR_TYPE = "locator_type";
    private static final String LOCATOR_X = "locator_x";
    private static final String LOCATOR_Z = "locator_z";
    private static final String LOCATOR_COUNTDOWN = "locator_countdown";
    private static final String FUSION_CREATOR = "fusion_creator";
    private static final String FUSION_ORIGIN = "fusion_origin";
    private static final String FUSION_NINE = "fusion_nine";
    private static final String FUSION_DISTRUST = "fusion_distrust";

    private PlayerBijuuData() {}

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT, Tag.TAG_COMPOUND)) persistent.put(ROOT, new CompoundTag());
        CompoundTag root = persistent.getCompound(ROOT);
        migrateLegacy(root);
        return root;
    }

    private static void migrateLegacy(CompoundTag root) {
        if (!root.contains(OWNED, Tag.TAG_COMPOUND)) root.put(OWNED, new CompoundTag());
        CompoundTag owned = root.getCompound(OWNED);
        BijuuType legacyType = BijuuType.byKey(root.getString(TYPE));
        if (legacyType != null && !owned.contains(legacyType.key(), Tag.TAG_COMPOUND)) {
            CompoundTag beast = new CompoundTag();
            beast.putInt(UNLOCKED, root.getInt(UNLOCKED));
            beast.putInt(ACTIVE, root.getInt(ACTIVE));
            beast.putFloat(BOND, root.getFloat(BOND));
            beast.putBoolean(CONTINUOUS, root.getBoolean(CONTINUOUS));
            owned.put(legacyType.key(), beast);
        }
        if (legacyType == null) {
            for (BijuuType candidate : BijuuType.values()) {
                if (owned.contains(candidate.key(), Tag.TAG_COMPOUND)) {
                    root.putString(TYPE, candidate.key());
                    break;
                }
            }
        }
        for (BijuuType candidate : BijuuType.values()) {
            if (!owned.contains(candidate.key(), Tag.TAG_COMPOUND)) continue;
            CompoundTag beast = owned.getCompound(candidate.key());
            if (beast.getInt(UNLOCKED) < 3) beast.putInt(UNLOCKED, 3);
            owned.put(candidate.key(), beast);
        }
        root.put(OWNED, owned);
        mirrorSelected(root);
    }

    private static CompoundTag owned(CompoundTag root) { return root.getCompound(OWNED); }

    private static CompoundTag selectedData(CompoundTag root) {
        BijuuType selected = BijuuType.byKey(root.getString(TYPE));
        if (selected == null) return new CompoundTag();
        CompoundTag owned = owned(root);
        return owned.contains(selected.key(), Tag.TAG_COMPOUND)
                ? owned.getCompound(selected.key()) : new CompoundTag();
    }

    private static CompoundTag beastData(CompoundTag root, BijuuType type) {
        CompoundTag owned = owned(root);
        return owned.contains(type.key(), Tag.TAG_COMPOUND)
                ? owned.getCompound(type.key()) : new CompoundTag();
    }

    private static void saveBeast(CompoundTag root, BijuuType type, CompoundTag beast) {
        CompoundTag owned = owned(root);
        owned.put(type.key(), beast);
        root.put(OWNED, owned);
        mirrorSelected(root);
    }

    /** Keeps the former single-beast fields readable by old worlds/tools while OWNED is authoritative. */
    private static void mirrorSelected(CompoundTag root) {
        BijuuType selected = BijuuType.byKey(root.getString(TYPE));
        if (selected == null || !owned(root).contains(selected.key(), Tag.TAG_COMPOUND)) return;
        CompoundTag beast = owned(root).getCompound(selected.key());
        root.putInt(UNLOCKED, beast.getInt(UNLOCKED));
        root.putInt(ACTIVE, beast.getInt(ACTIVE));
        root.putFloat(BOND, beast.getFloat(BOND));
        root.putBoolean(CONTINUOUS, beast.getBoolean(CONTINUOUS));
    }

    public static BijuuType type(ServerPlayer player) { return BijuuType.byKey(data(player).getString(TYPE)); }
    public static boolean has(ServerPlayer player, BijuuType type) {
        return type != null && owned(data(player)).contains(type.key(), Tag.TAG_COMPOUND);
    }
    public static int sealedCount(ServerPlayer player) {
        CompoundTag owned = owned(data(player));
        int count = 0;
        for (BijuuType type : BijuuType.values()) if (owned.contains(type.key(), Tag.TAG_COMPOUND)) count++;
        return count;
    }
    /** Sealed beasts with a mind and a past of their own: the Ten-Tails has neither and teaches nothing (user, 24 Dec 2026). */
    static int livingBeasts(ServerPlayer player) {
        return sealedCount(player) - (has(player, BijuuType.JUUBI) ? 1 : 0);
    }
    /** Additive chakra regeneration bonus: 10% per normal sealed beast, 150% for Juubi. */
    public static double chakraRegenMultiplier(ServerPlayer player) {
        boolean hasJuubi = has(player, BijuuType.JUUBI);
        int ordinaryBeasts = sealedCount(player) - (hasJuubi ? 1 : 0);
        return 1.0D + Math.max(0, ordinaryBeasts) * 0.10D + (hasJuubi ? 1.50D : 0.0D);
    }
    public static List<BijuuType> sealedTypes(ServerPlayer player) {
        CompoundTag owned = owned(data(player));
        List<BijuuType> result = new ArrayList<>();
        for (BijuuType type : BijuuType.values()) if (owned.contains(type.key(), Tag.TAG_COMPOUND)) result.add(type);
        return result;
    }

    public static int unlockedStage(ServerPlayer player) { return unlockedStage(player, type(player)); }
    public static int unlockedStage(ServerPlayer player, BijuuType type) {
        if (type == null) return 0;
        int unlocked = Math.max(0, Math.min(4, beastData(data(player), type).getInt(UNLOCKED)));
        // Juubi has no friendship progression. Existing saves created before the two-stage
        // form update may still contain the generic value 3; treat every sealed Juubi as ready.
        return type == BijuuType.JUUBI && has(player, type) ? 4 : unlocked;
    }
    public static int activeStage(ServerPlayer player) {
        BijuuType type = type(player);
        int unlocked = unlockedStage(player, type);
        int maximum = type == BijuuType.JUUBI && unlocked >= 4 ? 5 : unlocked;
        int stage = Math.max(0, Math.min(maximum, selectedData(data(player)).getInt(ACTIVE)));
        return type == BijuuType.JUUBI && stage > 0 && stage < 4 ? 0 : stage;
    }
    public static float bond(ServerPlayer player) {
        return Math.max(0.0F, Math.min(50.0F, selectedData(data(player)).getFloat(BOND)));
    }
    public static boolean continuousBombs(ServerPlayer player) {
        return selectedData(data(player)).getBoolean(CONTINUOUS);
    }

    public static boolean seal(ServerPlayer player, BijuuType type) {
        return seal(player, type, UUID.randomUUID());
    }

    public static boolean seal(ServerPlayer player, BijuuType type, UUID lineage) {
        if (type == null || has(player, type)) return false;
        CompoundTag root = data(player);
        CompoundTag beast = new CompoundTag();
        // Stages 1-3 are innate transformations. Stage 4 is earned through the bond system.
        beast.putInt(UNLOCKED, type == BijuuType.JUUBI ? 4 : 3);
        beast.putInt(ACTIVE, 0);
        beast.putFloat(BOND, 0.0F);
        beast.putBoolean(CONTINUOUS, false);
        beast.putLong(SEALED_DAY, player.level().getDayTime() / 24000L);
        beast.putInt(BOND_DAYS, Math.max(1, 10 - (sealedCount(player) + 1)));
        beast.putLong(LAST_DIALOGUE_DAY, -1L);
        beast.putInt(DIALOGUES_TODAY, 0);
        beast.putUUID(LINEAGE, lineage == null ? UUID.randomUUID() : lineage);
        CompoundTag owned = owned(root);
        owned.put(type.key(), beast);
        root.put(OWNED, owned);
        root.putString(TYPE, type.key());
        mirrorSelected(root);
        BijuuManager.sync(player);
        PlayerSkillData.sync(player);
        return true;
    }

    public static CompoundTag snapshot(ServerPlayer player, BijuuType type) {
        return has(player, type) ? beastData(data(player), type).copy() : new CompoundTag();
    }

    public static boolean restore(ServerPlayer player, BijuuType type, CompoundTag snapshot) {
        if (type == null || snapshot == null || snapshot.isEmpty() || has(player, type)) return false;
        CompoundTag root = data(player);
        CompoundTag beast = snapshot.copy();
        beast.putInt(ACTIVE, 0);
        saveBeast(root, type, beast);
        root.putString(TYPE, type.key());
        mirrorSelected(root);
        BijuuManager.sync(player);
        PlayerSkillData.sync(player);
        return true;
    }

    public static void setFusionOrigin(ServerPlayer player, UUID creator, boolean combinedHere, CompoundTag nine) {
        CompoundTag root = data(player);
        CompoundTag beast = beastData(root, BijuuType.JUUBI);
        if (creator != null) beast.putUUID(FUSION_CREATOR, creator);
        beast.putBoolean(FUSION_ORIGIN, combinedHere);
        if (nine != null) beast.put(FUSION_NINE, nine.copy());
        saveBeast(root, BijuuType.JUUBI, beast);
    }

    public static UUID fusionCreator(ServerPlayer player) {
        CompoundTag beast = beastData(data(player), BijuuType.JUUBI);
        return beast.hasUUID(FUSION_CREATOR) ? beast.getUUID(FUSION_CREATOR) : null;
    }

    public static CompoundTag fusionNine(ServerPlayer player) {
        return beastData(data(player), BijuuType.JUUBI).getCompound(FUSION_NINE).copy();
    }

    public static boolean fusionDistrust(ServerPlayer player, BijuuType type) {
        return has(player, type) && beastData(data(player), type).getBoolean(FUSION_DISTRUST);
    }

    public static void resetTrustAfterFusion(ServerPlayer player, BijuuType type) {
        if (!has(player, type)) return;
        CompoundTag root = data(player);
        CompoundTag beast = beastData(root, type);
        beast.putInt(UNLOCKED, 3);
        beast.putFloat(BOND, 0.0F);
        beast.putBoolean(FUSION_DISTRUST, true);
        beast.putLong(SEALED_DAY, player.level().getDayTime() / 24_000L);
        beast.putInt(BOND_DAYS, 80);
        saveBeast(root, type, beast);
        BijuuManager.sync(player);
        PlayerSkillData.sync(player);
    }

    public static UUID lineage(ServerPlayer player, BijuuType type) {
        if (type == null || !has(player, type)) return null;
        CompoundTag root = data(player);
        CompoundTag beast = beastData(root, type);
        if (!beast.hasUUID(LINEAGE)) {
            beast.putUUID(LINEAGE, UUID.randomUUID());
            saveBeast(root, type, beast);
        }
        return beast.getUUID(LINEAGE);
    }

    public static boolean unseal(ServerPlayer player, BijuuType type) {
        if (type == null || !has(player, type)) return false;
        CompoundTag root = data(player);
        CompoundTag owned = owned(root);
        owned.remove(type.key());
        root.put(OWNED, owned);
        if (type.key().equals(root.getString(TYPE))) {
            root.remove(TYPE);
            for (BijuuType candidate : BijuuType.values()) {
                if (owned.contains(candidate.key(), Tag.TAG_COMPOUND)) {
                    root.putString(TYPE, candidate.key());
                    break;
                }
            }
        }
        mirrorSelected(root);
        BijuuManager.sync(player);
        PlayerSkillData.sync(player);
        return true;
    }

    public static int bondDays(ServerPlayer player, BijuuType type) {
        ensureBondSchedule(player, type);
        CompoundTag beast = beastData(data(player), type);
        int value = beast.getInt(BOND_DAYS);
        return value <= 0 ? Math.max(1, 10 - Math.max(1, sealedTypes(player).indexOf(type) + 1)) : value;
    }

    public static long sealedDay(ServerPlayer player, BijuuType type) {
        ensureBondSchedule(player, type);
        return beastData(data(player), type).getLong(SEALED_DAY);
    }

    private static void ensureBondSchedule(ServerPlayer player, BijuuType type) {
        if (type == null || !has(player, type)) return;
        CompoundTag root = data(player);
        CompoundTag beast = beastData(root, type);
        if (!beast.contains(BOND_DAYS, Tag.TAG_INT)) {
            int order = Math.max(1, sealedTypes(player).indexOf(type) + 1);
            beast.putInt(BOND_DAYS, Math.max(1, 10 - order));
        }
        if (!beast.contains(SEALED_DAY, Tag.TAG_LONG)) {
            beast.putLong(SEALED_DAY, player.level().getDayTime() / 24000L);
        }
        saveBeast(root, type, beast);
    }

    public static boolean bondReady(ServerPlayer player, BijuuType type) {
        return type != null && has(player, type)
                && player.level().getDayTime() / 24000L - sealedDay(player, type) >= bondDays(player, type);
    }

    public static int dialoguesToday(ServerPlayer player, BijuuType type, long day) {
        CompoundTag root = data(player);
        CompoundTag beast = beastData(root, type);
        if (beast.getLong(LAST_DIALOGUE_DAY) != day) {
            beast.putLong(LAST_DIALOGUE_DAY, day);
            beast.putInt(DIALOGUES_TODAY, 0);
            saveBeast(root, type, beast);
            return 0;
        }
        return beast.getInt(DIALOGUES_TODAY);
    }

    public static void markDialogue(ServerPlayer player, BijuuType type, long day) {
        CompoundTag root = data(player);
        CompoundTag beast = beastData(root, type);
        if (beast.getLong(LAST_DIALOGUE_DAY) != day) beast.putInt(DIALOGUES_TODAY, 0);
        beast.putLong(LAST_DIALOGUE_DAY, day);
        beast.putInt(DIALOGUES_TODAY, beast.getInt(DIALOGUES_TODAY) + 1);
        saveBeast(root, type, beast);
    }

    public static boolean select(ServerPlayer player, BijuuType type) {
        if (!has(player, type)) return false;
        CompoundTag root = data(player);
        BijuuType previous = BijuuType.byKey(root.getString(TYPE));
        if (previous != null && owned(root).contains(previous.key(), Tag.TAG_COMPOUND)) {
            CompoundTag old = owned(root).getCompound(previous.key());
            old.putInt(ACTIVE, 0);
            saveBeast(root, previous, old);
        }
        root.putString(TYPE, type.key());
        mirrorSelected(root);
        BijuuManager.sync(player);
        return true;
    }

    public static BijuuType cycleFullForm(ServerPlayer player) {
        List<BijuuType> eligible = sealedTypes(player).stream()
                // Stage 4 itself is the persistent proof that this Bijuu's bond is complete.
                // Rechecking the calendar here breaks migrated worlds because old Stage 4
                // entries did not store the newer sealed-day/bond-day fields.
                .filter(type -> unlockedStage(player, type) >= 4)
                .toList();
        if (eligible.size() < 2) return null;
        BijuuType current = type(player);
        int index = eligible.indexOf(current);
        BijuuType next = eligible.get(Math.floorMod(index + 1, eligible.size()));
        select(player, next);
        return next;
    }

    public static void setUnlockedStage(ServerPlayer player, int stage) {
        BijuuType type = type(player);
        setUnlockedStage(player, type, stage);
    }

    public static void setUnlockedStage(ServerPlayer player, BijuuType type, int stage) {
        if (type == null) return;
        CompoundTag root = data(player);
        CompoundTag beast = beastData(root, type);
        beast.putInt(UNLOCKED, Math.max(0, Math.min(4, stage)));
        saveBeast(root, type, beast);
        BijuuManager.sync(player);
    }

    /** OP/testing path that completes both the old bond value and the current day-based bond. */
    public static boolean completeBond(ServerPlayer player, BijuuType type) {
        if (type == null || type == BijuuType.JUUBI || !has(player, type)) return false;
        ensureBondSchedule(player, type);
        CompoundTag root = data(player);
        CompoundTag beast = beastData(root, type);
        beast.putFloat(BOND, 50.0F);
        beast.putInt(UNLOCKED, 4);
        beast.putLong(SEALED_DAY, player.level().getDayTime() / 24_000L - bondDays(player, type));
        beast.putBoolean(FUSION_DISTRUST, false);
        saveBeast(root, type, beast);
        BijuuManager.sync(player);
        PlayerSkillData.sync(player);
        return true;
    }

    public static void setActiveStage(ServerPlayer player, int stage) {
        BijuuType type = type(player);
        if (type == null) return;
        CompoundTag root = data(player);
        CompoundTag beast = beastData(root, type);
        int unlocked = unlockedStage(player, type);
        int maximum = type == BijuuType.JUUBI && unlocked >= 4 ? 5 : unlocked;
        int value = Math.max(0, Math.min(maximum, stage));
        if (type == BijuuType.JUUBI && value > 0 && value < 4) value = 0;
        beast.putInt(ACTIVE, value);
        saveBeast(root, type, beast);
        BijuuManager.sync(player);
    }

    public static void setContinuousBombs(ServerPlayer player, boolean value) {
        BijuuType type = type(player);
        if (type == null) return;
        CompoundTag root = data(player);
        CompoundTag beast = beastData(root, type);
        beast.putBoolean(CONTINUOUS, value);
        saveBeast(root, type, beast);
    }

    public static void addBond(ServerPlayer player, float amount) { setBond(player, bond(player) + Math.max(0.0F, amount)); }
    public static void setBond(ServerPlayer player, float value) {
        BijuuType type = type(player);
        if (type == null) return;
        CompoundTag root = data(player);
        CompoundTag beast = beastData(root, type);
        beast.putFloat(BOND, Math.max(0.0F, Math.min(50.0F, value)));
        saveBeast(root, type, beast);
    }

    public static void setLocator(ServerPlayer player, BijuuType type, int x, int z) {
        CompoundTag data = data(player);
        data.putString(LOCATOR_TYPE, type.key());
        data.putInt(LOCATOR_X, x);
        data.putInt(LOCATOR_Z, z);
        data.putInt(LOCATOR_COUNTDOWN, -1);
    }

    public static BijuuType locatorType(ServerPlayer player) { return BijuuType.byKey(data(player).getString(LOCATOR_TYPE)); }
    public static int locatorX(ServerPlayer player) { return data(player).getInt(LOCATOR_X); }
    public static int locatorZ(ServerPlayer player) { return data(player).getInt(LOCATOR_Z); }
    public static int locatorCountdown(ServerPlayer player) { return data(player).getInt(LOCATOR_COUNTDOWN); }
    public static void setLocatorCountdown(ServerPlayer player, int ticks) { data(player).putInt(LOCATOR_COUNTDOWN, ticks); }
    public static void clearLocator(ServerPlayer player) {
        CompoundTag data = data(player);
        data.remove(LOCATOR_TYPE); data.remove(LOCATOR_X); data.remove(LOCATOR_Z); data.remove(LOCATOR_COUNTDOWN);
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        if (oldPlayer.getPersistentData().contains(ROOT, Tag.TAG_COMPOUND)) {
            newPlayer.getPersistentData().put(ROOT, oldPlayer.getPersistentData().getCompound(ROOT).copy());
        }
    }
}
