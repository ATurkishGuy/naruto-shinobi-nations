package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One village depot chest: 27 slots, a tier (who may open it, and whose 29-chest allowance it uses) and an
 * optional filter of up to 9 kinds of item. Without a filter it is a general chest that takes anything.
 */
public final class VillageDepotBlockEntity extends BlockEntity {
    public static final int SLOTS = 27, FILTER_SLOTS = 9;
    private final SimpleContainer items = new SimpleContainer(SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            VillageDepotBlockEntity.this.setChanged();
        }
    };
    private final SimpleContainer filter = new SimpleContainer(FILTER_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            VillageDepotBlockEntity.this.setChanged();
        }
    };
    /** The land key of the village it belongs to (see {@link DiplomacyVillageRef#key()}). */
    private String village = "";
    /** The village storage key used for access tiers (see {@link VillageStorageData.Context#key()}). */
    private String storageKey = "";
    private int tier = 1;

    public VillageDepotBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VILLAGE_DEPOT.get(), pos, state);
    }

    public SimpleContainer items() { return items; }
    public SimpleContainer filter() { return filter; }
    public String village() { return village; }
    public String storageKey() { return storageKey; }
    public int tier() { return tier; }

    void bind(String village, String storageKey, int tier) {
        this.village = village;
        this.storageKey = storageKey;
        this.tier = tier;
        setChanged();
    }

    void setTier(int tier) {
        this.tier = tier;
        setChanged();
    }

    public boolean isGeneral() {
        return filter.isEmpty();
    }

    /** True if this chest is meant to hold this item: a general chest takes all, a filtered one only its kinds. */
    public boolean accepts(ItemStack stack) {
        if (isGeneral()) return true;
        Item item = stack.getItem();
        for (int i = 0; i < FILTER_SLOTS; i++) if (filter.getItem(i).is(item)) return true;
        return false;
    }

    public Component displayName() {
        return ModText.text("block.village_depot.title", tier);
    }

    /** Keeps each stack in its own slot (SimpleContainer's own tags pack them to the front). */
    static net.minecraft.nbt.ListTag saveSlots(net.minecraft.world.Container container) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) continue;
            CompoundTag entry = stack.save(new CompoundTag());
            entry.putByte("Slot", (byte) slot);
            list.add(entry);
        }
        return list;
    }

    static void loadSlots(net.minecraft.world.Container container, net.minecraft.nbt.ListTag list) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) container.setItem(slot, ItemStack.EMPTY);
        for (Tag raw : list) {
            CompoundTag entry = (CompoundTag) raw;
            int slot = entry.getByte("Slot") & 255;
            if (slot < container.getContainerSize()) container.setItem(slot, ItemStack.of(entry));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", saveSlots(items));
        tag.put("Filter", saveSlots(filter));
        tag.putString("Village", village);
        tag.putString("StorageKey", storageKey);
        tag.putInt("Tier", tier);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        loadSlots(items, tag.getList("Items", Tag.TAG_COMPOUND));
        loadSlots(filter, tag.getList("Filter", Tag.TAG_COMPOUND));
        village = tag.getString("Village");
        storageKey = tag.getString("StorageKey");
        tier = Math.max(1, tag.getInt("Tier"));
    }
}
