package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * What a work block's job needs, for its screen: each thing its workers take from the stores (a hoe, seeds, a
 * fence...), how many the stores hold now, and whether a worker is waiting for it this moment (its status says
 * so). Also how many stores the zone reaches and how much is in them. The screen asks every two seconds.
 */
public final class WorkSiteReport {
    private WorkSiteReport() {
    }

    /** One thing the job uses: its picture, the status a worker shows while it lacks it, the stores' count. */
    public record Supply(ResourceLocation item, String status, int have, int need) { }

    private record Need(Item icon, String status, Predicate<ItemStack> wanted) { }

    /** The things each job takes from the stores (what its workers say they lack). */
    private static List<Need> needs(WorkZoneData.Zone zone) {
        List<Need> needs = new ArrayList<>();
        boolean chest = zone.outputChest == null;
        switch (zone.job) {
            case FARM -> {
                if (chest) needs.add(new Need(Items.CHEST, "need_chest", s -> s.is(Items.CHEST)));
                needs.add(new Need(Items.IRON_HOE, "need_hoe", WorkerJobs::isHoe));
                needs.add(new Need(Items.WHEAT_SEEDS, "need_seeds", s -> WorkerJobs.sown(zone, s)));
                if (zone.buildFarm) {
                    needs.add(new Need(Items.OAK_FENCE, "need_fence", s -> s.is(ItemTags.FENCES)));
                    needs.add(new Need(Items.OAK_FENCE_GATE, "need_gate", s -> s.is(ItemTags.FENCE_GATES)));
                    needs.add(new Need(Items.DIRT, "need_dirt", s -> s.is(Items.DIRT)));
                }
            }
            case FOREST -> {
                needs.add(new Need(Items.IRON_AXE, "need_axe", WorkerJobs::isAxe));
                needs.add(new Need(Items.OAK_SAPLING, "need_sapling", s -> s.is(ItemTags.SAPLINGS)));
            }
            case MINE -> {
                needs.add(new Need(Items.IRON_PICKAXE, "need_pickaxe", WorkerJobs::isPickaxe));
                needs.add(new Need(Items.IRON_SHOVEL, "need_shovel", WorkerJobs::isShovel));
                needs.add(new Need(Items.IRON_AXE, "need_axe", WorkerJobs::isAxe));
                needs.add(new Need(Items.TORCH, "need_torch", s -> s.is(Items.TORCH)));
                needs.add(new Need(Items.COBBLESTONE, "need_filler", s -> s.is(Items.COBBLESTONE) || s.is(Items.DIRT)));
            }
            case RANCH -> {
                if (chest) needs.add(new Need(Items.CHEST, "need_chest", s -> s.is(Items.CHEST)));
                needs.add(new Need(Items.WHEAT, "need_feed", WorkerJobs::isFeed));
                if (zone.buildFarm) {   // a ranch's pens: fences between them too, and a Fuin gate to each
                    needs.add(new Need(Items.OAK_FENCE, "need_fence", s -> s.is(ItemTags.FENCES)));
                    needs.add(new Need(ModItems.FUIN_GATE.get(), "need_fuin_gate", s -> s.is(ModItems.FUIN_GATE.get())));
                }
            }
            case GATHER -> {
                needs.add(new Need(Items.IRON_PICKAXE, "need_pickaxe", WorkerJobs::isPickaxe));
                needs.add(new Need(Items.IRON_AXE, "need_axe", WorkerJobs::isAxe));
                needs.add(new Need(Items.IRON_SHOVEL, "need_shovel", WorkerJobs::isShovel));
            }
            case CRAFT -> {
                // the station is not taken from the stores: it stands in the zone (counted there, below)
                needs.add(new Need(Items.CRAFTING_TABLE, "need_station", s -> false));
                needs.add(new Need(Items.OAK_PLANKS, "need_materials", s -> s.is(ItemTags.PLANKS) || s.is(ItemTags.LOGS)));
            }
            default -> { }
        }
        return needs;
    }

