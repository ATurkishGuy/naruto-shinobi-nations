package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/**
 * A free courier's own rounds between chests: it brings a zone what its job runs short of (seeds to the farm,
 * feed to the ranch) from the depot or another zone's chest, and takes what a zone's chest holds beyond its needs
 * to the depot.
 */
final class CourierHaul {
    private CourierHaul() {
    }

    record Need(Predicate<ItemStack> what, int low, int bring) { }

    /** What a zone's own chest should always hold. */
    static List<Need> needs(WorkZoneData.Zone zone) {
        List<Need> needs = new ArrayList<>();
        switch (zone.job) {
            case FARM -> {
                needs.add(new Need(stack -> WorkerJobs.sown(zone, stack), 8, 32));
                needs.add(new Need(WorkerJobs::isHoe, 1, 1));
            }
            case RANCH -> needs.add(new Need(WorkerJobs::isFeed, 16, 32));
            case FOREST -> {
                needs.add(new Need(WorkerJobs::isAxe, 1, 1));
                needs.add(new Need(stack -> stack.is(net.minecraft.tags.ItemTags.SAPLINGS), 4, 16));
            }
            case MINE -> {
                needs.add(new Need(WorkerJobs::isPickaxe, 1, 1));
                needs.add(new Need(WorkerJobs::isShovel, 1, 1));
                needs.add(new Need(WorkerJobs::isAxe, 1, 1));
                needs.add(new Need(stack -> stack.is(net.minecraft.world.item.Items.TORCH), 8, 32));
            }
            case CRAFT -> needs.add(new Need(CrafterJob::fuel, 4, 16));
            default -> { }
        }
        return needs;
    }

    private static Container container(ServerLevel level, BlockPos pos) {
        if (pos == null || !level.isLoaded(pos)) return null;
        var entity = level.getBlockEntity(pos);
        if (entity instanceof VillageDepotBlockEntity depot) return depot.items();
        return entity instanceof Container container ? container : null;
    }

