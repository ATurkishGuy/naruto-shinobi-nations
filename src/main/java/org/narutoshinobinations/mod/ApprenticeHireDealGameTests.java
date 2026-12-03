package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** PLAN_CIRAKLIK_KIRALAMA_ANLASMA.md: the apprenticeship, hiring from an organisation, deals in Ryo. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ApprenticeHireDealGameTests {
    private ApprenticeHireDealGameTests() {
    }

    private static FakePlayer player(GameTestHelper h, String name) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        return player;
    }

    private static NarutoNpcEntity npc(GameTestHelper h, NarutoNpcVariant variant) {
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        npc.setVariant(variant);
        npc.moveTo(h.absoluteVec(new Vec3(3.5, 2, 2.5)));
        npc.setNoAi(true);
        return npc;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "apprentice")
    public static void titlesComeFromAMentorOldAlchemistsKeepTheirs(GameTestHelper h) {
        FakePlayer fresh = player(h, "Fresh");
        h.assertTrue(GeneticData.title(fresh) == 0, "A newcomer has no title");
        h.assertTrue(GeneticData.title(List.of(), 30) == 2, "An old alchemist with 30 mixes and no title stays a journeyman");
        GeneticData.setTitle(fresh, 1);
        h.assertTrue(GeneticData.title(fresh) == 1 && GeneticData.perkRank(fresh) == 0, "Apprentice: the apprentice's perks");
        GeneticData.addXp(fresh, 200);
        h.assertTrue(GeneticData.title(fresh) == 1, "Mixes alone no longer promote");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "apprentice")
    public static void anOutsiderPaysTheFeeBringsBloodAndBecomesAnApprentice(GameTestHelper h) {
        FakePlayer wanderer = player(h, "Wanderer");
        NarutoNpcEntity tsunade = npc(h, NarutoNpcVariant.TSUNADE);
        h.assertTrue(AlchemyMentor.isMentor(tsunade) && AlchemyMentor.villageOf(NarutoNpcVariant.TSUNADE) == ShinobiVillage.LEAF, "Tsunade teaches in the Leaf");
        AlchemyMentor.choose(wanderer, tsunade, "learn_paid");
        h.assertTrue(!GeneticData.knows(wanderer, "mentor:asked"), "No Ryo, no lesson");
        wanderer.getInventory().add(new ItemStack(ModItems.RYO.get(), AlchemyMentor.FEE));
        AlchemyMentor.choose(wanderer, tsunade, "learn_paid");
        h.assertTrue(GeneticData.knows(wanderer, "mentor:asked") && wanderer.getInventory().countItem(ModItems.RYO.get()) == 0
                && wanderer.getInventory().countItem(ModItems.EMPTY_SYRINGE.get()) == 2, "The fee paid, two syringes for the first task");
        AlchemyMentor.choose(wanderer, tsunade, "give_blood");
        h.assertTrue(GeneticData.title(wanderer) == 0, "No tube, no apprenticeship");
        wanderer.getInventory().add(AlchemyItems.BloodSampleItem.of(ShinobiClan.UCHIHA, "Test"));
        AlchemyMentor.choose(wanderer, tsunade, "give_blood");
        h.assertTrue(GeneticData.title(wanderer) == 1 && GeneticData.knows(wanderer, "separating_salt")
                && wanderer.getInventory().contains(new ItemStack(ModItems.ALCHEMY_NOTEBOOK.get())), "An apprentice: the notebook and the salt");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "apprentice")
    public static void tasksPayOnceThenTheJourneymanExam(GameTestHelper h) {
        FakePlayer apprentice = player(h, "Apprentice");
        NarutoNpcEntity chiyo = npc(h, NarutoNpcVariant.CHIYO);
        GeneticData.setTitle(apprentice, 1);
        GeneticData.learn(apprentice, "seen:uchiha");
        AlchemyMentor.check(apprentice);
        AlchemyMentor.check(apprentice);
        h.assertTrue(GeneticData.xp(apprentice) == 2 && apprentice.getInventory().countItem(ModItems.EMPTY_SYRINGE.get()) == 2,
                "The blood task paid once: two points, two syringes");
        for (String key : List.of("made:separating_salt", "done:corpse", "catalyst:uchiha", "made:clan_essence", "made:clan_serum", "done:inject")) {
            GeneticData.learn(apprentice, key);
        }
        AlchemyMentor.check(apprentice);
        h.assertTrue(AlchemyMentor.nextQuest(GeneticData.known(apprentice)) == -1 && AlchemyMentor.allQuestsRewarded(apprentice)
                && GeneticData.xp(apprentice) == 14, "All seven paid: 14 points");
        AlchemyMentor.choose(apprentice, chiyo, "journeyman_exam");
        h.assertTrue(GeneticData.title(apprentice) == 1, "Not yet 25 points");
        GeneticData.addXp(apprentice, 11);
        apprentice.getInventory().add(AlchemyItems.DnaEssenceItem.of(ShinobiClan.UCHIHA, 60));
        AlchemyMentor.choose(apprentice, chiyo, "journeyman_exam");
        h.assertTrue(GeneticData.title(apprentice) == 1, "A 60% essence fails the exam");
        apprentice.getInventory().add(AlchemyItems.DnaEssenceItem.of(ShinobiClan.UCHIHA, 80));
        AlchemyMentor.choose(apprentice, chiyo, "journeyman_exam");
        h.assertTrue(GeneticData.title(apprentice) == 2 && GeneticData.perkRank(apprentice) == 1, "An 80% essence: a journeyman");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "apprentice")
    public static void wandererNotesMakeAnApprenticeWithoutAMentor(GameTestHelper h) {
        FakePlayer reader = player(h, "Reader");
        ItemStack notes = new ItemStack(ModItems.WANDERER_NOTES.get(), 2);
        reader.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, notes);
        notes.use(h.getLevel(), reader, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(GeneticData.title(reader) == 1 && notes.getCount() == 1, "The first reading makes an apprentice");
        notes.use(h.getLevel(), reader, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(GeneticData.known(reader).stream().anyMatch(k -> k.startsWith("hint:")), "The second gives a riddle");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "hire")
    public static void hirePricesAndContractsRunOut(GameTestHelper h) {
        h.assertTrue(ShinobiHire.price(ShinobiHire.Org.AKATSUKI, 1, 7) == 360, "One Akatsuki member for 7 days: 360 Ryo");
        h.assertTrue(ShinobiHire.price(ShinobiHire.Org.AKATSUKI, 10, 30) == 11572, "All Akatsuki for 30 days: a quarter off (11572)");
        h.assertTrue(ShinobiHire.price(ShinobiHire.Org.AKATSUKI, 2, 90) == 7406, "2 members for 90 days: a fifth off (7406)");
        h.assertTrue(ShinobiHire.price(ShinobiHire.Org.TAKA, 1, 7) == 180 && ShinobiHire.price(ShinobiHire.Org.SWORDSMEN, 1, 7) == 240,
                "Taka 180, the Seven Swordsmen 240 a member for 7 days");
        FakePlayer nobody = player(h, "Nobody");
        h.assertTrue(ShinobiHire.hire(nobody, ShinobiHire.Org.AKATSUKI, List.of(NarutoNpcVariant.ITACHI), 30).equals("not_kage"), "Only the Kage hires");
        NarutoNpcEntity itachi = npc(h, NarutoNpcVariant.ITACHI);
        long now = h.getLevel().getServer().overworld().getGameTime();
        itachi.getPersistentData().putLong(ShinobiHire.UNTIL, now + 100);
        h.assertTrue(ShinobiHire.isHired(itachi) && !ShinobiHire.expired(itachi, now), "Hired, days left");
        h.assertTrue(ShinobiHire.expired(itachi, now + 101), "Then the contract runs out");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "deal")
    public static void aDealIsHaggledOnlyInRyoThenPaid(GameTestHelper h) {
        FakePlayer kage = player(h, "Kage"), trader = player(h, "Trader");
        h.assertTrue(PlayerDeals.propose(kage, kage, 10, "x", true).equals("self"), "No deal with oneself");
        h.assertTrue(PlayerDeals.propose(kage, trader, 100, "Three Uchiha tubes", true).equals("ok"), "Proposed");
        PlayerDeals.Deal deal = null;
        for (int id = 1; id < 1000 && deal == null; id++) {
            PlayerDeals.Deal d = PlayerDeals.deal(id);
            if (d != null && d.proposer.equals(kage.getUUID())) deal = d;
        }
        h.assertTrue(deal != null && deal.turn.equals(trader.getUUID()), "The trader's turn");
        h.assertTrue(PlayerDeals.counter(kage, deal.id, 50).equals("not_turn"), "Not the proposer's turn");
        h.assertTrue(PlayerDeals.counter(trader, deal.id, 150).equals("ok") && deal.amount == 150 && deal.turn.equals(kage.getUUID()),
                "The trader raised it to 150; the Kage's turn");
        h.assertTrue(PlayerDeals.settle(h.getLevel().getServer(), deal, kage, trader).equals("ok") && PlayerDeals.deal(deal.id) != null,
                "The Kage is short: the deal stands");
        kage.getInventory().add(new ItemStack(ModItems.RYO.get(), 64));
        kage.getInventory().add(new ItemStack(ModItems.RYO.get(), 64));
        kage.getInventory().add(new ItemStack(ModItems.RYO.get(), 64));
        PlayerDeals.settle(h.getLevel().getServer(), deal, kage, trader);
        h.assertTrue(kage.getInventory().countItem(ModItems.RYO.get()) == 42 && trader.getInventory().countItem(ModItems.RYO.get()) == 150
                && PlayerDeals.deal(deal.id) == null, "150 Ryo changed hands and the deal is closed");
        h.succeed();
    }
}
