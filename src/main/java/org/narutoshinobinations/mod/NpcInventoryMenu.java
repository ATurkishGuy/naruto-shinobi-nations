package org.narutoshinobinations.mod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A shinobi's things, opened by their owner (Shift + right click): armour (head to feet), main and off hand, and
 * an 18-slot bag. Anything the owner puts on them is always dropped when they die.
 */
public final class NpcInventoryMenu extends AbstractContainerMenu {
    /** Gear slots in order: head, chest, legs, feet, main hand, off hand. */
    static final EquipmentSlot[] GEAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
    public static final int GEAR_SLOTS = GEAR.length, BAG_SLOTS = NarutoNpcEntity.BAG_SIZE;
    private final NarutoNpcEntity npc;
    private final int npcId;
    /** Client: may this player set its job; its job, zone and what it is doing now. */
    private boolean canDirect, canCommand, following, workerKind, owned, manager;
    /** Its things can be looked at but not taken or changed (user, 3 Dec: only the Kage, those the Kage allows, or one's hired men). */
    private boolean locked;
    private String job = "", zoneName = "", status = "";
    private int food = 20;
    private boolean tired;

    /** It missed a night's sleep: damage, speed and healing at 75%. */
    public boolean tired() { return tired; }

    /** Its hunger, 0-20 like a player's. */
    public int food() { return food; }