    private static int count(Container container, Predicate<ItemStack> what) {
        int total = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (!stack.isEmpty() && what.test(stack)) total += stack.getCount();
        }
        return total;
    }

    /** One tick of hauling; true while the courier is busy with it. */
    static boolean tick(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone courierZone, WorkerJobs.State state) {
        SimpleContainer bag = npc.bag();
        if (state.haulTo != null && !bag.isEmpty()) {
            state.status = "hauling";
            if (!WorkerJobs.goTo(level, npc, state.haulTo, state)) return true;
            Container to = container(level, state.haulTo);
            for (int slot = 0; slot < bag.getContainerSize(); slot++) {
                ItemStack stack = bag.getItem(slot);
                if (stack.isEmpty() || to == null) continue;
                bag.setItem(slot, WorkerJobs.insert(to, stack));
            }
            state.haulTo = null;
            npc.swing(InteractionHand.MAIN_HAND, true);
            state.cooldown = 10;
            return true;
        }
        if (!bag.isEmpty()) {
            // left from an interrupted round: to the depot
            BlockPos depot = anyDepot(level, courierZone.village, bag.getItem(firstFull(bag)));
            if (depot == null) return false;
            state.haulTo = depot;
            return true;
        }
        if (state.haulFrom != null) {
            state.status = "hauling";
            if (!WorkerJobs.goTo(level, npc, state.haulFrom, state)) return true;
            Container from = container(level, state.haulFrom);
            int left = state.haulCount;
            for (int slot = 0; from != null && slot < from.getContainerSize() && left > 0; slot++) {
                ItemStack stack = from.getItem(slot);
                if (stack.isEmpty() || !state.haulWhat.test(stack)) continue;
                ItemStack taken = stack.split(Math.min(left, stack.getCount()));
                left -= taken.getCount();
                WorkerJobs.keep(npc, taken);
                from.setChanged();
            }
            state.haulFrom = null;
            npc.swing(InteractionHand.MAIN_HAND, true);
            state.cooldown = 10;
            return true;
        }
        if (npc.tickCount % 40 != 0) return false;
        return plan(level, courierZone.village, state);
    }

    private static int firstFull(SimpleContainer bag) {
        for (int slot = 0; slot < bag.getContainerSize(); slot++) if (!bag.getItem(slot).isEmpty()) return slot;
        return 0;
    }

    /** A depot chest of the village with room (filtered ones that want it first). */
    private static BlockPos anyDepot(ServerLevel level, String village, ItemStack stack) {
        VillageDepotData depots = VillageDepotData.get(level.getServer());
        BlockPos general = null;
        for (VillageDepotData.Depot depot : depots.depots(village)) {
            if (!depot.dimension().equals(level.dimension())) continue;
            VillageDepotBlockEntity chest = depots.chest(level.getServer(), depot);
            if (chest == null || !CourierService.hasRoom(chest, stack)) continue;
            if (!chest.isGeneral() && chest.accepts(stack)) return depot.pos();
            if (chest.isGeneral() && general == null) general = depot.pos();
        }
        return general;
    }

    /** Picks the next round: a zone short of something, else a zone chest holding more than it needs. */
    static boolean plan(ServerLevel level, String village, WorkerJobs.State state) {
        List<WorkZoneData.Zone> zones = WorkZoneData.get(level.getServer()).zonesOf(village);
        for (WorkZoneData.Zone zone : zones) {
            // the zone's own chest: the one it was given to work from (it then takes nothing from the depot), or its own
            BlockPos home = zone.outputChest != null ? zone.outputChest : zone.localChest;
            Container own = container(level, home);
            if (own == null || !zone.dimension.equals(level.dimension()) || level.getBlockEntity(home) instanceof VillageDepotBlockEntity) continue;
            for (Need need : needs(zone)) {
                if (count(own, need.what()) >= need.low()) continue;
                BlockPos source = source(level, village, zones, zone, need.what());
                if (source == null || source.equals(home)) continue;
                state.haulFrom = source;
                state.haulTo = home;
                state.haulWhat = need.what();
                state.haulCount = need.bring();
                return true;
            }
        }
        for (WorkZoneData.Zone zone : zones) {
            Container own = zone.outputChest == null ? container(level, zone.localChest) : null;
            if (own == null || !zone.dimension.equals(level.dimension())) continue;
            List<Need> needs = needs(zone);
            for (int slot = 0; slot < own.getContainerSize(); slot++) {
                ItemStack stack = own.getItem(slot);
                if (stack.isEmpty()) continue;
                boolean needed = false;
                for (Need need : needs) if (need.what().test(stack) && count(own, need.what()) <= need.bring() * 2) needed = true;
                // a stack of each kind stays in the zone's chest (the workers keep it there); only what is over goes
                ItemStack same = stack.copy();
                int over = count(own, other -> ItemStack.isSameItemSameTags(other, same)) - WorkerJobs.KEEP_OWN;
                if (needed || over <= 0) continue;
                BlockPos depot = anyDepot(level, village, stack);
                if (depot == null) return false;
                ItemStack kind = stack.copy();
                state.haulFrom = zone.localChest;
                state.haulTo = depot;
                state.haulWhat = other -> ItemStack.isSameItemSameTags(other, kind);
                state.haulCount = Math.min(over, stack.getCount());
                return true;
            }
        }
        return false;
    }

    /** Where to get it: a depot chest, else another zone's chest that holds more than it needs. */
    private static BlockPos source(ServerLevel level, String village, List<WorkZoneData.Zone> zones, WorkZoneData.Zone needing,
                                   Predicate<ItemStack> what) {
        VillageDepotData depots = VillageDepotData.get(level.getServer());
        for (VillageDepotData.Depot depot : depots.depots(village)) {
            if (!depot.dimension().equals(level.dimension())) continue;
            VillageDepotBlockEntity chest = depots.chest(level.getServer(), depot);
            if (chest != null && count(chest.items(), what) > 0) return depot.pos();
        }
        for (WorkZoneData.Zone zone : zones) {
            if (zone == needing || zone.localChest == null) continue;
            Container other = container(level, zone.localChest);
            if (other == null) continue;
            boolean ownNeed = false;
            for (Need need : needs(zone)) if (count(other, need.what()) > 0 && count(other, what) <= need.bring() && sameKind(need, what, other)) ownNeed = true;
            if (!ownNeed && count(other, what) > 0) return zone.localChest;
        }
        return null;
    }

    /** True if the other zone needs these very items itself (they match its own need). */
    private static boolean sameKind(Need need, Predicate<ItemStack> what, Container other) {
        for (int slot = 0; slot < other.getContainerSize(); slot++) {
            ItemStack stack = other.getItem(slot);
            if (!stack.isEmpty() && what.test(stack) && need.what().test(stack)) return true;
        }
        return false;
    }
}
