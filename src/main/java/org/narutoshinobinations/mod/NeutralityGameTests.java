package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** HIKAYE_BOLUM5_6_PLAN.md 2.1-2.2: neutrals leave a ninja of no village alone; a killed unique may stay dead. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NeutralityGameTests {
    private static FakePlayer player(GameTestHelper h, String name) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        return player;
    }

    private static NarutoNpcEntity npc(GameTestHelper h, NarutoNpcVariant variant) {
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        h.assertTrue(npc != null, "NPC created");
        npc.setVariant(variant);
        npc.moveTo(h.absoluteVec(new Vec3(4.5, 2, 4.5)));
        return npc;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "neutrality")
    public static void neutralsSpareTheVillageless(GameTestHelper h) {
        FakePlayer free = player(h, "Free"), leaf = player(h, "Leaf");
        PlayerNinjaProgressData.setVillage(leaf, ShinobiVillage.LEAF);
        NarutoNpcEntity itachi = npc(h, NarutoNpcVariant.ITACHI), bandit = npc(h, NarutoNpcVariant.ROGUE_NINJA),
                madara = npc(h, NarutoNpcVariant.MADARA), genin = npc(h, NarutoNpcVariant.LEAF_GENIN);
        h.assertFalse(itachi.isHostileTo(free) || bandit.isHostileTo(free) || madara.isHostileTo(free),
                "Akatsuki, bandits and Madara leave a ninja of no village alone");
        h.assertFalse(genin.isHostileTo(free), "A village ninja leaves him alone outside the village");
        PlayerNinjaProgressData.setTrespassVillage(free, ShinobiVillage.LEAF);
        h.assertTrue(genin.isHostileTo(free), "Inside the Leaf uninvited: the genin attacks");
        free.getPersistentData().putBoolean(VillageBoundaryManager.GUEST, true);
        h.assertFalse(genin.isHostileTo(free), "A guest (the story) walks in unharmed");
        free.getPersistentData().remove(VillageBoundaryManager.GUEST);
        PlayerNinjaProgressData.setTrespassVillage(free, null);
        h.assertTrue(itachi.isHostileTo(leaf) && bandit.isHostileTo(leaf), "A village ninja is still fair game");

        NarutoNpcEntity foe = npc(h, NarutoNpcVariant.ROGUE_NINJA);
        foe.getPersistentData().putBoolean("NsnStoryFoe", true);
        h.assertTrue(foe.isHostileTo(free), "A story foe always fights");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "neutrality")
    public static void strikeOneAndTheGroupRemembers(GameTestHelper h) {
        FakePlayer free = player(h, "Striker");
        NarutoNpcEntity kisame = npc(h, NarutoNpcVariant.KISAME), itachi = npc(h, NarutoNpcVariant.ITACHI),
                bandit = npc(h, NarutoNpcVariant.ROGUE_NINJA);
        for (int i = 0; i < 12 && !PlayerNinjaProgressData.hasGrudge(free, "AKATSUKI"); i++) {
            kisame.invulnerableTime = 0;
            kisame.hurt(h.getLevel().damageSources().playerAttack(free), 1.0F);   // a substitution may dodge a blow
        }
        h.assertTrue(PlayerNinjaProgressData.hasGrudge(free, "AKATSUKI"), "Striking Kisame leaves a grudge");
        h.assertTrue(itachi.isHostileTo(free), "All of Akatsuki hunts him now");
        h.assertFalse(bandit.isHostileTo(free), "Bandits are a group of their own");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "neutrality")
    public static void desertersAndWarmongersAreHunted(GameTestHelper h) {
        FakePlayer deserter = player(h, "Deserter"), warmonger = player(h, "Warmonger");
        PlayerNinjaProgressData.setFormerVillage(deserter, ShinobiVillage.SAND);
        PlayerNinjaProgressData.setDeclaredWar(warmonger, true);
        NarutoNpcEntity itachi = npc(h, NarutoNpcVariant.ITACHI), genin = npc(h, NarutoNpcVariant.LEAF_GENIN);
        h.assertTrue(itachi.isHostileTo(deserter), "One who left a village is no neutral");
        h.assertTrue(itachi.isHostileTo(warmonger) && genin.isHostileTo(warmonger), "War declared: neutrals and village ninja fight him");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "neutrality")
    public static void aKilledUniqueMayStayDead(GameTestHelper h) {
        NarutoWorldData data = NarutoWorldData.get(h.getLevel().getServer().overworld());
        NarutoNpcVariant who = NarutoNpcVariant.HIASHI_HYUGA;
        java.util.UUID tracked = data.uuid(who);
        data.markKilled(who, tracked == null ? UUID.randomUUID() : tracked);
        h.assertTrue(data.wasKilled(who), "His death is marked");
        if (tracked != null) {
            data.revived(who);
            data.markKilled(who, UUID.randomUUID());
            h.assertFalse(data.wasKilled(who), "A copy dying does not kill the real one");
            data.markKilled(who, tracked);
        }
        NarutoNpcEntity again = npc(h, who);
        var before = NarutoNpcPopulationManager.uniqueRespawn;
        try {
            NarutoNpcPopulationManager.uniqueRespawn = (level, variant) -> variant != who;
            h.assertFalse(NarutoNpcPopulationManager.allowJoin(h.getLevel(), again), "Killed for good: he does not come back");
        } finally {
            NarutoNpcPopulationManager.uniqueRespawn = before;
            data.revived(who);   // leave the test world as it was
        }
        h.assertFalse(data.wasKilled(who), "A return clears the mark");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "neutrality")
    public static void ownShinobiAndWarmongersHoldTheirLines(GameTestHelper h) {
        FakePlayer boss = player(h, "Boss"), deserter = player(h, "LeafAtWar");
        NarutoNpcEntity member = npc(h, NarutoNpcVariant.ROGUE_NINJA);
        member.assignOrder(boss, NarutoNpcEntity.ShinobiOrder.ATTACK_ALL, null);
        member.setTarget(boss);
        h.assertTrue(member.getTarget() == null, "A shinobi never takes its own commander as a target");
        PlayerNinjaProgressData.setVillage(deserter, ShinobiVillage.LEAF);
        NarutoNpcEntity genin = npc(h, NarutoNpcVariant.LEAF_GENIN);
        h.assertTrue(VillageAffiliation.areProtectedAllies(h.getLevel(), deserter, genin), "Same village: protected allies");
        PlayerNinjaProgressData.setDeclaredWar(deserter, true);
        h.assertFalse(VillageAffiliation.areProtectedAllies(h.getLevel(), deserter, genin), "War declared: no longer protected, even at home");
        h.succeed();
    }
}
