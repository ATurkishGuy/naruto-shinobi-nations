package org.narutoshinobinations.sewishparodyaddon;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.narutoshinobinations.mod.PlayerShinobiData;
import org.narutoshinobinations.mod.PlayerJutsuUnlockData;
import org.narutoshinobinations.mod.ShinobiClan;
import org.narutoshinobinations.mod.JutsuType;

public final class ClanSelectionManager {
    private ClanSelectionManager() {
    }

    public static void beginChoice(ServerPlayer player) {
        AddonPlayerData.setPending(player, true);
        AddonPlayerData.setConfirmed(player, false);
        AddonNetworking.sendChoice(player, 1);
    }

    public static void firstAccepted(ServerPlayer player) {
        if (!validPending(player)) return;
        AddonNetworking.sendChoice(player, 2);
    }

    public static void confirm(ServerPlayer player) {
        if (!validPending(player)) return;
        AddonPlayerData.setPending(player, false);
        AddonPlayerData.setConfirmed(player, true);
        ensureClanScroll(player);
        player.sendSystemMessage(Component.translatable("message.sewish_parody_addon.choice_confirmed"));
    }

    public static void rejectAndReroll(ServerPlayer player) {
        if (!validPending(player)) return;
        AddonPlayerData.clearChoice(player);
        ShinobiClan replacement = ShinobiClan.randomWithoutOptionalAddons(player.getRandom());
        PlayerShinobiData.setClan(player, replacement);
        player.sendSystemMessage(Component.translatable("message.sewish_parody_addon.rerolled",
                replacement.displayComponent()));
    }

    private static boolean validPending(ServerPlayer player) {
        return AddonPlayerData.pending(player)
                && PlayerShinobiData.hasClan(player, ShinobiClan.SEWISH_PARODY);
    }

    public static void repairOnLogin(ServerPlayer player) {
        if (!PlayerShinobiData.hasClan(player, ShinobiClan.SEWISH_PARODY)) return;
        if (AddonPlayerData.councilUnlocked(player)) PlayerJutsuUnlockData.unlock(player, JutsuType.SEWISH_COUNCIL_SESSION);
        if (AddonPlayerData.landUnlocked(player)) PlayerJutsuUnlockData.unlock(player, JutsuType.SEWISH_PROMISED_LAND);
        if (!AddonPlayerData.confirmed(player)) {
            beginChoice(player);
            return;
        }
        ensureClanScroll(player);
    }

    public static void ensureClanScroll(ServerPlayer player) {
        boolean progressionComplete = PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.SEWISH_COUNCIL_SESSION)
                && PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.SEWISH_PROMISED_LAND);
        if (progressionComplete || player.getInventory().contains(new ItemStack(AddonItems.CLAN_SCROLL.get()))) return;
        ItemStack scroll = AddonItems.CLAN_SCROLL.get().getDefaultInstance();
        if (!player.getInventory().add(scroll)) player.drop(scroll, false);
        AddonPlayerData.setRewardsGiven(player);
    }
}
