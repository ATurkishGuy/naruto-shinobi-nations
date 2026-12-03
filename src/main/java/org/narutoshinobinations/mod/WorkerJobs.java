package org.narutoshinobinations.mod;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/**
 * What a shinobi sent to a work zone does each tick: walks to the next piece of work and does it with the right
 * tool from its bag or hands (tools wear), carries goods to the zone's chest or the village depot when its bag
 * fills, and fetches what it lacks (seeds, saplings, food, tools, blocks) from there. Stuck for a few seconds, it
 * flickers (Shunshin) next to the spot, as allowed for places it cannot walk to.
 */
public final class WorkerJobs {
    static final double REACH = 4.5D;
    /** How close a shinobi stands to a chest to put in or take out: beside it. */
    static final double STORE_REACH = 2.6D;
    private static final int SCAN_PER_TICK = 48;

    /** Per-NPC working memory; not saved (a reloaded worker just looks again). */
    static final class State {
        BlockPos target;
        int cooldown;
        int stuckTicks;
        double lastDistance = Double.MAX_VALUE;
        int scanIndex;
        int layer = Integer.MIN_VALUE;
        final ArrayDeque<BlockPos> found = new ArrayDeque<>();
        boolean delivering;
        long nextComplaint;
        long lastFetch;
        String status = "idle";
        /** Gatherer: where it is heading out in the wild, and since when it is away. */
        BlockPos roamTarget;
        long tripStart;
        /** Courier hauling between chests: where from, where to, what. */
        BlockPos haulFrom, haulTo;
        Predicate<ItemStack> haulWhat;
        int haulCount;
        /** Farm: the composter found in the zone, and when to look again. */
        BlockPos composter;
        long composterCheck;
        /** When to look again for something to build in the zone. */
        long layoutCheck;
        /** Repair: a block this round could not be put back for want of material. */
        boolean repairMissing;
        /** Repair: the village repair zone it is helping in now (0: its own). */
        int repairZone;
        /** The store it last went to fetch from (for the self-test's report). */
        BlockPos fetchFrom;
        /** Repair: the village's repair pieces already gone over this round. */
        final Set<Integer> repairSeen = new HashSet<>();
        boolean roundMissing;
        /** Ranch: whether it was fenced all round when last counted, and when. */
        boolean fenced;
        long fencedAt = Long.MIN_VALUE / 2;
        /** Ranch: items on the ground it could not get to (let be), and how long it has tried for the one now. */
        final Set<java.util.UUID> lootSkip = new HashSet<>();
        int lootTries;
        /** Crafter: when it next puts its chests in order. */
        long tidyAt;
        /** Repair: blocks of this piece passed over this round for want of material. */
        final Set<Long> repairSkip = new HashSet<>();
        /** Gatherer: how far its spot was at the last look (squared). */
        double roamLeft = Double.MAX_VALUE;
        /** Since when it has carried goods (0: none). */
        long goodsSince;
        /** Forest: the logs of the tree being cut, one by one (bottom first), how far into the current one, its base and kind. */
        final ArrayDeque<BlockPos> tree = new ArrayDeque<>();
        int chop;
        BlockPos treeBase;
        net.minecraft.world.item.Item treeKind;
        /** Forest: where trees were felled and a sapling is still owed. */
        final List<Stump> stumps = new ArrayList<>();
        /** Gatherer: a wild spot being checked in the chunk store (only land that was already made is used). */
        java.util.concurrent.CompletableFuture<Boolean> spotCheck;
        BlockPos spotColumn;
        /** Gatherer: where the next spot is looked for (null: from home). */
        BlockPos spotFrom;
        int spotTries;
        /** Ranch: its herd, counted every five seconds (the whole zone was searched every tick while it walked). */
        List<Animal> herd;
        long herdAt;
    }

    private WorkerJobs() {
    }

