package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The village roster (N keeps listing those far away) and the three repair saves. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VillageRosterGameTests {
    private static FakePlayer boss(GameTestHelper h) {
        var player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "RosterBoss"));
        player.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(1, 2, 1)));
        return player;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 160, batch = "village_roster_gift_road")
    public static void giftTeamFlickersToTheGateAndDropsTheGiftWhenAllDie(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        NarutoNpcEntity carrier = ModEntities.NARUTO_NPC.get().create(level);
        carrier.setVariant(NarutoNpcVariant.LEAF_GENIN);
        BlockPos start = h.absolutePos(new BlockPos(1, 2, 1));
        carrier.moveTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
        level.addFreshEntity(carrier);
        GiftCaravans data = GiftCaravans.get(level.getServer());
        GiftCaravans.Caravan c = new GiftCaravans.Caravan();
        c.source = "test:" + UUID.randomUUID();
        c.target = "test:" + UUID.randomUUID();
        c.giftKey = "gift_iron";
        c.items.add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 5));
        c.dimension = level.dimension();
        c.gate = GiftCaravans.ground(level, start.offset(150, 0, 0));
        c.phase = GiftCaravans.Phase.ROAD;
        c.start.put(carrier.getUUID(), start);
        c.last.put(carrier.getUUID(), start);
        c.job.put(carrier.getUUID(), 0);
        data.add(c);
        // the road: 48 blocks a hop, two seconds apart, until near the gate. A few ticks between steps, as in the game
        // (a step a second): all in one tick, the carrier landed in a chunk its ticket had not loaded yet and was lost
        // the test server lost the carrier in the far chunks its road tickets should load (in a real game the trip
        // went 500 blocks to the gate): the road is held loaded for the test, and let go after
        java.util.List<net.minecraft.world.level.ChunkPos> held = new java.util.ArrayList<>();
        for (int dx = -16; dx <= 176; dx += 16) for (int dz = -16; dz <= 16; dz += 16) {
            net.minecraft.world.level.ChunkPos chunk = new net.minecraft.world.level.ChunkPos(start.offset(dx, 0, dz));
            if (level.setChunkForced(chunk.x, chunk.z, true)) held.add(chunk);
            level.getChunk(chunk.x, chunk.z);   // made now, not some ticks later (the carrier was lost in one still being made)
        }
        var road = h.startSequence();
        road.thenIdle(20);   // the forced chunks' tickets take effect
        StringBuilder trace = new StringBuilder();
        boolean[] atGate = {false};
        for (int s = 0; s < 12; s++) {
            final int second = s;
            road.thenExecuteAfter(3, () -> {
                if (atGate[0]) return;
                // the server's own step (once a second) may have taken it to the gate already: checked all the same
                if (c.phase == GiftCaravans.Phase.ROAD) {
                    c.phaseAt = level.getServer().overworld().getGameTime() - (second % 2 == 0 ? 0 : 20);
                    data.step(level.getServer(), c);
                }
                trace.append(" | ").append(second).append(": ").append(c.phase).append(" d").append((int) Math.sqrt(carrier.blockPosition().distSqr(c.gate)))
                        .append(level.getEntity(carrier.getUUID()) == null ? " LOST" : "");
                if (c.phase != GiftCaravans.Phase.GATE) return;
                // checked the moment it gets there: the server's own steps would go on (the test villages are not real)
                atGate[0] = true;
                h.assertTrue(carrier.blockPosition().distSqr(c.gate) <= 26 * 26 && carrier.giftWalk != null, "Near the gate, walking to it" + trace);
                // all the team killed: the gift falls where it was
                BlockPos fell = carrier.blockPosition();
                GiftCaravans.died(level, carrier);
                h.assertTrue(data.caravan(c.id) == null && carrier.giftCaravan == 0, "The trip is over");
                h.assertTrue(!level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(fell).inflate(3),
                        e -> e.getItem().is(net.minecraft.world.item.Items.IRON_INGOT)).isEmpty(), "The iron fell there");
            });
        }
        road.thenExecute(() -> {
            held.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
            carrier.discard();
            h.assertTrue(atGate[0], "Reached the gate: " + c.phase + trace);
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "village_roster_keeps")
    public static void rosterKeepsThemAndOrdersWait(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer player = boss(h);
        String village = ShinobiWorkforceData.villageKey(player);
        NarutoNpcEntity npc = ShinobiWorkerContractItem.hire(level, player, h.absolutePos(new BlockPos(2, 2, 2)));
        h.assertTrue(npc != null, "A villager came");
        npc.setNoAi(true);
        VillageRosterData roster = VillageRosterData.get(level.getServer());
        VillageRosterData.note(level, npc);
        h.assertTrue(roster.of(village).stream().anyMatch(e -> e.id.equals(npc.getUUID()) && e.villager), "Listed as a villager of the village");
        // an order given while it was far away waits, and is carried out when it notes itself again
        WorkZoneData data = WorkZoneData.get(level.getServer());
        WorkZoneData.Zone zone = data.create("test", WorkZoneData.Job.FARM, village, player.getUUID(), level.dimension());
        zone.box = BoundingBox.fromCorners(h.absolutePos(new BlockPos(0, 1, 0)), h.absolutePos(new BlockPos(4, 2, 4)));
        roster.order(npc.getUUID()).zone = zone.id;
        roster.order(npc.getUUID()).name = "Kaito";
        h.assertTrue(roster.waiting(npc.getUUID()), "The order waits");
        VillageRosterData.note(level, npc);
        h.assertTrue(npc.workZone() == zone.id && zone.workers.contains(npc.getUUID()), "The job waited for it");
        h.assertTrue(npc.getCustomName() != null && npc.getCustomName().getString().equals("Kaito"), "So did the name");
        h.assertFalse(roster.waiting(npc.getUUID()), "Nothing left waiting");
        h.assertTrue("Kaito".equals(roster.entry(npc.getUUID()).name), "The list has the new name");
        npc.discard();
        h.assertTrue(roster.entry(npc.getUUID()) == null, "Gone for good: off the list");
        data.remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "village_roster_site_report")
    public static void workBlockReportsWhatItNeeds(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer player = boss(h);
        h.setBlock(new BlockPos(1, 1, 1), Blocks.CHEST);
        var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(h.absolutePos(new BlockPos(1, 1, 1)));
        chest.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HOE));
        WorkZoneData data = WorkZoneData.get(level.getServer());
        WorkZoneData.Zone zone = data.create("test", WorkZoneData.Job.FARM, "test:" + UUID.randomUUID(), player.getUUID(), level.dimension());
        zone.box = BoundingBox.fromCorners(h.absolutePos(new BlockPos(0, 1, 0)), h.absolutePos(new BlockPos(4, 2, 4)));
        zone.outputChest = h.absolutePos(new BlockPos(1, 1, 1));
        zone.buildFarm = true;
        WorkSiteReport.Report report = WorkSiteReport.report(level, zone);
        h.assertTrue(report.stores() >= 1 && report.items() >= 1, "Its chest is a store, with the hoe in it");
        h.assertTrue(report.supplies().stream().anyMatch(s -> s.status().equals("need_hoe") && s.have() == 1 && s.need() == 1), "One hoe counted, one needed");
        h.assertTrue(report.supplies().stream().anyMatch(s -> s.status().equals("need_fence") && s.need() == 15)
                && report.supplies().stream().anyMatch(s -> s.status().equals("need_gate") && s.need() == 1), "A 5x5 field's edge: 15 fences and a gate");
        h.assertTrue(report.supplies().stream().anyMatch(s -> s.status().equals("need_seeds") && s.have() == 0), "No seeds yet");
        h.assertTrue(report.supplies().stream().anyMatch(s -> s.status().equals("need_fence")), "A farm it builds needs fences");
        data.remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "village_roster_suiton")
    public static void suitonPutsOutTheFiresAround(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (int x = 4; x <= 6; x++) {
            h.setBlock(new BlockPos(x, 1, 1), Blocks.STONE);
            h.setBlock(new BlockPos(x, 2, 1), Blocks.FIRE);
        }
        NarutoNpcEntity shinobi = ModEntities.NARUTO_NPC.get().create(level);
        shinobi.setVariant(NarutoNpcVariant.LEAF_GENIN);
        shinobi.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        shinobi.setNoAi(true);
        level.addFreshEntity(shinobi);
        h.assertTrue(VillageFirefighting.suiton(level, shinobi, h.absolutePos(new BlockPos(5, 2, 1))), "The jet is thrown");
        for (int x = 4; x <= 6; x++) h.assertTrue(!VillageFirefighting.isFire(level.getBlockState(h.absolutePos(new BlockPos(x, 2, 1)))), "Fire out at " + x);
        // a fight at the far end of the village keeps only the fires near it burning
        String village = "test:" + java.util.UUID.randomUUID();
        BlockPos here = h.absolutePos(new BlockPos(1, 2, 1));
        VillageFirefighting.foughtAt(village, here.offset(200, 0, 0), level.getGameTime());
        h.assertTrue(VillageFirefighting.quiet(level, village, here) && !VillageFirefighting.quiet(level, village, here.offset(200, 0, 0)),
                "Quiet here, not where the fight is");
        // a fire up a tree is in reach from below
        h.assertTrue(VillageFirefighting.inReach(shinobi, here.offset(0, 5, 0)) && !VillageFirefighting.inReach(shinobi, here.offset(6, 0, 0)),
                "Five up is in reach, six across is not");
        shinobi.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "village_roster_defense")
    public static void villageSendsGuardsByThreatAndKeepsAWatch(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        java.util.List<NarutoNpcEntity> guards = new java.util.ArrayList<>();
        for (int i = 0; i < 6; i++) {
            NarutoNpcEntity guard = ModEntities.NARUTO_NPC.get().create(level);
            guard.setVariant(NarutoNpcVariant.LEAF_GENIN);
            guard.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(1 + i, 2, 1)));
            guard.setNoAi(true);
            level.addFreshEntity(guard);
            guards.add(guard);
        }
        var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
        zombie.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(4, 2, 4)));
        zombie.setNoAi(true);
        level.addFreshEntity(zombie);
        h.assertTrue(Math.abs(VillageDefense.weight(zombie) - 1.0) < 0.05, "A zombie weighs one guard");
        VillageDefense.send(level, new java.util.ArrayList<>(java.util.List.of(zombie)), guards);
        long sent = guards.stream().filter(g -> g.getTarget() == zombie).count();
        h.assertTrue(sent == 2, "One and a half times its weight, rounded up: two go, not " + sent);
        VillageDefense.send(level, new java.util.ArrayList<>(java.util.List.of(zombie)), guards);
        h.assertTrue(guards.stream().filter(g -> g.getTarget() == zombie).count() == 2, "Asked again, no one more goes");
        NarutoNpcEntity kage = ModEntities.NARUTO_NPC.get().create(level);
        kage.setVariant(NarutoNpcVariant.KISAME);
        h.assertTrue(VillageDefense.weight(kage) >= 4, "A strong enemy weighs more");
        VillageDefense.send(level, new java.util.ArrayList<>(java.util.List.of(zombie, kage)), guards);
        h.assertTrue(guards.stream().filter(g -> g.getTarget() == null).count() >= 2, "A third keep watch");
        guards.forEach(net.minecraft.world.entity.Entity::discard);
        zombie.discard();
        kage.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "village_roster_worker_count")
    public static void zoneCountsOnlyThoseReallyThereAndLoweringTheMostTakesSomeOff(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer player = boss(h);
        String village = ShinobiWorkforceData.villageKey(player);
        WorkZoneData data = WorkZoneData.get(level.getServer());
        WorkZoneData.Zone zone = data.create("test", WorkZoneData.Job.FARM, village, player.getUUID(), level.dimension());
        zone.box = BoundingBox.fromCorners(h.absolutePos(new BlockPos(0, 1, 0)), h.absolutePos(new BlockPos(4, 2, 4)));
        zone.maxWorkers = 3;
        java.util.List<NarutoNpcEntity> workers = new java.util.ArrayList<>();
        for (int i = 0; i < 3; i++) {
            NarutoNpcEntity npc = ShinobiWorkerContractItem.hire(level, player, h.absolutePos(new BlockPos(1 + i, 2, 1)));
            npc.setNoAi(true);
            workers.add(npc);
            h.assertTrue("assigned".equals(WorkZones.handle(player, WorkZones.Action.ASSIGN, zone.id, 0, "", java.util.List.of(), java.util.List.of(npc.getUUID()))), "Assigned " + i);
        }
        h.assertTrue(zone.workers.size() == 3, "Three at work");
        // a dead one's place (nowhere on the list, nowhere in the world) is freed
        zone.workers.add(UUID.randomUUID());
        h.assertTrue(WorkZones.cleanWorkers(level.getServer(), zone) && zone.workers.size() == 3, "A stale place goes, the three stay");
        // the most lowered to one: the two last added come off work
        WorkZones.handle(player, WorkZones.Action.MAX_WORKERS, zone.id, -1, "", java.util.List.of(), java.util.List.of());
        WorkZones.handle(player, WorkZones.Action.MAX_WORKERS, zone.id, -1, "", java.util.List.of(), java.util.List.of());
        h.assertTrue(zone.maxWorkers == 1 && zone.workers.size() == 1, "One place, one worker: " + zone.workers.size());
        h.assertTrue(workers.get(0).workZone() == zone.id && workers.get(1).workZone() == 0 && workers.get(2).workZone() == 0, "The first stays, the last two are off");
        workers.forEach(net.minecraft.world.entity.Entity::discard);
        data.remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "village_roster_stuck")
    public static void stuckShinobiBlinksOnTowardItsGoal(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (int x = 0; x <= 24; x++) {
            h.setBlock(new BlockPos(x, 1, 1), Blocks.STONE);
            for (int y = 2; y <= 4; y++) for (int z = 0; z <= 2; z++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
        for (int y = 2; y <= 6; y++) for (int z = 0; z <= 2; z++) h.setBlock(new BlockPos(3, y, z), Blocks.STONE_BRICKS);   // a wall in the way
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
        npc.setVariant(NarutoNpcVariant.LEAF_GENIN);
        npc.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        level.addFreshEntity(npc);
        BlockPos goal = h.absolutePos(new BlockPos(22, 2, 1));
        boolean moving = npc.getNavigation().moveTo(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, 1.0);
        String diag = " moving=" + moving + " path=" + npc.getNavigation().getPath() + " target=" + npc.getNavigation().getTargetPos() + " done=" + npc.getNavigation().isDone();
        double before = Math.sqrt(npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(goal)));
        npc.setNoAi(true);
        for (int i = 0; i < 8; i++) npc.tickStuckRecoveryForTest();
        h.assertTrue(Math.abs(before - Math.sqrt(npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(goal)))) < 0.01, "Made to stand still: it stays");
        npc.setNoAi(false);
        for (int i = 0; i < 8; i++) npc.tickStuckRecoveryForTest();   // 8 seconds of checks with no progress
        double after = Math.sqrt(npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(goal)));
        h.assertTrue(after < before - 10, "Past the wall, well on its way: " + before + " -> " + after + diag);
        npc.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "village_roster_farm_rules")
    public static void farmGateFacesOutAndStemsGetFruitLanes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer player = boss(h);
        WorkZoneData data = WorkZoneData.get(level.getServer());
        WorkZoneData.Zone zone = data.create("test", WorkZoneData.Job.FARM, "test:" + UUID.randomUUID(), player.getUUID(), level.dimension());
        zone.box = BoundingBox.fromCorners(new BlockPos(0, 60, 0), new BlockPos(8, 62, 8));
        h.assertTrue(FarmLayout.outward(zone, new BlockPos(4, 0, 0)) == net.minecraft.core.Direction.NORTH
                && FarmLayout.outward(zone, new BlockPos(8, 0, 4)) == net.minecraft.core.Direction.EAST, "A gate on an edge faces out of the zone");
        h.assertTrue(WorkerJobs.isSeed(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PUMPKIN_SEEDS))
                && WorkerJobs.isSeed(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHEAT_SEEDS))
                && !WorkerJobs.isSeed(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE)), "Seeds are found by what they plant");
        h.assertTrue(WorkerJobs.sowable(zone, new BlockPos(1, 60, 1)) != null, "Without stems every spot is sown");
        zone.cropItems.add("minecraft:pumpkin_seeds");
        java.util.function.Predicate<net.minecraft.world.item.ItemStack> stemRow = WorkerJobs.sowable(zone, new BlockPos(3, 60, 1)), lane = WorkerJobs.sowable(zone, new BlockPos(4, 60, 1)),
                other = WorkerJobs.sowable(zone, new BlockPos(5, 60, 1));
        h.assertTrue(stemRow != null && stemRow.test(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PUMPKIN_SEEDS))
                && !stemRow.test(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHEAT_SEEDS)), "Stem rows take stems only");
        h.assertTrue(lane == null, "The fruit lane stays free");
        h.assertTrue(other != null && other.test(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHEAT_SEEDS)), "The third row: the other crops");
        data.remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "village_roster_compost")
    public static void extraSeedsGoToTheComposter(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer player = boss(h);
        for (int x = 0; x <= 4; x++) for (int z = 0; z <= 4; z++) {
            h.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
            for (int y = 2; y <= 4; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
        h.setBlock(new BlockPos(2, 2, 2), Blocks.COMPOSTER);
        WorkZoneData data = WorkZoneData.get(level.getServer());
        WorkZoneData.Zone zone = data.create("test", WorkZoneData.Job.FARM, "test:" + UUID.randomUUID(), player.getUUID(), level.dimension());
        zone.box = BoundingBox.fromCorners(h.absolutePos(new BlockPos(0, 1, 0)), h.absolutePos(new BlockPos(4, 3, 4)));
        NarutoNpcEntity npc = ShinobiWorkerContractItem.hire(level, player, h.absolutePos(new BlockPos(2, 2, 1)));
        npc.setNoAi(true);
        npc.bag().addItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHEAT_SEEDS, 64));
        npc.bag().addItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHEAT_SEEDS, 10));
        WorkerJobs.State state = npc.workState();
        // a chest the player put in the zone is taken as the farm's chest: the farmer builds none
        h.setBlock(new BlockPos(4, 2, 4), Blocks.CHEST);
        h.assertFalse(FarmLayout.chest(level, npc, zone, state), "Nothing to build");
        h.assertTrue(h.absolutePos(new BlockPos(4, 2, 4)).equals(zone.localChest), "The placed chest is the farm's chest");
        for (int i = 0; i < 200; i++) {
            if (state.cooldown > 0) state.cooldown--;
            else WorkerJobs.compost(level, npc, zone, state);
        }
        int left = 0;
        for (int slot = 0; slot < npc.bag().getContainerSize(); slot++) if (npc.bag().getItem(slot).is(net.minecraft.world.item.Items.WHEAT_SEEDS)) left += npc.bag().getItem(slot).getCount();
        // seeds go in until the cap is reached, or until the composter is full (it turns to bone meal a tick later)
        int fullAt = level.getBlockState(h.absolutePos(new BlockPos(2, 2, 2))).getValue(net.minecraft.world.level.block.ComposterBlock.LEVEL);
        h.assertTrue(left < 74 && left >= WorkerJobs.SEED_CAP && (left == WorkerJobs.SEED_CAP || fullAt >= 7), "Toward the cap: " + left + ", composter " + fullAt);
        int fill = level.getBlockState(h.absolutePos(new BlockPos(2, 2, 2))).getValue(net.minecraft.world.level.block.ComposterBlock.LEVEL);
        boolean meal = false;
        for (int slot = 0; slot < npc.bag().getContainerSize(); slot++) meal |= npc.bag().getItem(slot).is(net.minecraft.world.item.Items.BONE_MEAL);
        h.assertTrue(fill > 0 || meal, "The composter filled up (level " + fill + ")");
        npc.discard();
        data.remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "village_roster_ranks")
    public static void aVillageHasOneKage(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        String leaf = ShinobiVillage.LEAF.key();
        NarutoNpcEntity kakashi = ModEntities.NARUTO_NPC.get().create(level), tsunade = ModEntities.NARUTO_NPC.get().create(level);
        kakashi.setVariant(NarutoNpcVariant.KAKASHI);
        tsunade.setVariant(NarutoNpcVariant.TSUNADE);
        h.assertTrue(VillageRosterData.rank(level, kakashi, leaf) == NinjaRank.HALF_KAGE, "Kage-strong but not the Kage: Half Kage");
        NinjaRank office = VillageGovernanceData.get(level).effectiveNpcRank(NarutoNpcVariant.TSUNADE);
        h.assertTrue(VillageRosterData.rank(level, tsunade, leaf) == office, "The default Kage is Kage while no player holds the office");
        h.assertTrue(VillageRosterData.rank(level, tsunade, "custom:" + UUID.randomUUID()) == NinjaRank.HALF_KAGE, "In another village: Half Kage");
        kakashi.discard();
        tsunade.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "village_roster_slots")
    public static void oldSaveBecomesSlotOneAndShowsFromAbove(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer player = boss(h);
        h.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        WorkZoneData data = WorkZoneData.get(level.getServer());
        String village = "test:" + UUID.randomUUID();
        WorkZoneData.Zone zone = data.create("test", WorkZoneData.Job.REPAIR, village, player.getUUID(), level.dimension());
        zone.villageLand = true;
        zone.box = BoundingBox.fromCorners(h.absolutePos(new BlockPos(0, 1, 0)), h.absolutePos(new BlockPos(3, 3, 3)));
        h.assertTrue(RepairJob.save(level, zone, "current") == null, "An old-style save");
        zone.snapshot = "current";
        long[] times = new long[3];
        int active = RepairAreas.slots(level, village, times);
        h.assertTrue(active == 1 && times[0] != 0 && times[1] == 0 && times[2] == 0, "The old save is slot 1, in use");
        h.assertTrue(zone.snapshot.equals(RepairJob.slot(1)), "The zone follows slot 1");
        RepairView.Piece piece = RepairView.picture(level, zone, 1);
        h.assertTrue(piece != null && piece.w() == 4 && piece.d() == 4, "Slot 1 seen from above");
        h.assertTrue(piece.colors()[1 * 4 + 1] != 0, "The stone shows");
        WorkZones.deleteZone(level, zone.id);
        h.succeed();
    }
}
