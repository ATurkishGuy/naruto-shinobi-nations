package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShinobiWorkerGameTests {
    private static FakePlayer boss(GameTestHelper h, String name) {
        var player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(1, 2, 1)));
        return player;
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=60,batch="shinobi_worker")
    public static void workerNeverFightsAndKeepsWhatItFinds(GameTestHelper h) {
        var player = boss(h, "WorkerBoss");
        NarutoNpcEntity worker = ShinobiWorkerContractItem.hire(h.getLevel(), player, h.absolutePos(new BlockPos(2, 2, 2)));
        h.assertTrue(worker != null && worker.isWorker() && worker.villageWorker() && !worker.isOwnedBy(player)
                && ShinobiWorkforceData.villageKey(player).equals(worker.homeVillage()), "The call brings a local worker of the village, not the player's");
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        zombie.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(3, 2, 2)));
        h.getLevel().addFreshEntity(zombie);
        worker.setTarget(zombie);
        h.assertTrue(worker.getTarget() == null, "A worker never takes a target");
        var bread = new ItemEntity(h.getLevel(), worker.getX(), worker.getY(), worker.getZ(), new ItemStack(Items.BREAD, 5));
        h.getLevel().addFreshEntity(bread);
        h.assertTrue(worker.wantsToPickUp(bread.getItem()), "An owned NPC wants loose items");
        worker.pickUpItem(bread);
        h.assertTrue(worker.bag().countItem(Items.BREAD) == 5 && worker.getMainHandItem().isEmpty(),
                "Picked-up items go into the bag, not the hands");
        CompoundTag saved = new CompoundTag();
        worker.saveWithoutId(saved);
        NarutoNpcEntity copy = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        copy.load(saved);
        h.assertTrue(copy.bag().countItem(Items.BREAD) == 5 && copy.villageWorker() && copy.isWorker() && copy.homeVillage().equals(worker.homeVillage()),
                "The bag, village and kind survive saving");
        worker.discard();
        zombie.discard();
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=60,batch="shinobi_worker")
    public static void villageWorkerCapAndComingBack(GameTestHelper h) {
        var settings = ShinobiWorldSettingsData.get(h.getLevel());
        int originalCap = settings.workerVillageCap();
        boolean originalRespawn = settings.workerRespawn();
        try {
            while (settings.workerVillageCap() != 5) settings.cycleWorkerVillageCap(false);
            if (!settings.workerRespawn()) settings.toggleWorkerRespawn();
            var player = boss(h, "CapBoss");
            var workforce = ShinobiWorkforceData.get(h.getLevel().getServer());
            String village = ShinobiWorkforceData.villageKey(player);
            NarutoNpcEntity last = null;
            // held by reference: near a chunk edge of the test area an entity may not be listed by the level yet
            java.util.List<NarutoNpcEntity> hired = new java.util.ArrayList<>();
            for (int i = 0; i < 5; i++) {
                last = ShinobiWorkerContractItem.hire(h.getLevel(), player, h.absolutePos(new BlockPos(1 + i, 2, 3)));
                h.assertTrue(last != null, "Worker " + (i + 1) + " of 5 is allowed");
                hired.add(last);
            }
            h.assertTrue(ShinobiWorkerContractItem.hire(h.getLevel(), player, h.absolutePos(new BlockPos(1, 2, 4))) == null
                    && workforce.workerCount(village) == 5, "The sixth worker is refused at a cap of 5");
            int waiting = workforce.pendingCount();
            last.hurt(last.damageSources().genericKill(), Float.MAX_VALUE);
            h.assertTrue(!last.isAlive() && workforce.pendingCount() == waiting + 1 && workforce.workerCount(village) == 5,
                    "A dead worker is on its way back and still counts toward the cap");
            hired.addAll(workforce.respawnAllNow(h.getLevel().getServer()));
            h.assertTrue(workforce.workerCount(village) == 5 && workforce.pendingCount() == waiting,
                    "It comes back as one of the same five");
            for (var npc : hired) {
                h.assertTrue(npc.isWorker() && village.equals(npc.homeVillage()), "Everything that came back is still this village's worker");
                npc.discard();
            }
            h.assertTrue(workforce.workerCount(village) == 0, "Discarded workers no longer count: count " + workforce.workerCount(village)
                    + ", registered " + workforce.debugWorkers(village));
        } finally {
            while (settings.workerVillageCap() != originalCap) settings.cycleWorkerVillageCap(false);
            if (settings.workerRespawn() != originalRespawn) settings.toggleWorkerRespawn();
        }
        h.succeed();
    }
}
