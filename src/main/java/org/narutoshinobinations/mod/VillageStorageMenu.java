package org.narutoshinobinations.mod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class VillageStorageMenu extends AbstractContainerMenu {
    private final Container storage;
    private final VillageStorageData.Context context;
    private final int tier;
    private final int maxTier;
    private final boolean tierUnlocked;
    private final boolean canUnlock;
    /** The tier has depot chests: the slots show them (taking and putting go through couriers) and the inbox. */
    private final boolean depotMode;
    private final String village;
    private int ticks;
    private final Player owner;

    public static VillageStorageMenu clientMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        String key = buffer.readUtf(128);
        String name = buffer.readUtf(64);
        VillageStorageData.Kind kind = buffer.readEnum(VillageStorageData.Kind.class);
        boolean organization = buffer.readBoolean();
        int tier = buffer.readVarInt();
        int maxTier = buffer.readVarInt();
        boolean unlocked = buffer.readBoolean();
        boolean canUnlock = buffer.readBoolean();
        boolean depotMode = buffer.readBoolean();
        return new VillageStorageMenu(id, inventory, new SimpleContainer(VillageStorageData.SLOT_COUNT),
                new VillageStorageData.Context(key, name,
                        organization ? VillageStorageData.Kind.ORGANIZATION : kind, null,
                        key.startsWith("organization:") ? key.substring(13) : ""), tier, maxTier,
                unlocked, canUnlock, depotMode, "");
    }

    public VillageStorageMenu(int id, Inventory inventory, Container storage,
                              VillageStorageData.Context context, int tier, int maxTier,
                              boolean tierUnlocked, boolean canUnlock) {
        this(id, inventory, storage, context, tier, maxTier, tierUnlocked, canUnlock, false, "");
    }

    VillageStorageMenu(int id, Inventory inventory, Container storage,
                       VillageStorageData.Context context, int tier, int maxTier,
                       boolean tierUnlocked, boolean canUnlock, boolean depotMode, String village) {
        super(ModMenus.VILLAGE_STORAGE.get(), id);
        this.storage = storage;
        this.context = context;
        this.tier = tier;
        this.maxTier = maxTier;
        this.tierUnlocked = tierUnlocked;
        this.canUnlock = canUnlock;
        this.depotMode = depotMode;
        this.village = village;
        this.owner = inventory.player;
        checkContainerSize(storage, VillageStorageData.SLOT_COUNT);
        storage.startOpen(inventory.player);
        for (int row = 0; row < VillageStorageData.ROWS; row++) {
            for (int column = 0; column < VillageStorageData.COLUMNS; column++) {
                int index = row * VillageStorageData.COLUMNS + column;
                addSlot(new StorageSlot(storage, index, 8 + column * 18, 22 + row * 18, tierUnlocked,
                        depotMode && DepotStorageView.isDepotSlot(index), depotMode));
            }
        }
        int inventoryY = 390;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9,
                        296 + column * 18, inventoryY + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 296 + column * 18, inventoryY + 58));
        }
    }

    public String storageName() { return context.name(); }
    public Component storageDisplayName() { return context.displayComponent(); }
    public VillageStorageData.Kind storageKind() { return context.kind(); }
    public int tier() { return tier; }
    public int maxTier() { return maxTier; }
    public boolean tierUnlocked() { return tierUnlocked; }
    public boolean canUnlock() { return canUnlock; }
    public boolean depotMode() { return depotMode; }
    public int unlockCost() { return VillageStorageData.unlockCost(tier); }

    @Override
    public boolean stillValid(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return true;
        return tierUnlocked
                ? VillageStorageData.get(serverPlayer.serverLevel()).canAccess(serverPlayer, context, tier)
                : VillageStorageData.isManager(serverPlayer, context);
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (!depotMode || slotId < 0 || slotId >= slots.size()) {
            super.clicked(slotId, button, type, player);
            return;
        }
        ServerPlayer server = player instanceof ServerPlayer serverPlayer ? serverPlayer : null;
        boolean storageSlot = slotId < VillageStorageData.SLOT_COUNT;
        if (storageSlot) {
            if (type != ClickType.PICKUP && type != ClickType.QUICK_MOVE) return;
            if (!getCarried().isEmpty()) {
                // anything dropped on the storage goes with a courier
                if (type == ClickType.PICKUP && server != null && put(server, getCarried())) setCarried(ItemStack.EMPTY);
                return;
            }
            if (DepotStorageView.isDepotSlot(slotId)) {
                if (server != null) take(server, slotId);
                return;
            }
            super.clicked(slotId, button, type, player); // the inbox gives directly
            return;
        }
        if (type == ClickType.QUICK_MOVE) {
            Slot slot = slots.get(slotId);
            if (server != null && slot.hasItem() && put(server, slot.getItem())) slot.set(ItemStack.EMPTY);
            return;
        }
        if (type == ClickType.PICKUP_ALL) return; // would pull from the storage slots
        super.clicked(slotId, button, type, player);
    }

    private boolean put(ServerPlayer player, ItemStack stack) {
        if (!CourierService.hasCouriers(player.getServer(), village)) {
            player.displayClientMessage(ModText.text("message.courier.none"), true);
            return false;
        }
        CourierService.get(player.getServer()).requestPut(player, village, context.key(), tier, stack);
        return true;
    }

    private void take(ServerPlayer player, int slotId) {
        if (!(storage instanceof DepotStorageView view)) return;
        VillageDepotBlockEntity chest = view.chest(slotId);
        ItemStack stack = storage.getItem(slotId);
        if (chest == null || stack.isEmpty()) return;
        if (!CourierService.hasCouriers(player.getServer(), village)) {
            player.displayClientMessage(ModText.text("message.courier.none"), true);
            return;
        }
        CourierService.get(player.getServer()).requestTake(player, village, context.key(), tier, chest.getBlockPos(),
                slotId % VillageDepotBlockEntity.SLOTS, stack.copy());
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (depotMode && owner instanceof ServerPlayer player && ticks++ % 20 == 0) CourierPackets.send(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (!tierUnlocked) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack source = slot.getItem();
        ItemStack copy = source.copy();
        if (index < VillageStorageData.SLOT_COUNT) {
            if (!moveItemStackTo(source, VillageStorageData.SLOT_COUNT, slots.size(), true)) return ItemStack.EMPTY;
        } else if (depotMode || !moveItemStackTo(source, 0, VillageStorageData.SLOT_COUNT, false)) {
            return ItemStack.EMPTY;
        }
        if (source.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (depotMode) storage.setChanged();
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        storage.stopOpen(player);
    }

    private static final class StorageSlot extends Slot {
        private final boolean enabled, readOnly, noPlace;
        private StorageSlot(Container container, int slot, int x, int y, boolean enabled, boolean readOnly, boolean noPlace) {
            super(container, slot, x, y);
            this.enabled = enabled;
            this.readOnly = readOnly;
            this.noPlace = noPlace;
        }
        @Override public boolean mayPlace(ItemStack stack) { return enabled && !noPlace && super.mayPlace(stack); }
        @Override public boolean mayPickup(Player player) { return enabled && !readOnly && super.mayPickup(player); }
        @Override public boolean isActive() { return enabled; }
    }
}
