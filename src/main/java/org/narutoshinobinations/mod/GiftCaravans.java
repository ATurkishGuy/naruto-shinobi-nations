package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Gifts between villages, carried by a team of the village (the Kage picks one to four of its people).
 * <ol>
 * <li>Out: the team walks out of its village toward the other one (up to fifteen seconds).</li>
 * <li>The road: shinobi-style, it flickers ahead 48 blocks every two seconds (the land under it loaded as it goes).</li>
 * <li>The gate (the edge of the other village's land nearest the senders): up to three of that village come out to
 * meet it, its Kage first when near; a player Kage of that village standing near the gate is met instead. Whoever
 * meets it takes the gift: it goes into that village's storage and the relation gains its points.</li>
 * <li>Home: a puff of smoke, back where each set out, back to its job.</li>
 * </ol>
 * What can go wrong, and what then: nobody comes to the gate in a minute (the gift is left in the storage anyway);
 * war declared on the way, the other village gone, its storage locked or full (the team brings the gift home, into
 * its own village's storage, or drops it where it stands if that is full too); a carrier killed (the rest go on; if
 * all are killed the gift falls where the last fell); a carrier taken into a squad or lost (it leaves the team); the
 * server stopped on the way (the trip is saved and goes on). Nobody is in two teams; a village sends three at most
 * at a time. The gift leaves the Kage's bag when the team sets out.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class GiftCaravans extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_gift_caravans";
    public static final int MAX_CARRIERS = 4;
    static final int MAX_PER_VILLAGE = 3, HOP = 48, GREETERS = 3;
    private static final long DEPART_TICKS = 300, GATE_WAIT = 1200, HOME_DELAY = 60, LOST_TICKS = 1200;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("naruto_gift", java.util.Comparator.comparingLong(ChunkPos::toLong), 100);

    enum Phase { OUT, ROAD, GATE, HOME }

    static final class Caravan {
        int id;
        String source = "", target = "", giftKey = "";
        int score;
        UUID sender;
        final List<ItemStack> items = new ArrayList<>();
        /** Each carrier: where it set out from, its job then, where it was last seen, and when. */
        final Map<UUID, BlockPos> start = new LinkedHashMap<>(), last = new HashMap<>();
        final Map<UUID, Integer> job = new HashMap<>();
        final Map<UUID, Long> seen = new HashMap<>();
        final List<UUID> greeters = new ArrayList<>();
        ResourceKey<Level> dimension = Level.OVERWORLD;
        BlockPos gate = BlockPos.ZERO;
        /** Where the last carrier to fall fell (the gift drops there when none is left). */
        BlockPos fell;
        Phase phase = Phase.OUT;
        long phaseAt;
        boolean delivered;
    }

    private final Map<Integer, Caravan> caravans = new LinkedHashMap<>();
    private int nextId = 1;

    public static GiftCaravans get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(GiftCaravans::load, GiftCaravans::new, DATA_NAME);
    }

    Caravan caravan(int id) {
        return caravans.get(id);
    }

    int count() {
        return caravans.size();
    }

    java.util.Collection<Caravan> caravans() {
        return caravans.values();
    }

    /** For tests: a trip started by hand. */
    void add(Caravan c) {
        c.id = nextId++;
        caravans.put(c.id, c);
        for (UUID id : c.start.keySet()) c.seen.put(id, 0L);
    }

    // ------------------------------------------------------------------ setting out

    /** Who may carry: the village's own, alive, not a clone or enemy, in no squad, in no other team. */
    static boolean canCarry(NarutoNpcEntity npc, String village) {
        return npc.isAlive() && !npc.isShadowClone() && !npc.getVariant().hostile() && npc.getCommanderUuid() == null
                && npc.giftCaravan == 0 && village.equals(npc.villageKey());
    }

    /** The gate: the other village's land chunk nearest the senders, at its middle, on the ground. Null: it has no land here. */
    static BlockPos gate(ServerLevel level, String target, BlockPos from) {
        long best = 0;
        double bestDist = Double.MAX_VALUE;
        for (long chunk : VillageLandData.get(level).all(target)) {
            double dx = (ChunkPos.getX(chunk) << 4) + 8 - from.getX(), dz = (ChunkPos.getZ(chunk) << 4) + 8 - from.getZ();
            if (dx * dx + dz * dz < bestDist) {
                bestDist = dx * dx + dz * dz;
                best = chunk;
            }
        }
        if (bestDist == Double.MAX_VALUE) return null;
        return ground(level, new BlockPos((ChunkPos.getX(best) << 4) + 8, 0, (ChunkPos.getZ(best) << 4) + 8));
    }

    /** The top of the ground at a column (its chunk loaded for it). */
    static BlockPos ground(ServerLevel level, BlockPos column) {
        level.getChunk(column.getX() >> 4, column.getZ() >> 4);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
    }

    /** The Kage sends a gift with these carriers; null if it set out, else why not (a message key). */
    static String send(ServerPlayer player, String targetKey, ServerboundVillageRelationActionPacket.Action action, List<UUID> chosen) {
        if (action == ServerboundVillageRelationActionPacket.Action.INSULT) return "message.kage_authority_required";
        MinecraftServer server = player.getServer();
        DiplomacyVillageRef source = DiplomacyVillageRef.forPlayer(player);
        DiplomacyVillageRef target = DiplomacyVillageRef.resolve(player.serverLevel(), targetKey);
        if (source == null || target == null || source.key().equals(target.key()) || !source.isActiveKage(player)) return "message.kage_authority_required";
        if (ServerboundVillageRelationActionPacket.atWar(player.serverLevel(), source, target)) return "message.gift.at_war";
        ServerboundVillageRelationActionPacket.Gift gift = ServerboundVillageRelationActionPacket.gift(action);
        if (ServerboundVillageRelationActionPacket.count(player, gift) < gift.amount()) {
            ServerboundVillageRelationActionPacket.missingGift(player, gift);
            return "";
        }
        VillageStorageData storage = VillageStorageData.get(player.serverLevel());
        if (storage.highestUnlockedTier(VillageStorageData.context(target)) <= 0) return "message.village_storage.target_locked";
        GiftCaravans data = get(server);
        int going = 0;
        for (Caravan c : data.caravans.values()) if (c.source.equals(source.key())) going++;
        if (going >= MAX_PER_VILLAGE) return "message.gift.too_many";
        // the carriers: all of the village, all loaded, all in one world, that world holding the other village's land
        List<NarutoNpcEntity> team = new ArrayList<>();
        for (UUID id : chosen) {
            if (team.size() >= MAX_CARRIERS) break;
            for (ServerLevel level : server.getAllLevels()) {
                if (level.getEntity(id) instanceof NarutoNpcEntity npc && canCarry(npc, source.key())) team.add(npc);
            }
        }
        if (team.isEmpty()) return "message.gift.no_carriers";
        ServerLevel level = (ServerLevel) team.get(0).level();
        team.removeIf(npc -> npc.level() != level);
        BlockPos gate = gate(level, target.key(), team.get(0).blockPosition());
        if (gate == null) {   // a village with no land in that world: the gift goes straight into its storage, as before
            ServerboundVillageRelationActionPacket.GiftResult result = ServerboundVillageRelationActionPacket.consumeAndDeposit(player, target, gift);
            if (result != ServerboundVillageRelationActionPacket.GiftResult.SUCCESS) return "";
            ServerboundVillageRelationActionPacket.credit(level, source, target, gift.score());
            player.sendSystemMessage(ModText.text("message.diplomacy.gift_sent", target.displayComponent(), gift.score()));
            return null;
        }
        Caravan c = data.start(level, source, target, gift.key(), gift.score(), player.getUUID(),
                ServerboundVillageRelationActionPacket.take(player, gift), team, gate);
        player.sendSystemMessage(ModText.text("message.gift.set_out", team.size(), target.displayComponent(),
                (int) Math.sqrt(team.get(0).blockPosition().distSqr(gate))));
        return null;
    }

    /** Sets a team out (all checks done): off their jobs, walking out toward the gate. */
    Caravan start(ServerLevel level, DiplomacyVillageRef source, DiplomacyVillageRef target, String giftKey, int score, UUID sender,
            List<ItemStack> items, List<NarutoNpcEntity> team, BlockPos gate) {
        Caravan c = new Caravan();
        c.id = nextId++;
        c.source = source.key();
        c.target = target.key();
        c.giftKey = giftKey;
        c.score = score;
        c.sender = sender;
        c.items.addAll(items);
        c.dimension = level.dimension();
        c.gate = gate;
        c.phaseAt = level.getServer().overworld().getGameTime();
        for (NarutoNpcEntity npc : team) {
            c.start.put(npc.getUUID(), npc.blockPosition());
            c.last.put(npc.getUUID(), npc.blockPosition());
            c.seen.put(npc.getUUID(), c.phaseAt);
            c.job.put(npc.getUUID(), npc.workZone());
            WorkZones.leave(npc);   // off its job for the trip (back to it at home)
            npc.setWorkZone(0);
            if (npc.isSleeping()) npc.stopSleeping();
            npc.giftCaravan = c.id;
            // out of the village, toward the other one
            Vec3 way = Vec3.atCenterOf(gate).subtract(npc.position()).multiply(1, 0, 1);
            Vec3 out = npc.position().add(way.normalize().scale(Math.min(32, way.length())));
            npc.giftWalk = BlockPos.containing(out);
        }
        caravans.put(c.id, c);
        setDirty();
        return c;
    }

    // ------------------------------------------------------------------ on the way

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 20 != 3) return;
        GiftCaravans data = get(event.getServer());
        if (data.caravans.isEmpty()) return;
        for (Caravan c : new ArrayList<>(data.caravans.values())) data.step(event.getServer(), c);
        data.setDirty();
    }

    /** One second of a trip. */
    void step(MinecraftServer server, Caravan c) {
        ServerLevel level = server.getLevel(c.dimension);
        long now = server.overworld().getGameTime();
        if (level == null) {
            finish(server, c, "message.gift.lost");
            return;
        }
        // the carriers: their land kept loaded, each one found and marked; the lost ones leave the team
        List<NarutoNpcEntity> team = new ArrayList<>();
        for (UUID id : new ArrayList<>(c.start.keySet())) {
            BlockPos at = c.last.get(id);
            level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(at), 2, new ChunkPos(at));
            if (level.getEntity(id) instanceof NarutoNpcEntity npc && npc.isAlive()) {
                if (npc.getCommanderUuid() != null) {   // taken into a squad on the way: it leaves the team
                    release(npc, c);
                    continue;
                }
                npc.giftCaravan = c.id;
                c.last.put(id, npc.blockPosition());
                c.seen.put(id, now);
                team.add(npc);
            } else if (now - c.seen.getOrDefault(id, now) > LOST_TICKS) {
                c.fell = at;
                drop(c, id);
            }
        }
        if (c.start.isEmpty()) {
            fail(server, c, level, null, "message.gift.all_lost");
            return;
        }
        if (team.isEmpty()) return;   // loading back in (after a restart): next second
        switch (c.phase) {
            case OUT -> {
                boolean out = team.stream().allMatch(npc -> npc.giftWalk == null || npc.blockPosition().distSqr(npc.giftWalk) < 16);
                if (out || now - c.phaseAt > DEPART_TICKS) next(c, Phase.ROAD, now);
            }
            case ROAD -> road(level, c, team, now);
            case GATE -> gate(server, level, c, team, now);
            case HOME -> {
                if (now - c.phaseAt >= HOME_DELAY) finish(server, c, null);
            }
        }
    }

    private static void next(Caravan c, Phase phase, long now) {
        c.phase = phase;
        c.phaseAt = now;
    }

    /** Every two seconds the team flickers ahead together, 48 blocks nearer the gate; near it, they walk the rest. */
    private void road(ServerLevel level, Caravan c, List<NarutoNpcEntity> team, long now) {
        NarutoNpcEntity lead = team.get(0);
        double left = Math.sqrt(lead.blockPosition().distSqr(c.gate));
        if (left <= 24) {
            next(c, Phase.GATE, now);
            for (NarutoNpcEntity npc : team) npc.giftWalk = c.gate;
            return;
        }
        if ((now - c.phaseAt) % 40 >= 20) return;
        Vec3 way = Vec3.atCenterOf(c.gate).subtract(lead.position()).multiply(1, 0, 1).normalize();
        Vec3 to = lead.position().add(way.scale(Math.min(HOP, left - 16)));
        for (int i = 0; i < team.size(); i++) {
            NarutoNpcEntity npc = team.get(i);
            BlockPos spot = ground(level, BlockPos.containing(to.x + (i % 2) * 2 - 1, 0, to.z + (i / 2) * 2 - 1));
            level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(spot), 2, new ChunkPos(spot));
            NarutoJutsuFxEntity.spawnSmoke(level, npc.position());
            npc.getNavigation().stop();
            npc.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            npc.giftWalk = null;
            c.last.put(npc.getUUID(), spot);
        }
    }

    /** At the gate: someone of the other village (or its Kage) comes out; whoever meets the team takes the gift. */
    private void gate(MinecraftServer server, ServerLevel level, Caravan c, List<NarutoNpcEntity> team, long now) {
        if (c.delivered) {
            if (now - c.phaseAt >= HOME_DELAY) next(c, Phase.HOME, now);
            return;
        }
        level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(c.gate), 3, new ChunkPos(c.gate));
        DiplomacyVillageRef source = DiplomacyVillageRef.resolve(level, c.source), target = DiplomacyVillageRef.resolve(level, c.target);
        if (target == null) {
            fail(server, c, level, team.get(0).blockPosition(), "message.gift.target_gone");
            return;
        }
        if (source != null && ServerboundVillageRelationActionPacket.atWar(level, source, target)) {
            fail(server, c, level, team.get(0).blockPosition(), "message.gift.war_on_way");
            return;
        }
        // a player Kage of that village near the gate: the team goes to them
        UUID kageId = target.activePlayerKage(level);
        ServerPlayer kage = kageId == null ? null : server.getPlayerList().getPlayer(kageId);
        if (kage != null && (kage.level() != level || kage.blockPosition().distSqr(c.gate) > 32 * 32)) kage = null;
        if (kage != null) {
            for (NarutoNpcEntity npc : team) npc.giftWalk = kage.blockPosition();
            for (NarutoNpcEntity npc : team) {
                if (npc.distanceToSqr(kage) <= 16) {
                    handOver(server, level, c, npc, source, target, kage.getDisplayName());
                    return;
                }
            }
        } else {
            // the other village's people near the gate come out to meet it: its Kage first, then the nearest
            c.greeters.removeIf(id -> !(level.getEntity(id) instanceof NarutoNpcEntity g) || !g.isAlive() || g.getTarget() != null);
            if (c.greeters.size() < GREETERS) {
                List<NarutoNpcEntity> near = new ArrayList<>();
                for (NarutoNpcEntity g : level.getEntitiesOfClass(NarutoNpcEntity.class, new net.minecraft.world.phys.AABB(c.gate).inflate(64))) {
                    if (g.isAlive() && !g.isShadowClone() && !g.getVariant().hostile() && g.getTarget() == null && g.giftCaravan == 0
                            && target.key().equals(g.villageKey()) && !c.greeters.contains(g.getUUID())) near.add(g);
                }
                near.sort(java.util.Comparator.comparing((NarutoNpcEntity g) -> VillageRosterData.rank(level, g, target.key()) != NinjaRank.KAGE)
                        .thenComparingDouble(g -> g.blockPosition().distSqr(c.gate)));
                for (NarutoNpcEntity g : near) {
                    if (c.greeters.size() >= GREETERS) break;
                    c.greeters.add(g.getUUID());
                    if (g.isSleeping()) g.stopSleeping();
                }
            }
            for (UUID id : c.greeters) if (level.getEntity(id) instanceof NarutoNpcEntity g) g.giftWalk = c.gate;
            for (NarutoNpcEntity npc : team) npc.giftWalk = c.gate;
            for (UUID id : c.greeters) {
                if (!(level.getEntity(id) instanceof NarutoNpcEntity g)) continue;
                for (NarutoNpcEntity npc : team) {
                    if (npc.distanceToSqr(g) <= 16) {
                        handOver(server, level, c, npc, source, target, g.getDisplayName());
                        return;
                    }
                }
            }
        }
        if (now - c.phaseAt > GATE_WAIT) handOver(server, level, c, team.get(0), source, target, null);   // nobody came: left at the gate
    }

    /** The gift changes hands: into the other village's storage, the points to the relation, word to both Kage. */
    private void handOver(MinecraftServer server, ServerLevel level, Caravan c, NarutoNpcEntity carrier, DiplomacyVillageRef source,
            DiplomacyVillageRef target, Component taker) {
        VillageStorageData storage = VillageStorageData.get(level);
        VillageStorageData.Context context = VillageStorageData.context(target);
        int tier = storage.highestUnlockedTier(context);
        if (tier <= 0 || !storage.deposit(context, tier, copy(c.items))) {
            fail(server, c, level, carrier.blockPosition(), tier <= 0 ? "message.gift.target_locked" : "message.gift.target_full");
            return;
        }
        c.items.clear();
        c.delivered = true;
        c.phaseAt = server.overworld().getGameTime();
        if (source != null) ServerboundVillageRelationActionPacket.credit(level, source, target, c.score);
        carrier.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, carrier.getX(), carrier.getY() + 1.2, carrier.getZ(), 12, 0.6, 0.4, 0.6, 0.0);
        for (UUID id : c.greeters) if (level.getEntity(id) instanceof NarutoNpcEntity g) g.giftWalk = null;
        Component gift = ModText.text("screen.village_management." + c.giftKey);
        tell(server, c.sender, taker == null ? ModText.text("message.gift.left_at_gate", gift, target.displayComponent(), c.score)
                : ModText.text("message.gift.delivered", gift, target.displayComponent(), taker, c.score));
        UUID theirs = target.activePlayerKage(level);
        if (theirs != null && source != null) tell(server, theirs, ModText.text("message.gift.received", gift, source.displayComponent()));
    }

    /** It could not be given: the gift goes home into the senders' storage (or falls where the team stands). */
    private void fail(MinecraftServer server, Caravan c, ServerLevel level, BlockPos at, String why) {
        if (!c.items.isEmpty()) {
            DiplomacyVillageRef source = DiplomacyVillageRef.resolve(level, c.source);
            boolean home = false;
            if (source != null && at != null) {   // the team is alive: it brings the gift back
                VillageStorageData storage = VillageStorageData.get(level);
                VillageStorageData.Context context = VillageStorageData.context(source);
                int tier = storage.highestUnlockedTier(context);
                home = tier > 0 && storage.deposit(context, tier, copy(c.items));
            }
            if (!home) {
                BlockPos where = at != null ? at : c.fell != null ? c.fell : c.last.values().stream().findFirst().orElse(c.gate);
                for (ItemStack stack : c.items) level.addFreshEntity(new ItemEntity(level, where.getX() + 0.5, where.getY() + 1, where.getZ() + 0.5, stack.copy()));
            }
            c.items.clear();
            tell(server, c.sender, ModText.text(why).append(" ").append(ModText.text(home ? "message.gift.brought_home" : "message.gift.dropped")));
        } else {
            tell(server, c.sender, ModText.text(why));
        }
        if (c.start.isEmpty()) {
            caravans.remove(c.id);
            return;
        }
        c.delivered = true;
        next(c, Phase.HOME, server.overworld().getGameTime());
    }

    /** Home: each back where it set out, in a puff of smoke, and back to its job. */
    private void finish(MinecraftServer server, Caravan c, String why) {
        ServerLevel level = server.getLevel(c.dimension);
        if (why != null) tell(server, c.sender, ModText.text(why));
        if (level != null) {
            for (UUID id : new ArrayList<>(c.start.keySet())) {
                if (!(level.getEntity(id) instanceof NarutoNpcEntity npc)) continue;
                BlockPos home = c.start.get(id);
                level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(home), 2, new ChunkPos(home));
                NarutoJutsuFxEntity.spawnSmoke(level, npc.position());
                npc.getNavigation().stop();
                npc.teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
                NarutoJutsuFxEntity.spawnSmoke(level, npc.position());
                release(npc, c);
            }
            for (UUID id : c.greeters) if (level.getEntity(id) instanceof NarutoNpcEntity g) g.giftWalk = null;
        }
        caravans.remove(c.id);
    }

    /** Out of the team: free again, back to the job it had. */
    private static void release(NarutoNpcEntity npc, Caravan c) {
        npc.giftCaravan = 0;
        npc.giftWalk = null;
        Integer zone = c.job.remove(npc.getUUID());
        c.start.remove(npc.getUUID());
        if (zone != null && zone != 0 && npc.workZone() == 0 && npc.level() instanceof ServerLevel level) {
            WorkZoneData data = WorkZoneData.get(level.getServer());
            WorkZoneData.Zone back = data.zone(zone);
            if (back != null) {
                npc.setWorkZone(zone);
                back.workers.add(npc.getUUID());
                data.changed();
            }
        }
    }

    private static void drop(Caravan c, UUID id) {
        c.start.remove(id);
        c.job.remove(id);
        c.last.remove(id);
        c.seen.remove(id);
    }

    /** A carrier died: it leaves the team; the last one's death drops the gift where it fell. */
    static void died(ServerLevel level, NarutoNpcEntity npc) {
        GiftCaravans data = get(level.getServer());
        Caravan c = data.caravans.get(npc.giftCaravan);
        npc.giftCaravan = 0;
        if (c == null) return;
        c.fell = npc.blockPosition();
        drop(c, npc.getUUID());
        if (c.start.isEmpty()) data.fail(level.getServer(), c, level, null, "message.gift.all_lost");
        data.setDirty();
    }

    private static void tell(MinecraftServer server, UUID id, Component message) {
        ServerPlayer player = id == null ? null : server.getPlayerList().getPlayer(id);
        if (player != null) player.sendSystemMessage(message);
    }

    private static List<ItemStack> copy(List<ItemStack> items) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack stack : items) out.add(stack.copy());
        return out;
    }

    // ------------------------------------------------------------------ walking

    /** Carriers and those who meet them walk where the trip says ({@code giftWalk}); nothing else moves them meanwhile. */
    static final class WalkGoal extends Goal {
        private final NarutoNpcEntity npc;

        WalkGoal(NarutoNpcEntity npc) {
            this.npc = npc;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return npc.giftWalk != null && !npc.level().isClientSide;
        }

        @Override
        public void tick() {
            BlockPos to = npc.giftWalk;
            if (to == null) return;
            if (npc.blockPosition().distSqr(to) <= 6) {
                npc.getNavigation().stop();
                npc.getLookControl().setLookAt(to.getX() + 0.5, to.getY() + 1.5, to.getZ() + 0.5);
            } else if (npc.getNavigation().isDone() || npc.tickCount % 20 == 0) {
                npc.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1.15);
            }
        }

        @Override
        public void stop() {
            npc.getNavigation().stop();
        }
    }

    // ------------------------------------------------------------------ the Kage's screen

    /** One who can carry, for the screen: name, rank, job, how far from the Kage (-1: another world). */
    public record Candidate(UUID id, String name, String rank, String job, int distance) { }

    static List<Candidate> candidates(ServerPlayer player) {
        DiplomacyVillageRef source = DiplomacyVillageRef.forPlayer(player);
        List<Candidate> out = new ArrayList<>();
        if (source == null) return out;
        WorkZoneData zones = WorkZoneData.get(player.getServer());
        List<NarutoNpcEntity> all = new ArrayList<>();
        for (ServerLevel level : player.getServer().getAllLevels()) {
            for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
                if (entity instanceof NarutoNpcEntity npc && canCarry(npc, source.key())) all.add(npc);
            }
        }
        // couriers first (it is their trade), then the nearest
        all.sort(java.util.Comparator.comparing((NarutoNpcEntity npc) -> {
            WorkZoneData.Zone zone = zones.zone(npc.workZone());
            return zone == null || zone.job != WorkZoneData.Job.COURIER;
        }).thenComparingDouble(npc -> npc.level() == player.level() ? npc.distanceToSqr(player) : Double.MAX_VALUE));
        for (NarutoNpcEntity npc : all) {
            if (out.size() >= 48) break;
            WorkZoneData.Zone zone = zones.zone(npc.workZone());
            String job = zone != null ? "work.job." + zone.job.key() : npc.isWorker() ? "screen.work_site.villager" : "screen.gift.free";
            int distance = npc.level() == player.level() ? (int) Math.sqrt(npc.distanceToSqr(player)) : -1;
            out.add(new Candidate(npc.getUUID(), npc.getDisplayName().getString(),
                    VillageRosterData.rank((ServerLevel) npc.level(), npc, source.key()).key(), job, distance));
        }
        return out;
    }

    /** Client to server: list who can carry (op 0), or send the gift with these (op 1). */
    public record Request(int op, String target, int action, List<UUID> carriers) {
        public static void encode(Request p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.op);
            buf.writeUtf(p.target, 64);
            buf.writeVarInt(p.action);
            buf.writeVarInt(p.carriers.size());
            p.carriers.forEach(buf::writeUUID);
        }

        public static Request decode(FriendlyByteBuf buf) {
            int op = buf.readVarInt();
            String target = buf.readUtf(64);
            int action = buf.readVarInt();
            int n = Math.min(buf.readVarInt(), MAX_CARRIERS);
            List<UUID> carriers = new ArrayList<>();
            for (int i = 0; i < n; i++) carriers.add(buf.readUUID());
            return new Request(op, target, action, carriers);
        }

        public static void handle(Request p, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                ServerboundVillageRelationActionPacket.Action[] actions = ServerboundVillageRelationActionPacket.Action.values();
                if (player == null || p.action < 0 || p.action >= actions.length) return;
                DiplomacyVillageRef source = DiplomacyVillageRef.forPlayer(player);
                if (source == null || !source.isActiveKage(player)) {
                    player.sendSystemMessage(ModText.text("message.kage_authority_required"));
                    return;
                }
                if (p.op == 0) {
                    ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Candidates(p.target, p.action, candidates(player)));
                    return;
                }
                String problem = send(player, p.target, actions[p.action], p.carriers);
                if (problem != null && !problem.isEmpty()) player.sendSystemMessage(ModText.text(problem));
                if (problem == null) ModNetworking.syncVillageManagement(player, p.target);
            });
            context.get().setPacketHandled(true);
        }
    }

    /** Server to client: who can carry this gift; opens (or refreshes) the screen to pick them. */
    public record Candidates(String target, int action, List<Candidate> list) {
        public static void encode(Candidates p, FriendlyByteBuf buf) {
            buf.writeUtf(p.target, 64);
            buf.writeVarInt(p.action);
            buf.writeVarInt(p.list.size());
            for (Candidate c : p.list) {
                buf.writeUUID(c.id());
                buf.writeUtf(c.name(), 64);
                buf.writeUtf(c.rank(), 32);
                buf.writeUtf(c.job(), 64);
                buf.writeVarInt(c.distance() + 1);
            }
        }

        public static Candidates decode(FriendlyByteBuf buf) {
            String target = buf.readUtf(64);
            int action = buf.readVarInt();
            int n = Math.min(buf.readVarInt(), 64);
            List<Candidate> list = new ArrayList<>();
            for (int i = 0; i < n; i++) list.add(new Candidate(buf.readUUID(), buf.readUtf(64), buf.readUtf(32), buf.readUtf(64), buf.readVarInt() - 1));
            return new Candidates(target, action, list);
        }

        public static void handle(Candidates p, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> org.narutoshinobinations.mod.client.GiftSendScreen.receive(p)));
            context.get().setPacketHandled(true);
        }
    }

    // ------------------------------------------------------------------ saving

    private static GiftCaravans load(CompoundTag tag) {
        GiftCaravans data = new GiftCaravans();
        data.nextId = Math.max(1, tag.getInt("NextId"));
        for (Tag raw : tag.getList("Caravans", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            Caravan c = new Caravan();
            c.id = t.getInt("Id");
            c.source = t.getString("Source");
            c.target = t.getString("Target");
            c.giftKey = t.getString("Gift");
            c.score = t.getInt("Score");
            if (t.hasUUID("Sender")) c.sender = t.getUUID("Sender");
            for (Tag item : t.getList("Items", Tag.TAG_COMPOUND)) c.items.add(ItemStack.of((CompoundTag) item));
            ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dimension"));
            if (dim != null) c.dimension = ResourceKey.create(Registries.DIMENSION, dim);
            c.gate = BlockPos.of(t.getLong("Gate"));
            c.phase = Phase.values()[Math.min(Phase.values().length - 1, Math.max(0, t.getInt("Phase")))];
            c.phaseAt = t.getLong("PhaseAt");
            c.delivered = t.getBoolean("Delivered");
            for (Tag raw2 : t.getList("Carriers", Tag.TAG_COMPOUND)) {
                CompoundTag m = (CompoundTag) raw2;
                UUID id = m.getUUID("Id");
                c.start.put(id, BlockPos.of(m.getLong("Start")));
                c.last.put(id, BlockPos.of(m.getLong("Last")));
                c.job.put(id, m.getInt("Job"));
                c.seen.put(id, m.getLong("Seen"));
            }
            data.caravans.put(c.id, c);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("NextId", nextId);
        ListTag list = new ListTag();
        for (Caravan c : caravans.values()) {
            CompoundTag t = new CompoundTag();
            t.putInt("Id", c.id);
            t.putString("Source", c.source);
            t.putString("Target", c.target);
            t.putString("Gift", c.giftKey);
            t.putInt("Score", c.score);
            if (c.sender != null) t.putUUID("Sender", c.sender);
            ListTag items = new ListTag();
            for (ItemStack stack : c.items) items.add(stack.save(new CompoundTag()));
            t.put("Items", items);
            t.putString("Dimension", c.dimension.location().toString());
            t.putLong("Gate", c.gate.asLong());
            t.putInt("Phase", c.phase.ordinal());
            t.putLong("PhaseAt", c.phaseAt);
            t.putBoolean("Delivered", c.delivered);
            ListTag carriers = new ListTag();
            for (UUID id : c.start.keySet()) {
                CompoundTag m = new CompoundTag();
                m.putUUID("Id", id);
                m.putLong("Start", c.start.get(id).asLong());
                m.putLong("Last", c.last.getOrDefault(id, c.start.get(id)).asLong());
                m.putInt("Job", c.job.getOrDefault(id, 0));
                m.putLong("Seen", c.seen.getOrDefault(id, 0L));
                carriers.add(m);
            }
            t.put("Carriers", carriers);
            list.add(t);
        }
        tag.put("Caravans", list);
        return tag;
    }
}
