package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class PlayerMangekyouData {
    public static final long BLINDNESS_LIMIT_TICKS = 60L * 60L * 20L;
    private static final String ROOT_KEY = "NarutoShinobiNationsMangekyou";
    private static final String TYPE_KEY = "type";
    private static final String OWNED_TYPES_KEY = "owned_types";
    private static final String ETERNAL_KEY = "eternal";
    private static final String ACTIVE_TICKS_KEY = "active_ticks";
    private static final String DATA_VERSION_KEY = "data_version";
    private static final int DATA_VERSION = 2;

    private PlayerMangekyouData() {
    }

    public static MangekyouType getType(ServerPlayer player) {
        return MangekyouType.fromKey(data(player).getString(TYPE_KEY));
    }

    public static MangekyouType ensureType(ServerPlayer player) {
        MangekyouType existing = getType(player);
        if (existing != null) {
            return existing;
        }

        MangekyouType migrated = migratedType(player);
        MangekyouType selected = migrated != null ? migrated : MangekyouType.random(player.getRandom());
        setType(player, selected);
        return selected;
    }

    public static List<MangekyouType> getOwnedTypes(ServerPlayer player) {
        CompoundTag data = data(player);
        ListTag stored = data.getList(OWNED_TYPES_KEY, Tag.TAG_STRING);
        List<MangekyouType> owned = new ArrayList<>();

        for (int i = 0; i < stored.size(); i++) {
            MangekyouType type = MangekyouType.fromKey(stored.getString(i));
            if (type != null && !owned.contains(type)) {
                owned.add(type);
            }
        }

        MangekyouType current = MangekyouType.fromKey(data.getString(TYPE_KEY));
        if (current != null && !owned.contains(current)) {
            owned.add(current);
            storeOwnedTypes(data, owned);
        }
        return List.copyOf(owned);
    }

    public static boolean hasType(ServerPlayer player, MangekyouType type) {
        return type != null && getOwnedTypes(player).contains(type);
    }

    public static boolean unlockType(ServerPlayer player, MangekyouType type) {
        if (type == null) {
            return false;
        }
        List<MangekyouType> owned = new ArrayList<>(getOwnedTypes(player));
        if (owned.contains(type)) {
            return false;
        }
        owned.add(type);
        storeOwnedTypes(data(player), owned);
        if (getType(player) == null) {
            data(player).putString(TYPE_KEY, type.key());
        }
        ModNetworking.syncSkills(player);
        return true;
    }

    public static void setType(ServerPlayer player, MangekyouType type) {
        if (type == null) {
            data(player).remove(TYPE_KEY);
        } else {
            unlockType(player, type);
            data(player).putString(TYPE_KEY, type.key());
        }
        ClanJutsuManager.refreshEyeVisual(player);
        ModNetworking.syncSkills(player);
    }

    /** Opens one eye not owned yet, the Sharingan and the Mangekyou with it if need be; null when all are owned. */
    static MangekyouType awaken(ServerPlayer player) {
        List<MangekyouType> left = new ArrayList<>(List.of(MangekyouType.values()));
        left.removeAll(getOwnedTypes(player));
        if (left.isEmpty()) return null;
        MangekyouType eye = left.get(player.getRandom().nextInt(left.size()));
        setType(player, eye);
        PlayerShinobiData.addKekkeiGenkai(player, KekkeiGenkai.SHARINGAN);
        PlayerShinobiData.addKekkeiGenkai(player, KekkeiGenkai.MANGEKYOU_SHARINGAN);
        return eye;
    }

    public static boolean hasEternal(ServerPlayer player) {
        return data(player).getBoolean(ETERNAL_KEY);
    }

    /** The Rinnegan can be opened and used: after an Eternal Mangekyou, or when it came with a serum. */
    public static boolean rinneganReady(ServerPlayer player) {
        return hasEternal(player) || GeneticData.bloodRinnegan(player);
    }

    public static boolean unlockEternal(ServerPlayer player) {
        CompoundTag data = data(player);
        if (data.getBoolean(ETERNAL_KEY)) {
            return false;
        }
        data.putBoolean(ETERNAL_KEY, true);
        data.putLong(ACTIVE_TICKS_KEY, 0L);
        syncBlindness(player);
        ClanJutsuManager.refreshEyeVisual(player);
        ModNetworking.syncSkills(player);
        return true;
    }

    public static long activeTicks(ServerPlayer player) {
        return Math.min(BLINDNESS_LIMIT_TICKS, Math.max(0L, data(player).getLong(ACTIVE_TICKS_KEY)));
    }

    public static float blindnessProgress(ServerPlayer player) {
        if (hasEternal(player)) {
            return 0.0F;
        }
        return Math.min(1.0F, activeTicks(player) / (float) BLINDNESS_LIMIT_TICKS);
    }

    public static void tickActiveUse(ServerPlayer player) {
        if (hasEternal(player)) {
            if (player.tickCount % 100 == 0) {
                syncBlindness(player);
            }
            return;
        }

        CompoundTag data = data(player);
        long ticks = Math.min(BLINDNESS_LIMIT_TICKS, data.getLong(ACTIVE_TICKS_KEY) + 1L);
        data.putLong(ACTIVE_TICKS_KEY, ticks);
        if (player.tickCount % 20 == 0 || ticks == BLINDNESS_LIMIT_TICKS) {
            syncBlindness(player);
        }
    }

    public static void syncBlindness(ServerPlayer player) {
        ModNetworking.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new ClientboundMangekyouBlindnessPacket(blindnessProgress(player))
        );
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        newPlayer.getPersistentData().put(ROOT_KEY, data(oldPlayer).copy());
    }

    public static void reset(ServerPlayer player) {
        player.getPersistentData().remove(ROOT_KEY);
        syncBlindness(player);
        ClanJutsuManager.refreshEyeVisual(player);
    }

    private static MangekyouType migratedType(ServerPlayer player) {
        if (PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.UCHIHA_KAMUI_TOUCH)
                || PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.UCHIHA_KAMUI_INTANGIBILITY)
                || PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.UCHIHA_KAMUI_LONG_RANGE)
                || PlayerJutsuUnlockData.hasUnlockedKey(
                player, MangekyouSharinganScrollItem.KAMUI_DIMENSION_UNLOCK_KEY)) {
            return MangekyouType.OBITO_KAMUI;
        }
        if (PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.UCHIHA_AMATERASU_GROUND)
                || PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.UCHIHA_AMATERASU_TARGET)) {
            return MangekyouType.SASUKE_AMATERASU;
        }
        if (PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.UCHIHA_TSUKUYOMI)) {
            return MangekyouType.ITACHI_TSUKUYOMI;
        }
        return null;
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT_KEY)) {
            CompoundTag created = new CompoundTag();
            created.putString(TYPE_KEY, "");
            created.put(OWNED_TYPES_KEY, new ListTag());
            created.putBoolean(ETERNAL_KEY, false);
            created.putLong(ACTIVE_TICKS_KEY, 0L);
            created.putInt(DATA_VERSION_KEY, DATA_VERSION);
            persistent.put(ROOT_KEY, created);
        }

        CompoundTag data = persistent.getCompound(ROOT_KEY);
        if (!data.contains(TYPE_KEY)) {
            data.putString(TYPE_KEY, "");
        }
        if (!data.contains(OWNED_TYPES_KEY, Tag.TAG_LIST)) {
            data.put(OWNED_TYPES_KEY, new ListTag());
        }
        if (data.getInt(DATA_VERSION_KEY) < DATA_VERSION) {
            MangekyouType existing = MangekyouType.fromKey(data.getString(TYPE_KEY));
            if (existing != null) {
                storeOwnedTypes(data, List.of(existing));
            }
        }
        if (!data.contains(ETERNAL_KEY)) {
            data.putBoolean(ETERNAL_KEY, false);
        }
        if (!data.contains(ACTIVE_TICKS_KEY)) {
            data.putLong(ACTIVE_TICKS_KEY, 0L);
        }
        data.putInt(DATA_VERSION_KEY, DATA_VERSION);
        return data;
    }

    private static void storeOwnedTypes(CompoundTag data, List<MangekyouType> types) {
        ListTag stored = new ListTag();
        for (MangekyouType type : types) {
            stored.add(StringTag.valueOf(type.key()));
        }
        data.put(OWNED_TYPES_KEY, stored);
    }
}
