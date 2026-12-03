package org.narutoshinobinations.mod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Depot chests can't be broken unless World Settings allow it; the village's own managers and operators always can. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class DepotProtection {
    private DepotProtection() {
    }

    static boolean canBreak(ServerPlayer player, VillageDepotBlockEntity chest) {
        if (player.hasPermissions(2) || ShinobiWorldSettingsData.get(player.serverLevel()).depotBreakable()) return true;
        VillageStorageData.Context context = VillageStorageData.context(player);
        return context != null && context.key().equals(chest.storageKey()) && VillageStorageData.isManager(player, context);
    }

    /** World Settings may keep sleeping from skipping the night: the night just goes on. */
    @SubscribeEvent
    public static void onSleepFinished(net.minecraftforge.event.level.SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level && !ShinobiWorldSettingsData.get(level).sleepSkipsNight()) {
            event.setTimeAddition(level.getDayTime());
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel siteLevel && event.getPlayer() instanceof ServerPlayer breaker
                && siteLevel.getBlockEntity(event.getPos()) instanceof WorkSiteBlock.Entity site) {
            WorkZoneData.Zone zone = WorkZoneData.get(siteLevel.getServer()).zone(site.zone());
            if (zone != null && !WorkZones.canManage(breaker, zone)) {
                event.setCanceled(true); // only the village's Kage and work managers take a work block away
                breaker.displayClientMessage(ModText.text("message.work_zone.not_allowed"), true);
            }
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getPlayer() instanceof ServerPlayer player)
                || !(level.getBlockEntity(event.getPos()) instanceof VillageDepotBlockEntity chest)) return;
        if (!canBreak(player, chest)) {
            event.setCanceled(true);
            player.displayClientMessage(ModText.text("message.depot.protected"), true);
        }
    }
}
