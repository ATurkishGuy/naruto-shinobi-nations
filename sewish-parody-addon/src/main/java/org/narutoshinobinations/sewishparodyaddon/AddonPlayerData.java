package org.narutoshinobinations.sewishparodyaddon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public final class AddonPlayerData {
    private static final String ROOT = "SewishParodyAddon";
    private static final String PENDING = "pending_choice";
    private static final String CONFIRMED = "confirmed";
    private static final String REWARDS = "rewards_given";
    private static final String COUNCIL_UNLOCKED = "council_unlocked";
    private static final String LAND_UNLOCKED = "land_unlocked";
    private static final String COUNCIL_COOLDOWN = "council_cooldown";

    private AddonPlayerData() {
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT)) persistent.put(ROOT, new CompoundTag());
        return persistent.getCompound(ROOT);
    }

    public static boolean pending(ServerPlayer player) { return data(player).getBoolean(PENDING); }
    public static void setPending(ServerPlayer player, boolean value) { data(player).putBoolean(PENDING, value); }
    public static boolean confirmed(ServerPlayer player) { return data(player).getBoolean(CONFIRMED); }
    public static void setConfirmed(ServerPlayer player, boolean value) { data(player).putBoolean(CONFIRMED, value); }
    public static boolean rewardsGiven(ServerPlayer player) { return data(player).getBoolean(REWARDS); }
    public static void setRewardsGiven(ServerPlayer player) { data(player).putBoolean(REWARDS, true); }
    public static boolean councilUnlocked(ServerPlayer player) { return data(player).getBoolean(COUNCIL_UNLOCKED); }
    public static void unlockCouncil(ServerPlayer player) { data(player).putBoolean(COUNCIL_UNLOCKED, true); }
    public static boolean landUnlocked(ServerPlayer player) { return data(player).getBoolean(LAND_UNLOCKED); }
    public static void unlockLand(ServerPlayer player) { data(player).putBoolean(LAND_UNLOCKED, true); }
    public static long councilCooldown(ServerPlayer player) { return data(player).getLong(COUNCIL_COOLDOWN); }
    public static void setCouncilCooldown(ServerPlayer player, long tick) { data(player).putLong(COUNCIL_COOLDOWN, tick); }

    public static void clearChoice(ServerPlayer player) {
        data(player).putBoolean(PENDING, false);
        data(player).putBoolean(CONFIRMED, false);
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        if (oldPlayer.getPersistentData().contains(ROOT)) {
            newPlayer.getPersistentData().put(ROOT, oldPlayer.getPersistentData().getCompound(ROOT).copy());
        }
    }
}
