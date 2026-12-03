package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A depot chest, or a group of up to 16 joined ones opened as one: 27 slots a chest, shown 54 (two chests) a
 * page, and a row of 9 filter slots shared by the group. Clicking a filter slot with an item marks that kind
 * (nothing is used up); with an empty hand it clears it. With no kinds marked the chests take anything.
 */
public final class VillageDepotMenu extends AbstractContainerMenu {
    public static final int PAGE_SLOTS = 54;
    private final List<VillageDepotBlockEntity> group;
    private final BlockPos pos;
    private final int tier;
    private final boolean manager;
    private final int chests;
    public final int filterStart, playerStart;
    private final Container filter;
    /** Client only: the page on screen. */
    private int page;

    public static VillageDepotMenu clientMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        int tier = buffer.readVarInt();
        boolean manager = buffer.readBoolean();
        int chests = Math.max(1, Math.min(VillageDepotBlock.GROUP_MAX, buffer.readVarInt()));
        return new VillageDepotMenu(id, inventory, List.of(), pos, tier, manager, chests,
                new SimpleContainer(chests * VillageDepotBlockEntity.SLOTS), new SimpleContainer(VillageDepotBlockEntity.FILTER_SLOTS));
    }

    static VillageDepotMenu serverMenu(int id, Inventory inventory, VillageDepotBlockEntity chest, boolean manager) {
        List<VillageDepotBlockEntity> group = VillageDepotBlock.group(chest.getLevel(), chest.getBlockPos(), VillageDepotBlock.GROUP_MAX);
        if (group.size() > VillageDepotBlock.GROUP_MAX) group = group.subList(0, VillageDepotBlock.GROUP_MAX);
        Container[] parts = group.stream().map(VillageDepotBlockEntity::items).toArray(Container[]::new);
        return new VillageDepotMenu(id, inventory, group, chest.getBlockPos(), chest.tier(), manager, group.size(),
                new GroupContainer(parts), group.get(0).filter());
    }

    private VillageDepotMenu(int id, Inventory inventory, List<VillageDepotBlockEntity> group, BlockPos pos, int tier, boolean manager,
                             int chests, Container items, Container filter) {
        super(ModMenus.VILLAGE_DEPOT.get(), id);
        this.group = group;
        this.pos = pos;
        this.tier = tier;
        this.manager = manager;
        this.chests = chests;
        this.filter = filter;
        int total = chests * VillageDepotBlockEntity.SLOTS;
        for (int i = 0; i < total; i++) {
            int local = i % PAGE_SLOTS, slotPage = i / PAGE_SLOTS;
            addSlot(new Slot(items, i, 8 + local % 9 * 18, 18 + local / 9 * 18) {
                @Override public boolean isActive() { return slotPage == page; }
            });
        }
        filterStart = slots.size();
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(filter, column, 8 + column * 18, 148) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public boolean mayPickup(Player player) { return false; }
            });
        }
        playerStart = slots.size();
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 176 + row * 18));
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 234));
    }

    public BlockPos pos() { return pos; }
    public int tier() { return tier; }
    public boolean manager() { return manager; }
    public int chests() { return chests; }
    public int page() { return page; }
    public int pages() { return (chests * VillageDepotBlockEntity.SLOTS + PAGE_SLOTS - 1) / PAGE_SLOTS; }
    public void setPage(int page) { this.page = Math.max(0, Math.min(pages() - 1, page)); }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (slotId >= filterStart && slotId < playerStart) {
            if (!manager) return; // only the village's managers set what the chests keep
            ItemStack carried = getCarried();
            ItemStack mark = carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1);
            slots.get(slotId).set(mark);
            // the whole group keeps the same kinds
            for (VillageDepotBlockEntity chest : group) chest.filter().setItem(slotId - filterStart, mark.copy());
            return;
        }
        super.clicked(slotId, button, type, player);
    }

    @Override
    public boolean stillValid(Player player) {
        for (VillageDepotBlockEntity chest : group) if (chest.isRemoved()) return false;
        return player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) < 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || index >= filterStart && index < playerStart) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < filterStart) {
            if (!moveItemStackTo(stack, playerStart, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, filterStart, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    /** Several chests' slots one after another. */
    static final class GroupContainer implements Container {
        private final Container[] parts;

        GroupContainer(Container[] parts) {
            this.parts = parts;
        }

        private Container part(int slot) { return parts[slot / VillageDepotBlockEntity.SLOTS]; }
        private int local(int slot) { return slot % VillageDepotBlockEntity.SLOTS; }

        @Override public int getContainerSize() { return parts.length * VillageDepotBlockEntity.SLOTS; }
        @Override public boolean isEmpty() {
            for (Container part : parts) if (!part.isEmpty()) return false;
            return true;
        }
        @Override public ItemStack getItem(int slot) { return part(slot).getItem(local(slot)); }
        @Override public ItemStack removeItem(int slot, int count) { return part(slot).removeItem(local(slot), count); }
        @Override public ItemStack removeItemNoUpdate(int slot) { return part(slot).removeItemNoUpdate(local(slot)); }
        @Override public void setItem(int slot, ItemStack stack) { part(slot).setItem(local(slot), stack); }
        @Override public void setChanged() { for (Container part : parts) part.setChanged(); }
        @Override public boolean stillValid(Player player) { return true; }
        @Override public void clearContent() { }
    }
}
