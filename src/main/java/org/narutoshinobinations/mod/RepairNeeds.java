package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * The block count of the village's repair (N, repair tab): what differs from the save in use, kept on the server
 * between looks so it shows at once.
 * <ul>
 * <li>Live: any block that changes in a counted piece (broken, placed, blown up, burnt, put back by a repairer) is
 * compared with the save at the end of that tick, so the count moves the moment something happens.</li>
 * <li>Full count: the whole save is compared with the world, a few milliseconds of each tick (seconds for a
 * village), when the tab is first opened, when the player asks ("Count blocks"), and again after fifteen minutes
 * (for what is not seen live, like flowing water). Its progress shows in the tab.</li>
 * </ul>
 * Those who keep the tab open get the village's totals twice a second: each missing block's item and count, what
 * the stores hold of it, how many wrong blocks are to be broken, and up to 256 of the spots for the map.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class RepairNeeds {
    private static final int SPOTS = 256, KEEP_ASKING = 200, SEND_EVERY = 10, TOUCH_PER_TICK = 20_000;
    private static final long BUDGET_NS = 6_000_000L, STALE = 20L * 60 * 15;

    /** A block that differs from the save: the item to put back (air: nothing) and whether something is to be broken. */
    record Wrong(Item item, boolean toBreak) { }

    private static final class Scan {
        String snapshot = "";
        int index;
        boolean running;
        /** Game time of the last full count (0: never). */
        long doneAt;
        /** The count shown (kept live); the full count being made. */
        final Map<Long, Wrong> wrong = new HashMap<>(), fresh = new HashMap<>();
    }

    /** One count for each piece and save ("12/slot2"): the tab shows the save picked there, not only the one in use. */
    private static final Map<String, Scan> SCANS = new HashMap<>();
    /** Who keeps the repair tab open: when they last asked, and which save (1-3) they look at. */
    private record Asker(long at, int slot) { }
    private static final Map<UUID, Asker> ASKERS = new HashMap<>();

    private static String key(int zone, String snapshot) {
        return zone + "/" + snapshot;
    }

    private static int zoneOf(String key) {
        return Integer.parseInt(key.substring(0, key.indexOf('/')));
    }
    private static final Map<ResourceKey<Level>, Set<Long>> TOUCHED = new HashMap<>();

    private RepairNeeds() {
    }

    private static List<WorkZoneData.Zone> repairZones(MinecraftServer server, String village) {
        List<WorkZoneData.Zone> zones = new ArrayList<>();
        for (WorkZoneData.Zone zone : WorkZoneData.get(server).zonesOf(village)) if (zone.job == WorkZoneData.Job.REPAIR) zones.add(zone);
        return zones;
    }

    /** The tab asks (every few seconds while open); {@code recount}: the "Count blocks" button. */
    static void ask(ServerPlayer player, boolean recount, int slot) {
        if (!WorkZones.canManageWork(player)) return;
        MinecraftServer server = player.getServer();
        long now = server.overworld().getGameTime();
        slot = Math.max(1, Math.min(3, slot));
        ASKERS.put(player.getUUID(), new Asker(now, slot));
        for (WorkZoneData.Zone zone : repairZones(server, ShinobiWorkforceData.villageKey(player))) watch(zone, RepairJob.slot(slot), recount, now);
        send(server, player, slot);
    }

    /** Starts keeping a piece's count against a save, and a full count when it has none yet, is old, or {@code recount}. */
    static void watch(WorkZoneData.Zone zone, String snapshot, boolean recount, long now) {
        Scan scan = SCANS.computeIfAbsent(key(zone.id, snapshot), id -> new Scan());
        scan.snapshot = snapshot;
        if (recount || !scan.running && (scan.doneAt == 0 || now - scan.doneAt > STALE)) restart(scan);
    }

    /** A save was written again: what was counted against the old one is dropped. */
    static void saved(WorkZoneData.Zone zone, String snapshot) {
        SCANS.remove(key(zone.id, snapshot));
    }

    private static void restart(Scan scan) {
        scan.running = true;
        scan.index = 0;
        scan.fresh.clear();
    }

    /** Every block change that tells its neighbours (breaking, placing, explosions, fire, repairers) is checked. */
    @SubscribeEvent
    public static void changed(BlockEvent.NeighborNotifyEvent event) {
        if (SCANS.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) return;
        TOUCHED.computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(event.getPos().asLong());
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !SCANS.isEmpty()) step(event.getServer());
    }

    /** One tick of counting: the changed blocks, a slice of the running full counts, the totals to those who look. */
    static void step(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        WorkZoneData data = WorkZoneData.get(server);
        SCANS.keySet().removeIf(id -> data.zone(zoneOf(id)) == null);
        ASKERS.entrySet().removeIf(e -> now - e.getValue().at() > KEEP_ASKING || server.getPlayerList().getPlayer(e.getKey()) == null);
        // the changed blocks, in the pieces that hold them
        for (Map.Entry<ResourceKey<Level>, Set<Long>> entry : TOUCHED.entrySet()) {
            ServerLevel level = server.getLevel(entry.getKey());
            Iterator<Long> it = entry.getValue().iterator();
            for (int n = 0; it.hasNext() && n < TOUCH_PER_TICK; n++) {
                long packed = it.next();
                it.remove();
                if (level != null) touched(level, data, BlockPos.of(packed));
            }
        }
        // the running full counts, a few milliseconds' worth
        long deadline = System.nanoTime() + BUDGET_NS;
        for (Map.Entry<String, Scan> entry : SCANS.entrySet()) {
            Scan scan = entry.getValue();
            WorkZoneData.Zone zone = data.zone(zoneOf(entry.getKey()));
            ServerLevel level = server.getLevel(zone.dimension);
            if (level == null) continue;
            if (!scan.running || System.nanoTime() > deadline) continue;
            RepairJob.Snapshot snapshot = RepairJob.load(level, zone, scan.snapshot);
            if (snapshot == null) {
                scan.running = false;
                scan.wrong.clear();
                scan.doneAt = now;
                continue;
            }
            count(level, zone, snapshot, scan, deadline);
            if (scan.index >= volume(snapshot.box())) {
                scan.wrong.clear();
                scan.wrong.putAll(scan.fresh);
                scan.fresh.clear();
                scan.running = false;
                scan.doneAt = now;
            }
        }
        if (now % SEND_EVERY == 0) {
            for (Map.Entry<UUID, Asker> asker : ASKERS.entrySet()) {
                ServerPlayer player = server.getPlayerList().getPlayer(asker.getKey());
                if (player != null) send(server, player, asker.getValue().slot());
            }
        }
    }

    private static int volume(BoundingBox box) {
        return box.getXSpan() * box.getYSpan() * box.getZSpan();
    }

    /** Goes on with a full count until the deadline: the same block as saved is skipped before the slower checks. */
    private static void count(ServerLevel level, WorkZoneData.Zone zone, RepairJob.Snapshot snapshot, Scan scan, long deadline) {
        BoundingBox box = snapshot.box();
        int width = box.getXSpan(), depth = box.getZSpan(), volume = volume(box);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        LevelChunk chunk = null;
        int chunkX = Integer.MIN_VALUE, chunkZ = Integer.MIN_VALUE;
        while (scan.index < volume) {
            if ((scan.index & 1023) == 0 && System.nanoTime() > deadline) return;
            int i = scan.index++;
            BlockState want = snapshot.at(i);
            if (want.is(Blocks.STRUCTURE_VOID)) continue;
            int x = box.minX() + i % width, y = box.minY() + i / (width * depth), z = box.minZ() + i / width % depth;
            if (x >> 4 != chunkX || z >> 4 != chunkZ) {
                chunkX = x >> 4;
                chunkZ = z >> 4;
                // the whole village, loaded or not (as the save was made): a count that only saw the land around the
                // player changed as the player walked about
                chunk = level.getChunk(chunkX, chunkZ);
            }
            if (chunk == null) continue;
            pos.set(x, y, z);
            if (chunk.getBlockState(pos).getBlock() == want.getBlock()) continue;
            Wrong wrong = check(level, zone, snapshot, pos);
            if (wrong != null) scan.fresh.put(pos.asLong(), wrong);
        }
    }

    private static Wrong check(ServerLevel level, WorkZoneData.Zone zone, RepairJob.Snapshot snapshot, BlockPos pos) {
        if (!RepairJob.wrong(level, zone, snapshot, pos)) return null;
        BlockState want = snapshot.at(pos);
        return new Wrong(RepairJob.kind(want) == Blocks.AIR ? Items.AIR : RepairJob.material(want),
                RepairJob.kind(level.getBlockState(pos)) != Blocks.AIR);
    }

    /** A block changed: every counted piece holding it compares it with its save again. */
    private static void touched(ServerLevel level, WorkZoneData data, BlockPos pos) {
        for (Map.Entry<String, Scan> entry : SCANS.entrySet()) {
            WorkZoneData.Zone zone = data.zone(zoneOf(entry.getKey()));
            if (zone == null || !zone.dimension.equals(level.dimension()) || !zone.contains(pos)) continue;
            Scan scan = entry.getValue();
            RepairJob.Snapshot snapshot = RepairJob.load(level, zone, scan.snapshot);
            if (snapshot == null || !snapshot.box().isInside(pos)) continue;
            Wrong wrong = check(level, zone, snapshot, pos);
            long key = pos.asLong();
            if (wrong == null) scan.wrong.remove(key);
            else scan.wrong.put(key, wrong);
            // the full count already went past this block: it takes the change too
            BoundingBox box = snapshot.box();
            int index = ((pos.getY() - box.minY()) * box.getZSpan() + (pos.getZ() - box.minZ())) * box.getXSpan() + (pos.getX() - box.minX());
            if (scan.running && index < scan.index) {
                if (wrong == null) scan.fresh.remove(key);
                else scan.fresh.put(key, wrong);
            }
        }
    }

    /** For the self-test's report: blocks to break, and the most needed items with what the stores hold. */
    static String summary(MinecraftServer server, String village) {
        Map<Item, Integer> need = new LinkedHashMap<>();
        int toBreak = 0;
        List<WorkZoneData.Zone> zones = repairZones(server, village);
        for (WorkZoneData.Zone zone : zones) {
            Scan scan = SCANS.get(key(zone.id, zone.snapshot));
            if (scan == null) continue;
            for (Wrong w : scan.wrong.values()) {
                if (w.item() != Items.AIR) need.merge(w.item(), 1, Integer::sum);
                if (w.toBreak()) toBreak++;
            }
        }
        StringBuilder s = new StringBuilder("to break " + toBreak + ", to place:");
        ServerLevel level = zones.isEmpty() ? null : server.getLevel(zones.get(0).dimension);
        need.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(14).forEach(e -> {
            int have = level == null ? 0 : WorkerJobs.storeCount(level, zones.get(0), e.getKey());
            s.append(' ').append(BuiltInRegistries.ITEM.getKey(e.getKey()).getPath()).append(' ').append(e.getValue()).append('/').append(have)
                    .append(CrafterJob.how(level, e.getKey()) == 0 ? "!" : "");
        });
        return s.toString();
    }

    /** The village's totals, to one player. */
    private static void send(MinecraftServer server, ServerPlayer player, int slot) {
        String name = RepairJob.slot(slot);
        List<WorkZoneData.Zone> zones = repairZones(server, ShinobiWorkforceData.villageKey(player));
        Map<Item, Integer> need = new LinkedHashMap<>();
        List<Long> all = new ArrayList<>();
        int toBreak = 0, done = 0, total = 0, scanned = 0;
        boolean saved = false, running = false;
        long oldest = Long.MAX_VALUE;
        for (WorkZoneData.Zone zone : zones) {
            Scan scan = SCANS.get(key(zone.id, name));
            if (scan == null) continue;
            for (Map.Entry<Long, Wrong> e : scan.wrong.entrySet()) {
                if (e.getValue().item() != Items.AIR) need.merge(e.getValue().item(), 1, Integer::sum);
                if (e.getValue().toBreak()) toBreak++;
                all.add(e.getKey());
            }
            if (scan.doneAt != 0) {
                done++;
                oldest = Math.min(oldest, scan.doneAt);
            }
            ServerLevel level = server.getLevel(zone.dimension);
            RepairJob.Snapshot snapshot = level == null ? null : RepairJob.load(level, zone, name);
            saved |= snapshot != null;
            int volume = snapshot == null ? 0 : volume(snapshot.box());
            total += volume;
            scanned += scan.running ? Math.min(scan.index, volume) : volume;
            running |= scan.running;
        }
        // a fair spread of the spots for the map, however many there are
        List<Long> spots = new ArrayList<>();
        int stride = Math.max(1, all.size() / SPOTS);
        for (int i = 0; i < all.size() && spots.size() < SPOTS; i += stride) spots.add(all.get(i));
        // what the stores hold (the village's stores, seen from its first piece)
        Map<Item, Integer> have = new HashMap<>();
        if (!zones.isEmpty() && !need.isEmpty()) {
            ServerLevel level = server.getLevel(zones.get(0).dimension);
            if (level != null) {
                for (Container store : WorkerJobs.stores(level, zones.get(0), new ArrayList<>())) {
                    for (int i = 0; i < store.getContainerSize(); i++) {
                        if (!store.getItem(i).isEmpty()) have.merge(store.getItem(i).getItem(), store.getItem(i).getCount(), Integer::sum);
                    }
                }
            }
        }
        List<Need> needs = new ArrayList<>();
        need.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(128)
                .forEach(e -> needs.add(new Need(BuiltInRegistries.ITEM.getKey(e.getKey()), e.getValue(), have.getOrDefault(e.getKey(), 0))));
        int progress = running && total > 0 ? (int) Math.min(99, (long) scanned * 100 / total) : -1;
        long now = server.overworld().getGameTime();
        int age = done == 0 || done < zones.size() ? -1 : (int) ((now - oldest) / 20);
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Packet(slot, needs, spots, toBreak, saved, progress, age, all.size()));
    }

    /** For tests: how many blocks of a piece differ from its save, and the items needed. */
    static int wrongCount(WorkZoneData.Zone zone) {
        Scan scan = SCANS.get(key(zone.id, zone.snapshot));
        return scan == null ? -1 : scan.wrong.size();
    }

    /** The blocks of a piece known to differ from its save in use, once a full count is done (kept live); else null. */
    static java.util.Collection<Long> known(WorkZoneData.Zone zone) {
        Scan scan = SCANS.get(key(zone.id, zone.snapshot));
        return scan == null || scan.doneAt == 0 || scan.running ? null : new ArrayList<>(scan.wrong.keySet());
    }

    static boolean counted(WorkZoneData.Zone zone) {
        Scan scan = SCANS.get(key(zone.id, zone.snapshot));
        return scan != null && scan.doneAt != 0 && !scan.running;
    }

    static void forget(WorkZoneData.Zone zone) {
        SCANS.keySet().removeIf(k -> zoneOf(k) == zone.id);
    }

    public record Need(ResourceLocation item, int need, int have) { }

    /**
     * Server to client: the village's repair count. {@code progress}: 0-99 while a full count runs, else -1;
     * {@code age}: seconds since the last full count (-1: not counted yet); {@code wrong}: blocks that differ.
     */
    public record Packet(int slot, List<Need> needs, List<Long> spots, int toBreak, boolean hasSnapshot, int progress, int age, int wrong) {
        public static void encode(Packet p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.slot);
            buf.writeVarInt(p.needs.size());
            for (Need n : p.needs) {
                buf.writeResourceLocation(n.item);
                buf.writeVarInt(n.need);
                buf.writeVarInt(n.have);
            }
            buf.writeVarInt(p.spots.size());
            p.spots.forEach(buf::writeLong);
            buf.writeVarInt(p.toBreak);
            buf.writeBoolean(p.hasSnapshot);
            buf.writeVarInt(p.progress);
            buf.writeVarInt(p.age);
            buf.writeVarInt(p.wrong);
        }

        public static Packet decode(FriendlyByteBuf buf) {
            int slot = buf.readVarInt();
            int count = Math.min(buf.readVarInt(), 128);
            List<Need> needs = new ArrayList<>(count);
            for (int i = 0; i < count; i++) needs.add(new Need(buf.readResourceLocation(), buf.readVarInt(), buf.readVarInt()));
            int spotCount = Math.min(buf.readVarInt(), SPOTS);
            List<Long> spots = new ArrayList<>(spotCount);
            for (int i = 0; i < spotCount; i++) spots.add(buf.readLong());
            return new Packet(slot, needs, spots, buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        public static void handle(Packet p, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> org.narutoshinobinations.mod.client.WorkforceScreen.receiveNeeds(p));
            context.get().setPacketHandled(true);
        }
    }

    /** Client to server: "show me the village's repair count" (again every few seconds while shown); recount: count again now. */
    public record Ask(boolean recount, int slot) {
        public static void encode(Ask p, FriendlyByteBuf buf) {
            buf.writeBoolean(p.recount);
            buf.writeVarInt(p.slot);
        }
        public static Ask decode(FriendlyByteBuf buf) { return new Ask(buf.readBoolean(), buf.readVarInt()); }
        public static void handle(Ask p, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                if (context.get().getSender() != null) ask(context.get().getSender(), p.recount, p.slot);
            });
            context.get().setPacketHandled(true);
        }
    }
}
