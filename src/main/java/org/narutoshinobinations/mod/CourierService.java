package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Couriers: shinobi on a village's courier zone carry goods between the depot chests and players. Taking from
 * the storage screen sends a courier to the chest and then to the player, wherever they are; putting in hands the
 * item to a courier who comes to collect it and carries it to a fitting chest (filtered first, then general,
 * else the storage inbox). Items on their way are saved here, so nothing is lost if the server stops. A player
 * may pick which courier does the job; a busy courier first finishes what it already has. Idle couriers move the
 * old storage inbox into the chests.
 */
public final class CourierService extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_couriers";

    public enum Kind { TAKE, PUT }

    static final class Request {
        final int id;
        final Kind kind;
        final String village;
        final String storageKey;
        final int tier;
        final UUID player;
        UUID courier;
        /** TAKE: the chest and slot to take from; PUT: unused. */
        BlockPos chest;
        int slot;
        /** TAKE: what and how many to take; PUT: the items handed over, held here until the courier collects them. */
        ItemStack items;
        /** PUT: collected from the player; TAKE: taken from the chest. */
        boolean carried;

        Request(int id, Kind kind, String village, String storageKey, int tier, UUID player, ItemStack items) {
            this.id = id;
            this.kind = kind;
            this.village = village;
            this.storageKey = storageKey;
            this.tier = tier;
            this.player = player;
            this.items = items;
        }
    }

    private final List<Request> requests = new ArrayList<>();
    private int nextId = 1;
    /** Which courier each player picked in the storage screen (not saved). */
    private static final Map<UUID, UUID> CHOSEN = new HashMap<>();

    public static CourierService get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(CourierService::load, CourierService::new, DATA_NAME);
    }

    static void choose(ServerPlayer player, UUID courier) {
        if (courier == null) CHOSEN.remove(player.getUUID());
        else CHOSEN.put(player.getUUID(), courier);
    }

    static UUID chosen(ServerPlayer player) {
        return CHOSEN.get(player.getUUID());
    }

    /** A take request from the storage screen: {@code count} of the stack in that chest slot. */
    void requestTake(ServerPlayer player, String village, String storageKey, int tier, BlockPos chest, int slot, ItemStack what) {
        Request request = new Request(nextId++, Kind.TAKE, village, storageKey, tier, player.getUUID(), what);
        request.chest = chest;
        request.slot = slot;
        request.courier = chosen(player);
        requests.add(request);
        setDirty();
        tellQueued(player, request);
    }

    /** A put request: the items are taken from the player now and kept safe until a courier collects them. */
    void requestPut(ServerPlayer player, String village, String storageKey, int tier, ItemStack items) {
        Request request = new Request(nextId++, Kind.PUT, village, storageKey, tier, player.getUUID(), items.copy());
        request.courier = chosen(player);
        requests.add(request);
        setDirty();
        tellQueued(player, request);
    }

    /** Jobs waiting for this courier (or for anyone, if null) in a village. */
    int queueLength(UUID courier, String village) {
        int count = 0;
        for (Request request : requests) {
            if (request.village.equals(village) && (courier == null || courier.equals(request.courier))) count++;
        }
        return count;
    }

    List<Request> requests(String village) {
        List<Request> result = new ArrayList<>();
        for (Request request : requests) if (request.village.equals(village)) result.add(request);
        return result;
    }

    /** Tests: drops a village's jobs. */
    void forgetVillage(String village) {
        if (requests.removeIf(request -> request.village.equals(village))) setDirty();
    }

    /** The next job for this courier: its own first, then one nobody picked. */
    private Request next(NarutoNpcEntity courier, String village) {
        for (Request request : requests) if (courier.getUUID().equals(request.courier) && request.village.equals(village)) return request;
        for (Request request : requests) {
            if (request.courier == null && request.village.equals(village)) {
                request.courier = courier.getUUID();
                setDirty();
                return request;
            }
        }
        return null;
    }

    /** A request whose courier is gone goes back to anyone (what it carried is kept in the request). */
    void release(UUID courier) {
        for (Request request : requests) {
            if (courier.equals(request.courier)) {
                request.courier = null;
                setDirty();
            }
        }
    }

    /** One tick of a courier's work. */
    static void tick(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state) {
        CourierService service = get(level.getServer());
        Request request = service.next(npc, zone.village);
        if (request == null) {
            state.status = "idle";
            if (!level.dimension().equals(zone.dimension)) {
                ServerLevel home = level.getServer().getLevel(zone.dimension);
                if (home != null) npc.changeDimension(home);
                return;
            }
            if (CourierHaul.tick(level, npc, zone, state)) return;
            moveInbox(level, npc, zone, state);
            return;
        }
        MinecraftServer server = level.getServer();
        ServerPlayer player = server.getPlayerList().getPlayer(request.player);
        // chests are in the zone's world: a courier still beside a player elsewhere goes home first
        boolean needsChest = request.kind == Kind.TAKE ? !request.carried : request.carried;
        if (needsChest && !level.dimension().equals(zone.dimension)) {
            ServerLevel home = server.getLevel(zone.dimension);
            if (home != null) npc.changeDimension(home);
            return;
        }
        if (request.kind == Kind.TAKE) {
            if (!request.carried) {
                state.status = "to_chest";
                if (!WorkerJobs.goTo(level, npc, request.chest, state)) return;
                if (level.getBlockEntity(request.chest) instanceof VillageDepotBlockEntity chest) {
                    ItemStack inSlot = chest.items().getItem(request.slot);
                    ItemStack taken = ItemStack.EMPTY;
                    if (ItemStack.isSameItemSameTags(inSlot, request.items)) {
                        taken = inSlot.split(Math.min(request.items.getCount(), inSlot.getCount()));
                        chest.items().setChanged();
                    }
                    if (taken.isEmpty()) {
                        // it was taken meanwhile: nothing to bring
                        service.finish(request);
                        return;
                    }
                    request.items = taken;
                    request.carried = true;
                    service.setDirty();
                    npc.swing(InteractionHand.MAIN_HAND, true);
                    state.cooldown = 10;
                } else {
                    service.finish(request);
                }
                return;
            }
            if (player == null) {
                state.status = "waiting_player";
                state.cooldown = 100;
                return;
            }
            state.status = "to_player";
            if (!reach(level, npc, player, state)) return;
            if (!player.getInventory().add(request.items)) player.drop(request.items, false);
            player.displayClientMessage(ModText.text("message.courier.delivered", npc.getDisplayName()), true);
            npc.swing(InteractionHand.MAIN_HAND, true);
            service.finish(request);
            state.cooldown = 10;
            return;
        }
        // PUT
        if (!request.carried) {
            if (player == null) {
                state.status = "waiting_player";
                state.cooldown = 100;
                return;
            }
            state.status = "to_player";
            if (!reach(level, npc, player, state)) return;
            request.carried = true;
            service.setDirty();
            npc.swing(InteractionHand.MAIN_HAND, true);
            state.cooldown = 10;
            return;
        }
        VillageDepotData depots = VillageDepotData.get(server);
        VillageDepotBlockEntity target = bestChest(server, depots, request.village, request.tier, request.items);
        if (target == null) {
            // no chest with room: the storage inbox keeps it
            VillageStorageData storage = VillageStorageData.get(level);
            VillageStorageData.Context context = VillageStorageData.contextByKey(level, request.storageKey);
            if (context == null || !storage.deposit(context, request.tier, List.of(request.items.copy()))) {
                state.status = "no_room";
                state.cooldown = 200;
                return;
            }
            service.finish(request);
            return;
        }
        state.status = "to_chest";
        if (!WorkerJobs.goTo(level, npc, target.getBlockPos(), state)) return;
        ItemStack rest = WorkerJobs.insert(target.items(), request.items.copy());
        if (rest.isEmpty()) {
            service.finish(request);
        } else {
            request.items = rest;
            service.setDirty();
        }
        npc.swing(InteractionHand.MAIN_HAND, true);
        state.cooldown = 10;
    }

    /** Reaches the player: walking if near, else a Shunshin to their side (any distance, same dimension or not). */
    private static boolean reach(ServerLevel level, NarutoNpcEntity npc, ServerPlayer player, WorkerJobs.State state) {
        if (player.level() != npc.level()) {
            npc.changeDimension(player.serverLevel());
            return false;
        }
        if (npc.distanceToSqr(player) > 48.0D * 48.0D) {
            WorkerJobs.flicker(level, npc, player.blockPosition());
            return false;
        }
        return WorkerJobs.goTo(level, npc, player.blockPosition(), state);
    }

    /** A chest of the tier with room for the item: a filtered one that wants it, else a general one. */
    static VillageDepotBlockEntity bestChest(MinecraftServer server, VillageDepotData depots, String village, int tier, ItemStack stack) {
        VillageDepotBlockEntity general = null;
        for (VillageDepotData.Depot depot : depots.depots(village, tier)) {
            VillageDepotBlockEntity chest = depots.chest(server, depot);
            if (chest == null || !hasRoom(chest, stack)) continue;
            if (!chest.isGeneral() && chest.accepts(stack)) return chest;
            if (chest.isGeneral() && general == null) general = chest;
        }
        return general;
    }

    static boolean hasRoom(VillageDepotBlockEntity chest, ItemStack stack) {
        for (int slot = 0; slot < chest.items().getContainerSize(); slot++) {
            ItemStack present = chest.items().getItem(slot);
            if (present.isEmpty() || ItemStack.isSameItemSameTags(present, stack) && present.getCount() < present.getMaxStackSize()) return true;
        }
        return false;
    }

    /** Idle: carries one stack from the old storage inbox into a chest that has room for it. */
    private static void moveInbox(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state) {
        if (npc.tickCount % 40 != 0) return;
        VillageStorageData storage = VillageStorageData.get(level);
        VillageDepotData depots = VillageDepotData.get(level.getServer());
        for (VillageDepotData.Depot depot : depots.depots(zone.village)) {
            VillageDepotBlockEntity chest = depots.chest(level.getServer(), depot);
            if (chest == null) continue;
            VillageStorageData.Context context = VillageStorageData.contextByKey(level, chest.storageKey());
            if (context == null) return;
            NonNullList<ItemStack> inbox = storage.inbox(context, depot.tier());
            for (int i = 0; i < inbox.size(); i++) {
                ItemStack stack = inbox.get(i);
                if (stack.isEmpty() || !hasRoom(chest, stack) || !chest.accepts(stack) && !chest.isGeneral()) continue;
                state.status = "sorting";
                if (!WorkerJobs.goTo(level, npc, depot.pos(), state)) return;
                inbox.set(i, WorkerJobs.insert(chest.items(), stack));
                storage.setDirty();
                npc.swing(InteractionHand.MAIN_HAND, true);
                state.cooldown = 20;
                return;
            }
        }
    }

    private void finish(Request request) {
        requests.remove(request);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("NextId", nextId);
        ListTag list = new ListTag();
        for (Request request : requests) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("Id", request.id);
            entry.putString("Kind", request.kind.name());
            entry.putString("Village", request.village);
            entry.putString("StorageKey", request.storageKey);
            entry.putInt("Tier", request.tier);
            entry.putUUID("Player", request.player);
            if (request.courier != null) entry.putUUID("Courier", request.courier);
            if (request.chest != null) entry.putLong("Chest", request.chest.asLong());
            entry.putInt("Slot", request.slot);
            entry.put("Items", request.items.save(new CompoundTag()));
            entry.putBoolean("Carried", request.carried);
            list.add(entry);
        }
        tag.put("Requests", list);
        return tag;
    }

    private static CourierService load(CompoundTag tag) {
        CourierService service = new CourierService();
        service.nextId = Math.max(1, tag.getInt("NextId"));
        for (Tag raw : tag.getList("Requests", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            Request request = new Request(entry.getInt("Id"), Kind.valueOf(entry.getString("Kind")), entry.getString("Village"),
                    entry.getString("StorageKey"), entry.getInt("Tier"), entry.getUUID("Player"), ItemStack.of(entry.getCompound("Items")));
            request.courier = entry.hasUUID("Courier") ? entry.getUUID("Courier") : null;
            request.chest = entry.contains("Chest") ? BlockPos.of(entry.getLong("Chest")) : null;
            request.slot = entry.getInt("Slot");
            request.carried = entry.getBoolean("Carried");
            service.requests.add(request);
        }
        return service;
    }

    /** Has the village any courier at work (a courier zone with someone on it)? */
    static boolean hasCouriers(MinecraftServer server, String village) {
        for (WorkZoneData.Zone zone : WorkZoneData.get(server).zonesOf(village)) {
            if (zone.job == WorkZoneData.Job.COURIER && !zone.workers.isEmpty()) return true;
        }
        return false;
    }

    /** "Queued" — or, when the picked courier already has work, "it will finish what it has first". */
    private void tellQueued(ServerPlayer player, Request request) {
        int queue = queueLength(request.courier, request.village);
        player.displayClientMessage(ModText.text(request.courier != null && queue > 1 ? "message.courier.busy" : "message.courier.queued", queue), true);
    }

    /** Couriers of a village that are loaded, for the storage screen's list. */
    static List<NarutoNpcEntity> couriers(MinecraftServer server, String village) {
        List<NarutoNpcEntity> result = new ArrayList<>();
        WorkZoneData zones = WorkZoneData.get(server);
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof NarutoNpcEntity npc && npc.isAlive() && npc.workZone() != 0) {
                    WorkZoneData.Zone zone = zones.zone(npc.workZone());
                    if (zone != null && zone.job == WorkZoneData.Job.COURIER && zone.village.equals(village)) result.add(npc);
                }
            }
        }
        return result;
    }
}
