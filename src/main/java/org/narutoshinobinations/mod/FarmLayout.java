package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * What farm and ranch workers set up themselves: a chest in the zone (goods wait there for couriers), and for a
 * farm laid out by its farmer, water every nine blocks (a little Suiton: no bucket needed), and a fence round the
 * zone with one gate. Fence and gate come from the stores; the farmer asks for them when there are none.
 */
final class FarmLayout {
    private static final Map<String, java.util.Set<BlockPos>> EDGES = new HashMap<>();

    private FarmLayout() {
    }

    /** The zone's columns (x, z; y unused) that touch its outside. Cached per zone shape. */
    static java.util.Set<BlockPos> edge(WorkZoneData.Zone zone) {
        String key = zone.id + ":" + zone.chunks.size() + ":" + (zone.box == null ? "" : zone.box.toString());
        return EDGES.computeIfAbsent(key, ignored -> {
            java.util.Set<BlockPos> result = new java.util.LinkedHashSet<>();
            BoundingBox bounds = zone.bounds(0, 0);
            if ((long) (bounds.maxX() - bounds.minX() + 1) * (bounds.maxZ() - bounds.minZ() + 1) > 400_000) return result;
            for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
                for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                    BlockPos column = new BlockPos(x, 0, z);
                    if (!inside(zone, column)) continue;
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        if (!inside(zone, column.relative(side))) {
                            result.add(column);
                            break;
                        }
                    }
                }
            }
            return result;
        });
    }

    /** Where fences stand: the edge, and on a ranch the lines between its pens too. */
    static java.util.Set<BlockPos> fenceLine(WorkZoneData.Zone zone) {
        java.util.Set<BlockPos> edge = edge(zone);
        if (zone.job != WorkZoneData.Job.RANCH) return edge;
        java.util.Set<BlockPos> line = new java.util.LinkedHashSet<>(edge);
        line.addAll(RanchAnimals.dividers(zone));
        return line;
    }

    /** In the zone's footprint, at any height. */
    static boolean inside(WorkZoneData.Zone zone, BlockPos column) {
        if (zone.box != null) {
            return column.getX() >= zone.box.minX() && column.getX() <= zone.box.maxX()
                    && column.getZ() >= zone.box.minZ() && column.getZ() <= zone.box.maxZ();
        }
        return zone.contains(column);
    }

    /** The open block over the top solid one; inside a box zone, the top one within the box (under a roof too). */
    private static BlockPos surface(ServerLevel level, BlockPos column) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
    }

    static BlockPos surface(ServerLevel level, WorkZoneData.Zone zone, BlockPos column) {
        BlockPos top = surface(level, column);
        if (zone.box == null) return top;
        for (int y = Math.min(top.getY(), zone.box.maxY() + 1); y >= zone.box.minY(); y--) {
            BlockPos at = new BlockPos(column.getX(), y, column.getZ());
            if (!level.getBlockState(at).blocksMotion() && level.getBlockState(at.below()).blocksMotion()) return at;
        }
        return top;
    }

    /** The gate goes on the edge column nearest the zone's centre from the south (or the first one). */
    private static BlockPos gateColumn(WorkZoneData.Zone zone, java.util.Set<BlockPos> edge) {
        BlockPos center = zone.center();
        BlockPos best = null;
        for (BlockPos column : edge) {
            if (column.getZ() < center.getZ()) continue;
            if (best == null || Math.abs(column.getX() - center.getX()) + (column.getZ() - center.getZ()) * 2
                    < Math.abs(best.getX() - center.getX()) + (best.getZ() - center.getZ()) * 2) best = column;
        }
        return best != null ? best : edge.isEmpty() ? null : edge.iterator().next();
    }

    /** Sets up the zone's chest if it has none; true while busy with it. */
    static boolean chest(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state) {
        if (zone.outputChest != null) return false;
        if (zone.localChest != null && (!level.isLoaded(zone.localChest) || level.getBlockState(zone.localChest).getBlock() instanceof ChestBlock)) {
            return false;
        }
        // a chest (or barrel) someone already put in the zone becomes its chest: no need to build one
        java.util.List<BlockPos> placed = WorkerJobs.zoneChests(level, zone);
        if (!placed.isEmpty()) {
            zone.localChest = placed.get(0);
            WorkZoneData.get(level.getServer()).changed();
            return false;
        }
        // a spot near the middle on plain ground, off the fence line
        BlockPos center = zone.center();
        java.util.Set<BlockPos> edge = fenceLine(zone);
        BlockPos spot = null;
        search:
        for (int r = 0; r <= 8; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    BlockPos column = new BlockPos(center.getX() + dx, 0, center.getZ() + dz);
                    if (!inside(zone, column) || edge.contains(column)) continue;
                    BlockPos at = surface(level, zone, column);
                    BlockState below = level.getBlockState(at.below());
                    if (level.getBlockState(at).isAir() && below.isFaceSturdy(level, at.below(), Direction.UP)
                            && !below.is(Blocks.FARMLAND) && !(below.getBlock() instanceof WorkSiteBlock)
                            && level.getFluidState(at).isEmpty()) {
                        spot = at;
                        break search;
                    }
                }
            }
        }
        if (spot == null) return false;
        if (!WorkerJobs.has(npc, stack -> stack.is(Items.CHEST))) {
            // no chest anywhere: say so and get on with the work meanwhile
            if (!WorkerJobs.storeHas(level, zone, stack -> stack.is(Items.CHEST))) {
                if (level.getGameTime() >= state.nextComplaint) WorkerJobs.complain(level, npc, state, "message.work.need_chest");
                return false;
            }
            if (!WorkerJobs.fetch(level, npc, zone, state, stack -> stack.is(Items.CHEST), 1, "message.work.need_chest")) return true;
        }
        state.status = "building";
        if (!WorkerJobs.goTo(level, npc, spot, state)) return true;
        if (WorkerJobs.takeOne(npc, stack -> stack.is(Items.CHEST)).isEmpty()) return true;
        level.setBlock(spot, Blocks.CHEST.defaultBlockState(), 3);
        zone.localChest = spot;
        WorkZoneData.get(level.getServer()).changed();
        npc.swing(InteractionHand.MAIN_HAND, true);
        state.cooldown = 10;
        return true;
    }

    /** One step of laying out the farm; true while there is something to do. */
    static boolean build(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state) {
        if (state.cooldown > 0) return false;
        java.util.Set<BlockPos> edge = edge(zone);
        BoundingBox bounds = zone.bounds(0, 0);
        // water (farms only): one source in each 9x9 cell that has none
        for (int x = bounds.minX() + 4; zone.job == WorkZoneData.Job.FARM && x <= bounds.maxX(); x += 9) {
            for (int z = bounds.minZ() + 4; z <= bounds.maxZ(); z += 9) {
                BlockPos column = waterColumn(level, zone, edge, new BlockPos(x, 0, z));
                if (column == null) continue;
                BlockPos ground = surface(level, zone, column).below();
                if (hasWater(level, ground)) continue;
                state.status = "building";
                if (!WorkerJobs.goTo(level, npc, ground, state)) return true;
                level.setBlock(ground, Blocks.WATER.defaultBlockState(), 3);
                level.sendParticles(ParticleTypes.SPLASH, ground.getX() + 0.5D, ground.getY() + 1.0D, ground.getZ() + 0.5D, 12, 0.3D, 0.2D, 0.3D, 0.0D);
                level.playSound(null, ground, SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 1.0F, 1.0F);
                npc.swing(InteractionHand.MAIN_HAND, true);
                state.cooldown = 10;
                return true;
            }
        }
        // ground the cells' water does not reach (a centre moved aside by the chest, odd shapes): a source of its own
        if (zone.job == WorkZoneData.Job.FARM) {
            for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
                for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                    BlockPos column = new BlockPos(x, 0, z);
                    if (!inside(zone, column) || edge.contains(column) || !level.isLoaded(column)) continue;
                    BlockPos top = surface(level, zone, column);
                    BlockState at = level.getBlockState(top.below());
                    if (!(at.is(Blocks.FARMLAND) || WorkerJobs.tillable(at)) || !level.getBlockState(top).isAir() || hasWater(level, top.below())) continue;
                    state.status = "building";
                    if (!WorkerJobs.goTo(level, npc, top.below(), state)) return true;
                    level.setBlock(top.below(), Blocks.WATER.defaultBlockState(), 3);
                    level.playSound(null, top.below(), SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 1.0F, 1.0F);
                    npc.swing(InteractionHand.MAIN_HAND, true);
                    state.cooldown = 10;
                    return true;
                }
            }
        }
        // pits and holes in the field: filled up to the field's level with dirt (from the bag or the stores)
        if (zone.job == WorkZoneData.Job.FARM && fillPit(level, npc, zone, state, edge)) return true;
        // fence round the edge, one gate; a ranch: fences between its pens too, and a Fuin gate to each pen (people
        // pass it, animals do not)
        boolean ranch = zone.job == WorkZoneData.Job.RANCH;
        java.util.Set<BlockPos> gates = ranch && zone.box != null ? RanchAnimals.gates(zone) : java.util.Set.of();
        if (gates.isEmpty()) {
            BlockPos one = gateColumn(zone, edge);
            if (one != null) gates = java.util.Set.of(one);
        }
        // the kinds (so the pens) changed: the old dividers come down first
        if (ranch) {
            for (BlockPos column : RanchAnimals.oldDividers(zone)) {
                if (!level.isLoaded(column)) continue;
                BlockPos post = surface(level, zone, column).below();
                BlockState old = level.getBlockState(post);
                if (!old.is(BlockTags.FENCES) && !(old.getBlock() instanceof FuinGateBlock)) continue;
                state.status = "building";
                if (!WorkerJobs.goTo(level, npc, post, state)) return true;
                WorkerJobs.harvest(level, npc, post);   // the fence goes back into the bag
                state.cooldown = 4;
                return true;
            }
        }
        // what is missing is asked for, and the rest of the fence built meanwhile (it stopped at the first gate it had
        // no gate for: a ranch with 640 fences in its chest stood idle beside two short stretches of fence)
        String missing = null;
        for (BlockPos column : fenceLine(zone)) {
            if (!level.isLoaded(column)) continue;
            BlockPos at = surface(level, zone, column);
            BlockState below = level.getBlockState(at.below());
            // a gate (an old one too) opens across the fence line: facing out of the zone
            if (below.is(BlockTags.FENCE_GATES) && below.hasProperty(FenceGateBlock.FACING)) {
                Direction out = outward(zone, column);
                if (out != null && below.getValue(FenceGateBlock.FACING).getAxis() != out.getAxis()) {
                    level.setBlock(at.below(), below.setValue(FenceGateBlock.FACING, out), 3);
                }
                continue;
            }
            if (below.getBlock() instanceof ChestBlock || below.getBlock() instanceof FuinGateBlock) continue;
            boolean isGate = gates.contains(column);
            java.util.function.Predicate<ItemStack> gateItem = ranch ? stack -> stack.is(ModItems.FUIN_GATE.get()) : stack -> stack.is(ItemTags.FENCE_GATES);
            boolean gateAtHand = isGate && (WorkerJobs.has(npc, gateItem) || WorkerJobs.storeHas(level, zone, gateItem));
            BlockPos target = at;
            if (isGate && !gateAtHand) missing = ranch ? "message.work.need_fuin_gate" : "message.work.need_gate";
            if (below.is(BlockTags.FENCES)) {
                // a fence standing in for a gate that had not come yet: swapped for the gate now that there is one
                if (!gateAtHand) continue;
                target = at.below();
            } else if (!level.getBlockState(at).canBeReplaced() || !level.getFluidState(at).isEmpty()) {
                continue;
            }
            // no gate yet: a fence closes the gap meanwhile (an open gap lets the animals out)
            java.util.function.Predicate<ItemStack> item = gateAtHand ? gateItem : stack -> stack.is(ItemTags.FENCES);
            if (!WorkerJobs.has(npc, item)) {
                if (!WorkerJobs.storeHas(level, zone, item)) {
                    missing = "message.work.need_fence";
                    continue;
                }
                if (!WorkerJobs.fetch(level, npc, zone, state, item, gateAtHand ? 1 : 32, "message.work.need_fence")) return true;
            }
            state.status = "building";
            if (!WorkerJobs.goTo(level, npc, target, state)) return true;
            ItemStack piece = WorkerJobs.takeOne(npc, item);
            if (!(piece.getItem() instanceof BlockItem block)) return true;
            if (!target.equals(at)) WorkerJobs.keep(npc, new ItemStack(level.getBlockState(target).getBlock().asItem()));   // the stand-in fence back
            BlockState placed = block.getBlock().defaultBlockState();
            Direction out = outward(zone, column);
            if (gateAtHand && placed.hasProperty(FenceGateBlock.FACING)) placed = placed.setValue(FenceGateBlock.FACING, out != null ? out : Direction.SOUTH);
            level.setBlock(target, placed, 3);
            level.playSound(null, target, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            npc.swing(InteractionHand.MAIN_HAND, true);
            state.cooldown = 6;
            return true;
        }
        if (missing != null && level.getGameTime() >= state.nextComplaint) WorkerJobs.complain(level, npc, state, missing);
        return false;
    }

    /** The side of an edge column that leaves the zone (the way its gate faces), or null. */
    static Direction outward(WorkZoneData.Zone zone, BlockPos column) {
        for (Direction side : Direction.Plane.HORIZONTAL) if (!inside(zone, column.relative(side))) return side;
        return null;
    }

    /**
     * Where a 9x9 cell's water goes: its centre, or (the chest or the work block standing there) the nearest plain
     * ground round it, so the middle of the field is watered and tilled too. Null when there is none.
     */
    private static BlockPos waterColumn(ServerLevel level, WorkZoneData.Zone zone, java.util.Set<BlockPos> edge, BlockPos center) {
        for (int r = 0; r <= 2; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    BlockPos column = center.offset(dx, 0, dz);
                    if (!inside(zone, column) || edge.contains(column) || !level.isLoaded(column)) continue;
                    BlockPos top = surface(level, zone, column);
                    BlockState at = level.getBlockState(top.below());
                    if (!level.getBlockState(top).isAir()) continue;   // a crop or anything standing there stays
                    if (at.is(Blocks.GRASS_BLOCK) || at.is(Blocks.DIRT) || at.is(Blocks.FARMLAND) || at.is(BlockTags.SAND) || WorkerJobs.tillable(at)) return column;
                }
            }
        }
        return null;
    }

    /** The field's level: the ground under the work block, else the middle column's ground. */
    static int fieldY(ServerLevel level, WorkZoneData.Zone zone) {
        if (zone.site != null) return zone.site.getY() - 1;
        return surface(level, zone, zone.center()).getY() - 1;
    }

    /**
     * One pit (ground lower than the field, not water) filled by a block of dirt; true while busy with it. Dirt from
     * the bag or the stores; none: the farmer says so and farms meanwhile.
     */
    private static boolean fillPit(ServerLevel level, NarutoNpcEntity npc, WorkZoneData.Zone zone, WorkerJobs.State state, java.util.Set<BlockPos> edge) {
        int fieldY = fieldY(level, zone);
        BoundingBox bounds = zone.bounds(0, 0);
        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                BlockPos column = new BlockPos(x, 0, z);
                if (!inside(zone, column) || edge.contains(column) || !level.isLoaded(column)) continue;
                BlockPos top = surface(level, zone, column);
                if (top.getY() > fieldY || top.getY() < fieldY - 4 || !level.getFluidState(top.below()).isEmpty() || !level.getFluidState(top).isEmpty()) continue;
                java.util.function.Predicate<ItemStack> dirt = stack -> stack.is(Items.DIRT);
                if (!WorkerJobs.has(npc, dirt)) {
                    if (!WorkerJobs.storeHas(level, zone, dirt)) {
                        if (level.getGameTime() >= state.nextComplaint) WorkerJobs.complain(level, npc, state, "message.work.need_dirt");
                        return false;
                    }
                    if (!WorkerJobs.fetch(level, npc, zone, state, dirt, 32, "message.work.need_dirt")) return true;
                }
                state.status = "building";
                if (!WorkerJobs.goTo(level, npc, top, state)) return true;
                WorkerJobs.takeOne(npc, dirt);
                level.setBlock(top, Blocks.DIRT.defaultBlockState(), 3);
                level.playSound(null, top, SoundEvents.GRAVEL_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                npc.swing(InteractionHand.MAIN_HAND, true);
                state.cooldown = 6;
                return true;
            }
        }
        return false;
    }

    private static boolean hasWater(ServerLevel level, BlockPos ground) {
        for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-4, -1, -4), ground.offset(4, 1, 4))) {
            if (level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)) return true;
        }
        return false;
    }
}
