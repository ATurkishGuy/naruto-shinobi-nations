package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Work zones: each job does its work when ticked next to it; depot chests and couriers move goods. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorkJobGameTests {
    private static FakePlayer boss(GameTestHelper h, String name) {
        var player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(1, 2, 1)));
        return player;
    }

    private static NarutoNpcEntity worker(GameTestHelper h, FakePlayer player, int x, int y, int z) {
        NarutoNpcEntity npc = ShinobiWorkerContractItem.hire(h.getLevel(), player, h.absolutePos(new BlockPos(x, y, z)));
        if (npc == null) throw new IllegalStateException("no worker");
        npc.setNoAi(true); // the test drives it
        return npc;
    }

    private static WorkZoneData.Zone zone(GameTestHelper h, WorkZoneData.Job job, BlockPos a, BlockPos b, FakePlayer player) {
        WorkZoneData data = WorkZoneData.get(h.getLevel().getServer());
        WorkZoneData.Zone zone = data.create("test", job, "test:" + UUID.randomUUID(), player.getUUID(), h.getLevel().dimension());
        zone.box = BoundingBox.fromCorners(h.absolutePos(a), h.absolutePos(b));
        return zone;
    }

    private static void run(NarutoNpcEntity npc, WorkZoneData.Zone zone, int ticks) {
        for (int i = 0; i < ticks; i++) WorkerJobs.tick(npc, zone);
    }

    private static void cleanup(GameTestHelper h, NarutoNpcEntity npc, WorkZoneData.Zone zone) {
        npc.discard();
        WorkZoneData.get(h.getLevel().getServer()).remove(zone.id);
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_farmHarvestsAndReplants")
    public static void farmHarvestsAndReplants(GameTestHelper h) {
        FakePlayer player = boss(h, "FarmBoss");
        // apart and without shape updates: a fresh test area has no light yet, and touching crops there pop off
        for (int x = 1; x <= 5; x += 2) {
            h.getLevel().setBlock(h.absolutePos(new BlockPos(x, 1, 2)), Blocks.FARMLAND.defaultBlockState(), 18);
            h.getLevel().setBlock(h.absolutePos(new BlockPos(x, 2, 2)), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7), 18);
        }
        NarutoNpcEntity npc = worker(h, player, 3, 2, 3);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.FARM, new BlockPos(1, 1, 2), new BlockPos(5, 3, 2), player);
        run(npc, zone, 400);
        for (int x = 1; x <= 5; x += 2) {
            var state = h.getBlockState(new BlockPos(x, 2, 2));
            h.assertTrue(state.is(Blocks.WHEAT) && state.getValue(CropBlock.AGE) == 0, "Column " + x + " was harvested and replanted: " + state
                    + ", status " + npc.workState().status + ", bag " + npc.bag());
        }
        h.assertTrue(npc.bag().countItem(Items.WHEAT) == 3, "The three wheat went into the bag");
        cleanup(h, npc, zone);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_mineDigsItsBoxAndKeepsCobble")
    public static void mineDigsItsBoxAndKeepsCobble(GameTestHelper h) {
        FakePlayer player = boss(h, "MineBoss");
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 2; y++) for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        NarutoNpcEntity npc = worker(h, player, 2, 4, 2);
        npc.bag().addItem(new ItemStack(Items.IRON_PICKAXE));
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.MINE, new BlockPos(1, 1, 1), new BlockPos(3, 2, 3), player);
        run(npc, zone, 2000);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 2; y++) for (int z = 1; z <= 3; z++) {
            h.assertTrue(h.getBlockState(new BlockPos(x, y, z)).isAir(), "Mined out at " + x + "," + y + "," + z);
        }
        h.assertTrue(npc.bag().countItem(Items.COBBLESTONE) == 18, "18 stone gave 18 cobblestone, kept for sealing");
        h.assertTrue(npc.workState().status.equals("done"), "The box is done");
        cleanup(h, npc, zone);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_forestFellsAndReplants")
    public static void forestFellsAndReplants(GameTestHelper h) {
        FakePlayer player = boss(h, "WoodBoss");
        h.setBlock(new BlockPos(2, 1, 2), Blocks.DIRT);
        for (int y = 2; y <= 5; y++) h.setBlock(new BlockPos(2, y, 2), Blocks.OAK_LOG);
        // capped by leaves like a real tree: the trunk column then has no open floor of its own
        h.setBlock(new BlockPos(2, 6, 2), Blocks.OAK_LEAVES.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        NarutoNpcEntity npc = worker(h, player, 3, 2, 3);
        npc.bag().addItem(new ItemStack(Items.IRON_AXE));
        npc.bag().addItem(new ItemStack(Items.OAK_SAPLING, 2));
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.FOREST, new BlockPos(1, 1, 1), new BlockPos(3, 8, 3), player);
        // log by log at a player's pace: when the first is down the top one still stands
        int ticks = 0;
        while (ticks < 300 && h.getBlockState(new BlockPos(2, 2, 2)).is(Blocks.OAK_LOG)) {
            WorkerJobs.tick(npc, zone);
            ticks++;
        }
        h.assertTrue(h.getBlockState(new BlockPos(2, 5, 2)).is(Blocks.OAK_LOG), "Not the whole tree at once");
        run(npc, zone, 300);
        for (int y = 3; y <= 5; y++) h.assertTrue(h.getBlockState(new BlockPos(2, y, 2)).isAir(), "Log " + y + " was cut");
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 2)).is(Blocks.OAK_SAPLING), "A sapling stands where the trunk was");
        h.assertTrue(npc.bag().countItem(Items.OAK_LOG) == 4, "The four logs are in the bag");
        cleanup(h, npc, zone);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_ranchBreedsAPair")
    public static void ranchBreedsAPair(GameTestHelper h) {
        FakePlayer player = boss(h, "RanchBoss");
        Cow first = h.spawn(EntityType.COW, new BlockPos(1, 2, 1));
        Cow second = h.spawn(EntityType.COW, new BlockPos(2, 2, 1));
        first.setNoAi(true);
        second.setNoAi(true);
        first.setAge(0); // a spawned group may have a calf
        second.setAge(0);
        NarutoNpcEntity npc = worker(h, player, 2, 2, 2);
        npc.bag().addItem(new ItemStack(Items.WHEAT, 8));
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.RANCH, new BlockPos(0, 1, 0), new BlockPos(4, 4, 4), player);
        run(npc, zone, 5);
        h.assertTrue(first.isInLove() && second.isInLove(), "The pair was fed and is in love");
        h.assertTrue(npc.bag().countItem(Items.WHEAT) == 6, "Two wheat were used");
        first.discard();
        second.discard();
        cleanup(h, npc, zone);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "work_jobs_courierStocksTools")
    public static void courierBringsAForestItsAxeAndCrafterIsAskedForTools(GameTestHelper h) {
        FakePlayer player = boss(h, "HaulBoss");
        ServerLevel level = h.getLevel();
        h.setBlock(new BlockPos(1, 1, 1), Blocks.CHEST);
        h.setBlock(new BlockPos(6, 1, 1), Blocks.CHEST);
        WorkZoneData.Zone forest = zone(h, WorkZoneData.Job.FOREST, new BlockPos(0, 0, 0), new BlockPos(3, 3, 3), player);
        WorkZoneData.Zone farm = zone(h, WorkZoneData.Job.FARM, new BlockPos(5, 0, 0), new BlockPos(8, 3, 3), player);
        farm.village = forest.village;
        forest.localChest = h.absolutePos(new BlockPos(1, 1, 1));
        farm.localChest = h.absolutePos(new BlockPos(6, 1, 1));
        ((net.minecraft.world.Container) level.getBlockEntity(farm.localChest)).setItem(0, new ItemStack(Items.IRON_AXE));
        ((net.minecraft.world.Container) level.getBlockEntity(farm.localChest)).setItem(1, new ItemStack(Items.IRON_HOE));
        ((net.minecraft.world.Container) level.getBlockEntity(farm.localChest)).setItem(2, new ItemStack(Items.WHEAT_SEEDS, 32));
        WorkerJobs.State state = new WorkerJobs.State();
        h.assertTrue(CourierHaul.plan(level, forest.village, state), "A round was found");
        h.assertTrue(farm.localChest.equals(state.haulFrom) && forest.localChest.equals(state.haulTo) && state.haulWhat.test(new ItemStack(Items.IRON_AXE)),
                "The axe goes from the farm's chest to the forest's: " + state.haulFrom + " -> " + state.haulTo);
        // a zone working from its own chest (not the depot) is stocked too
        forest.outputChest = forest.localChest;
        forest.localChest = null;
        WorkerJobs.State again = new WorkerJobs.State();
        h.assertTrue(CourierHaul.plan(level, forest.village, again) && forest.outputChest.equals(again.haulTo), "Its own chest is stocked");
        // no axe anywhere: the crafter is asked for one
        CrafterJob.requestFor(forest.village, "message.work.need_axe");
        h.assertTrue(CrafterJob.demands(forest.village).stream().anyMatch(d -> d.choices().contains(Items.IRON_AXE)), "The crafter is asked for an axe");
        WorkZoneData.get(level.getServer()).remove(forest.id);
        WorkZoneData.get(level.getServer()).remove(farm.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_crafterSmeltsStone")
    public static void crafterSmeltsStoneForARepairAndKnowsWhatItCannotMake(GameTestHelper h) {
        FakePlayer player = boss(h, "SmeltBoss");
        ServerLevel level = h.getLevel();
        h.assertTrue(CrafterJob.how(level, Items.COBBLESTONE) == 0 && CrafterJob.how(level, Items.DIRT) == 0
                && CrafterJob.how(level, Items.OAK_LOG) == 0, "Cobblestone, dirt and logs cannot be made: they are not ordered");
        h.assertTrue(CrafterJob.how(level, Items.STONE) == 2 && CrafterJob.how(level, Items.GLASS) == 2, "Stone and glass come from a furnace");
        h.assertTrue(CrafterJob.how(level, Items.STONE_BRICKS) == 1 && CrafterJob.how(level, Items.OAK_STAIRS) == 1, "Bricks and stairs from a table");
        h.setBlock(new BlockPos(1, 1, 1), Blocks.CHEST);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.FURNACE);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.CRAFT, new BlockPos(0, 0, 0), new BlockPos(4, 3, 4), player);
        zone.localChest = h.absolutePos(new BlockPos(1, 1, 1));
        net.minecraft.world.Container chest = (net.minecraft.world.Container) level.getBlockEntity(zone.localChest);
        chest.setItem(0, new ItemStack(Items.COBBLESTONE, 32));
        chest.setItem(1, new ItemStack(Items.COAL, 8));
        NarutoNpcEntity npc = worker(h, player, 2, 1, 2);
        run(npc, zone, 60);
        var furnace = (net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity) level.getBlockEntity(h.absolutePos(new BlockPos(3, 1, 3)));
        h.assertTrue(furnace.getItem(0).isEmpty(), "Nothing asked for: the cobblestone stays cobblestone");
        CrafterJob.request(zone.village, java.util.List.of(Items.STONE), 16);
        run(npc, zone, 120);
        h.assertTrue(furnace.getItem(0).is(Items.COBBLESTONE) && furnace.getItem(1).is(Items.COAL),
                "Stone asked for: cobblestone and coal went in: " + furnace.getItem(0) + " / " + furnace.getItem(1) + ", status " + npc.workState().status);
        h.assertTrue(CrafterJob.demands(zone.village).size() == 1, "The order waits for the furnace (not dropped at a table)");
        cleanup(h, npc, zone);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_ranchShears")
    public static void ranchTakesShearsAndPicksUpTheWool(GameTestHelper h) {
        FakePlayer player = boss(h, "WoolBoss");
        ServerLevel level = h.getLevel();
        h.setBlock(new BlockPos(1, 1, 1), Blocks.CHEST);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.RANCH, new BlockPos(0, 0, 0), new BlockPos(6, 3, 6), player);
        zone.localChest = h.absolutePos(new BlockPos(1, 1, 1));
        ((net.minecraft.world.Container) level.getBlockEntity(zone.localChest)).setItem(0, new ItemStack(Items.SHEARS));
        net.minecraft.world.entity.animal.Sheep sheep = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.SHEEP, new BlockPos(4, 1, 4));
        NarutoNpcEntity npc = worker(h, player, 2, 1, 2);
        run(npc, zone, 300);
        h.assertTrue(WorkerJobs.has(npc, WorkerJobs::isShears), "The shears were taken from the chest");
        h.assertTrue(!sheep.readyForShearing(), "The sheep is shorn");
        h.assertTrue(npc.bag().hasAnyMatching(s -> s.is(net.minecraft.tags.ItemTags.WOOL)), "The wool was picked up: " + npc.bag() + ", status " + npc.workState().status);
        sheep.discard();
        cleanup(h, npc, zone);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_repairCountIsLive")
    public static void repairCountSeesABrokenBlockAtOnce(GameTestHelper h) {
        FakePlayer player = boss(h, "CountBoss");
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE_BRICKS);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.REPAIR, new BlockPos(1, 1, 1), new BlockPos(3, 2, 3), player);
        ServerLevel level = h.getLevel();
        h.assertTrue(RepairJob.save(level, zone, "test") == null, "Saved");
        zone.snapshot = "test";
        RepairNeeds.watch(zone, zone.snapshot, true, level.getServer().overworld().getGameTime());
        for (int i = 0; i < 5 && !RepairNeeds.counted(zone); i++) RepairNeeds.step(level.getServer());
        h.assertTrue(RepairNeeds.counted(zone) && RepairNeeds.wrongCount(zone) == 0, "Counted through: nothing differs");
        h.setBlock(new BlockPos(2, 1, 2), Blocks.AIR);
        RepairNeeds.step(level.getServer());
        h.assertTrue(RepairNeeds.wrongCount(zone) == 1, "A broken block counts at once: " + RepairNeeds.wrongCount(zone));
        h.setBlock(new BlockPos(2, 1, 2), Blocks.STONE_BRICKS);
        RepairNeeds.step(level.getServer());
        h.assertTrue(RepairNeeds.wrongCount(zone) == 0, "Put back: the count goes down at once");
        // what nature does is not damage: fire gone out, leaves burnt, grass spreading on dirt
        RepairJob.Snapshot saved = RepairJob.load(level, zone, "test");
        h.assertTrue(RepairJob.kind(Blocks.FIRE.defaultBlockState()) == Blocks.AIR && RepairJob.kind(Blocks.OAK_LEAVES.defaultBlockState()) == Blocks.AIR
                && RepairJob.kind(Blocks.POPPY.defaultBlockState()) == Blocks.AIR && RepairJob.kind(Blocks.GRASS_BLOCK.defaultBlockState()) == Blocks.DIRT,
                "Fire, leaves and flowers count as air; grass as dirt");
        h.setBlock(new BlockPos(2, 2, 2), Blocks.POPPY);
        h.assertTrue(!RepairJob.wrong(level, zone, saved, h.absolutePos(new BlockPos(2, 2, 2))), "A flower that grew is not damage");
        h.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
        RepairNeeds.forget(zone);
        WorkZones.deleteZone(level, zone.id);
        // a whole village piece (4 x 4 chunks, bedrock to the sky) is counted through in a few seconds of ticks
        BlockPos corner = h.absolutePos(BlockPos.ZERO);
        WorkZoneData.Zone big = WorkZoneData.get(level.getServer()).create("big", WorkZoneData.Job.REPAIR, zone.village, player.getUUID(), level.dimension());
        big.box = new BoundingBox(corner.getX(), level.getMinBuildHeight(), corner.getZ(), corner.getX() + 63, level.getMaxBuildHeight() - 1, corner.getZ() + 63);
        h.assertTrue(RepairJob.save(level, big, "big") == null, "The big piece was saved");
        big.snapshot = "big";
        RepairNeeds.watch(big, big.snapshot, true, level.getServer().overworld().getGameTime());
        int steps = 0;
        long start = System.nanoTime();
        while (!RepairNeeds.counted(big) && steps < 400) {
            RepairNeeds.step(level.getServer());
            steps++;
        }
        NarutoShinobiNationsMod.LOGGER.info("Repair count of a 64x64 full-height piece: {} ticks, {} ms", steps, (System.nanoTime() - start) / 1_000_000);
        h.assertTrue(RepairNeeds.counted(big) && steps <= 100, "Counted through in " + steps + " ticks (at most 100: five seconds)");
        RepairNeeds.forget(big);
        WorkZones.deleteZone(level, big.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_repairPutsBackABrokenBlock")
    public static void repairPutsBackABrokenBlock(GameTestHelper h) {
        FakePlayer player = boss(h, "RepairBoss");
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE_BRICKS);
        NarutoNpcEntity npc = worker(h, player, 2, 2, 2);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.REPAIR, new BlockPos(1, 1, 1), new BlockPos(3, 2, 3), player);
        ServerLevel level = h.getLevel();
        h.assertTrue(RepairJob.save(level, zone, "test") == null, "The zone was saved");
        zone.snapshot = "test";
        h.setBlock(new BlockPos(1, 1, 1), Blocks.AIR);
        h.setBlock(new BlockPos(3, 2, 3), Blocks.DIRT); // something that was not there
        npc.bag().addItem(new ItemStack(Items.STONE_BRICKS, 4));
        run(npc, zone, 200);
        h.assertTrue(h.getBlockState(new BlockPos(1, 1, 1)).is(Blocks.STONE_BRICKS), "The broken block is back");
        h.assertTrue(h.getBlockState(new BlockPos(3, 2, 3)).isAir(), "What was added is taken out");
        h.assertTrue(npc.bag().countItem(Items.STONE_BRICKS) == 3 && npc.bag().countItem(Items.DIRT) == 1,
                "One brick was used and the dirt is in the bag");
        // a block only in another state (a slab turned upside down, like a door opened) is left alone
        BlockPos slab = new BlockPos(2, 1, 2);
        h.setBlock(slab, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        RepairJob.save(level, zone, "test");
        h.setBlock(slab, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE,
                net.minecraft.world.level.block.state.properties.SlabType.TOP));
        h.assertTrue(!RepairJob.wrong(level, zone, RepairJob.load(level, zone, "test"), h.absolutePos(slab)), "Another state is not damage");
        // nor what a farm in the same place does on purpose
        h.setBlock(slab, Blocks.DIRT);
        WorkZoneData.Zone farm = zone(h, WorkZoneData.Job.FARM, new BlockPos(2, 1, 2), new BlockPos(2, 1, 2), player);
        farm.village = zone.village;
        h.assertTrue(!RepairJob.wrong(level, zone, RepairJob.load(level, zone, "test"), h.absolutePos(slab)), "A farm's ground is the farmer's");
        // a crafting table or a chest put down since the save is the village's, never broken
        h.setBlock(new BlockPos(1, 2, 1), Blocks.CRAFTING_TABLE);
        h.setBlock(new BlockPos(3, 2, 1), Blocks.CHEST);
        h.assertTrue(!RepairJob.wrong(level, zone, RepairJob.load(level, zone, "test"), h.absolutePos(new BlockPos(1, 2, 1)))
                && !RepairJob.wrong(level, zone, RepairJob.load(level, zone, "test"), h.absolutePos(new BlockPos(3, 2, 1))), "Stations put down since stay");
        WorkZones.deleteZone(level, farm.id);
        RepairJob.delete(level, zone, "test");
        cleanup(h, npc, zone);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_goodsGoToTheZoneChest")
    public static void goodsGoToTheZoneChest(GameTestHelper h) {
        FakePlayer player = boss(h, "ChestBoss");
        h.setBlock(new BlockPos(1, 2, 1), Blocks.CHEST);
        NarutoNpcEntity npc = worker(h, player, 2, 2, 2);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.FARM, new BlockPos(3, 1, 3), new BlockPos(4, 2, 4), player);
        zone.outputChest = h.absolutePos(new BlockPos(1, 2, 1));
        for (int i = 0; i < npc.bag().getContainerSize(); i++) npc.bag().setItem(i, new ItemStack(Items.WHEAT, 10));
        run(npc, zone, 30);
        var chest = (net.minecraft.world.Container) h.getLevel().getBlockEntity(zone.outputChest);
        h.assertTrue(chest != null && chest.countItem(Items.WHEAT) == 10 * npc.bag().getContainerSize(), "A full bag is emptied into the chest");
        h.assertTrue(npc.bag().isEmpty(), "Nothing is left in the bag");
        cleanup(h, npc, zone);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_depotChestsAndCouriers")
    public static void depotChestsAndCouriers(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var server = level.getServer();
        FakePlayer player = boss(h, "CourierBoss");
        String village = "test:" + UUID.randomUUID();
        BlockPos chestPos = h.absolutePos(new BlockPos(1, 2, 1));
        h.setBlock(new BlockPos(1, 2, 1), ModBlocks.VILLAGE_DEPOT.get());
        VillageDepotBlockEntity chest = (VillageDepotBlockEntity) level.getBlockEntity(chestPos);
        chest.bind(village, "village:leaf", 1);
        VillageDepotData depots = VillageDepotData.get(server);
        depots.put(village, level.dimension(), chestPos, 1);
        h.assertTrue(VillageDepotData.CHESTS_PER_TIER == 28 && DepotStorageView.DEPOT_SLOTS == 756 && DepotStorageView.INBOX_SLOTS == 44,
                "28 chests a tier, 756 depot slots and 44 inbox slots");
        chest.filter().setItem(0, new ItemStack(Items.IRON_INGOT));
        h.assertTrue(chest.accepts(new ItemStack(Items.IRON_INGOT)) && !chest.accepts(new ItemStack(Items.DIRT)), "A filter keeps only its kinds");

        NarutoNpcEntity courier = worker(h, player, 2, 2, 2);
        WorkZoneData zones = WorkZoneData.get(server);
        WorkZoneData.Zone zone = zones.create("couriers", WorkZoneData.Job.COURIER, village, player.getUUID(), level.dimension());
        zone.workers.add(courier.getUUID());
        h.assertTrue(CourierService.hasCouriers(server, village), "The village has a courier");

        CourierService service = CourierService.get(server);
        service.requestPut(player, village, "village:leaf", 1, new ItemStack(Items.IRON_INGOT, 5));
        // the courier has it already (handed over); it goes to the filtered chest
        service.requests(village).get(0).carried = true;
        run(courier, zone, 30);
        h.assertTrue(chest.items().countItem(Items.IRON_INGOT) == 5 && service.requests(village).isEmpty(), "The put lands in the chest");

        DepotStorageView view = new DepotStorageView(server, village, 1, net.minecraft.core.NonNullList.withSize(VillageStorageData.SLOT_COUNT, ItemStack.EMPTY));
        h.assertTrue(view.getItem(0).is(Items.IRON_INGOT) && view.getItem(0).getCount() == 5, "The storage screen shows the chest's slot");

        service.requestTake(player, village, "village:leaf", 1, chestPos, 0, new ItemStack(Items.IRON_INGOT, 3));
        run(courier, zone, 30);
        h.assertTrue(chest.items().countItem(Items.IRON_INGOT) == 2, "The courier took three from the chest");
        var take = service.requests(village).get(0);
        h.assertTrue(take.carried && take.items.getCount() == 3, "It carries them, kept safe in the request");
        // the courier dies: another one may finish the job, the items are not lost
        service.release(courier.getUUID());
        h.assertTrue(take.courier == null && take.items.getCount() == 3, "A released job keeps its items for the next courier");

        service.forgetVillage(village);
        cleanup(h, courier, zone);
        depots.remove(level.dimension(), chestPos);
        h.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "work_jobs_depotChestsJoin")
    public static void depotChestsJoin(GameTestHelper h) {
        FakePlayer player = boss(h, "JoinBoss");
        h.setBlock(new BlockPos(1, 2, 1), ModBlocks.VILLAGE_DEPOT.get());
        h.setBlock(new BlockPos(2, 2, 1), ModBlocks.VILLAGE_DEPOT.get());
        var state = h.getBlockState(new BlockPos(1, 2, 1));
        h.assertTrue(state.getValue(VillageDepotBlock.JOINED.get(net.minecraft.core.Direction.EAST))
                && !state.getValue(VillageDepotBlock.JOINED.get(net.minecraft.core.Direction.WEST)), "The frame opens only towards the neighbour");
        VillageDepotBlockEntity first = (VillageDepotBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(1, 2, 1)));
        VillageDepotBlockEntity second = (VillageDepotBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2, 2, 1)));
        h.assertTrue(VillageDepotBlock.group(h.getLevel(), first.getBlockPos(), VillageDepotBlock.GROUP_MAX).size() == 2, "Two chests form one group");
        VillageDepotMenu menu = VillageDepotMenu.serverMenu(1, player.getInventory(), first, true);
        h.assertTrue(menu.chests() == 2 && menu.filterStart == 54, "Opened as one: 54 slots");
        second.items().setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        h.assertTrue(menu.slots.get(27).getItem().is(Items.IRON_INGOT), "The second chest is slots 27-53");
        menu.setCarried(new ItemStack(Items.WHEAT));
        menu.clicked(menu.filterStart, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        h.assertTrue(first.filter().getItem(0).is(Items.WHEAT) && second.filter().getItem(0).is(Items.WHEAT), "The filter is shared");
        h.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
        h.setBlock(new BlockPos(2, 2, 1), Blocks.AIR);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_farmerLaysOutTheField")
    public static void farmerLaysOutTheField(GameTestHelper h) {
        FakePlayer player = boss(h, "FieldBoss");
        // the whole place made here (solid floor, open sky): where the test lands in the test world must not matter
        for (int x = 0; x <= 8; x++) for (int z = 0; z <= 8; z++) {
            h.getLevel().setBlock(h.absolutePos(new BlockPos(x, 0, z)), Blocks.DIRT.defaultBlockState(), 18);
            h.getLevel().setBlock(h.absolutePos(new BlockPos(x, 1, z)), x >= 1 && x <= 7 && z >= 1 && z <= 7
                    ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.STONE.defaultBlockState(), 18);
            for (int y = 2; y <= 6; y++) h.getLevel().setBlock(h.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), 18);
        }
        NarutoNpcEntity npc = worker(h, player, 4, 2, 4);
        npc.bag().addItem(new ItemStack(Items.OAK_FENCE, 32));
        npc.bag().addItem(new ItemStack(Items.OAK_FENCE_GATE));
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.FARM, new BlockPos(1, 1, 1), new BlockPos(7, 3, 7), player);
        zone.buildFarm = true;
        String firstWater = "";
        for (int t = 0; t < 4000; t++) {   // a test worker cannot walk: far posts wait for its Shunshin
            WorkerJobs.tick(npc, zone);
            if (firstWater.isEmpty()) for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, 8, 4, 8)) {
                if (h.getLevel().getFluidState(h.absolutePos(p)).isSource()) firstWater = "first water at tick " + t + " " + p.toShortString()
                        + " (center top " + h.getBlockState(new BlockPos(5, 2, 5)) + ", status " + npc.workState().status + ")";
            }
        }
        h.assertTrue(h.getLevel().getFluidState(h.absolutePos(new BlockPos(5, 1, 5))).is(net.minecraft.tags.FluidTags.WATER),
                "Water in the middle of the field: " + h.getBlockState(new BlockPos(5, 1, 5)) + ", status " + npc.workState().status
                        + " at " + npc.blockPosition().subtract(h.absolutePos(BlockPos.ZERO)).toShortString() + ", bag " + npc.bag()
                        + ", water at " + java.util.stream.StreamSupport.stream(BlockPos.betweenClosed(0, 0, 0, 8, 4, 8).spliterator(), false)
                        .filter(p -> h.getLevel().getFluidState(h.absolutePos(p)).isSource()).map(BlockPos::toShortString).toList() + "; " + firstWater);
        int fences = 0, gates = 0;
        for (int x = 1; x <= 7; x++) for (int z = 1; z <= 7; z++) {
            if (x != 1 && x != 7 && z != 1 && z != 7) continue;
            var at = h.getBlockState(new BlockPos(x, 2, z));
            if (at.is(net.minecraft.tags.BlockTags.FENCES)) fences++;
            if (at.is(net.minecraft.tags.BlockTags.FENCE_GATES)) gates++;
        }
        h.assertTrue(fences == 23 && gates == 1, "The edge is fenced with one gate: " + fences + " fences, " + gates + " gates");
        cleanup(h, npc, zone);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_ranchCullsOverTheTotal")
    public static void ranchCullsOverTheTotal(GameTestHelper h) {
        FakePlayer player = boss(h, "CullBoss");
        java.util.List<Cow> cows = new java.util.ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Cow cow = h.spawn(EntityType.COW, new BlockPos(1 + i, 2, 1));
            cow.setNoAi(true);
            cow.setAge(0);
            cows.add(cow);
        }
        NarutoNpcEntity npc = worker(h, player, 2, 2, 2);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.RANCH, new BlockPos(0, 1, 0), new BlockPos(4, 4, 4), player);
        zone.totalCap = 2;
        run(npc, zone, 40);   // a few ticks more than the one cull takes (once two are left it stops)
        long alive = cows.stream().filter(net.minecraft.world.entity.LivingEntity::isAlive).count();
        h.assertTrue(alive == 2, "Over the total of 2, one grown cow is culled: " + alive + " left; status " + npc.workState().status
                + ", cooldown " + npc.workState().cooldown + ", delivering " + npc.workState().delivering + ", bag " + npc.bag().getItem(0));
        cows.forEach(net.minecraft.world.entity.Entity::discard);
        cleanup(h, npc, zone);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "work_jobs_mobilization")
    public static void mobilizationTogglesAndSparesWorkers(GameTestHelper h) {
        MobilizationData data = MobilizationData.get(h.getLevel().getServer());
        boolean before = data.mobilized("leaf");
        try {
            if (before) data.toggle("leaf");
            h.assertTrue(data.toggle("leaf") && data.mobilized("leaf"), "Declared");
            NarutoNpcEntity genin = ModEntities.NARUTO_NPC.get().create(h.getLevel());
            genin.setVariant(NarutoNpcVariant.LEAF_GENIN);
            h.assertTrue("leaf".equals(genin.villageKey()), "A Leaf genin answers Leaf's call: " + genin.villageKey());
            h.assertTrue(!data.toggle("leaf") && !data.mobilized("leaf"), "Ended by the same button");
            genin.discard();
        } finally {
            if (data.mobilized("leaf") != before) data.toggle("leaf");
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "work_jobs_crafterMakesFences")
    public static void crafterMakesFencesFromLogs(GameTestHelper h) {
        FakePlayer player = boss(h, "CraftBoss");
        h.setBlock(new BlockPos(2, 1, 2), Blocks.CRAFTING_TABLE);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.CHEST);
        var chest = (net.minecraft.world.Container) h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(3, 1, 3)));
        chest.setItem(0, new ItemStack(Items.OAK_LOG, 4));
        NarutoNpcEntity npc = worker(h, player, 2, 2, 3);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.CRAFT, new BlockPos(1, 1, 1), new BlockPos(4, 2, 4), player);
        zone.outputChest = h.absolutePos(new BlockPos(3, 1, 3));
        CrafterJob.request(zone.village, java.util.List.of(Items.OAK_FENCE), 3);
        run(npc, zone, 200);
        h.assertTrue(chest.countItem(Items.OAK_FENCE) == 3, "Three fences made: " + chest.countItem(Items.OAK_FENCE));
        h.assertTrue(chest.countItem(Items.OAK_LOG) == 2, "Two logs used (planks and sticks made on the way): " + chest.countItem(Items.OAK_LOG));
        h.assertTrue(chest.countItem(Items.OAK_PLANKS) == 2 && chest.countItem(Items.STICK) == 2, "The spare planks and sticks are kept");
        cleanup(h, npc, zone);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "work_jobs_beds")
    public static void bedsAreGivenAndClosed(GameTestHelper h) {
        BedData beds = BedData.get(h.getLevel().getServer());
        BlockPos bed = h.absolutePos(new BlockPos(1, 2, 1));
        java.util.UUID first = java.util.UUID.randomUUID(), second = java.util.UUID.randomUUID();
        beds.assign(bed, first);
        h.assertTrue(first.equals(beds.ownerOf(bed)) && bed.equals(beds.bedOf(first)), "The bed is given");
        beds.assign(bed, second);
        h.assertTrue(second.equals(beds.ownerOf(bed)) && beds.bedOf(first) == null, "Given to another, the first loses it");
        h.assertTrue(beds.toggleClosed(bed) && beds.ownerOf(bed) == null && beds.closed(bed), "Closed: nobody sleeps there");
        beds.clear(bed);
        h.assertTrue(!beds.closed(bed) && beds.ownerOf(bed) == null, "Freed");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "work_jobs_blink")
    public static void stuckShinobiBlinksTwentyBlocksOn(GameTestHelper h) {
        for (int x = 0; x <= 24; x++) {
            h.setBlock(new BlockPos(x, 1, 1), Blocks.STONE);
            // the line runs past the cleared test area: underground there, so the air over it is made here
            for (int y = 2; y <= 4; y++) for (int z = 0; z <= 2; z++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        npc.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 2, 1.5)));
        h.getLevel().addFreshEntity(npc);
        BlockPos goal = h.absolutePos(new BlockPos(24, 2, 1));
        double before = npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(goal));
        h.assertTrue(npc.blinkToward(h.getLevel(), goal, Math.sqrt(before)), "It finds ground on the way");
        double after = Math.sqrt(npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(goal)));
        h.assertTrue(after < Math.sqrt(before) - 10, "Well on its way (up to 20 blocks): " + Math.sqrt(before) + " -> " + after);
        npc.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "work_jobs_gatherer")
    public static void gathererKeepsAwayFromVillages(GameTestHelper h) {
        BlockPos konoha = new BlockPos(475, 64, -1230);
        h.assertTrue(!GathererJob.farFromVillages(h.getLevel(), konoha), "Not in Konoha");
        h.assertTrue(!GathererJob.farFromVillages(h.getLevel(), konoha.offset(0, 0, 220 + 60)), "Not 60 blocks from its land");
        h.assertTrue(GathererJob.farFromVillages(h.getLevel(), new BlockPos(5000, 64, 5000)), "Out in the wild is fine");
        h.assertTrue(GathererJob.wanted(Blocks.OAK_LOG.defaultBlockState()) && GathererJob.wanted(Blocks.IRON_ORE.defaultBlockState())
                && !GathererJob.wanted(Blocks.GRASS_BLOCK.defaultBlockState()), "Logs and ores, not grass");
        h.assertTrue(GathererJob.wanted(Blocks.ORANGE_TERRACOTTA.defaultBlockState()) && GathererJob.wanted(Blocks.SAND.defaultBlockState())
                && GathererJob.wanted(Blocks.DEEPSLATE.defaultBlockState()), "Everything natural: terracotta, sand, deepslate");
        h.assertTrue(!GathererJob.wanted(Blocks.CHEST.defaultBlockState()) && !GathererJob.wanted(Blocks.OAK_PLANKS.defaultBlockState())
                && !GathererJob.wanted(Blocks.BEDROCK.defaultBlockState()), "Nothing built, nothing unbreakable");
        h.assertTrue(GathererJob.value(Blocks.DIAMOND_ORE.defaultBlockState()) > GathererJob.value(Blocks.OAK_LOG.defaultBlockState())
                && GathererJob.value(Blocks.OAK_LOG.defaultBlockState()) > GathererJob.value(Blocks.STONE.defaultBlockState()), "Rarer first");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "work_jobs_watch")
    public static void nightWatchSleepsByDay(GameTestHelper h) {
        long time = h.getLevel().getDayTime();
        NarutoNpcEntity guard = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        guard.setVariant(NarutoNpcVariant.LEAF_GENIN);
        try {
            h.getLevel().setDayTime(18000);
            h.assertTrue(guard.villageGuard() && guard.sleepHours(h.getLevel()), "A day guard sleeps at midnight");
            guard.setNightWatch(true);
            h.assertTrue(!guard.sleepHours(h.getLevel()), "The night watch is awake at midnight");
            h.getLevel().setDayTime(3000);
            h.assertTrue(guard.sleepHours(h.getLevel()), "and asleep in the morning");
            h.getLevel().setDayTime(9000);
            h.assertTrue(!guard.sleepHours(h.getLevel()), "and up four minutes before dusk");
        } finally {
            h.getLevel().setDayTime(time);
            guard.discard();
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "work_jobs_villageNpcCapDefaultsTo150")
    public static void villageNpcCapDefaultsTo150(GameTestHelper h) {
        h.assertTrue(new ShinobiWorldSettingsData().npcVillageCap() == 150, "A new world allows 150 NPCs a village");
        h.assertTrue(ShinobiWorldSettingsData.stepCap(ShinobiWorldSettingsData.NPC_CAP_STEPS, 150, false) == 200
                && ShinobiWorldSettingsData.stepCap(ShinobiWorldSettingsData.NPC_CAP_STEPS, 0, true) == 500, "The cap button steps and wraps");
        h.succeed();
    }
}
