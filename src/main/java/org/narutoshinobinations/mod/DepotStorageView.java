package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The storage screen of a tier that has depot chests: its first {@link #DEPOT_SLOTS} slots show the chests' slots
 * (chest by chest, read only; clicking asks a courier), the last {@link #INBOX_SLOTS} show what still waits in
 * the old storage (the inbox), which may be taken out directly.
 */
public final class DepotStorageView implements Container {
    public static final int DEPOT_SLOTS = VillageDepotData.CHESTS_PER_TIER * VillageDepotBlockEntity.SLOTS;
    public static final int INBOX_SLOTS = VillageStorageData.SLOT_COUNT - DEPOT_SLOTS;
    private final MinecraftServer server;
    private final String village;
    private final int tier;
    private final NonNullList<ItemStack> inbox;
    private long refreshed = Long.MIN_VALUE;
    private final List<VillageDepotBlockEntity> chests = new ArrayList<>();
    private final List<VillageDepotData.Depot> depots = new ArrayList<>();
    /** Inbox index shown in each inbox slot (-1: nothing). */
    private final int[] inboxIndex = new int[INBOX_SLOTS];

    DepotStorageView(MinecraftServer server, String village, int tier, NonNullList<ItemStack> inbox) {
        this.server = server;
        this.village = village;
        this.tier = tier;
        this.inbox = inbox;
    }

    private void refresh() {
        long now = server.overworld().getGameTime();
        if (now == refreshed) return;
        refreshed = now;
        chests.clear();
        depots.clear();
        for (VillageDepotData.Depot depot : VillageDepotData.get(server).depots(village, tier)) {
            depots.add(depot);
            chests.add(VillageDepotData.get(server).chest(server, depot));
        }
        int shown = 0;
        for (int i = 0; i < inbox.size() && shown < INBOX_SLOTS; i++) if (!inbox.get(i).isEmpty()) inboxIndex[shown++] = i;
        while (shown < INBOX_SLOTS) inboxIndex[shown++] = -1;
    }

    /** The chest behind a depot slot (null if none or not loaded). */
    VillageDepotBlockEntity chest(int slot) {
        refresh();
        int index = slot / VillageDepotBlockEntity.SLOTS;
        return slot < DEPOT_SLOTS && index < chests.size() ? chests.get(index) : null;
    }

    static boolean isDepotSlot(int slot) {
        return slot >= 0 && slot < DEPOT_SLOTS;
    }

    @Override
    public int getContainerSize() {
        return VillageStorageData.SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < getContainerSize(); i++) if (!getItem(i).isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        refresh();
        if (isDepotSlot(slot)) {
            VillageDepotBlockEntity chest = chest(slot);
            return chest == null ? ItemStack.EMPTY : chest.items().getItem(slot % VillageDepotBlockEntity.SLOTS);
        }
        int index = slot - DEPOT_SLOTS;
        return index >= 0 && index < INBOX_SLOTS && inboxIndex[index] >= 0 ? inbox.get(inboxIndex[index]) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        if (isDepotSlot(slot)) return ItemStack.EMPTY;
        ItemStack stack = getItem(slot);
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack taken = stack.split(count);
        setChanged();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, Integer.MAX_VALUE);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        // the inbox only gives (a pick-up may leave the rest back in the same place)
        if (isDepotSlot(slot)) return;
        int index = slot - DEPOT_SLOTS;
        refresh();
        if (index < 0 || index >= INBOX_SLOTS || inboxIndex[index] < 0) return;
        inbox.set(inboxIndex[index], stack);
        setChanged();
    }

    @Override
    public void setChanged() {
        VillageStorageData.markChanged(server);
        refreshed = Long.MIN_VALUE;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
    }
}
