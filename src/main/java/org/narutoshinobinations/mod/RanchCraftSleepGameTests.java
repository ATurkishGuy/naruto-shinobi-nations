package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Ranch pens and Fuin blocks, the crafter's furnace and stonecutter, the gatherer out in the wild, and sleep. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RanchCraftSleepGameTests {
    private static FakePlayer boss(GameTestHelper h, String name) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(1, 2, 1)));
        return player;
    }

    private static NarutoNpcEntity worker(GameTestHelper h, FakePlayer player, int x, int y, int z) {
        NarutoNpcEntity npc = ShinobiWorkerContractItem.hire(h.getLevel(), player, h.absolutePos(new BlockPos(x, y, z)));
        if (npc == null) throw new IllegalStateException("no worker");
        npc.setNoAi(true);
        return npc;
    }

    private static WorkZoneData.Zone zone(GameTestHelper h, WorkZoneData.Job job, BlockPos a, BlockPos b, FakePlayer player) {
        WorkZoneData.Zone zone = WorkZoneData.get(h.getLevel().getServer()).create("test", job, "test:" + UUID.randomUUID(), player.getUUID(), h.getLevel().dimension());
        zone.box = BoundingBox.fromCorners(h.absolutePos(a), h.absolutePos(b));
        return zone;
    }

    private static void floor(GameTestHelper h, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            h.getLevel().setBlock(h.absolutePos(new BlockPos(x, 0, z)), Blocks.GRASS_BLOCK.defaultBlockState(), 18);
            for (int y = 1; y <= 4; y++) h.getLevel().setBlock(h.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), 18);
        }
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 80, batch = "ranch_pens")
    public static void ranchKeepsEachKindInItsOwnPen(GameTestHelper h) {
        FakePlayer player = boss(h, "PenBoss");
        ServerLevel level = h.getLevel();
        floor(h, 0, 0, 12, 6);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.RANCH, new BlockPos(0, 1, 0), new BlockPos(12, 3, 6), player);
        zone.animalCaps.clear();
        zone.animalCaps.put("minecraft:cow", 12);
        zone.animalCaps.put("minecraft:sheep", 12);
        zone.buildFarm = true;
        h.assertTrue(RanchAnimals.pens(zone).size() == 2, "Two kinds, two pens: " + RanchAnimals.pens(zone));
        h.assertTrue(!RanchAnimals.dividers(zone).isEmpty() && RanchAnimals.gates(zone).size() == 2, "A fence between them and a gate to each");
        h.assertTrue(RanchAnimals.isAnimal(level, "minecraft:parrot") && !RanchAnimals.isAnimal(level, "minecraft:zombie"), "Parrots are animals, zombies not");
        // a sheep standing in the cow pen is carried to its own
        BoundingBox cowPen = RanchAnimals.penOf(zone, "minecraft:cow"), sheepPen = RanchAnimals.penOf(zone, "minecraft:sheep");
        BlockPos inCowPen = new BlockPos((cowPen.minX() + cowPen.maxX()) / 2, h.absolutePos(new BlockPos(0, 1, 0)).getY(), (cowPen.minZ() + cowPen.maxZ()) / 2);
        Sheep sheep = EntityType.SHEEP.create(level);
        sheep.moveTo(inCowPen.getX() + 0.5, inCowPen.getY(), inCowPen.getZ() + 0.5);
        sheep.setNoAi(true);
        level.addFreshEntity(sheep);
        NarutoNpcEntity npc = worker(h, player, 3, 1, 3);
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        // the pens are not fenced in the test (no fences in the stores): building is put off, only the moving is seen
        for (int t = 0; t < 120 && !RanchAnimals.inPen(sheepPen, sheep.blockPosition()); t++) {
            WorkerJobs.State state = npc.workState();
            state.layoutCheck = Long.MAX_VALUE;
            // a test worker cannot walk (and the sheep shoves it): it is kept beside the sheep, the moving is what is tested
            npc.moveTo(sheep.getX() + 0.6, sheep.getY(), sheep.getZ());
            WorkerJobs.tick(npc, zone);
            seen.add(state.status + "@" + state.cooldown);
        }
        h.assertTrue(RanchAnimals.inPen(sheepPen, sheep.blockPosition()), "The sheep is in the sheep pen: " + sheep.blockPosition() + ", status "
                + npc.workState().status + ", pens " + RanchAnimals.pens(zone) + ", kind " + RanchAnimals.kind(sheep) + ", caps " + zone.animalCaps
                + ", seen " + seen + ", build " + zone.buildFarm + ", in zone " + zone.contains(sheep.blockPosition()) + ", npc at " + npc.blockPosition());
        sheep.discard();
        npc.discard();
        WorkZoneData.get(level.getServer()).remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "fuin_gate")
    public static void fuinGateLetsPeopleThroughButNotAnimals(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        level.setBlock(at, ModBlocks.FUIN_GATE.get().defaultBlockState(), 3);
        var state = level.getBlockState(at);
        Cow cow = EntityType.COW.create(level);
        FakePlayer player = boss(h, "GateWalker");
        NarutoNpcEntity npc = worker(h, player, 1, 1, 1);
        h.assertTrue(!state.getCollisionShape(level, at, CollisionContext.of(cow)).isEmpty(), "A cow meets a wall");
        h.assertTrue(state.getCollisionShape(level, at, CollisionContext.of(player)).isEmpty(), "A player walks through");
        h.assertTrue(state.getCollisionShape(level, at, CollisionContext.of(npc)).isEmpty(), "A shinobi walks through");
        cow.discard();
        npc.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "fuin_seal")
    public static void fuinSealPullsAParrotBackIntoItsPen(GameTestHelper h) {
        FakePlayer player = boss(h, "SealBoss");
        ServerLevel level = h.getLevel();
        floor(h, 0, 0, 8, 8);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.RANCH, new BlockPos(0, 1, 0), new BlockPos(8, 3, 8), player);
        zone.animalCaps.clear();
        zone.animalCaps.put("minecraft:parrot", 6);
        h.assertTrue(!FuinSealBlock.sealed(level, zone), "No seal yet");
        h.setBlock(new BlockPos(4, 1, 4), ModBlocks.FUIN_SEAL.get());
        WorkZoneData.get(level.getServer()).remove(zone.id);   // a fresh id: the seal cache is per zone
        WorkZoneData.Zone sealedZone = zone(h, WorkZoneData.Job.RANCH, new BlockPos(0, 1, 0), new BlockPos(8, 3, 8), player);
        sealedZone.animalCaps.clear();
        sealedZone.animalCaps.put("minecraft:parrot", 6);
        h.assertTrue(FuinSealBlock.sealed(level, sealedZone), "The seal is found");
        Parrot parrot = EntityType.PARROT.create(level);
        BlockPos inside = h.absolutePos(new BlockPos(3, 1, 3));
        parrot.moveTo(inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5);
        parrot.setNoAi(true);
        level.addFreshEntity(parrot);
        h.assertTrue(!RanchAnimals.breeds(parrot) && RanchAnimals.escaper(parrot), "A parrot is kept, not bred, and can fly off");
        FuinSealBlock.hold(level, sealedZone);   // seen inside: it is the ranch's now
        BlockPos outside = h.absolutePos(new BlockPos(14, 2, 3));
        parrot.teleportTo(outside.getX() + 0.5, outside.getY(), outside.getZ() + 0.5);
        FuinSealBlock.hold(level, sealedZone);
        h.assertTrue(RanchAnimals.inPen(sealedZone.box, parrot.blockPosition()), "Pulled back in: " + parrot.blockPosition());
        parrot.discard();
        WorkZoneData.get(level.getServer()).remove(sealedZone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "crafter_furnace")
    public static void crafterSetsDownAFurnaceAndCutsStone(GameTestHelper h) {
        FakePlayer player = boss(h, "KitchenBoss");
        ServerLevel level = h.getLevel();
        floor(h, 0, 0, 6, 6);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.CRAFTING_TABLE);
        h.setBlock(new BlockPos(1, 1, 1), Blocks.CHEST);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.CRAFT, new BlockPos(0, 1, 0), new BlockPos(6, 3, 6), player);
        zone.localChest = h.absolutePos(new BlockPos(1, 1, 1));
        Container chest = (Container) level.getBlockEntity(zone.localChest);
        chest.setItem(0, new ItemStack(Items.COBBLESTONE, 8));
        NarutoNpcEntity npc = worker(h, player, 3, 1, 4);
        for (int t = 0; t < 200; t++) WorkerJobs.tick(npc, zone);
        boolean furnace = false;
        for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            if (h.getBlockState(new BlockPos(3, 1, 3).relative(side)).is(Blocks.FURNACE)) furnace = true;
        }
        h.assertTrue(furnace, "A furnace beside the table, made from the cobblestone: status " + npc.workState().status + ", bag " + npc.bag());
        // a stonecutter: stone brick stairs asked for, cut from stone bricks
        h.setBlock(new BlockPos(5, 1, 5), Blocks.STONECUTTER);
        CrafterJob.forget(zone.id);   // the test's ticks all fall in one game tick: the five-second look is not due yet
        chest.setItem(1, new ItemStack(Items.STONE_BRICKS, 4));
        CrafterJob.request(zone.village, java.util.List.of(Items.STONE_BRICK_STAIRS), 1);
        for (int t = 0; t < 200; t++) WorkerJobs.tick(npc, zone);
        int stairs = npc.bag().countItem(Items.STONE_BRICK_STAIRS);
        for (int slot = 0; slot < chest.getContainerSize(); slot++) if (chest.getItem(slot).is(Items.STONE_BRICK_STAIRS)) stairs += chest.getItem(slot).getCount();
        h.assertTrue(stairs > 0, "Stairs cut at the stonecutter: status " + npc.workState().status);
        npc.discard();
        WorkZoneData.get(level.getServer()).remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "gatherer_wild")
    public static void gathererTakesLogsOutInTheWild(GameTestHelper h) {
        FakePlayer player = boss(h, "WildBoss");
        ServerLevel level = h.getLevel();
        // Keep neighboring fixtures outside the gatherer's resource search and keep the plot away from village land.
        BlockPos wild = h.absolutePos(new BlockPos(4, 1, 4)).offset(0, 0, 512).atY(level.getMaxBuildHeight() - 100);
        for (int i = 0; i < 20 && !GathererJob.farFromVillages(level, wild); i++) wild = wild.offset(0, 0, 512);
        net.minecraft.world.level.ChunkPos chunk = new net.minecraft.world.level.ChunkPos(wild);
        level.setChunkForced(chunk.x, chunk.z, true);
        level.getChunk(chunk.x, chunk.z);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            level.setBlock(wild.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 18);
            for (int y = 0; y <= 6; y++) level.setBlock(wild.offset(x, y, z), Blocks.AIR.defaultBlockState(), 18);
        }
        for (int y = 0; y <= 2; y++) level.setBlock(wild.offset(1, y, 1), Blocks.OAK_LOG.defaultBlockState(), 18);
        WorkZoneData.Zone zone = WorkZoneData.get(level.getServer()).create("test", WorkZoneData.Job.GATHER, "test:" + UUID.randomUUID(), player.getUUID(), level.dimension());
        NarutoNpcEntity npc = worker(h, player, 4, 1, 4);
        npc.moveTo(wild.getX() + 0.5, wild.getY(), wild.getZ() + 0.5);
        npc.bag().addItem(new ItemStack(Items.STONE_AXE));
        npc.bag().addItem(new ItemStack(Items.STONE_PICKAXE));
        WorkerJobs.State state = npc.workState();
        state.tripStart = level.getGameTime();   // out on its trip, the kit taken
        state.roamTarget = wild;
        for (int t = 0; t < 300 && npc.bag().countItem(Items.OAK_LOG) == 0; t++) WorkerJobs.tick(npc, zone);
        h.assertTrue(npc.bag().countItem(Items.OAK_LOG) > 0, "A log gathered: status " + state.status + ", target " + state.target
                + ", wild " + GathererJob.farFromVillages(level, wild));
        npc.discard();
        level.setChunkForced(chunk.x, chunk.z, false);
        WorkZoneData.get(level.getServer()).remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "sleepless")
    public static void aShinobiThatMissedANightIsSleepless(GameTestHelper h) {
        FakePlayer player = boss(h, "SleepBoss");
        NarutoNpcEntity npc = worker(h, player, 2, 1, 2);
        npc.makeVillageWorker("leaf");
        long now = h.getLevel().getGameTime();
        npc.getPersistentData().putLong("NsnSleptAt", now - 40000);
        h.assertTrue(npc.tired(), "A whole night missed: sleepless");
        npc.getPersistentData().putLong("NsnSleptAt", now);
        h.assertTrue(!npc.tired(), "Slept: rested");
        npc.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "miner_hands")
    public static void minerBreaksDirtByHandNotWithThePickaxe(GameTestHelper h) {
        FakePlayer player = boss(h, "DirtBoss");
        floor(h, 0, 0, 4, 4);
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
        NarutoNpcEntity npc = worker(h, player, 2, 3, 2);
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        npc.bag().addItem(pickaxe);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.MINE, new BlockPos(1, 1, 1), new BlockPos(3, 1, 3), player);
        for (int t = 0; t < 600; t++) WorkerJobs.tick(npc, zone);
        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 2)).isAir(), "The dirt is dug: status " + npc.workState().status);
        int wear = 0;
        for (int slot = 0; slot < npc.bag().getContainerSize(); slot++) if (npc.bag().getItem(slot).is(Items.IRON_PICKAXE)) wear = npc.bag().getItem(slot).getDamageValue();
        if (npc.getMainHandItem().is(Items.IRON_PICKAXE)) wear = npc.getMainHandItem().getDamageValue();
        h.assertTrue(wear == 0, "The pickaxe was not used on dirt (worn " + wear + ")");
        npc.discard();
        WorkZoneData.get(h.getLevel().getServer()).remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "ranch_eggs")
    public static void rancherHatchesEggsFromTheStoresAndAsksWhenThereAreNone(GameTestHelper h) {
        FakePlayer player = boss(h, "EggBoss");
        ServerLevel level = h.getLevel();
        floor(h, 0, 0, 6, 6);
        h.setBlock(new BlockPos(1, 1, 1), Blocks.CHEST);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.RANCH, new BlockPos(0, 1, 0), new BlockPos(6, 3, 6), player);
        zone.animalCaps.clear();
        zone.animalCaps.put("minecraft:cow", 6);
        zone.localChest = h.absolutePos(new BlockPos(1, 1, 1));
        NarutoNpcEntity npc = worker(h, player, 3, 1, 3);
        // not fenced: no animal is let out on open land (it switches fencing on and asks for fences)
        zone.buildFarm = false;
        ((Container) level.getBlockEntity(zone.localChest)).setItem(1, new ItemStack(Items.COW_SPAWN_EGG, 1));
        for (int t = 0; t < 20; t++) WorkerJobs.tick(npc, zone);
        h.assertTrue(zone.buildFarm && level.getEntitiesOfClass(Cow.class, net.minecraft.world.phys.AABB.of(zone.box).inflate(2)).isEmpty(),
                "Unfenced: fencing switched on, no cow let out (" + npc.workState().status + ")");
        ((Container) level.getBlockEntity(zone.localChest)).setItem(1, ItemStack.EMPTY);
        // fenced, with the pen's Fuin gate
        for (int x = 0; x <= 6; x++) for (int z = 0; z <= 6; z++) {
            if (x == 0 || x == 6 || z == 0 || z == 6) h.setBlock(new BlockPos(x, 1, z), Blocks.OAK_FENCE);
        }
        for (BlockPos gate : RanchAnimals.gates(zone)) level.setBlock(new BlockPos(gate.getX(), h.absolutePos(new BlockPos(0, 1, 0)).getY(), gate.getZ()),
                ModBlocks.FUIN_GATE.get().defaultBlockState(), 3);
        npc.workState().cooldown = 0;
        npc.workState().fencedAt = Long.MIN_VALUE / 2;   // counted again now (the test's ticks fall in one game tick)
        for (int t = 0; t < 20; t++) WorkerJobs.tick(npc, zone);
        h.assertTrue(npc.workState().status.equals("need_animals"), "No cows, no eggs, no Ryo: it asks (" + npc.workState().status + ")");
        ((Container) level.getBlockEntity(zone.localChest)).setItem(0, new ItemStack(Items.COW_SPAWN_EGG, 2));
        npc.workState().cooldown = 0;
        for (int t = 0; t < 200; t++) {
            npc.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)));   // a test worker cannot walk: beside the chest and the pen's middle
            WorkerJobs.tick(npc, zone);
        }
        int cows = level.getEntitiesOfClass(Cow.class, net.minecraft.world.phys.AABB.of(zone.box).inflate(2)).size();
        h.assertTrue(cows >= 2, "Two cows hatched from the eggs: " + cows + ", status " + npc.workState().status);
        level.getEntitiesOfClass(Cow.class, net.minecraft.world.phys.AABB.of(zone.box).inflate(2)).forEach(net.minecraft.world.entity.Entity::discard);
        npc.discard();
        WorkZoneData.get(level.getServer()).remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "worker_comes")
    public static void aWorkerFarFromItsZoneGoesThere(GameTestHelper h) {
        FakePlayer player = boss(h, "ComeBoss");
        floor(h, 0, 0, 4, 4);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.RANCH, new BlockPos(0, 1, 0), new BlockPos(4, 3, 4), player);
        NarutoNpcEntity npc = worker(h, player, 2, 1, 2);
        npc.moveTo(npc.getX() + 90, npc.getY() + 20, npc.getZ());   // far off (and in the air there: the shinobi flickers)
        h.assertTrue(WorkerJobs.awayFrom(npc, zone, 16), "It starts far away");
        for (int t = 0; t < 5; t++) WorkerJobs.tick(npc, zone);
        h.assertTrue(!WorkerJobs.awayFrom(npc, zone, 16), "It came to its zone: at " + npc.blockPosition() + ", status " + npc.workState().status);
        npc.discard();
        WorkZoneData.get(h.getLevel().getServer()).remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "fuin_water")
    public static void fuinSealKeepsAnAxolotlInItsPensWater(GameTestHelper h) {
        FakePlayer player = boss(h, "WaterBoss");
        ServerLevel level = h.getLevel();
        floor(h, 0, 0, 8, 8);
        for (int x = 3; x <= 5; x++) for (int z = 3; z <= 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.WATER);
        h.setBlock(new BlockPos(1, 1, 1), ModBlocks.FUIN_SEAL.get());
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.RANCH, new BlockPos(0, 0, 0), new BlockPos(8, 3, 8), player);
        zone.animalCaps.clear();
        zone.animalCaps.put("minecraft:axolotl", 4);
        h.assertTrue(RanchAnimals.isAnimal(level, "minecraft:dolphin"), "Dolphins can be chosen too");
        var axolotl = EntityType.AXOLOTL.create(level);
        BlockPos inside = h.absolutePos(new BlockPos(4, 0, 4));
        axolotl.moveTo(inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5);
        axolotl.setNoAi(true);
        level.addFreshEntity(axolotl);
        FuinSealBlock.hold(level, zone);   // seen in its pen
        BlockPos outside = h.absolutePos(new BlockPos(14, 1, 4));
        axolotl.teleportTo(outside.getX() + 0.5, outside.getY(), outside.getZ() + 0.5);
        FuinSealBlock.hold(level, zone);
        h.assertTrue(level.getFluidState(axolotl.blockPosition()).is(net.minecraft.tags.FluidTags.WATER),
                "Back in the pen's water: " + axolotl.blockPosition());
        axolotl.discard();
        WorkZoneData.get(level.getServer()).remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100, batch = "ranch_fence_no_gates")
    public static void ranchFencesItsPensEvenWithoutFuinGates(GameTestHelper h) {
        FakePlayer player = boss(h, "FenceBoss");
        ServerLevel level = h.getLevel();
        floor(h, 0, 0, 12, 6);
        h.setBlock(new BlockPos(1, 1, 1), Blocks.CHEST);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.RANCH, new BlockPos(0, 1, 0), new BlockPos(12, 3, 6), player);
        zone.animalCaps.clear();
        zone.animalCaps.put("minecraft:cow", 6);
        zone.animalCaps.put("minecraft:sheep", 6);
        zone.localChest = h.absolutePos(new BlockPos(1, 1, 1));
        Container chest = (Container) level.getBlockEntity(zone.localChest);
        chest.setItem(0, new ItemStack(Items.BIRCH_FENCE, 64));
        NarutoNpcEntity npc = worker(h, player, 6, 1, 3);
        for (int t = 0; t < 6000; t++) WorkerJobs.tick(npc, zone);   // a test worker cannot walk: far posts wait for its Shunshin
        int y = h.absolutePos(new BlockPos(0, 1, 0)).getY();
        int open = 0;
        for (BlockPos column : FarmLayout.fenceLine(zone)) {
            var state = level.getBlockState(new BlockPos(column.getX(), y, column.getZ()));
            if (!state.is(net.minecraft.tags.BlockTags.FENCES) && !(state.getBlock() instanceof FuinGateBlock) && !(state.getBlock() instanceof net.minecraft.world.level.block.ChestBlock)) open++;
        }
        h.assertTrue(open == 0, "Edge and pen lines fenced with no Fuin gate in the chest (gates stood in for by fences): " + open
                + " open, status " + npc.workState().status);
        // Fuin gates come: the stand-in fences make way for them
        chest.setItem(1, new ItemStack(ModItems.FUIN_GATE.get(), 2));
        npc.workState().layoutCheck = 0;
        for (int t = 0; t < 3000; t++) WorkerJobs.tick(npc, zone);
        int gates = 0;
        for (BlockPos gate : RanchAnimals.gates(zone)) if (level.getBlockState(new BlockPos(gate.getX(), y, gate.getZ())).getBlock() instanceof FuinGateBlock) gates++;
        h.assertTrue(gates == 2, "Each pen got its Fuin gate: " + gates + ", status " + npc.workState().status);
        npc.discard();
        WorkZoneData.get(level.getServer()).remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "ranch_old_dividers")
    public static void ranchTakesDownDividersOfAnOldPenLayout(GameTestHelper h) {
        FakePlayer player = boss(h, "OldPenBoss");
        ServerLevel level = h.getLevel();
        floor(h, 0, 0, 12, 6);
        WorkZoneData.Zone zone = zone(h, WorkZoneData.Job.RANCH, new BlockPos(0, 1, 0), new BlockPos(12, 3, 6), player);
        zone.animalCaps.clear();
        zone.animalCaps.put("minecraft:cow", 6);
        zone.animalCaps.put("minecraft:sheep", 6);
        // a divider of three pens (x 4) stands across the two pens now (divider at x 6)
        h.assertTrue(!RanchAnimals.oldDividers(zone).isEmpty(), "Old lines are known");
        BlockPos old = new BlockPos(4, 1, 3);
        h.setBlock(old, Blocks.OAK_FENCE);
        h.assertTrue(RanchAnimals.oldDividers(zone).contains(new BlockPos(h.absolutePos(old).getX(), 0, h.absolutePos(old).getZ())), "x 4 is an old divider");
        NarutoNpcEntity npc = worker(h, player, 4, 1, 2);
        for (int t = 0; t < 40; t++) {
            npc.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1, 2.5)));
            FarmLayout.build(level, npc, zone, npc.workState());
            if (npc.workState().cooldown > 0) npc.workState().cooldown--;
        }
        h.assertTrue(!h.getBlockState(old).is(net.minecraft.tags.BlockTags.FENCES), "The old divider's fence is taken down");
        h.assertTrue(RanchAnimals.feeds(level, "minecraft:chicken").contains(Items.WHEAT_SEEDS)
                && RanchAnimals.feeds(level, "minecraft:sheep").contains(Items.WHEAT) && RanchAnimals.feeds(level, "minecraft:parrot").isEmpty(),
                "Feeds: chickens seeds, sheep wheat, parrots none");
        npc.discard();
        WorkZoneData.get(level.getServer()).remove(zone.id);
        h.succeed();
    }
}