    /** One tick of work; returns false when the zone is gone (the NPC is then freed from it). */
    static boolean tick(NarutoNpcEntity npc, WorkZoneData.Zone zone) {
        if (!(npc.level() instanceof ServerLevel level)) return true;
        State state = npc.workState();
        if (state.cooldown > 0) {
            state.cooldown--;
            return true;
        }
        // couriers go to players in any world; other jobs work only in their zone's world
        if (zone.job == WorkZoneData.Job.COURIER) {
            CourierService.tick(level, npc, zone, state);
            return true;
        }
        if (zone.job == WorkZoneData.Job.GATHER) {
            GathererJob.tick(level, npc, zone, state);
            return true;
        }
        if (!level.dimension().equals(zone.dimension)) return true;
        // goods are taken to the chest when the bag is full, and also when there is nothing to do for a minute
        // (a part-full bag used to be carried about for good: a farmer with 63 carrots, nothing in the chest)
        long now = level.getGameTime();
        if (!hasGoods(npc, zone.job)) state.goodsSince = 0;
        else if (state.goodsSince == 0) state.goodsSince = now;
        if (!state.delivering && zone.job != WorkZoneData.Job.REPAIR && state.found.isEmpty() && state.tree.isEmpty()
                && state.goodsSince != 0 && now - state.goodsSince > 1200) state.delivering = true;
        if (state.delivering || bagFull(npc)) {
            state.delivering = true;
            state.status = "delivering";
            if (deliver(level, npc, zone, state)) {
                state.delivering = false;
                state.goodsSince = 0;
            }
            return true;
        }
        // away from its zone with nothing to fetch or hand in: back to it first (with nothing to do there yet, workers
        // stood wherever they were, out of sight of their zone, for good). Far off, a shinobi flickers there.
        if (zone.job != WorkZoneData.Job.REPAIR && !state.status.equals("fetching") && !state.status.equals("buying") && awayFrom(npc, zone, 16)) {
            BoundingBox b = zone.bounds(0, 0);
            BlockPos middle = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    new BlockPos((b.minX() + b.maxX()) / 2, 0, (b.minZ() + b.maxZ()) / 2));
            state.status = "on_the_way";
            goTo(level, npc, middle, state, 4.0D, 64.0D);
            return true;
        }
        switch (zone.job) {
            case FARM -> farm(level, npc, zone, state);
            case FOREST -> forest(level, npc, zone, state);
            case MINE -> mine(level, npc, zone, state);
            case RANCH -> ranch(level, npc, zone, state);
            case REPAIR -> RepairJob.work(level, npc, zone, state);
            case CRAFT -> CrafterJob.tick(level, npc, zone, state);
            default -> { }
        }
        return true;
    }

    // ---------------------------------------------------------------- movement

    /** Walks toward a block; true once within reach. Stuck too long, it flickers beside the spot. */
    static boolean goTo(ServerLevel level, NarutoNpcEntity npc, BlockPos pos, State state) {
        return goTo(level, npc, pos, state, REACH, 64.0D);
    }

    /**
     * To a store (a depot or chest) on foot: right up to it, however far it is in the loaded world. Only a shinobi
     * that makes no headway for five seconds flickers there.
     */
    static boolean goToStore(ServerLevel level, NarutoNpcEntity npc, BlockPos pos, State state) {
        return goTo(level, npc, pos, state, STORE_REACH, 192.0D);
    }

    static boolean goTo(ServerLevel level, NarutoNpcEntity npc, BlockPos pos, State state, double reach, double walkRange) {
        npc.noteGoal(pos);
        double distance = npc.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        if (distance <= reach * reach) {
            npc.getNavigation().stop();
            npc.getLookControl().setLookAt(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
            state.stuckTicks = 0;
            state.lastDistance = Double.MAX_VALUE;
            return true;
        }
        if (distance > walkRange * walkRange) {
            flicker(level, npc, pos);
            return false;
        }
        if (npc.getNavigation().isDone() || npc.tickCount % 20 == 0) npc.getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 1.0D);
        if (distance < state.lastDistance - 0.25D) {
            state.lastDistance = distance;
            state.stuckTicks = 0;
        } else if (++state.stuckTicks > 100) {
            flicker(level, npc, pos);
            state.stuckTicks = 0;
            state.lastDistance = Double.MAX_VALUE;
        }
        return false;
    }

    /** Shunshin: a puff of smoke and the NPC stands on free ground next to the spot. */
    static void flicker(ServerLevel level, NarutoNpcEntity npc, BlockPos pos) {
        BlockPos stand = standingSpot(level, pos);
        level.sendParticles(ParticleTypes.CLOUD, npc.getX(), npc.getY() + 1.0D, npc.getZ(), 12, 0.3D, 0.6D, 0.3D, 0.02D);
        npc.getNavigation().stop();
        npc.teleportTo(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D);
        level.sendParticles(ParticleTypes.CLOUD, npc.getX(), npc.getY() + 1.0D, npc.getZ(), 12, 0.3D, 0.6D, 0.3D, 0.02D);
        level.playSound(null, npc.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.NEUTRAL, 0.35F, 1.8F);
    }

    /** Two free blocks over solid ground near a spot (the spot itself, its sides, or the surface above). */
    static BlockPos standingSpot(ServerLevel level, BlockPos pos) {
        for (BlockPos candidate : List.of(pos.above(), pos.north(), pos.south(), pos.east(), pos.west(),
                pos.north().above(), pos.south().above(), pos.east().above(), pos.west().above())) {
            if (level.getBlockState(candidate).getCollisionShape(level, candidate).isEmpty()
                    && level.getBlockState(candidate.above()).getCollisionShape(level, candidate.above()).isEmpty()
                    && !level.getBlockState(candidate.below()).getCollisionShape(level, candidate.below()).isEmpty()) {
                return candidate;
            }
        }
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
    }

    // ---------------------------------------------------------------- bag, tools, depot

    static boolean bagFull(NarutoNpcEntity npc) {
        SimpleContainer bag = npc.bag();
        int used = 0;
        for (int i = 0; i < bag.getContainerSize(); i++) if (!bag.getItem(i).isEmpty()) used++;
        return used >= bag.getContainerSize() - 1;
    }

    /** Gives an item to the bag; whatever does not fit falls at the NPC's feet. */
    static void keep(NarutoNpcEntity npc, ItemStack stack) {
        ItemStack rest = npc.bag().addItem(stack);
        if (!rest.isEmpty()) npc.spawnAtLocation(rest);
    }

    /** Takes one matching item out of the bag (or the off hand); empty if there is none. */
    static ItemStack takeOne(NarutoNpcEntity npc, Predicate<ItemStack> wanted) {
        SimpleContainer bag = npc.bag();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            if (!stack.isEmpty() && wanted.test(stack)) {
                ItemStack one = stack.split(1);
                bag.setChanged();
                return one;
            }
        }
        ItemStack off = npc.getOffhandItem();
        if (!off.isEmpty() && wanted.test(off)) return off.split(1);
        return ItemStack.EMPTY;
    }

    static boolean has(NarutoNpcEntity npc, Predicate<ItemStack> wanted) {
        if (wanted.test(npc.getMainHandItem()) || wanted.test(npc.getOffhandItem())) return true;
        SimpleContainer bag = npc.bag();
        for (int i = 0; i < bag.getContainerSize(); i++) if (wanted.test(bag.getItem(i))) return true;
        return false;
    }

    /** Puts the first matching tool in the main hand (the old main-hand item goes to the bag). */
    static boolean equip(NarutoNpcEntity npc, Predicate<ItemStack> tool) {
        if (tool.test(npc.getMainHandItem())) return true;
        SimpleContainer bag = npc.bag();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            if (!stack.isEmpty() && tool.test(stack)) {
                ItemStack previous = npc.getMainHandItem();
                npc.setItemSlot(EquipmentSlot.MAINHAND, stack);
                npc.setDropChance(EquipmentSlot.MAINHAND, 2.0F);
                bag.setItem(i, previous);
                return true;
            }
        }
        return false;
    }

    /** One use of the held tool: it wears, and breaks like a player's. */
    static void wearTool(NarutoNpcEntity npc) {
        ItemStack tool = npc.getMainHandItem();
        if (tool.isDamageableItem()) tool.hurtAndBreak(1, npc, owner -> owner.broadcastBreakEvent(EquipmentSlot.MAINHAND));
    }

    static boolean isPickaxe(ItemStack stack) { return stack.getItem() instanceof PickaxeItem; }
    static boolean isAxe(ItemStack stack) { return stack.getItem() instanceof AxeItem; }
    static boolean isHoe(ItemStack stack) { return stack.getItem() instanceof HoeItem; }
    static boolean isShears(ItemStack stack) { return stack.getItem() instanceof ShearsItem; }
    static boolean isShovel(ItemStack stack) { return stack.getItem() instanceof net.minecraft.world.item.ShovelItem; }

    /** How many matching items it carries (hands and bag). */
    static int count(NarutoNpcEntity npc, Predicate<ItemStack> wanted) {
        int total = 0;
        if (wanted.test(npc.getMainHandItem())) total += npc.getMainHandItem().getCount();
        if (wanted.test(npc.getOffhandItem())) total += npc.getOffhandItem().getCount();
        SimpleContainer bag = npc.bag();
        for (int i = 0; i < bag.getContainerSize(); i++) if (wanted.test(bag.getItem(i))) total += bag.getItem(i).getCount();
        return total;
    }

    /** The containers goods go to and come from: the zone's chest, else every depot chest of its village. */
    private static final java.util.Map<Integer, List<BlockPos>> ZONE_CHESTS = new java.util.HashMap<>();
    private static final java.util.Map<Integer, Long> ZONE_CHESTS_TIME = new java.util.HashMap<>();

    /** The chests and barrels standing inside a zone, whoever put them there (looked up again every five seconds). */
    static List<BlockPos> zoneChests(ServerLevel level, WorkZoneData.Zone zone) {
        long now = level.getGameTime();
        Long last = ZONE_CHESTS_TIME.get(zone.id);
        if (last != null && now - last < 100 && now >= last) return ZONE_CHESTS.getOrDefault(zone.id, List.of());
        List<BlockPos> found = new ArrayList<>();
        for (long chunk : zone.box != null ? WorkZones.chunksOf(zone.box) : zone.chunks) {
            int cx = net.minecraft.world.level.ChunkPos.getX(chunk), cz = net.minecraft.world.level.ChunkPos.getZ(chunk);
            if (!level.hasChunk(cx, cz)) continue;
            for (BlockEntity entity : level.getChunk(cx, cz).getBlockEntities().values()) {
                if ((entity instanceof net.minecraft.world.level.block.entity.ChestBlockEntity || entity instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity)
                        && zone.contains(entity.getBlockPos()) && found.size() < 16) found.add(entity.getBlockPos().immutable());
            }
        }
        ZONE_CHESTS.put(zone.id, found);
        ZONE_CHESTS_TIME.put(zone.id, now);
        return found;
    }

    private static void addZoneChests(ServerLevel level, WorkZoneData.Zone zone, List<Container> result, List<BlockPos> where) {
        for (BlockPos pos : zoneChests(level, zone)) {
            if (!where.contains(pos) && level.isLoaded(pos) && level.getBlockEntity(pos) instanceof Container chest) {
                result.add(chest);
                where.add(pos);
            }
        }
    }

    static List<Container> stores(ServerLevel level, WorkZoneData.Zone zone, List<BlockPos> where) {
        List<Container> result = new ArrayList<>();
        if (zone.outputChest != null) {
            BlockEntity entity = level.isLoaded(zone.outputChest) ? level.getBlockEntity(zone.outputChest) : null;
            if (entity instanceof VillageDepotBlockEntity depot) {
                result.add(depot.items());
                where.add(zone.outputChest);
            } else if (entity instanceof Container container) {
                result.add(container);
                where.add(zone.outputChest);
            }
            addZoneChests(level, zone, result, where);
            return result;
        }
        if (zone.localChest != null && level.isLoaded(zone.localChest) && level.getBlockEntity(zone.localChest) instanceof Container own) {
            result.add(own);
            where.add(zone.localChest);
        }
        addZoneChests(level, zone, result, where);
        VillageDepotData depots = VillageDepotData.get(level.getServer());
        for (VillageDepotData.Depot depot : depots.depots(zone.village)) {
            if (!depot.dimension().equals(level.dimension())) continue;
            VillageDepotBlockEntity chest = depots.chest(level.getServer(), depot);
            if (chest != null) {
                result.add(chest.items());
                where.add(depot.pos());
            }
        }
        return result;
    }

    /** Goods leave the bag for the store; what the job still needs stays. True when the bag is empty of goods. */
    /** Something in the bag that the job does not keep for itself (tools, seeds...). */
    static boolean hasGoods(NarutoNpcEntity npc, WorkZoneData.Job job) {
        SimpleContainer bag = npc.bag();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            // its own food stays with it (a farm's or ranch's food is its harvest, though)
            if (!stack.isEmpty() && !keepsFor(job, stack) && (!stack.isEdible() || job == WorkZoneData.Job.FARM || job == WorkZoneData.Job.RANCH)) return true;
        }
        return false;
    }

    /** How much of each kind a zone keeps in its own chests before the rest goes on to the depot. */
    static final int KEEP_OWN = 64;

    static boolean deliver(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state) {
        List<BlockPos> where = new ArrayList<>();
        List<Container> stores = stores(level, zone, where);
        if (stores.isEmpty()) {
            complain(level, npc, state, "message.work.no_store");
            return !bagFull(npc);
        }
        // nearest store first
        int nearest = 0;
        for (int i = 1; i < where.size(); i++) {
            if (npc.distanceToSqr(where.get(i).getCenter()) < npc.distanceToSqr(where.get(nearest).getCenter())) nearest = i;
        }
        if (!goToStore(level, npc, where.get(nearest), state)) return false;
        SimpleContainer bag = npc.bag();
        // the zone's own chests (not the village depot): some of each kind stays there, at hand
        List<Container> own = new ArrayList<>();
        for (int s = 0; s < stores.size(); s++) if (!(level.getBlockEntity(where.get(s)) instanceof VillageDepotBlockEntity)) own.add(stores.get(s));
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            if (stack.isEmpty() || keepsFor(zone.job, stack)) continue;
            int there = 0;
            for (Container chest : own) for (int slot = 0; slot < chest.getContainerSize(); slot++) if (ItemStack.isSameItemSameTags(chest.getItem(slot), stack)) there += chest.getItem(slot).getCount();
            if (there < KEEP_OWN) {
                ItemStack part = stack.split(Math.min(KEEP_OWN - there, stack.getCount()));
                for (Container chest : own) if (!part.isEmpty()) part = insert(chest, part);
                if (!part.isEmpty()) {
                    if (stack.isEmpty()) stack = part;
                    else stack.grow(part.getCount());
                }
            }
            for (int s = 0; s < stores.size() && !stack.isEmpty(); s++) {
                Container store = stores.get(s);
                if (zone.outputChest == null && store instanceof SimpleContainer && !acceptsInto(level, where.get(s), stack)) continue;
                stack = insert(store, stack);
            }
            // a filtered depot that refused it: any general chest, then any chest with room
            for (int s = 0; s < stores.size() && !stack.isEmpty(); s++) stack = insert(stores.get(s), stack);
            bag.setItem(i, stack);
        }
        npc.swing(InteractionHand.MAIN_HAND, true);
        state.cooldown = 10;
        return true;
    }

    private static boolean acceptsInto(ServerLevel level, BlockPos pos, ItemStack stack) {
        return level.getBlockEntity(pos) instanceof VillageDepotBlockEntity depot && depot.accepts(stack);
    }

    /** What a job keeps in the bag rather than handing in: its seeds, saplings, feed, torches and building blocks. */
    static boolean keepsFor(WorkZoneData.Job job, ItemStack stack) {
        return switch (job) {
            case FARM -> isSeed(stack) && stack.getCount() <= SEED_CAP || isHoe(stack) || stack.is(Items.BONE_MEAL) || fencing(stack);
            case FOREST -> stack.is(ItemTags.SAPLINGS) && stack.getCount() <= 16 || isAxe(stack);
            case MINE -> stack.is(Items.TORCH) || isPickaxe(stack) || isShovel(stack) || isAxe(stack) || stack.is(Items.COBBLESTONE) && stack.getCount() <= 32;
            case RANCH -> isFeed(stack) || isShears(stack) || fencing(stack) || stack.getItem() instanceof net.minecraft.world.item.SpawnEggItem;
            case REPAIR -> false;
            case GATHER -> isPickaxe(stack) || isAxe(stack) || isShovel(stack); // what it tears out is handed in; materials are fetched again as needed
            default -> false;
        };
    }

    static ItemStack insert(Container store, ItemStack stack) {
        for (int slot = 0; slot < store.getContainerSize() && !stack.isEmpty(); slot++) {
            ItemStack present = store.getItem(slot);
            if (present.isEmpty()) {
                store.setItem(slot, stack);
                store.setChanged();
                return ItemStack.EMPTY;
            }
            if (ItemStack.isSameItemSameTags(present, stack) && present.getCount() < present.getMaxStackSize()) {
                int moved = Math.min(stack.getCount(), present.getMaxStackSize() - present.getCount());
                present.grow(moved);
                stack.shrink(moved);
                store.setChanged();
            }
        }
        return stack;
    }

    /**
     * Fetches up to {@code count} of what it lacks from the store (walking there); true once it has some or the
     * store has none (then the owner is told).
     */
    static boolean fetch(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state, Predicate<ItemStack> wanted,
                         int count, String missingMessage) {
        return has(npc, wanted) || take(level, npc, zone, state, wanted, count, missingMessage);
    }

    /**
     * Like {@link #fetch} but takes {@code count} more even when it already has some (spare tools for a trip). Any
     * tool in the stores is the workers' (the player stocks them there); the plainest are taken first. (Leaving out
     * netherite and enchanted ones kept miners at "needs a pickaxe" beside a chest of 19.)
     */
    static boolean take(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state, Predicate<ItemStack> wanted,
                        int count, String missingMessage) {
        List<BlockPos> where = new ArrayList<>();
        List<Container> stores = stores(level, zone, where);
        int found = -1;
        for (int s = 0; s < stores.size() && found < 0; s++) {
            Container store = stores.get(s);
            for (int slot = 0; slot < store.getContainerSize(); slot++) {
                if (wanted.test(store.getItem(slot))) {
                    found = s;
                    break;
                }
            }
        }
        if (found < 0) {
            complain(level, npc, state, missingMessage);
            state.cooldown = 100;
            return false;
        }
        state.status = "fetching";
        state.fetchFrom = where.get(found);
        if (!goToStore(level, npc, where.get(found), state)) return false;
        level.playSound(null, where.get(found), SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F, 1.0F);
        Container store = stores.get(found);
        int left = count;
        net.minecraft.network.chat.Component tool = null;
        // the plainest tools first (wood and stone before iron and diamond)
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < store.getContainerSize(); slot++) slots.add(slot);
        slots.sort(java.util.Comparator.comparingInt(slot -> store.getItem(slot).isDamageableItem() ? store.getItem(slot).getMaxDamage() : 0));
        for (int slot : slots) {
            if (left <= 0) break;
            ItemStack stack = store.getItem(slot);
            if (!wanted.test(stack)) continue;
            ItemStack taken = stack.split(Math.min(left, stack.getCount()));
            left -= taken.getCount();
            if (taken.isDamageableItem()) tool = taken.getHoverName();
            keep(npc, taken);
            store.setChanged();
        }
        // a tool does not just vanish from the store: those who run the village are told who took it
        if (tool != null) WorkZones.tellManagers(level.getServer(), zone.village, ModText.text("message.work.took_tool", npc.getDisplayName(), tool));
        npc.swing(InteractionHand.MAIN_HAND, true);
        state.cooldown = 20; // a moment at the chest before walking back
        return true;
    }

    /** Does any of the zone's stores hold such an item? */
    static boolean storeHas(ServerLevel level, WorkZoneData.Zone zone, Predicate<ItemStack> wanted) {
        for (Container store : stores(level, zone, new ArrayList<>())) {
            for (int slot = 0; slot < store.getContainerSize(); slot++) {
                if (wanted.test(store.getItem(slot))) return true;
            }
        }
        return false;
    }

    static int storeCount(ServerLevel level, WorkZoneData.Zone zone, Item item) {
        int total = 0;
        for (Container store : stores(level, zone, new ArrayList<>())) {
            for (int slot = 0; slot < store.getContainerSize(); slot++) if (store.getItem(slot).is(item)) total += store.getItem(slot).getCount();
        }
        return total;
    }

    /** Tells the owner (at most once a minute) what is missing. */
    static void complain(ServerLevel level, NarutoNpcEntity npc, State state, String key) {
        state.status = key.substring(key.lastIndexOf('.') + 1);
        CrafterJob.requestFor(npc.homeVillage(), key); // the village's crafter makes it if it can
        if (level.getGameTime() < state.nextComplaint || npc.homeVillage().isEmpty()) return;
        state.nextComplaint = level.getGameTime() + 1200;
        WorkZones.tellManagers(level.getServer(), npc.homeVillage(), ModText.text(key, npc.getDisplayName()));
    }

    /** Breaks a block as the NPC: its drops go into the bag. */
    static void harvest(ServerLevel level, NarutoNpcEntity npc, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        BlockEntity entity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        for (ItemStack drop : Block.getDrops(state, level, pos, entity, npc, npc.getMainHandItem())) keep(npc, drop);
        level.destroyBlock(pos, false, npc);
        npc.swing(InteractionHand.MAIN_HAND, true);
    }

    /** More than {@code margin} blocks (sideways) outside the zone's footprint. */
    static boolean awayFrom(NarutoNpcEntity npc, WorkZoneData.Zone zone, int margin) {
        BoundingBox b = zone.bounds(0, 0);
        double x = npc.getX(), z = npc.getZ();
        double dx = Math.max(0, Math.max(b.minX() - x, x - (b.maxX() + 1))), dz = Math.max(0, Math.max(b.minZ() - z, z - (b.maxZ() + 1)));
        return dx * dx + dz * dz > margin * margin;
    }

    /** Empty hands: what it holds goes back into the bag. */
    static void bareHands(NarutoNpcEntity npc) {
        ItemStack held = npc.getMainHandItem();
        if (held.isEmpty()) return;
        npc.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        keep(npc, held);
    }

    /** How long a player takes to break this block holding {@code held}: hardness against the tool, slower with the wrong one. */
    static int breakTicks(ServerLevel level, BlockPos pos, ItemStack held) {
        BlockState block = level.getBlockState(pos);
        float speed = Math.max(1F, held.getDestroySpeed(block));
        boolean right = !block.requiresCorrectToolForDrops() || held.isCorrectToolForDrops(block);
        return Math.max(4, Math.min(200, (int) Math.ceil(block.getDestroySpeed(level, pos) * (right ? 30F : 100F) / speed)));
    }

    /**
     * One tick of breaking a block the way a player does: swinging at it, the cracks growing for {@code need} ticks,
     * then it drops into the bag. True when it is broken. (Blocks used to vanish at the first hit.)
     */
    static boolean dig(ServerLevel level, NarutoNpcEntity npc, BlockPos pos, State state, int need) {
        npc.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (state.chop % 5 == 0) npc.swing(InteractionHand.MAIN_HAND, true);
        state.chop++;
        level.destroyBlockProgress(npc.getId(), pos, Math.min(9, state.chop * 10 / need));
        if (state.chop < need) return false;
        level.destroyBlockProgress(npc.getId(), pos, -1);
        state.chop = 0;
        harvest(level, npc, pos);
        return true;
    }

    /** Scans the zone's footprint a few columns a tick, collecting candidate spots; true when a full pass ended. */
    static boolean scan(ServerLevel level, WorkZoneData.Zone zone, State state, ColumnTest test) {
        BoundingBox bounds = zone.bounds(level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);
        int width = bounds.maxX() - bounds.minX() + 1, depth = bounds.maxZ() - bounds.minZ() + 1;
        int total = width * depth;
        for (int i = 0; i < SCAN_PER_TICK && state.found.size() < 24; i++) {
            if (state.scanIndex >= total) {
                state.scanIndex = 0;
                return true;
            }
            int x = bounds.minX() + state.scanIndex % width, z = bounds.minZ() + state.scanIndex / width;
            state.scanIndex++;
            if (!level.isLoaded(new BlockPos(x, 64, z))) continue;
            // every floor (open block over a solid one) from the sky down: under a roof or a greenhouse too
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            int bottom = zone.box != null ? zone.box.minY() : top - 12;
            if (zone.box != null) top = Math.min(top, zone.box.maxY() + 1);
            for (int y = top; y >= bottom; y--) {
                BlockPos floor = new BlockPos(x, y, z);
                if (level.getBlockState(floor).blocksMotion() || !level.getBlockState(floor.below()).blocksMotion()) continue;
                BlockPos hit = test.at(floor);
                if (hit != null && zone.contains(hit) && !zone.untouchable(hit)) {
                    state.found.add(hit);
                    break;
                }
            }
        }
        return false;
    }

    interface ColumnTest {
        BlockPos at(BlockPos surface);
    }

    /** The found spot nearest to the NPC (dropping ones no longer valid is the job's business). */
    static BlockPos nearest(NarutoNpcEntity npc, State state) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : state.found) {
            double distance = npc.distanceToSqr(pos.getCenter());
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- farm

    /** A seed: an item that places a crop or a stem (vanilla or any mod's crop built on them). */
    public static boolean isSeed(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.BlockItem item
                && (item.getBlock() instanceof CropBlock || item.getBlock() instanceof net.minecraft.world.level.block.StemBlock);
    }

    static boolean isStemSeed(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.BlockItem item && item.getBlock() instanceof net.minecraft.world.level.block.StemBlock;
    }

    private static BlockState cropFor(ItemStack seed) {
        return seed.getItem() instanceof net.minecraft.world.item.BlockItem item ? item.getBlock().defaultBlockState() : Blocks.WHEAT.defaultBlockState();
    }

    /**
     * Pumpkins and melons need room beside the stem for the fruit: when the zone sows any, its field goes in rows of
     * three (by x): stems, an empty lane for the fruit, then the other crops (or another lane if there are none).
     * The seeds allowed on this spot, or null: a fruit lane, sown with nothing.
     */
    static Predicate<ItemStack> sowable(WorkZoneData.Zone zone, BlockPos ground) {
        boolean stems = false, others = false;
        for (String id : zone.cropItems) {
            ItemStack seed = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.tryParse(id)));
            if (isStemSeed(seed)) stems = true;
            else if (isSeed(seed)) others = true;
        }
        if (!stems) return stack -> sown(zone, stack);
        int row = Math.floorMod(ground.getX(), 3);
        if (row == 0) return stack -> sown(zone, stack) && isStemSeed(stack);
        if (row == 2 && others) return stack -> sown(zone, stack) && !isStemSeed(stack);
        return null;
    }

    /** Ground the farmer turns into farmland: grass and dirt, and spoilt ground (coarse, rooted, a path). */
    static boolean tillable(BlockState ground) {
        return ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.DIRT) || ground.is(Blocks.COARSE_DIRT)
                || ground.is(Blocks.ROOTED_DIRT) || ground.is(Blocks.DIRT_PATH);
    }

    /** Most seeds of one kind a farmer keeps; more (not food) go to the zone's composter, for bone meal. */
    static final int SEED_CAP = 64;

    private static boolean nearWater(ServerLevel level, BlockPos ground) {
        for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-4, 0, -4), ground.offset(4, 1, 4))) {
            if (level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)) return true;
        }
        return false;
    }

    /** Is this seed one of the crops the zone sows? */
    static boolean sown(WorkZoneData.Zone zone, ItemStack stack) {
        return isSeed(stack) && zone.cropItems.contains(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    /**
     * Seeds above the cap (and not food) go into a composter standing in the zone; a full composter gives bone meal,
     * which goes on crops still growing. True while busy at it.
     */
    static boolean compost(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state) {
        if (level.getGameTime() >= state.composterCheck) {
            state.composterCheck = level.getGameTime() + 400;
            state.composter = null;
            BoundingBox bounds = zone.bounds(0, 0);
            for (int x = bounds.minX(); x <= bounds.maxX() && state.composter == null; x++) {
                for (int z = bounds.minZ(); z <= bounds.maxZ() && state.composter == null; z++) {
                    if (!FarmLayout.inside(zone, new BlockPos(x, 0, z)) || !level.isLoaded(new BlockPos(x, 0, z))) continue;
                    // a box zone: its own heights (a composter under a roof too); else just under the open sky
                    int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    int low = zone.box != null ? zone.box.minY() : top - 3, high = zone.box != null ? zone.box.maxY() : top;
                    for (int y = low; y <= high; y++) {
                        if (level.getBlockState(new BlockPos(x, y, z)).is(Blocks.COMPOSTER)) state.composter = new BlockPos(x, y, z);
                    }
                }
            }
        }
        BlockPos at = state.composter;
        if (at == null || !level.getBlockState(at).is(Blocks.COMPOSTER)) return false;
        BlockState composter = level.getBlockState(at);
        boolean ready = composter.getValue(net.minecraft.world.level.block.ComposterBlock.LEVEL) == net.minecraft.world.level.block.ComposterBlock.READY;
        int extra = 0;
        for (int slot = 0; slot < npc.bag().getContainerSize(); slot++) {
            ItemStack stack = npc.bag().getItem(slot);
            if (isSeed(stack) && !stack.isEdible()) extra += stack.getCount();
        }
        extra -= SEED_CAP;
        if (!ready && (extra <= 0 || composter.getValue(net.minecraft.world.level.block.ComposterBlock.LEVEL) >= 7)) return false;
        state.status = "composting";
        if (!goTo(level, npc, at, state)) return true;
        if (ready) {
            level.setBlock(at, composter.setValue(net.minecraft.world.level.block.ComposterBlock.LEVEL, 0), 3);
            keep(npc, new ItemStack(Items.BONE_MEAL));
            level.playSound(null, at, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        } else {
            ItemStack seed = takeOne(npc, stack -> isSeed(stack) && !stack.isEdible());
            if (!seed.isEmpty()) net.minecraft.world.level.block.ComposterBlock.insertItem(npc, composter, level, seed, at);
        }
        npc.swing(InteractionHand.MAIN_HAND, true);
        state.cooldown = 6;
        return true;
    }

    /** Farm: harvests ripe crops and replants, plants empty farmland, tills ground near water. */
    static void farm(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state) {
        if (FarmLayout.chest(level, npc, zone, state)) return;
        if (compost(level, npc, zone, state)) return;
        // laying out the field comes first; once there is nothing to build, look again only every 10 seconds
        if (zone.buildFarm && level.getGameTime() >= state.layoutCheck) {
            if (FarmLayout.build(level, npc, zone, state)) return;
            state.layoutCheck = level.getGameTime() + 200;
        }
        if (state.found.isEmpty()) {
            state.status = "looking";
            // without a hoe (or seeds) anywhere, skip that kind of spot so the rest of the work goes on
            boolean canTill = has(npc, WorkerJobs::isHoe) || storeHas(level, zone, WorkerJobs::isHoe);
            boolean canSow = has(npc, stack -> sown(zone, stack)) || storeHas(level, zone, stack -> sown(zone, stack));
            boolean boneMeal = has(npc, stack -> stack.is(Items.BONE_MEAL));
            java.util.Set<BlockPos> edge = FarmLayout.edge(zone);
            scan(level, zone, state, surface -> {
                BlockState plant = level.getBlockState(surface);
                if (plant.getBlock() instanceof CropBlock crop && crop.isMaxAge(plant)) return surface;
                if (boneMeal && plant.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock grow
                        && (plant.getBlock() instanceof CropBlock || plant.getBlock() instanceof net.minecraft.world.level.block.StemBlock)
                        && grow.isValidBonemealTarget(level, surface, plant, false)) return surface;
                BlockState ground = level.getBlockState(surface.below());
                // a pumpkin or a melon grown from a stem: picked, the stem stays
                if (ground.getBlock() instanceof net.minecraft.world.level.block.StemGrownBlock) return surface.below();
                if (ground.is(Blocks.FARMLAND) && plant.isAir()) {
                    if (sowable(zone, surface.below()) == null) return null;   // a fruit lane stays free
                    if (canSow) return surface.below();
                    complain(level, npc, state, "message.work.need_seeds"); // only when a spot really waits for them
                    return null;
                }
                // a field the farmer lays out is tilled all over (but its fence line); otherwise only near water
                boolean field = zone.buildFarm && !edge.contains(new BlockPos(surface.getX(), 0, surface.getZ()));
                if (tillable(ground) && plant.isAir() && (field || nearWater(level, surface.below()))) {
                    if (!canTill) {
                        complain(level, npc, state, "message.work.need_hoe");
                        return null;
                    }
                    return surface.below();
                }
                return null;
            });
            return;
        }
        BlockPos target = nearest(npc, state);
        BlockState at = level.getBlockState(target);
        BlockState above = level.getBlockState(target.above());
        boolean ripe = at.getBlock() instanceof CropBlock crop && crop.isMaxAge(at);
        boolean fruit = at.getBlock() instanceof net.minecraft.world.level.block.StemGrownBlock;
        boolean grow = !ripe && has(npc, stack -> stack.is(Items.BONE_MEAL)) && at.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock b
                && (at.getBlock() instanceof CropBlock || at.getBlock() instanceof net.minecraft.world.level.block.StemBlock) && b.isValidBonemealTarget(level, target, at, false);
        boolean emptyFarmland = at.is(Blocks.FARMLAND) && above.isAir();
        boolean tillable = tillable(at) && above.isAir();
        Predicate<ItemStack> seedHere = sowable(zone, target);
        if (!ripe && !fruit && !grow && !(emptyFarmland && seedHere != null) && !tillable) {
            state.found.remove(target);
            return;
        }
        if (fruit || grow) {
            state.status = "farming";
            if (!goTo(level, npc, target, state)) return;
            state.found.remove(target);
            if (fruit) {
                harvest(level, npc, target);
            } else {
                ItemStack meal = takeOne(npc, stack -> stack.is(Items.BONE_MEAL));
                if (!meal.isEmpty() && at.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock b) {
                    b.performBonemeal(level, level.random, target, at);
                    level.levelEvent(1505, target, 15);   // the green sparkles of bone meal
                }
            }
            npc.swing(InteractionHand.MAIN_HAND, true);
            state.cooldown = 8;
            return;
        }
        if (emptyFarmland && !fetch(level, npc, zone, state, seedHere, 32, "message.work.need_seeds")) return;
        if (tillable && !has(npc, WorkerJobs::isHoe) && !fetch(level, npc, zone, state, WorkerJobs::isHoe, 1, "message.work.need_hoe")) return;
        state.status = "farming";
        if (!goTo(level, npc, target, state)) return;
        state.found.remove(target);
        if (ripe) {
            harvest(level, npc, target);
            ItemStack seed = takeOne(npc, stack -> cropFor(stack).getBlock() == at.getBlock() && sown(zone, stack));
            Predicate<ItemStack> again = sowable(zone, target.below());
            if (seed.isEmpty() && again != null) seed = takeOne(npc, again); // switched crops: sow a chosen one
            if (!seed.isEmpty() && level.getBlockState(target.below()).is(Blocks.FARMLAND)) {
                level.setBlock(target, cropFor(seed), 3);
            }
        } else if (emptyFarmland) {
            ItemStack seed = takeOne(npc, seedHere);
            if (!seed.isEmpty()) level.setBlock(target.above(), cropFor(seed), 3);
        } else if (equip(npc, WorkerJobs::isHoe)) {
            level.setBlock(target, Blocks.FARMLAND.defaultBlockState(), 3);
            level.playSound(null, target, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            wearTool(npc);
        }
        npc.swing(InteractionHand.MAIN_HAND, true);
        state.cooldown = 8;
    }

    // ---------------------------------------------------------------- forest

    /** Forest: fells whole trees (logs inside the zone only), replants a sapling where the trunk stood. */
    /** A felled tree's place: its kind of sapling, and when it fell. */
    record Stump(BlockPos pos, net.minecraft.world.item.Item sapling, long since) { }

    /** The sapling of a log: oak_log -> oak_sapling (mangrove: its propagule; anything unknown: oak). */
    static net.minecraft.world.item.Item saplingFor(BlockState log) {
        String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(log.getBlock()).getPath()
                .replace("stripped_", "").replace("_log", "").replace("_wood", "");
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.withDefaultNamespace(path.equals("mangrove") ? "mangrove_propagule" : path + "_sapling");
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(id).orElse(Items.OAK_SAPLING);
    }

    /**
     * Plants where a tree was felled. The sapling comes from the bag, from one the leaves dropped nearby, from the
     * stores; if none turns up in forty seconds, a cutting of the felled tree is planted. True while it is busy at it.
     */
    static boolean replant(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state) {
        if (state.stumps.isEmpty()) return false;
        Stump stump = state.stumps.get(0);
        BlockState at = level.getBlockState(stump.pos());
        if (!(at.isAir() || at.canBeReplaced()) || !level.getBlockState(stump.pos().below()).is(BlockTags.DIRT)) {
            state.stumps.remove(0);
            return false;
        }
        Predicate<ItemStack> sapling = stack -> stack.is(ItemTags.SAPLINGS);
        if (!has(npc, sapling)) {
            List<net.minecraft.world.entity.item.ItemEntity> dropped = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(stump.pos()).inflate(10, 6, 10), item -> item.isAlive() && item.getItem().is(ItemTags.SAPLINGS));
            if (!dropped.isEmpty()) {
                state.status = "replanting";
                net.minecraft.world.entity.item.ItemEntity item = dropped.get(0);
                if (!goTo(level, npc, item.blockPosition(), state)) return true;
                keep(npc, item.getItem().copy());
                item.discard();
                return true;
            }
            if (storeHas(level, zone, sapling)) {
                fetch(level, npc, zone, state, sapling, 8, "message.work.need_seeds");
                return true;
            }
            if (level.getGameTime() - stump.since() < 800) return false; // the leaves may still drop one; go on felling meanwhile
            keep(npc, new ItemStack(stump.sapling()));
        }
        state.status = "replanting";
        if (!goTo(level, npc, stump.pos(), state)) return true;
        ItemStack planted = takeOne(npc, sapling);
        if (!planted.isEmpty() && planted.getItem() instanceof net.minecraft.world.item.BlockItem blockItem) {
            level.setBlock(stump.pos(), blockItem.getBlock().defaultBlockState(), 3);
            npc.swing(InteractionHand.MAIN_HAND, true);
        }
        state.stumps.remove(0);
        return true;
    }

    static void forest(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state) {
        if (!state.tree.isEmpty()) {   // a tree half cut: go on with it
            chop(level, npc, zone, state);
            return;
        }
        if (replant(level, npc, zone, state)) return;
        if (state.found.isEmpty()) {
            state.status = "looking";
            scan(level, zone, state, surface -> {
                // the trunk rises from the ground under the canopy; a trunk column has no open floor of its own
                // (leaves cap it), so look in this column and the ones beside it for a log standing on dirt
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int y = surface.getY() + 12; y >= surface.getY() - 12; y--) {
                            BlockPos pos = new BlockPos(surface.getX() + dx, y, surface.getZ() + dz);
                            if (level.getBlockState(pos).is(BlockTags.LOGS) && level.getBlockState(pos.below()).is(BlockTags.DIRT)) return pos;
                        }
                    }
                }
                return null;
            });
            return;
        }
        BlockPos trunk = nearest(npc, state);
        if (!level.getBlockState(trunk).is(BlockTags.LOGS)) {
            state.found.remove(trunk);
            return;
        }
        // an axe from the stores if there is one (it fells faster); none anywhere: the crafter is asked for one
        if (!has(npc, WorkerJobs::isAxe)) {
            if (storeHas(level, zone, WorkerJobs::isAxe)) {
                if (!take(level, npc, zone, state, WorkerJobs::isAxe, 1, "message.work.need_axe")) return;
            } else {
                CrafterJob.requestFor(zone.village, "message.work.need_axe");
            }
        }
        state.status = "felling";
        if (!goTo(level, npc, trunk, state)) return;
        state.found.remove(trunk);
        // the whole tree, bottom first; then cut log by log at a player's pace
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(trunk));
        while (!open.isEmpty() && state.tree.size() < 160) {
            BlockPos pos = open.poll();
            if (!seen.add(pos) || !zone.contains(pos) || zone.untouchable(pos) || !level.getBlockState(pos).is(BlockTags.LOGS)) continue;
            state.tree.add(pos.immutable());
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) if (dx != 0 || dy != 0 || dz != 0) open.add(pos.offset(dx, dy, dz));
                }
            }
        }
        state.treeBase = trunk.immutable();
        state.treeKind = saplingFor(level.getBlockState(trunk));
        state.chop = 0;
    }

    /**
     * One tick at the tree: the next log takes as long as it would a player (about half a second with an axe, three
     * without), with the cracks showing; then it drops, and on to the next. The last one done, a sapling goes in.
     */
    static void chop(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state) {
        BlockPos log = state.tree.peek();
        if (log == null) return;
        if (!level.getBlockState(log).is(BlockTags.LOGS)) {
            state.tree.poll();
            state.chop = 0;
            level.destroyBlockProgress(npc.getId(), log, -1);
            if (state.tree.isEmpty()) treeDone(level, npc, state);
            return;
        }
        state.status = "felling";
        // up to six blocks from it; higher logs are reached from the foot of the tree (a shinobi leaps)
        if (npc.distanceToSqr(Vec3.atCenterOf(log)) > 36) {
            BlockPos foot = new BlockPos(log.getX(), state.treeBase.getY(), log.getZ());
            if (npc.blockPosition().distSqr(foot) > 9 && !goTo(level, npc, foot, state)) return;
        }
        boolean axe = equip(npc, WorkerJobs::isAxe);
        // a player's time for this log with this axe: wooden 1.5 s, stone 0.75, iron 0.5, by hand 3
        if (!dig(level, npc, log, state, breakTicks(level, log, npc.getMainHandItem()))) return;
        if (axe && level.random.nextInt(4) == 0) wearTool(npc);
        state.tree.poll();
        state.chop = 0;
        state.cooldown = 6; // a breath before the next log, as a player lines up the next swing
        if (state.tree.isEmpty()) treeDone(level, npc, state);
    }

    /** The tree is down: a sapling where it stood (or owed until one is at hand). */
    private static void treeDone(ServerLevel level, NarutoNpcEntity npc, State state) {
        BlockPos trunk = state.treeBase;
        if (trunk == null) return;
        ItemStack sapling = takeOne(npc, stack -> stack.is(ItemTags.SAPLINGS));
        if (!sapling.isEmpty() && level.getBlockState(trunk).isAir()
                && sapling.getItem() instanceof net.minecraft.world.item.BlockItem blockItem) {
            level.setBlock(trunk, blockItem.getBlock().defaultBlockState(), 3);
        } else if (level.getBlockState(trunk).isAir()) {
            if (!sapling.isEmpty()) keep(npc, sapling);
            state.stumps.add(new Stump(trunk.immutable(), state.treeKind, level.getGameTime())); // planted as soon as a sapling is at hand
        }
        state.treeBase = null;
        state.cooldown = 20;
    }

    // ---------------------------------------------------------------- mine

    /** Mine: digs the zone's box layer by layer from the top, sealing water and lava, lighting it with torches. */
    static void mine(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state) {
        BoundingBox box = zone.box != null ? zone.box : zone.bounds(
                level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, zone.center()).getY() - 24,
                level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, zone.center()).getY() + 4);
        if (state.layer == Integer.MIN_VALUE || state.layer > box.maxY()) state.layer = box.maxY();
        if (state.layer < Math.max(box.minY(), level.getMinBuildHeight() + 1)) {
            state.status = "done";
            state.cooldown = 200;
            return;
        }
        if (!has(npc, WorkerJobs::isPickaxe) && !fetch(level, npc, zone, state, WorkerJobs::isPickaxe, 1, "message.work.need_pickaxe")) return;
        // a shovel and an axe too when the stores have them: dirt, sand and gravel, and wood, each with its own tool
        if (!has(npc, WorkerJobs::isShovel) && storeHas(level, zone, WorkerJobs::isShovel)
                && !take(level, npc, zone, state, WorkerJobs::isShovel, 1, "message.work.need_shovel")) return;
        if (!has(npc, WorkerJobs::isAxe) && storeHas(level, zone, WorkerJobs::isAxe)
                && !take(level, npc, zone, state, WorkerJobs::isAxe, 1, "message.work.need_axe")) return;
        if (state.target == null || !minable(level, state.target, zone)) {
            state.target = null;
            BlockPos best = null;
            double bestDistance = Double.MAX_VALUE;
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    BlockPos pos = new BlockPos(x, state.layer, z);
                    if (!minable(level, pos, zone)) continue;
                    double distance = npc.distanceToSqr(pos.getCenter());
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = pos;
                    }
                }
            }
            if (best == null) {
                state.layer--;
                return;
            }
            state.target = best;
            state.chop = 0;
        }
        state.status = "mining";
        if (!goTo(level, npc, state.target, state)) return;
        BlockPos pos = state.target;
        if (!level.getFluidState(pos).isEmpty()) {
            // seal water and lava with cobblestone (or dirt) from the bag
            ItemStack filler = takeOne(npc, stack -> stack.is(Items.COBBLESTONE) || stack.is(Items.DIRT) || stack.is(Items.COBBLED_DEEPSLATE));
            if (filler.isEmpty()) {
                complain(level, npc, state, "message.work.need_filler");
                state.target = null;
                state.layer--;
                return;
            }
            level.setBlock(pos, ((net.minecraft.world.item.BlockItem) filler.getItem()).getBlock().defaultBlockState(), 3);
        }
        // the tool for this block: the shovel for dirt and sand, the axe for wood, the pickaxe for stone; a block that
        // needs none and has no tool here is broken by hand (dirt was hacked at with the pickaxe)
        BlockState block = level.getBlockState(pos);
        if (!equip(npc, stack -> !stack.isEmpty() && stack.isCorrectToolForDrops(block) && stack.getDestroySpeed(block) > 1F)) {
            if (block.requiresCorrectToolForDrops()) equip(npc, WorkerJobs::isPickaxe);
            else bareHands(npc);
        }
        boolean tool = !npc.getMainHandItem().isEmpty();
        if (!dig(level, npc, pos, state, breakTicks(level, pos, npc.getMainHandItem()))) return;
        if (tool) wearTool(npc);
        state.target = null;
        // light: a torch on the floor every few blocks where it is dark
        if (level.getMaxLocalRawBrightness(pos) < 8 && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
            ItemStack torch = takeOne(npc, stack -> stack.is(Items.TORCH));
            if (!torch.isEmpty()) level.setBlock(pos, Blocks.TORCH.defaultBlockState(), 3);
            else if (!has(npc, stack -> stack.is(Items.TORCH)) && !storeHas(level, zone, stack -> stack.is(Items.TORCH))) {
                CrafterJob.request(zone.village, List.of(Items.TORCH), 32);
            }
        }
        state.cooldown = 6;
    }

    static boolean minable(ServerLevel level, BlockPos pos, WorkZoneData.Zone zone) {
        if (!zone.contains(pos) || zone.untouchable(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH)) return false;
        if (!level.getFluidState(pos).isEmpty()) return level.getFluidState(pos).isSource();
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0 && hardness < 50 && !state.hasBlockEntity();
    }

    // ---------------------------------------------------------------- ranch

    /**
     * Is the ranch fenced all round (each pen's gate included)? Only then do animals come (they were let loose on open
     * land): fencing is switched on if it was off and the fence built first; what it lacks for that, it asks for.
     * Counted every ten seconds (a big ranch is thousands of columns).
     */
    static boolean fenced(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state) {
        long now = level.getGameTime();
        if (now - state.fencedAt < 200 && now >= state.fencedAt) return state.fenced;
        int[] field = WorkSiteReport.field(level, zone);
        state.fenced = field[4] <= 0;   // no gap an animal could walk out of (-1: too big to count: taken as fenced)
        state.fencedAt = now;
        if (!state.fenced) {
            if (!zone.buildFarm) {
                zone.buildFarm = true;
                WorkZoneData.get(level.getServer()).changed();
                WorkZones.tellManagers(level.getServer(), zone.village, ModText.text("message.work.fencing_first", npc.getDisplayName()));
            }
            state.layoutCheck = 0;   // the fence is built next
        }
        return state.fenced;
    }

    /** What eight spawn eggs cost from a trader, in Ryo. */
    static final int EGG_PRICE = 32;

    /**
     * Gets a ranch a pair of a kind: its spawn egg from the bag or the stores, hatched in the kind's pen; none, eight
     * eggs bought with the village's Ryo from the nearest trader (a villager within 128 blocks; kinds with no egg come
     * as a pair straight away); no Ryo or no trader: the player is told. True while busy with it.
     */
    static boolean stockAnimals(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state, String kind) {
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(kind);
        if (id == null) return false;
        net.minecraft.world.entity.EntityType<?> type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(id);
        net.minecraft.world.item.SpawnEggItem egg = net.minecraft.world.item.SpawnEggItem.byId(type);
        BoundingBox pen = RanchAnimals.penOf(zone, kind);
        if (pen == null) pen = zone.bounds(0, 0);
        BlockPos spot = RanchAnimals.ground(level, pen, (pen.minX() + pen.maxX()) / 2, (pen.minZ() + pen.maxZ()) / 2);
        if (egg != null) {
            Predicate<ItemStack> isEgg = stack -> stack.is(egg);
            if (has(npc, isEgg) || storeHas(level, zone, isEgg)) {
                if (!fetch(level, npc, zone, state, isEgg, 8, "message.work.need_animals")) return true;
                state.status = "releasing";
                if (!goTo(level, npc, spot, state)) return true;
                if (!takeOne(npc, isEgg).isEmpty()) {
                    type.spawn(level, spot, net.minecraft.world.entity.MobSpawnType.SPAWN_EGG);   // counted as placed by hand: kept
                    state.herd = null;   // counted again now, or more eggs would hatch before the next count
                    npc.swing(InteractionHand.MAIN_HAND, true);
                }
                state.cooldown = 10;
                return true;
            }
        }
        Predicate<ItemStack> ryo = stack -> stack.is(ModItems.RYO.get());
        if (count(npc, ryo) < EGG_PRICE && storeCount(level, zone, ModItems.RYO.get()) < EGG_PRICE) {
            complain(level, npc, state, "message.work.need_animals");
            return false;
        }
        net.minecraft.world.entity.npc.AbstractVillager trader = level.getNearestEntity(net.minecraft.world.entity.npc.AbstractVillager.class,
                net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().ignoreLineOfSight(), npc, npc.getX(), npc.getY(), npc.getZ(),
                npc.getBoundingBox().inflate(128));
        if (trader == null) {
            complain(level, npc, state, "message.work.need_trader");
            return false;
        }
        if (count(npc, ryo) < EGG_PRICE) {
            take(level, npc, zone, state, ryo, EGG_PRICE - count(npc, ryo), "message.work.need_animals");
            return true;
        }
        state.status = "buying";
        if (!goTo(level, npc, trader.blockPosition(), state)) return true;
        for (int i = 0; i < EGG_PRICE; i++) takeOne(npc, ryo);
        if (egg != null) {
            keep(npc, new ItemStack(egg, 8));
        } else {   // no egg for this kind: a pair, brought along
            for (int i = 0; i < 2; i++) type.spawn(level, spot, net.minecraft.world.entity.MobSpawnType.SPAWN_EGG);
            state.herd = null;
        }
        level.playSound(null, trader.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0F, 1.0F);
        npc.swing(InteractionHand.MAIN_HAND, true);
        WorkZones.tellManagers(level.getServer(), zone.village, ModText.text("message.work.bought_animals", npc.getDisplayName(),
                type.getDescription(), EGG_PRICE));
        state.status = "releasing";
        state.cooldown = 20;
        return true;
    }

    /** Fences and gates being built with (they were taken back to the chest a minute after being fetched, mid-fence). */
    static boolean fencing(ItemStack stack) {
        return stack.is(ItemTags.FENCES) || stack.is(ItemTags.FENCE_GATES) || stack.is(ModItems.FUIN_GATE.get());
    }

    /** Plant feed a ranch keeps (not meat: that is goods, handed in). */
    static boolean isFeed(ItemStack stack) {
        return stack.is(Items.WHEAT) || stack.is(Items.CARROT) || stack.is(Items.WHEAT_SEEDS) || stack.is(Items.POTATO)
                || stack.is(Items.BEETROOT) || stack.is(Items.BEETROOT_SEEDS) || stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES)
                || stack.is(Items.DANDELION) || stack.is(Items.SEAGRASS) || stack.is(Items.BAMBOO) || stack.is(Items.HAY_BLOCK)
                || stack.is(Items.GOLDEN_CARROT) || stack.is(Items.TORCHFLOWER_SEEDS) || stack.is(Items.MELON_SEEDS) || stack.is(Items.PUMPKIN_SEEDS);
    }

    /**
     * Ranch: looks after the kinds chosen for it (in the N screen's animal picker; other animals there are left
     * alone). Each kind has a pen of its own when the ranch is fenced (see RanchAnimals): one found in another pen is
     * carried to its own. It breeds pairs of each kind up to its number, shears sheep, picks up what lies about, and (if
     * culling is on) culls grown animals of a kind above its number; over the total, a grown one of the biggest kind
     * goes. Calves are never culled. A kind that cannot be bred (a parrot) is only kept.
     */
    static void ranch(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state) {
        if (FarmLayout.chest(level, npc, zone, state)) return;
        if (zone.buildFarm && level.getGameTime() >= state.layoutCheck) {
            if (FarmLayout.build(level, npc, zone, state)) return;
            state.layoutCheck = level.getGameTime() + 200;
        }
        BoundingBox bounds = zone.bounds(level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);
        AABB area = AABB.of(bounds).inflate(1);
        long now = level.getGameTime();
        if (state.herd == null || now - state.herdAt >= 100 || now < state.herdAt) {
            adoptBrought(level, npc, zone, area);
            state.herd = new ArrayList<>(level.getEntitiesOfClass(Animal.class, area, animal -> zone.contains(animal.blockPosition())
                    && zone.animalCaps.containsKey(RanchAnimals.kind(animal))));
            state.herdAt = now;
        } else {
            state.herd.removeIf(animal -> !animal.isAlive());
        }
        List<Animal> animals = state.herd;
        java.util.Map<String, List<Animal>> byKind = new java.util.LinkedHashMap<>();
        for (Animal animal : animals) byKind.computeIfAbsent(RanchAnimals.kind(animal), ignored -> new ArrayList<>()).add(animal);
        // a kind with no pair to breed yet: eggs from the stores, else bought from a trader with the village's Ryo,
        // else the player is told what to bring (it used to stand at "no animals", asking for nothing)
        List<String> lacking = new ArrayList<>();
        for (String kind : zone.animalCaps.keySet()) {
            if (RanchAnimals.landAnimal(level, kind) && byKind.getOrDefault(kind, List.of()).size() < 2) lacking.add(kind);
        }
        if (!lacking.isEmpty() && fenced(level, npc, zone, state)) {
            for (String kind : lacking) if (stockAnimals(level, npc, zone, state, kind)) return;
        }
        List<AbstractFish> fish = level.getEntitiesOfClass(AbstractFish.class, area, f -> f.isAlive()
                && zone.contains(f.blockPosition()) && zone.animalCaps.containsKey(RanchAnimals.kind(f)));
        if (animals.isEmpty() && fish.isEmpty()) {
            if (!state.status.startsWith("need_")) state.status = "no_animals";   // what it asked for stays shown
            state.cooldown = 100;
            return;
        }
        state.status = "tending";
        // shears from the stores when a sheep has wool (it never took any: sheep went unshorn); none: the crafter makes some
        if (!has(npc, WorkerJobs::isShears) && animals.stream().anyMatch(a -> a instanceof Sheep sheep && sheep.readyForShearing())) {
            if (storeHas(level, zone, WorkerJobs::isShears)) {
                if (!take(level, npc, zone, state, WorkerJobs::isShears, 1, "message.work.need_shears")) return;
            } else {
                CrafterJob.requestFor(zone.village, "message.work.need_shears");
            }
        }
        // shear first: wool lies around otherwise
        if (has(npc, WorkerJobs::isShears)) {
            for (Animal animal : animals) {
                if (animal instanceof Sheep sheep && sheep.readyForShearing()) {
                    if (!goTo(level, npc, sheep.blockPosition(), state)) return;
                    equip(npc, WorkerJobs::isShears);
                    sheep.shear(SoundSource.NEUTRAL);
                    wearTool(npc);
                    npc.swing(InteractionHand.MAIN_HAND, true);
                    state.cooldown = 20;
                    return;
                }
            }
        }
        // each kind to its own pen (fenced ranches with several kinds): one in the wrong pen is carried over
        if (zone.buildFarm && RanchAnimals.pens(zone).size() > 1) {
            for (Animal animal : animals) {
                BoundingBox pen = RanchAnimals.penOf(zone, RanchAnimals.kind(animal));
                if (pen == null || RanchAnimals.inPen(pen, animal.blockPosition()) || animal.isLeashed() || animal.isPassenger()) continue;
                state.status = "moving_animal";
                if (!goTo(level, npc, animal.blockPosition(), state)) return;
                int x = (pen.minX() + pen.maxX()) / 2, z = (pen.minZ() + pen.maxZ()) / 2;
                BlockPos ground = RanchAnimals.ground(level, pen, x, z);
                level.sendParticles(ParticleTypes.POOF, animal.getX(), animal.getY() + 0.5, animal.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
                animal.getNavigation().stop();
                animal.teleportTo(x + 0.5, ground.getY(), z + 0.5);
                npc.swing(InteractionHand.MAIN_HAND, true);
                state.cooldown = 10;
                return;
            }
        }
        // wool, meat and leather on the ground are picked up (they were left to vanish)
        if (!bagFull(npc)) {
            List<net.minecraft.world.entity.item.ItemEntity> loot = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    area, item -> item.isAlive() && zone.contains(item.blockPosition()) && !state.lootSkip.contains(item.getUUID()));
            if (!loot.isEmpty()) {
                net.minecraft.world.entity.item.ItemEntity item = loot.get(0);
                if (!goTo(level, npc, item.blockPosition(), state)) {
                    // one it cannot get to (in a wall, over a fence) is let be after ten seconds: the work went on hold for it
                    if (++state.lootTries > 200) {
                        state.lootSkip.add(item.getUUID());
                        state.lootTries = 0;
                    }
                    return;
                }
                state.lootTries = 0;
                keep(npc, item.getItem().copy());
                item.discard();
                state.cooldown = 5;
                return;
            }
        }
        state.status = "tending";
        Animal cull = null;
        if (zone.cull) {
            for (var entry : byKind.entrySet()) {
                if (entry.getValue().size() > zone.animalCaps.getOrDefault(entry.getKey(), 12)) {
                    cull = entry.getValue().stream().filter(a -> !a.isBaby()).findFirst().orElse(null);
                    if (cull != null) break;
                }
            }
        }
        if (cull == null && animals.size() > zone.totalCap) {
            // over the total: a grown one of the biggest kind
            List<Animal> biggest = byKind.values().stream().max(java.util.Comparator.comparingInt(List::size)).orElse(List.of());
            cull = biggest.stream().filter(a -> !a.isBaby()).findFirst().orElse(null);
        }
        if (cull != null) {
            if (!goTo(level, npc, cull.blockPosition(), state)) return;
            cull.hurt(level.damageSources().mobAttack(npc), Float.MAX_VALUE);
            npc.swing(InteractionHand.MAIN_HAND, true);
            state.cooldown = 30;
            return;
        }
        if (fishFarm(level, npc, zone, state, fish, bounds)) return;
        // with culling on, a full herd goes on breeding and each calf born costs a grown one (the herd stays at its
        // number and keeps giving meat: 500 cows, 250 calves born, 250 grown ones culled); with it off it just stops
        if (!zone.cull && animals.size() >= zone.totalCap) {
            state.cooldown = 100;
            return;
        }
        boolean noFeed = false;
        for (var entry : byKind.entrySet()) {
            List<Animal> kind = entry.getValue();
            int cap = zone.animalCaps.getOrDefault(entry.getKey(), 12);
            if (kind.size() >= (zone.cull ? cap * 2 : cap) || !RanchAnimals.breeds(kind.get(0))) continue;
            List<Animal> ready = kind.stream().filter(a -> a.getAge() == 0 && !a.isInLove() && a.canFallInLove()).limit(2).toList();
            if (ready.size() < 2) continue;
            Predicate<ItemStack> food = stack -> ready.get(0).isFood(stack);
            // no feed for this kind anywhere: the next kind (pigs without carrots kept the cows and sheep from breeding)
            if (!has(npc, food) && !storeHas(level, zone, food)) {
                noFeed = true;
                continue;
            }
            if (!fetch(level, npc, zone, state, food, 16, "message.work.need_feed")) return;
            if (!goTo(level, npc, ready.get(0).blockPosition(), state)) return;
            for (Animal animal : ready) {
                ItemStack bite = takeOne(npc, food);
                if (bite.isEmpty()) return;
                animal.setInLove(null);
            }
            npc.swing(InteractionHand.MAIN_HAND, true);
            state.cooldown = 60;
            return;
        }
        if (noFeed) complain(level, npc, state, "message.work.need_feed");
        state.cooldown = 100;
    }

    /**
     * A kind the player brought into the ranch (in a bucket, on a lead, from an egg) but did not pick in the N screen:
     * it is taken on with the usual number, 12, and the managers are told (11-21: such animals were left alone). Pets
     * with an owner (dogs, cats, horses) are not livestock and stay out of it.
     */
    private static void adoptBrought(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, AABB area) {
        for (net.minecraft.world.entity.Mob mob : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, area, m -> m.isAlive()
                && (m instanceof Animal || m instanceof AbstractFish) && zone.contains(m.blockPosition()))) {
            if (mob instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame()) continue;
            if (mob instanceof net.minecraft.world.entity.animal.horse.AbstractHorse horse && horse.isTamed()) continue;
            String kind = RanchAnimals.kind(mob);
            if (zone.animalCaps.containsKey(kind)) continue;
            zone.animalCaps.put(kind, 12);
            WorkZoneData.get(level.getServer()).setDirty();
            if (!npc.homeVillage().isEmpty()) WorkZones.tellManagers(level.getServer(), npc.homeVillage(),
                    ModText.text("message.work.ranch_new_kind", npc.getDisplayName(), mob.getType().getDescription()));
        }
    }

    private static final Predicate<ItemStack> FISH_FEED = stack -> stack.is(Items.KELP) || stack.is(Items.SEAGRASS);

    /**
     * Fish in the pen's water (cod, salmon, tropical fish, pufferfish; 11-21: the ranch never counted them). They do not
     * breed, so the rancher drops kelp or seagrass into the water and a new fish hatches, like the land herd (up to
     * twice its number with culling on); above its number one is culled for its meat. True when it did something.
     */
    private static boolean fishFarm(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, State state,
                                    List<AbstractFish> fish, BoundingBox bounds) {
        java.util.Map<String, List<AbstractFish>> byKind = new java.util.LinkedHashMap<>();
        for (AbstractFish one : fish) byKind.computeIfAbsent(RanchAnimals.kind(one), ignored -> new ArrayList<>()).add(one);
        boolean noFeed = false;
        for (var entry : byKind.entrySet()) {
            List<AbstractFish> kind = entry.getValue();
            int cap = zone.animalCaps.getOrDefault(entry.getKey(), 12);
            if (zone.cull && kind.size() > cap) {
                AbstractFish cull = kind.get(0);
                if (!goTo(level, npc, cull.blockPosition(), state)) return true;
                cull.hurt(level.damageSources().mobAttack(npc), Float.MAX_VALUE);
                npc.swing(InteractionHand.MAIN_HAND, true);
                state.cooldown = 30;
                return true;
            }
            if (kind.size() < 2 || kind.size() >= (zone.cull ? cap * 2 : cap)) continue;
            BoundingBox pen = RanchAnimals.penOf(zone, entry.getKey());
            BlockPos water = RanchAnimals.water(level, pen != null ? pen : bounds);
            if (water == null) continue;
            if (!has(npc, FISH_FEED) && !storeHas(level, zone, FISH_FEED)) {
                noFeed = true;
                continue;
            }
            if (!fetch(level, npc, zone, state, FISH_FEED, 16, "message.work.need_fish_feed")) return true;
            if (!goTo(level, npc, water, state)) return true;
            if (takeOne(npc, FISH_FEED).isEmpty()) return true;
            if (kind.get(0).getType().create(level) instanceof AbstractFish young) {
                young.setFromBucket(true);   // kept like a bucketed fish: wild fish despawn
                ShinobiSpawnRules.markManualSpawn(young);   // the shinobi world turned every hatched fish away (11-21)
                young.moveTo(water.getX() + 0.5D, water.getY() + 0.3D, water.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(young);
            }
            npc.swing(InteractionHand.MAIN_HAND, true);
            state.status = "tending";
            state.cooldown = 100;
            return true;
        }
        if (noFeed) complain(level, npc, state, "message.work.need_fish_feed");
        return false;
    }

    static Item itemOf(BlockState state) {
        return state.getBlock().asItem();
    }
}
