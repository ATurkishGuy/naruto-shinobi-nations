package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Alchemy (PLAN_SIMYA_DNA.md): recipes and their hints, blood from bodies only, genetic resistance, injection. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AlchemyGameTests {
    private static FakePlayer shinobi(GameTestHelper h, String name, ShinobiClan clan, double x) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new Vec3(x, 2, 4.5)));
        if (clan != null) PlayerShinobiData.setClan(player, clan);
        return player;
    }

    private static ItemStack water() {
        return PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
    }

    private static ItemStack blood(ShinobiClan clan) {
        return AlchemyItems.BloodSampleItem.of(clan, "Test");
    }

    private static ItemStack blood(ShinobiClan clan, int quality) {
        return AlchemyItems.BloodSampleItem.of(clan, "Test", quality, false);
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy")
    public static void recipesMatchInAnyOrderAndAMissTellsHowClose(GameTestHelper h) {
        AlchemyRecipes.Result salt = AlchemyRecipes.mix(List.of(water(), new ItemStack(Items.GUNPOWDER), new ItemStack(Items.SUGAR),
                new ItemStack(Items.REDSTONE), new ItemStack(Items.BONE_MEAL)));
        h.assertTrue(salt.success() && salt.output().is(ModItems.SEPARATING_SALT.get()) && salt.output().getCount() == 2, "Salt in any order");
        AlchemyRecipes.Result miss = AlchemyRecipes.mix(List.of(water(), new ItemStack(Items.GUNPOWDER), new ItemStack(Items.SUGAR),
                new ItemStack(Items.REDSTONE), new ItemStack(Items.DIRT)));
        h.assertTrue(!miss.success() && miss.matched() == 4 && miss.total() == 5, "Four of five, got " + miss.matched() + "/" + miss.total());
        h.assertTrue(AlchemyRecipes.precious(blood(ShinobiClan.UCHIHA)) && !AlchemyRecipes.precious(new ItemStack(Items.SUGAR)),
                "Blood survives a failed mix, sugar does not");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy")
    public static void essenceWantsOneBloodlineAndItsOwnCatalyst(GameTestHelper h) {
        ItemStack salt = new ItemStack(ModItems.SEPARATING_SALT.get());
        AlchemyRecipes.Result good = AlchemyRecipes.mix(List.of(blood(ShinobiClan.UZUMAKI, 90), salt, blood(ShinobiClan.UZUMAKI, 80),
                new ItemStack(Items.PAPER), blood(ShinobiClan.UZUMAKI, 70)));
        h.assertTrue(good.success() && AlchemyItems.DnaEssenceItem.clanOf(good.output()) == ShinobiClan.UZUMAKI
                && AlchemyItems.purity(good.output()) == 80, "Uzumaki essence with paper, as pure as the tubes' average (80)");
        AlchemyRecipes.Result wrong = AlchemyRecipes.mix(List.of(blood(ShinobiClan.UZUMAKI), salt, blood(ShinobiClan.UZUMAKI),
                new ItemStack(Items.BLAZE_POWDER), blood(ShinobiClan.UZUMAKI)));
        h.assertTrue(!wrong.success() && "wrong_catalyst".equals(wrong.reason()) && wrong.clan() == ShinobiClan.UZUMAKI,
                "The Uchiha catalyst does not bind Uzumaki blood: " + wrong.reason());
        AlchemyRecipes.Result mixed = AlchemyRecipes.mix(List.of(blood(ShinobiClan.UZUMAKI), salt, blood(ShinobiClan.TURK),
                new ItemStack(Items.PAPER), blood(ShinobiClan.UZUMAKI)));
        h.assertTrue(!mixed.success() && "blood_disagrees".equals(mixed.reason()), "Two clans reject each other");
        AlchemyRecipes.Result refined = AlchemyRecipes.mix(List.of(AlchemyItems.DnaEssenceItem.of(ShinobiClan.UZUMAKI, 80),
                new ItemStack(ModItems.CHAKRA_CATALYST.get()), blood(ShinobiClan.UZUMAKI)));
        h.assertTrue(refined.success() && AlchemyItems.purity(refined.output()) == 90, "Refined: ten purer");
        AlchemyRecipes.Result capped = AlchemyRecipes.mix(List.of(AlchemyItems.DnaEssenceItem.of(ShinobiClan.UZUMAKI, 95),
                new ItemStack(ModItems.CHAKRA_CATALYST.get()), blood(ShinobiClan.UZUMAKI)));
        h.assertTrue(capped.success() && AlchemyItems.purity(capped.output()) == 99, "At most 99");
        AlchemyRecipes.Result serum = AlchemyRecipes.mix(List.of(AlchemyItems.DnaEssenceItem.of(ShinobiClan.UZUMAKI, 80),
                new ItemStack(ModItems.EMPTY_SYRINGE.get()), new ItemStack(Items.HONEY_BOTTLE), new ItemStack(Items.NETHER_WART)));
        h.assertTrue(serum.success() && AlchemyItems.purity(serum.output()) == 80, "The serum keeps the essence's purity");
        h.assertTrue(AlchemyRecipes.isKekkei(AlchemyRecipes.byKey("sharingan_serum")), "The kekkei genkai serums are back, for masters only (PLAN_SIMYA_FAZ4.md 4h)");
        java.util.Set<net.minecraft.world.item.Item> catalysts = new java.util.HashSet<>();
        for (ShinobiClan clan : ShinobiClan.values()) catalysts.add(GeneticData.catalyst(clan));
        h.assertTrue(catalysts.size() == ShinobiClan.values().length, "Every clan has a catalyst of its own");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy")
    public static void theSameOneKilledAgainSoonLeavesADryBody(GameTestHelper h) {
        FakePlayer victim = shinobi(h, "Spawncamped", ShinobiClan.SENJU, 4.5);
        BloodDraw.death(new net.minecraftforge.event.entity.living.LivingDeathEvent(victim, victim.damageSources().generic()));
        BloodDraw.death(new net.minecraftforge.event.entity.living.LivingDeathEvent(victim, victim.damageSources().generic()));
        List<CorpseEntity> bodies = h.getLevel().getEntitiesOfClass(CorpseEntity.class, victim.getBoundingBox().inflate(2));
        h.assertTrue(bodies.size() == 2, "Two bodies: " + bodies.size());
        h.assertTrue(bodies.stream().filter(b -> b.tubesLeft() == CorpseEntity.TUBES).count() == 1
                && bodies.stream().filter(b -> b.tubesLeft() == 0).count() == 1, "The first gives blood, the second (within ten minutes) none");
        bodies.forEach(net.minecraft.world.entity.Entity::discard);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 120, batch = "alchemy")
    public static void anEnemysBloodComesOnlyFromTheirBody(GameTestHelper h) {
        FakePlayer drawer = shinobi(h, "Kabuto", ShinobiClan.TURK, 3.5);
        FakePlayer enemy = shinobi(h, "Sasuke", ShinobiClan.UCHIHA, 5.5);
        h.assertTrue("enemy_corpse_only".equals(BloodDraw.refusal(drawer, enemy)), "Alive: no");
        CorpseEntity body = CorpseEntity.of(h.getLevel(), enemy, ShinobiClan.UCHIHA);
        h.getLevel().addFreshEntity(body);
        drawer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMPTY_SYRINGE.get(), 2));
        h.assertTrue(BloodDraw.start(drawer, InteractionHand.MAIN_HAND, body), "From the body: yes");
        h.runAfterDelay(30, () -> h.assertTrue(drawer.getInventory().countItem(ModItems.BLOOD_SAMPLE.get()) == 0, "Not before three seconds"));
        h.runAfterDelay(BloodDraw.DRAW_TICKS + 5, () -> {
            h.assertTrue(drawer.getInventory().countItem(ModItems.BLOOD_SAMPLE.get()) == 1, "One tube after three seconds");
            ItemStack tube = drawer.getInventory().items.stream().filter(st -> st.is(ModItems.BLOOD_SAMPLE.get())).findFirst().orElseThrow();
            h.assertTrue(AlchemyItems.BloodSampleItem.quality(tube) == 85, "Warm body blood: quality 85, got " + AlchemyItems.BloodSampleItem.quality(tube));
            h.assertTrue(drawer.getMainHandItem().getCount() == 1, "One syringe spent");
            h.assertTrue(body.tubesLeft() == CorpseEntity.TUBES - 1, "The body gives one of its three");
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy")
    public static void geneticResistanceIsFixedAtBirthAndBoundsInjection(GameTestHelper h) {
        FakePlayer patient = shinobi(h, "Obito", ShinobiClan.UCHIHA, 4.5);
        h.assertTrue(GeneticData.resistance(patient) == 100, "Uchiha: 100");
        ItemStack nara = AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.CLAN, ShinobiClan.NARA, 100);
        h.assertTrue(AlchemyItems.DnaSerumItem.inject(patient, patient, nara), "Injected");
        h.assertTrue(PlayerShinobiData.getOwnedClans(patient).contains(ShinobiClan.NARA), "A full room and a pure serum always take");
        h.assertTrue(GeneticData.load(patient) == 100 && GeneticData.resistance(patient) == 100, "Load 100 (Nara); the resistance stays the inborn one");
        h.assertTrue(GeneticData.transferCost(ShinobiClan.SENJU) == 120 && GeneticData.transferCost(ShinobiClan.OUTSUSUKI) == 250,
                "Senju DNA fills 120, Otsutsuki 250");
        double chance = AlchemyItems.DnaSerumItem.chance(patient, AlchemyItems.SerumKind.CLAN, ShinobiClan.UZUMAKI, 100);
        h.assertTrue(Math.abs(chance - 0.05D) < 1e-9, "No room left: 5%, got " + chance);
        h.assertTrue(GeneticData.resistanceOf(ShinobiClan.SENJU) == 250 && GeneticData.resistanceOf(ShinobiClan.NAMIKAZE) == 50
                && GeneticData.resistanceOf(ShinobiClan.UZUMAKI) == 200, "Senju 250, Uzumaki 200, Namikaze 50");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy")
    public static void trainedResistanceCostsFourAndFourALevelUpToTwoHundred(GameTestHelper h) {
        FakePlayer player = shinobi(h, "Minato", ShinobiClan.NAMIKAZE, 4.5);
        PlayerSkillData.setAvailablePoints(player, 41);
        PlayerShinobiData.setJutsuPoints(player, 1000);
        h.assertTrue(PlayerSkillData.change(player, SkillType.GENETIC_RESISTANCE, 100), "Trained");
        h.assertTrue(PlayerSkillData.get(player, SkillType.GENETIC_RESISTANCE) == 10, "41 skill points buy ten levels, got "
                + PlayerSkillData.get(player, SkillType.GENETIC_RESISTANCE));
        h.assertTrue(PlayerSkillData.getAvailablePoints(player) == 1 && PlayerShinobiData.getJutsuPoints(player) == 960, "4 SP + 4 JP a level");
        h.assertTrue(GeneticData.inborn(player) == 50 && GeneticData.resistance(player) == 60, "Namikaze 50 inborn + 10 trained");
        h.assertTrue(!PlayerSkillData.change(player, SkillType.GENETIC_RESISTANCE, -1), "Never lowered");
        PlayerSkillData.setAvailablePoints(player, 10000);
        PlayerSkillData.change(player, SkillType.GENETIC_RESISTANCE, 100);
        PlayerSkillData.change(player, SkillType.GENETIC_RESISTANCE, 100);
        h.assertTrue(PlayerSkillData.get(player, SkillType.GENETIC_RESISTANCE) == 200, "At most 200");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy")
    public static void aTransferSettlesWithUseAndCanBeCleansedOut(GameTestHelper h) {
        FakePlayer patient = shinobi(h, "Kakashi", ShinobiClan.UCHIHA, 4.5);
        h.assertTrue(AlchemyItems.DnaSerumItem.inject(patient, patient, AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.CLAN, ShinobiClan.NARA, 100)), "Injected");
        h.assertTrue(GeneticData.transfers(patient).equals(List.of(ShinobiClan.NARA)) && GeneticData.adaptation(patient, ShinobiClan.NARA) == 50,
                "A transfer starts at 50% settled");
        GeneticData.CASTING.put(patient.getUUID(), ShinobiClan.NARA);
        h.assertTrue(GeneticData.castMultiplier(patient) == 1.5D, "Its jutsu cost 1.5x chakra meanwhile");
        GeneticData.CASTING.put(patient.getUUID(), ShinobiClan.UCHIHA);
        h.assertTrue(GeneticData.castMultiplier(patient) == 1.0D && GeneticData.adaptation(patient, ShinobiClan.UCHIHA) == 100, "The inborn clan costs as ever");
        for (int i = 0; i < 50; i++) GeneticData.practice(patient, ShinobiClan.NARA);
        GeneticData.CASTING.put(patient.getUUID(), ShinobiClan.NARA);
        h.assertTrue(GeneticData.adaptation(patient, ShinobiClan.NARA) == 100 && GeneticData.castMultiplier(patient) == 1.0D, "Fifty jutsu later: settled");
        GeneticData.CASTING.remove(patient.getUUID());
        FakePlayer other = shinobi(h, "Orochimaru", ShinobiClan.SENJU, 6.5);
        ItemStack cleanse = AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.CLEANSE, null, 100);
        h.assertTrue(!AlchemyItems.DnaSerumItem.inject(other, patient, cleanse), "No one cleanses a clan out of someone else");
        h.assertTrue(AlchemyItems.DnaSerumItem.inject(patient, patient, cleanse), "Cleansed");
        h.assertTrue(!PlayerShinobiData.getOwnedClans(patient).contains(ShinobiClan.NARA) && PlayerShinobiData.getClan(patient) == ShinobiClan.UCHIHA,
                "Nara gone, the inborn Uchiha stays");
        h.assertTrue(GeneticData.load(patient) == 25 && GeneticData.transfers(patient).isEmpty(), "75 of the 100 freed, 25 a scar: " + GeneticData.load(patient));
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy")
    public static void bloodGoesOffAfterThreeDaysUnlessSealed(GameTestHelper h) {
        ItemStack tube = blood(ShinobiClan.HYUGA, 90);
        AlchemyItems.BloodSampleItem.stamp(tube, 1000L);
        h.assertTrue(AlchemyItems.BloodSampleItem.quality(tube, 1000L + 3 * 24000L) == 90, "Fresh for three days");
        h.assertTrue(AlchemyItems.BloodSampleItem.quality(tube, 1000L + 5 * 24000L) == 70, "Then ten a day");
        AlchemyRecipes.Result seal = AlchemyRecipes.mix(List.of(tube, new ItemStack(Items.PAPER), new ItemStack(Items.ICE)), 1000L + 5 * 24000L);
        h.assertTrue(seal.success() && seal.recipe().key().equals("sealed_blood"), "Sealed at the table");
        h.assertTrue(AlchemyItems.BloodSampleItem.quality(seal.output(), 1000L + 50 * 24000L) == 70, "Kept at 70 for good");
        h.assertTrue(GeneticData.rank(0) == 0 && GeneticData.rank(25) == 1 && GeneticData.rank(100) == 2
                && GeneticData.purityCap(0) == 80 && GeneticData.purityCap(1) == 90 && GeneticData.purityCap(2) == 99, "Apprentice 80, journeyman 90, master 99");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy")
    public static void threeMayDrawAndTheOperatorsCanTurnItOff(GameTestHelper h) {
        BloodDraw.Permissions leave = BloodDraw.Permissions.get(h.getLevel().getServer());
        String village = "test:" + UUID.randomUUID();
        UUID kage = UUID.randomUUID();
        for (int i = 0; i < 3; i++) leave.grant(village, UUID.randomUUID(), kage);
        h.assertTrue(leave.count(h.getLevel().getServer(), village) == BloodDraw.Permissions.MAX, "Three: the most a village may have");
        FakePlayer drawer = shinobi(h, "Kabuto", ShinobiClan.TURK, 3.5);
        FakePlayer donor = shinobi(h, "Sasuke", ShinobiClan.UCHIHA, 5.5);
        var rule = h.getLevel().getGameRules().getRule(AlchemyRules.ALCHEMY);
        rule.set(false, h.getLevel().getServer());
        h.assertTrue("off".equals(BloodDraw.refusal(drawer, donor)), "Alchemy off: no blood at all");
        rule.set(true, h.getLevel().getServer());
        var living = h.getLevel().getGameRules().getRule(AlchemyRules.LIVING_BLOOD);
        living.set(false, h.getLevel().getServer());
        h.assertTrue("living_off".equals(BloodDraw.refusal(drawer, donor)), "Living blood off: bodies only");
        living.set(true, h.getLevel().getServer());
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100, batch = "alchemy")
    public static void anyoneMayGiveTheirOwnBlood(GameTestHelper h) {
        FakePlayer donor = shinobi(h, "Hashirama", ShinobiClan.SENJU, 4.5);
        h.assertTrue(BloodDraw.refusal(donor, donor) == null, "One's own blood: allowed");
        donor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMPTY_SYRINGE.get()));
        float before = donor.getHealth();
        h.assertTrue(BloodDraw.start(donor, InteractionHand.MAIN_HAND, donor), "Started");
        h.runAfterDelay(BloodDraw.DRAW_TICKS + 5, () -> {
            ItemStack tube = donor.getInventory().items.stream().filter(st -> st.is(ModItems.BLOOD_SAMPLE.get())).findFirst().orElse(ItemStack.EMPTY);
            h.assertTrue(AlchemyItems.BloodSampleItem.clanOf(tube) == ShinobiClan.SENJU, "A tube of their own Senju blood");
            // a test FakePlayer may take no harm at all; a real player loses the four hearts
            boolean harmless = donor.isInvulnerableTo(donor.damageSources().magic());
            h.assertTrue(harmless || donor.getHealth() <= before - BloodDraw.TUBE_DAMAGE + 0.01F, "Four hearts, as from anyone: " + donor.getHealth());
            donor.setHealth(BloodDraw.TUBE_DAMAGE);
            h.assertTrue("too_weak".equals(BloodDraw.refusal(donor, donor)), "Never down to death");
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy")
    public static void aScrollTeachesRecipesThenCatalysts(GameTestHelper h) {
        FakePlayer reader = shinobi(h, "Kabuto", ShinobiClan.TURK, 4.5);
        java.util.Set<String> learned = new java.util.HashSet<>();
        for (int i = 0; i < AlchemyRecipes.RECIPES.stream().filter(r -> !AlchemyRecipes.isLegend(r)).count(); i++) {   // Lost Recipes: fragments only
            String lesson = AlchemyItems.AlchemyScrollItem.lesson(reader);
            h.assertTrue(lesson != null && AlchemyRecipes.byKey(lesson) != null && learned.add(lesson), "A new recipe each time: " + lesson);
            GeneticData.learn(reader, lesson);
        }
        String next = AlchemyItems.AlchemyScrollItem.lesson(reader);
        h.assertTrue(next != null && next.startsWith("catalyst:"), "Then the catalysts: " + next);
        for (ShinobiClan clan : ShinobiClan.values()) GeneticData.learn(reader, "catalyst:" + clan.key());
        h.assertTrue(AlchemyItems.AlchemyScrollItem.lesson(reader) == null, "Nothing left to teach");
        h.succeed();
    }
}
