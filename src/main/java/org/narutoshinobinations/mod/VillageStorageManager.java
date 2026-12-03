package org.narutoshinobinations.mod;

import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;

public final class VillageStorageManager {
    private VillageStorageManager() { }

    public static void openStorage(ServerPlayer player, int requestedTier) {
        VillageStorageData.Context storageContext = VillageStorageData.context(player);
        VillageStorageData data = VillageStorageData.get(player.serverLevel());
        boolean manager = storageContext != null && VillageStorageData.isManager(player, storageContext);
        int maxTier = storageContext == null ? 0 : manager ? data.maximumTier(storageContext)
                : Math.min(data.accessTier(player, storageContext), data.unlockedTier(storageContext));
        int tier = Math.max(1, Math.min(storageContext == null ? VillageStorageData.TIER_COUNT
                : data.maximumTier(storageContext), requestedTier));
        boolean unlocked = storageContext != null && data.isTierUnlocked(storageContext, tier);
        if (storageContext == null || tier > maxTier || !manager && !data.canAccess(player, storageContext, tier)) {
            player.sendSystemMessage(ModText.text("message.village_storage.no_access"));
            return;
        }
        String village = ShinobiWorkforceData.villageKey(player);
        boolean depotMode = unlocked && !VillageDepotData.get(player.getServer()).depots(village, tier).isEmpty();
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inventory, ignored) -> new VillageStorageMenu(id, inventory,
                        depotMode ? new DepotStorageView(player.getServer(), village, tier, data.inbox(storageContext, tier))
                                : unlocked ? data.container(storageContext, tier)
                                : new SimpleContainer(VillageStorageData.SLOT_COUNT),
                        storageContext, tier, maxTier, unlocked, manager, depotMode, village),
                ModText.text(storageContext.organization()
                        ? "screen.village_storage.organization_title" : "screen.village_storage.village_title",
                        storageContext.displayComponent())),
                buffer -> {
                    buffer.writeUtf(storageContext.key(), 128);
                    buffer.writeUtf(storageContext.name(), 64);
                    buffer.writeEnum(storageContext.kind());
                    buffer.writeBoolean(storageContext.organization());
                    buffer.writeVarInt(tier);
                    buffer.writeVarInt(maxTier);
                    buffer.writeBoolean(unlocked);
                    buffer.writeBoolean(manager);
                    buffer.writeBoolean(depotMode);
                });
    }

    public static void openAccessManager(ServerPlayer player) {
        VillageStorageData.Context storageContext = VillageStorageData.context(player);
        if (storageContext == null || !VillageStorageData.isManager(player, storageContext)) {
            player.sendSystemMessage(ModText.text("message.village_storage.manager_only"));
            return;
        }
        syncAccessManager(player, storageContext);
    }

    public static void addAccess(ServerPlayer player, String name) {
        VillageStorageData.Context storageContext = VillageStorageData.context(player);
        if (storageContext == null) return;
        VillageStorageData data = VillageStorageData.get(player.serverLevel());
        VillageStorageData.AddResult result = data.grant(player, storageContext, name);
        String key = switch (result) {
            case SUCCESS -> "message.village_storage.access_added";
            case NOT_MANAGER -> "message.village_storage.manager_only";
            case PLAYER_OFFLINE -> "message.village_storage.player_offline";
            case NOT_MEMBER -> "message.village_storage.not_member";
            case ALREADY_ALLOWED -> "message.village_storage.already_allowed";
        };
        player.sendSystemMessage(ModText.text(key, name));
        if (VillageStorageData.isManager(player, storageContext)) syncAccessManager(player, storageContext);
    }

    public static void removeAccess(ServerPlayer player, UUID target) {
        VillageStorageData.Context storageContext = VillageStorageData.context(player);
        if (storageContext == null) return;
        VillageStorageData data = VillageStorageData.get(player.serverLevel());
        if (data.revoke(player, storageContext, target)) {
            player.sendSystemMessage(ModText.text("message.village_storage.access_removed"));
        }
        if (VillageStorageData.isManager(player, storageContext)) syncAccessManager(player, storageContext);
    }

    public static void setAccessTier(ServerPlayer player, UUID target, int tier) {
        VillageStorageData.Context storageContext = VillageStorageData.context(player);
        if (storageContext == null) return;
        VillageStorageData data = VillageStorageData.get(player.serverLevel());
        if (data.setAccessTier(player, storageContext, target, tier)) {
            player.sendSystemMessage(ModText.text("message.village_storage.tier_changed", tier));
        }
        if (VillageStorageData.isManager(player, storageContext)) syncAccessManager(player, storageContext);
    }

    public static void toggleWork(ServerPlayer player, UUID target) {
        VillageStorageData.Context storageContext = VillageStorageData.context(player);
        if (storageContext == null) return;
        VillageStorageData.get(player.serverLevel()).toggleWork(player, storageContext, target);
        if (VillageStorageData.isManager(player, storageContext)) syncAccessManager(player, storageContext);
    }

    public static void unlockTier(ServerPlayer player, int tier) {
        VillageStorageData.Context storageContext = VillageStorageData.context(player);
        if (storageContext == null) return;
        VillageStorageData data = VillageStorageData.get(player.serverLevel());
        VillageStorageData.UnlockResult result = data.unlockNextTier(player, storageContext, tier);
        Component message = switch (result) {
            case SUCCESS -> ModText.text("message.village_storage.unlocked", tier);
            case NOT_MANAGER -> ModText.text("message.village_storage.manager_only");
            case TIER_NOT_ALLOWED -> ModText.text("message.village_storage.tier_not_allowed");
            case ALREADY_UNLOCKED -> ModText.text("message.village_storage.already_unlocked", tier);
            case PREVIOUS_TIER_REQUIRED -> ModText.text("message.village_storage.previous_tier_required");
            case NOT_ENOUGH_RYO -> ModText.text("message.village_storage.unlock_missing_ryo",
                    VillageStorageData.unlockCost(tier));
        };
        player.sendSystemMessage(message);
        openStorage(player, Math.min(tier, data.maximumTier(storageContext)));
    }

    private static void syncAccessManager(ServerPlayer player, VillageStorageData.Context storageContext) {
        List<VillageStorageData.AccessEntry> entries = VillageStorageData.get(player.serverLevel())
                .accessEntries(player, storageContext);
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ClientboundVillageStorageAccessPacket(storageContext.name(),
                        VillageStorageData.get(player.serverLevel()).maximumTier(storageContext), entries,
                        storageContext.builtInOrganizationKey()));
    }
}