    static Report report(ServerLevel level, WorkZoneData.Zone zone) {
        List<Container> stores = WorkerJobs.stores(level, zone, new ArrayList<>());
        int total = 0;
        for (Container store : stores) {
            for (int slot = 0; slot < store.getContainerSize(); slot++) total += store.getItem(slot).getCount();
        }
        // the workers here that are loaded: what each is doing, and what they already carry
        List<String> statuses = new ArrayList<>();
        List<NarutoNpcEntity> here = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof NarutoNpcEntity npc && npc.workZone() == zone.id) {
                statuses.add(npc.workState().status);
                here.add(npc);
            }
        }
        int[] field = field(level, zone);
        List<Supply> supplies = new ArrayList<>();
        for (Need need : needs(zone)) {
            int have = 0;
            for (Container store : stores) {
                for (int slot = 0; slot < store.getContainerSize(); slot++) {
                    ItemStack stack = store.getItem(slot);
                    if (need.wanted.test(stack)) have += stack.getCount();
                }
            }
            if (need.status.equals("need_station")) {   // tables and furnaces standing in the zone
                var stations = CrafterJob.stations(level, zone);
                have = stations.tables().size() + stations.furnaces().size();
            }
            boolean tool = need.status.equals("need_hoe") || need.status.equals("need_axe") || need.status.equals("need_pickaxe")
                    || need.status.equals("need_shovel");
            if (tool) {   // a tool in a worker's hands or bag counts too
                for (NarutoNpcEntity npc : here) {
                    if (need.wanted.test(npc.getMainHandItem())) have++;
                    for (int slot = 0; slot < npc.bag().getContainerSize(); slot++) if (need.wanted.test(npc.bag().getItem(slot))) have++;
                }
            }
            int want = switch (need.status) {
                case "need_fuin_gate" -> field[2];
                case "need_hoe", "need_axe", "need_pickaxe", "need_shovel" -> Math.max(1, zone.workers.size());   // one each
                case "need_seeds" -> field[0];
                case "need_fence" -> field[1];
                case "need_gate" -> field[2];
                case "need_dirt" -> field[3];
                case "need_chest" -> zone.localChest != null || !WorkerJobs.zoneChests(level, zone).isEmpty() ? 0 : 1;   // one placed in the zone will do
                case "need_feed", "need_materials" -> 16;
                case "need_torch" -> 32;
                case "need_filler" -> 16;
                case "need_sapling" -> 4;
                default -> 1;
            };
            supplies.add(new Supply(BuiltInRegistries.ITEM.getKey(need.icon), need.status, have, want));
        }
        return new Report(zone.id, supplies, statuses, stores.size(), total, zone.outputChest != null || zone.localChest != null);
    }

    /**
     * A farm's or ranch's ground, counted in loaded chunks: spots still to sow (empty farmland, or bare grass or dirt
     * inside the fence line), fence posts still missing on the edge, and whether the gate is missing (1) or not (0).
     * Zones too big to count give -1s.
     */
    static int[] field(ServerLevel level, WorkZoneData.Zone zone) {
        if (zone.job != WorkZoneData.Job.FARM && zone.job != WorkZoneData.Job.RANCH) return new int[] {0, 0, 0, 0, 0};
        net.minecraft.world.level.levelgen.structure.BoundingBox bounds = zone.bounds(0, 0);
        if ((long) (bounds.maxX() - bounds.minX() + 1) * (bounds.maxZ() - bounds.minZ() + 1) > 40_000) return new int[] {-1, -1, -1, -1, -1};
        java.util.Set<net.minecraft.core.BlockPos> edge = FarmLayout.fenceLine(zone);
        boolean ranch = zone.job == WorkZoneData.Job.RANCH;
        java.util.Set<net.minecraft.core.BlockPos> gateSpots = ranch ? RanchAnimals.gates(zone) : java.util.Set.of();
        int sow = 0, fence = 0, pits = 0, gatesMissing = 0, gaps = 0, fieldY = zone.job == WorkZoneData.Job.FARM ? FarmLayout.fieldY(level, zone) : 0;
        boolean gate = false;
        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                net.minecraft.core.BlockPos column = new net.minecraft.core.BlockPos(x, 0, z);
                if (!FarmLayout.inside(zone, column) || !level.hasChunk(x >> 4, z >> 4)) continue;
                // the zone's own top (a box zone under a roof, or sunk in the ground, is not read off the world's top)
                net.minecraft.core.BlockPos top = FarmLayout.surface(level, zone, column);
                net.minecraft.world.level.block.state.BlockState below = level.getBlockState(top.below());
                if (edge.contains(column)) {
                    if (ranch && gateSpots.contains(column)) {   // each pen's Fuin gate
                        if (!(below.getBlock() instanceof FuinGateBlock) && !below.is(net.minecraft.tags.BlockTags.FENCE_GATES)) {
                            gatesMissing++;
                            if (!below.is(net.minecraft.tags.BlockTags.FENCES)) gaps++;   // a fence standing in for the gate closes it
                        }
                        continue;
                    }
                    if (below.is(net.minecraft.tags.BlockTags.FENCE_GATES)) gate = true;
                    else if (!below.is(net.minecraft.tags.BlockTags.FENCES)) fence++;
                    continue;
                }
                if (zone.job == WorkZoneData.Job.FARM && level.getBlockState(top).isAir()
                        && (below.is(net.minecraft.world.level.block.Blocks.FARMLAND) || WorkerJobs.tillable(below))
                        && WorkerJobs.sowable(zone, top.below()) != null) sow++;
                if (zone.job == WorkZoneData.Job.FARM && zone.buildFarm && top.getY() <= fieldY && top.getY() >= fieldY - 4
                        && level.getFluidState(top.below()).isEmpty()) pits += fieldY + 1 - top.getY();
            }
        }
        // [4]: gaps an animal could walk out of (fence posts missing, gates neither there nor stood in for)
        if (ranch && !gateSpots.isEmpty()) return new int[] {sow, fence, gatesMissing, pits, fence + gaps};
        // the gate takes one of the fence's places
        return new int[] {sow, gate ? fence : Math.max(0, fence - 1), gate ? 0 : 1, pits, fence};
    }

    /** Client to server: the report for this zone, please. */
    public record Ask(int zone) {
        public static void encode(Ask p, FriendlyByteBuf buf) { buf.writeVarInt(p.zone); }
        public static Ask decode(FriendlyByteBuf buf) { return new Ask(buf.readVarInt()); }
        public static void handle(Ask p, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null) return;
                WorkZoneData.Zone zone = WorkZoneData.get(player.getServer()).zone(p.zone);
                ServerLevel level = zone == null ? null : player.getServer().getLevel(zone.dimension);
                if (level == null || !WorkZones.canManage(player, zone)) return;
                ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), report(level, zone));
            });
            context.get().setPacketHandled(true);
        }
    }

    /** Server to client: a zone's supplies, its workers' statuses, its stores (how many, how many items, own chest). */
    public record Report(int zone, List<Supply> supplies, List<String> statuses, int stores, int items, boolean ownChest) {
        public static void encode(Report p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.zone);
            buf.writeVarInt(p.supplies.size());
            for (Supply s : p.supplies) {
                buf.writeResourceLocation(s.item);
                buf.writeUtf(s.status, 32);
                buf.writeVarInt(s.have);
                buf.writeVarInt(s.need + 1);   // -1 (too big to count) travels as 0
            }
            buf.writeVarInt(p.statuses.size());
            p.statuses.forEach(s -> buf.writeUtf(s, 32));
            buf.writeVarInt(p.stores);
            buf.writeVarInt(p.items);
            buf.writeBoolean(p.ownChest);
        }

        public static Report decode(FriendlyByteBuf buf) {
            int zone = buf.readVarInt();
            int n = Math.min(buf.readVarInt(), 32);
            List<Supply> supplies = new ArrayList<>(n);
            for (int i = 0; i < n; i++) supplies.add(new Supply(buf.readResourceLocation(), buf.readUtf(32), buf.readVarInt(), buf.readVarInt() - 1));
            int m = Math.min(buf.readVarInt(), 64);
            List<String> statuses = new ArrayList<>(m);
            for (int i = 0; i < m; i++) statuses.add(buf.readUtf(32));
            return new Report(zone, supplies, statuses, buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
        }

        public static void handle(Report p, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                org.narutoshinobinations.mod.client.WorkSiteScreen.receiveReport(p);
                org.narutoshinobinations.mod.client.WorkforceScreen.receiveReport(p);
            });
            context.get().setPacketHandled(true);
        }
    }
}
