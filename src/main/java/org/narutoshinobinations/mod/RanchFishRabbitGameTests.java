package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** 11-21: shinobi loaded asleep worked lying down; rabbits and fish on the ranch. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RanchFishRabbitGameTests {
    private static FakePlayer boss(GameTestHelper h) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "RanchBoss"));
        player.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(1, 2, 1)));
        return player;
    }

    private static NarutoNpcEntity worker(GameTestHelper h, FakePlayer player) {
        NarutoNpcEntity npc = ShinobiWorkerContractItem.hire(h.getLevel(), player, h.absolutePos(new BlockPos(2, 1, 2)));
        if (npc == null) throw new IllegalStateException("no worker");
        npc.setNoAi(true);
        return npc;
    }

    private static WorkZoneData.Zone ranch(GameTestHelper h, FakePlayer player, String kind, int cap) {
        ServerLevel level = h.getLevel();
        for (int x = 0; x <= 8; x++) for (int z = 0; z <= 8; z++) {
            level.setBlock(h.absolutePos(new BlockPos(x, 0, z)), Blocks.GRASS_BLOCK.defaultBlockState(), 18);
            for (int y = 1; y <= 4; y++) level.setBlock(h.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), 18);
        }
        WorkZoneData.Zone zone = WorkZoneData.get(level.getServer()).create("test", WorkZoneData.Job.RANCH, "test:" + UUID.randomUUID(),
                player.getUUID(), level.dimension());
        zone.box = BoundingBox.fromCorners(h.absolutePos(new BlockPos(0, 0, 0)), h.absolutePos(new BlockPos(8, 3, 8)));
        zone.animalCaps.clear();
        zone.animalCaps.put(kind, cap);
        zone.buildFarm = false;
        zone.cull = false;
        return zone;
    }

    private static void tick(NarutoNpcEntity npc, WorkZoneData.Zone zone, net.minecraft.world.entity.Entity near) {
        npc.workState().layoutCheck = Long.MAX_VALUE;
        npc.moveTo(near.getX() + 0.6, near.getY(), near.getZ());   // a test worker cannot walk: kept beside the work
        WorkerJobs.tick(npc, zone);
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "ranch_fish_rabbit")
    public static void aShinobiLoadedAsleepWakesUpInsteadOfWorkingLyingDown(GameTestHelper h) {
        NarutoNpcEntity npc = worker(h, boss(h));
        BlockPos bed = new BlockPos(4, 1, 4);
        h.setBlock(bed, Blocks.RED_BED);
        npc.startSleeping(h.absolutePos(bed));   // as a save brings it back: asleep, but not by its SleepGoal
        h.assertTrue(npc.isSleeping(), "Asleep at first");
        h.runAfterDelay(3, () -> {
            h.assertTrue(!npc.isSleeping(), "Woken: no SleepGoal put it to bed");
            npc.discard();
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "ranch_fish_rabbit")
    public static void aBroughtKindIsTakenOnButAPetIsNot(GameTestHelper h) {
        FakePlayer player = boss(h);
        WorkZoneData.Zone zone = ranch(h, player, "minecraft:cow", 12);
        ServerLevel level = h.getLevel();
        var goat = EntityType.GOAT.create(level);
        var dog = EntityType.WOLF.create(level);
        dog.tame(player);
        for (var mob : List.of(goat, dog)) {
            BlockPos at = h.absolutePos(new BlockPos(4, 1, 4));
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            mob.setNoAi(true);
            level.addFreshEntity(mob);
        }
        NarutoNpcEntity npc = worker(h, player);
        tick(npc, zone, goat);
        h.assertTrue(zone.animalCaps.containsKey("minecraft:goat") && zone.animalCaps.get("minecraft:goat") == 12, "The goat's kind taken on: " + zone.animalCaps);
        h.assertTrue(!zone.animalCaps.containsKey("minecraft:wolf"), "A tame dog is a pet, not livestock");
        h.assertTrue(ShinobiSpawnRules.isManualSpawn(net.minecraft.world.entity.MobSpawnType.BUCKET), "Out of a bucket counts as brought");
        goat.discard();
        dog.discard();
        npc.discard();
        WorkZoneData.get(level.getServer()).remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100, batch = "ranch_fish_rabbit")
    public static void theRancherBreedsRabbitsWithCarrots(GameTestHelper h) {
        FakePlayer player = boss(h);
        WorkZoneData.Zone zone = ranch(h, player, "minecraft:rabbit", 12);
        ServerLevel level = h.getLevel();
        Rabbit a = EntityType.RABBIT.create(level), b = EntityType.RABBIT.create(level);
        for (Rabbit rabbit : List.of(a, b)) {
            BlockPos at = h.absolutePos(new BlockPos(4, 1, 4));
            rabbit.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            rabbit.setNoAi(true);
            level.addFreshEntity(rabbit);
        }
        NarutoNpcEntity npc = worker(h, player);
        WorkerJobs.keep(npc, new ItemStack(Items.CARROT, 8));
        for (int t = 0; t < 200 && !a.isInLove(); t++) tick(npc, zone, a);
        h.assertTrue(a.isInLove() && b.isInLove(), "Both rabbits fed carrots, status " + npc.workState().status);
        h.assertTrue(npc.bag().countItem(Items.CARROT) == 6, "Two carrots eaten");
        a.discard();
        b.discard();
        npc.discard();
        WorkZoneData.get(level.getServer()).remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100, batch = "ranch_fish_rabbit")
    public static void fishHatchOnKelpAndTheSurplusIsCulled(GameTestHelper h) {
        FakePlayer player = boss(h);
        WorkZoneData.Zone zone = ranch(h, player, "minecraft:cod", 3);
        ServerLevel level = h.getLevel();
        for (int x = 3; x <= 5; x++) for (int z = 3; z <= 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.WATER);
        for (int i = 0; i < 2; i++) {
            Cod cod = EntityType.COD.create(level);
            BlockPos at = h.absolutePos(new BlockPos(4, 0, 4));
            cod.moveTo(at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5);
            cod.setFromBucket(true);
            cod.setNoAi(true);
            level.addFreshEntity(cod);
        }
        AABB pond = AABB.of(zone.box).inflate(1);
        NarutoNpcEntity npc = worker(h, player);
        WorkerJobs.keep(npc, new ItemStack(Items.KELP, 4));
        Cod first = level.getEntitiesOfClass(Cod.class, pond).get(0);
        for (int t = 0; t < 400 && level.getEntitiesOfClass(Cod.class, pond).size() < 3; t++) tick(npc, zone, first);
        List<Cod> cods = level.getEntitiesOfClass(Cod.class, pond);
        h.assertTrue(cods.size() == 3, "A third cod hatched (cap 3), got " + cods.size() + ", status " + npc.workState().status);
        h.assertTrue(npc.bag().countItem(Items.KELP) == 3, "One kelp for it");
        h.assertTrue(cods.stream().allMatch(c -> c.fromBucket()), "Kept like bucketed fish (no despawning)");
        // culling on: it breeds on to twice the number and culls above the number
        zone.cull = true;
        zone.animalCaps.put("minecraft:cod", 2);
        for (int t = 0; t < 200 && level.getEntitiesOfClass(Cod.class, pond).stream().filter(c -> c.isAlive()).count() > 2; t++) {
            tick(npc, zone, first.isAlive() ? first : level.getEntitiesOfClass(Cod.class, pond).get(0));
        }
        h.assertTrue(level.getEntitiesOfClass(Cod.class, pond).stream().filter(c -> c.isAlive()).count() <= 2, "One over the number culled");
        level.getEntitiesOfClass(Cod.class, pond).forEach(c -> c.discard());
        npc.discard();
        WorkZoneData.get(level.getServer()).remove(zone.id);
        h.succeed();
    }
}
