package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShinobiDispatchGameTests {
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="shinobi_dispatch")
    public static void missionLengthOddsAndTemplatesFollowRank(GameTestHelper h) {
        h.assertTrue(ShinobiDispatchManager.minutes(NinjaRank.GENIN) == 3 && ShinobiDispatchManager.minutes(NinjaRank.KAGE) == 15,
                "Genin missions take 3 minutes, Kage missions 15");
        h.assertTrue(Math.abs(ShinobiDispatchManager.successChance(1) - 0.80D) < 1e-9
                && Math.abs(ShinobiDispatchManager.successChance(3) - 0.94D) < 1e-9
                && ShinobiDispatchManager.successChance(10) == 0.97D, "Teammates raise the odds, never to certainty");
        RandomSource random = RandomSource.create(7);
        for (NinjaRank rank : NinjaRank.values()) {
            MissionTemplate template = ShinobiDispatchManager.pickTemplate(rank, random);
            h.assertTrue(template.rank() == (rank == NinjaRank.ACADEMY_STUDENT ? NinjaRank.GENIN : rank),
                    rank + " shinobi get a mission of their own rank");
        }
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="shinobi_dispatch")
    public static void sentShinobiLeaveTheWorldAsOneTeam(GameTestHelper h) {
        var level = h.getLevel();
        var commander = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "Commander"));
        commander.moveTo(h.absoluteVec(new Vec3(1, 2, 1)));
        // the team comes back round the commander, maybe over a chunk line: in the game a player keeps those chunks
        // loaded; here they are forced first (it takes a tick), or one landing in an unloaded chunk would be there unseen
        net.minecraft.world.level.ChunkPos home = new net.minecraft.world.level.ChunkPos(commander.blockPosition());
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) level.setChunkForced(home.x + dx, home.z + dz, true);
        h.runAfterDelay(3, () -> {
        int before = ShinobiDispatchManager.teamsAway(level.getServer());
        ShinobiDispatchManager.dispatch(commander, new ArrayList<>());
        h.assertTrue(ShinobiDispatchManager.teamsAway(level.getServer()) == before, "Nobody selected, nobody leaves");
        List<NarutoNpcEntity> team = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
            h.assertTrue(npc != null, "The NPC spawns");
            npc.setVariant(NarutoNpcVariant.LEAF_GENIN);
            npc.moveTo(h.absoluteVec(new Vec3(2 + i, 2, 2)));
            level.addFreshEntity(npc);
            npc.assignOrder(commander, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
            team.add(npc);
        }
        NarutoNpcEntity stranger = ModEntities.NARUTO_NPC.get().create(level);
        stranger.setVariant(NarutoNpcVariant.LEAF_GENIN);
        stranger.moveTo(h.absoluteVec(new Vec3(5, 2, 2)));
        level.addFreshEntity(stranger);
        team.add(stranger); // not in this commander's squad: must stay behind
        ShinobiDispatchManager.dispatch(commander, team);
        h.assertTrue(ShinobiDispatchManager.teamsAway(level.getServer()) == before + 1, "The squad leaves as one team");
        h.assertTrue(team.get(0).isRemoved() && team.get(1).isRemoved(), "Both squad members are gone from the world");
        h.assertTrue(!stranger.isRemoved(), "Someone else's shinobi cannot be sent");
        stranger.discard();
        UUID first = team.get(0).getUUID(), second = team.get(1).getUUID();
        h.assertTrue(ShinobiDispatchManager.recall(commander), "The team can be brought home");
        h.assertTrue(ShinobiDispatchManager.teamsAway(level.getServer()) == before, "Nobody is away any more");
        var back = level.getEntity(first);
        h.assertTrue(back instanceof NarutoNpcEntity npc && npc.isAlive() && level.getEntity(second) != null
                && commander.getUUID().equals(npc.getCommanderUuid()), "Both come back as the same shinobi, still in the squad");
        h.assertTrue(((NarutoNpcEntity)back).getHealth() >= ((NarutoNpcEntity)back).getMaxHealth() * 0.34F, "Back at full health or wounded, never dead");
        h.assertTrue(!ShinobiDispatchManager.recall(commander), "Nothing left to recall");
        back.discard();
        level.getEntity(second).discard();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) level.setChunkForced(home.x + dx, home.z + dz, false);
        h.succeed();
        });
    }
}