    public static NpcInventoryMenu clientMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        NpcInventoryMenu menu = new NpcInventoryMenu(id, inventory, null, buffer.readVarInt(),
                new SimpleContainer(GEAR_SLOTS), new SimpleContainer(BAG_SLOTS));
        menu.canDirect = buffer.readBoolean();
        menu.job = buffer.readUtf(16);
        menu.zoneName = buffer.readUtf(64);
        menu.status = buffer.readUtf(32);
        menu.canCommand = buffer.readBoolean();
        menu.following = buffer.readBoolean();
        menu.workerKind = buffer.readBoolean();
        menu.owned = buffer.readBoolean();
        menu.manager = buffer.readBoolean();
        menu.locked = buffer.readBoolean();
        return menu;
    }

    static NpcInventoryMenu serverMenu(int id, Inventory inventory, NarutoNpcEntity npc, boolean locked) {
        NpcInventoryMenu menu = new NpcInventoryMenu(id, inventory, npc, npc.getId(), new Gear(npc), npc.bag());
        menu.locked = locked;
        return menu;
    }

    /**
     * May this player take or give a shinobi's things: the Kage and those the Kage allows (their village's shinobi), or
     * one's own hired men. Outranking one, or having it follow, lets the player order it, never strip it.
     */
    static boolean mayTakeItems(net.minecraft.server.level.ServerPlayer player, NarutoNpcEntity npc) {
        return WorkZones.canOpenGear(player, npc) || npc.isOwnedBy(player) && ShinobiHire.isHired(npc);
    }

    /** Opens it for a player: the NPC's things, and its job panel. */
    static void open(net.minecraft.server.level.ServerPlayer player, NarutoNpcEntity npc) {
        WorkZoneData.Zone zone = npc.workZone() == 0 ? null : WorkZoneData.get(player.getServer()).zone(npc.workZone());
        boolean direct = WorkZones.canDirect(player, npc);
        boolean locked = !mayTakeItems(player, npc);
        net.minecraftforge.network.NetworkHooks.openScreen(player, new net.minecraft.world.SimpleMenuProvider(
                (id, inventory, opener) -> serverMenu(id, inventory, npc, locked), npc.getDisplayName()), buffer -> {
            buffer.writeVarInt(npc.getId());
            buffer.writeBoolean(direct);
            buffer.writeUtf(zone == null ? "" : zone.job.key(), 16);
            buffer.writeUtf(zone == null ? "" : zone.name, 64);
            buffer.writeUtf(zone == null ? "" : npc.workState().status, 32);
            buffer.writeBoolean(MissionManager.canCommand(player, npc));
            buffer.writeBoolean(npc.isOwnedBy(player) && npc.getShinobiOrder() == NarutoNpcEntity.ShinobiOrder.FOLLOW);
            buffer.writeBoolean(npc.villageWorker());
            buffer.writeBoolean(npc.isOwnedBy(player));
            buffer.writeBoolean(WorkZones.canManageWork(player));
            buffer.writeBoolean(locked);
        });
    }

    public boolean canCommand() { return canCommand; }
    public boolean following() { return following; }
    public boolean workerKind() { return workerKind; }
    public boolean owned() { return owned; }
    public boolean manager() { return manager; }
    public boolean locked() { return locked; }

    /** The role panel: 0 shinobi (follows its commander's orders), 1 worker (set a job on the left), 2 let go. */
    public record RolePacket(int npcId, int role) {
        public static void encode(RolePacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.npcId);
            buffer.writeVarInt(packet.role);
        }

        public static RolePacket decode(FriendlyByteBuf buffer) {
            return new RolePacket(buffer.readVarInt(), buffer.readVarInt());
        }

        public static void handle(RolePacket packet, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                net.minecraft.server.level.ServerPlayer player = context.get().getSender();
                if (player == null || !(player.level().getEntity(packet.npcId) instanceof NarutoNpcEntity npc)
                        || !npc.isAlive() || npc.distanceToSqr(player) > 64.0D) return;
                boolean command = MissionManager.canCommand(player, npc);
                boolean direct = WorkZones.canDirect(player, npc) && WorkZones.canManageWork(player);
                if (!command && !direct) return;
                switch (packet.role) {
                    case 0 -> {
                        // hired workers never fight; a local worker leaves the village's work only by its managers
                        if (npc.isWorker() || !command || npc.villageWorker() && !direct) return;
                        WorkZones.leave(npc);
                        npc.setWorkZone(0);
                        npc.leaveVillageWork();
                        SquadManager.recruit(player, npc, true);
                    }
                    case 1 -> {
                        // only the Kage and those the Kage allows make local workers; it waits for a job (left panel)
                        if (!direct && !(WorkZones.canManageWork(player) && command)) return;
                        npc.makeVillageWorker(ShinobiWorkforceData.villageKey(player));
                    }
                    case 2 -> {
                        if (!npc.isOwnedBy(player) || npc.isWorker()) return;
                        WorkZones.leave(npc);
                        npc.setWorkZone(0);
                        SquadManager.release(player, npc, true);
                    }
                    default -> { return; }
                }
                open(player, npc);
            });
            context.get().setPacketHandled(true);
        }
    }

    public boolean canDirect() { return canDirect; }
    public String job() { return job; }
    public String zoneName() { return zoneName; }
    public String status() { return status; }

    /** The job panel: put this NPC to a job (the village zone of that job with most room), or take it off work. */
    public record JobPacket(int npcId, int job) {
        public static void encode(JobPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.npcId);
            buffer.writeVarInt(packet.job + 1);
        }

        public static JobPacket decode(FriendlyByteBuf buffer) {
            return new JobPacket(buffer.readVarInt(), buffer.readVarInt() - 1);
        }

        public static void handle(JobPacket packet, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                net.minecraft.server.level.ServerPlayer player = context.get().getSender();
                if (player == null || !(player.level().getEntity(packet.npcId) instanceof NarutoNpcEntity npc)
                        || !npc.isAlive() || npc.distanceToSqr(player) > 64.0D || !WorkZones.canDirect(player, npc)) return;
                String village = ShinobiWorkforceData.villageKey(player);
                WorkZoneData data = WorkZoneData.get(player.getServer());
                if (packet.job < 0) {
                    WorkZones.leave(npc);
                    npc.setWorkZone(0);
                } else {
                    WorkZoneData.Job job = WorkZoneData.Job.values()[Math.min(packet.job, WorkZoneData.Job.values().length - 1)];
                    WorkZoneData.Zone best = null;
                    for (WorkZoneData.Zone zone : data.zonesOf(village)) {
                        if (zone.job != job || zone.workers.size() >= zone.maxWorkers && !zone.workers.contains(npc.getUUID())) continue;
                        if (best == null || zone.workers.size() < best.workers.size()) best = zone;
                    }
                    if (best == null) {
                        player.displayClientMessage(ModText.text("message.npc_job.no_zone", ModText.text("work.job." + job.key())), true);
                        return;
                    }
                    npc.makeVillageWorker(village);
                    WorkZones.leave(npc);
                    npc.setWorkZone(best.id);
                    best.workers.add(npc.getUUID());
                    data.changed();
                    player.displayClientMessage(ModText.text("message.npc_job.set", npc.getDisplayName(), best.name), true);
                }
                open(player, npc);
            });
            context.get().setPacketHandled(true);
        }
    }

    private NpcInventoryMenu(int id, Inventory inventory, NarutoNpcEntity npc, int npcId, Container gear, Container bag) {
        super(ModMenus.NPC_INVENTORY.get(), id);
        this.npc = npc;
        this.npcId = npcId;
        // its hunger (kept on the server only), sent on while the screen is open
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return npc == null ? food : npc.food();
            }

            @Override
            public void set(int value) {
                food = value;
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {   // sleepless or not
            @Override
            public int get() {
                return npc == null ? (tired ? 1 : 0) : npc.tired() ? 1 : 0;
            }

            @Override
            public void set(int value) {
                tired = value == 1;
            }
        });
        for (int i = 0; i < 4; i++) {
            EquipmentSlot slot = GEAR[i];
            addSlot(new NpcSlot(gear, i, 8, 18 + i * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return super.mayPlace(stack) && Mob.getEquipmentSlotForItem(stack) == slot;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addSlot(new NpcSlot(gear, 4, 30, 18));
        addSlot(new NpcSlot(gear, 5, 30, 36));
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new NpcSlot(bag, row * 9 + column, 8 + column * 18, 96 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 140 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 198));
    }

    public int npcId() {
        return npcId;
    }

    /** One of the NPC's own slots: closed when the menu is locked. */
    private class NpcSlot extends Slot {
        NpcSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !locked;
        }

        @Override
        public boolean mayPickup(Player player) {
            return !locked;
        }
    }

    @Override
    public boolean stillValid(Player player) {
        // who may open it was checked when it opened (rank, owner or work manager): checking a narrower rule
        // here closed it at once for shinobi the player outranks but does not command
        return npc == null || npc.isAlive() && npc.distanceToSqr(player) < 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int npcSlots = GEAR_SLOTS + BAG_SLOTS;
        if (index < npcSlots) {
            if (!moveItemStackTo(stack, npcSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // armour goes on first, the rest into the bag
            if (!moveItemStackTo(stack, 0, 4, false) && !moveItemStackTo(stack, GEAR_SLOTS, npcSlots, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return stack.getCount() == original.getCount() ? ItemStack.EMPTY : original;
    }

    /** The NPC's worn and held items as a container; whatever the owner sets here always drops on death. */
    private record Gear(NarutoNpcEntity npc) implements Container {
        @Override public int getContainerSize() { return GEAR_SLOTS; }
        @Override public boolean isEmpty() {
            for (EquipmentSlot slot : GEAR) if (!npc.getItemBySlot(slot).isEmpty()) return false;
            return true;
        }
        @Override public ItemStack getItem(int index) { return npc.getItemBySlot(GEAR[index]); }
        @Override public ItemStack removeItem(int index, int count) {
            ItemStack taken = npc.getItemBySlot(GEAR[index]).split(count);
            setChanged();
            return taken;
        }
        @Override public ItemStack removeItemNoUpdate(int index) {
            ItemStack taken = npc.getItemBySlot(GEAR[index]);
            npc.setItemSlot(GEAR[index], ItemStack.EMPTY);
            return taken;
        }
        @Override public void setItem(int index, ItemStack stack) {
            npc.setItemSlot(GEAR[index], stack);
            npc.setDropChance(GEAR[index], 2.0F);
        }
        @Override public void setChanged() { }
        @Override public boolean stillValid(Player player) { return npc.isAlive(); }
        @Override public void clearContent() { }
    }
}
