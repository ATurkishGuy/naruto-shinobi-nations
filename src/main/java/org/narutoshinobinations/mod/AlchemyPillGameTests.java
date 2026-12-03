package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The Herb Way (PLAN_SIMYA_FAZ4.md): pills from nature sums, purity, the pill load, effects, the table's flow. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AlchemyPillGameTests {
    private static FakePlayer alchemist(GameTestHelper h, String name) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        return player;
    }

    private static ItemStack s(net.minecraft.world.item.Item item) {
        return new ItemStack(item);
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_pills")
    public static void everyPillHasAMixThatMakesIt(GameTestHelper h) {
        Map<AlchemyPills.Kind, List<ItemStack>> mixes = Map.of(
                AlchemyPills.Kind.SOLDIER, List.of(s(Items.BREAD), s(Items.WHEAT)),
                AlchemyPills.Kind.BLOOD, List.of(AlchemyItems.BloodSampleItem.of(ShinobiClan.UCHIHA, "Test"), s(Items.GOLDEN_CARROT)),
                AlchemyPills.Kind.CHAKRA, List.of(s(Items.AMETHYST_SHARD), s(Items.LAPIS_LAZULI)),
                AlchemyPills.Kind.COLD_BLOOD, List.of(s(Items.ICE), s(Items.INK_SAC)),
                AlchemyPills.Kind.HEALING_SALVE, List.of(s(Items.HONEY_BOTTLE), s(Items.HONEY_BOTTLE)),
                AlchemyPills.Kind.ANTIDOTE, List.of(s(Items.INK_SAC), s(Items.HONEY_BOTTLE)),
                AlchemyPills.Kind.WEAPON_POISON, List.of(s(Items.FERMENTED_SPIDER_EYE), s(Items.FEATHER)),
                AlchemyPills.Kind.NIGHT_EYE, List.of(s(Items.GLOW_INK_SAC), s(Items.SPIDER_EYE)),
                AlchemyPills.Kind.WIND_STEP, List.of(s(Items.RABBIT_FOOT), s(Items.FEATHER)),
                AlchemyPills.Kind.THREE_COLOR, List.of(s(Items.GOLDEN_APPLE), s(Items.MAGMA_CREAM), s(Items.BREAD)));
        mixes = new java.util.HashMap<>(mixes);   // Map.of takes ten at most
        mixes.put(AlchemyPills.Kind.SMOKE_BOMB, List.of(new ItemStack(ModItems.HERBS.get(AlchemyHerbs.Herb.SAND_ROSE).get()), s(Items.FEATHER)));
        mixes.put(AlchemyPills.Kind.NATURE_PILL, List.of(new ItemStack(SageRealm.TOAD_OIL.get()), new ItemStack(SageRealm.SNAKE_SKIN.get()),
                new ItemStack(SageRealm.SLUG_PEARL.get())));
        mixes.put(AlchemyPills.Kind.SUPPRESSOR, List.of(new ItemStack(ModItems.HERBS.get(AlchemyHerbs.Herb.SHADOW_MUSHROOM).get()), s(Items.CLAY_BALL)));
        h.assertTrue(mixes.size() == AlchemyPills.Kind.values().length, "A mix for every pill");
        for (var entry : mixes.entrySet()) {
            AlchemyRecipes.Result result = AlchemyRecipes.mix(entry.getValue());
            h.assertTrue(result.success() && result.output().getItem() instanceof AlchemyPills.PillItem pill && pill.kind == entry.getKey(),
                    entry.getKey() + " from its mix, got " + result.output());
            h.assertTrue(AlchemyRecipes.isPill(result.recipe()) && result.recipe().key().equals(entry.getKey().recipeKey()), "Its notebook entry");
        }
        // the fixed recipes still come first, and one thing alone is never a pill
        h.assertTrue(AlchemyRecipes.mix(List.of(s(Items.BREAD))).output().isEmpty(), "One thing alone makes nothing");
        h.assertTrue(AlchemyRecipes.byKey("pill_soldier_pill") != null && AlchemyRecipes.byKey("separating_salt") != null, "Both kinds in the book");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_pills")
    public static void clashesCloudAndBalanceClears(GameTestHelper h) {
        int plain = AlchemyItems.purity(AlchemyRecipes.mix(List.of(s(Items.BREAD), s(Items.WHEAT))).output());
        h.assertTrue(plain == AlchemyPills.BASE_PURITY, "Soldier Pill of bread and wheat: 60, got " + plain);
        int balanced = AlchemyItems.purity(AlchemyRecipes.mix(List.of(s(Items.INK_SAC), s(Items.HONEY_BOTTLE))).output());
        h.assertTrue(balanced == 75 && AlchemyPills.tier(balanced) == 2, "Yin equal to Yang: 75, fine; got " + balanced);
        // copper's lightning beats the bread's earth: clouded (-15) and stray (-2*3)
        AlchemyRecipes.Result clouded = AlchemyRecipes.mix(List.of(s(Items.BREAD), s(Items.WHEAT), s(Items.COPPER_INGOT)));
        h.assertTrue(clouded.success() && AlchemyItems.purity(clouded.output()) == 39 && AlchemyPills.tier(39) == 0,
                "Clouded soldier pill: 39, crude; got " + AlchemyItems.purity(clouded.output()));
        // a forbidden nature: water kills the chakra pill's spark
        AlchemyRecipes.Result wet = AlchemyRecipes.mix(List.of(s(Items.AMETHYST_SHARD), s(Items.LAPIS_LAZULI), s(Items.KELP)));
        h.assertTrue(!(wet.output().getItem() instanceof AlchemyPills.PillItem p && p.kind == AlchemyPills.Kind.CHAKRA), "No chakra pill with water");
        // one point short: the cauldron says it is close
        AlchemyRecipes.Result near = AlchemyRecipes.mix(List.of(s(Items.BREAD)));
        h.assertTrue("near_pill".equals(near.reason()), "Bread alone is near the Soldier Pill, got " + near.reason());
        h.assertTrue(AlchemyPills.strength(97) > AlchemyPills.strength(80) && AlchemyPills.strength(80) > AlchemyPills.strength(60)
                && AlchemyPills.strength(60) > AlchemyPills.strength(30), "Better pills work longer");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_pills")
    public static void tooManyPillsPoisonInsteadOfWorking(GameTestHelper h) {
        FakePlayer player = alchemist(h, "Glutton");
        AlchemyPills.setLoad(player, 0);
        h.assertTrue(AlchemyPills.swallow(player, AlchemyPills.Kind.BLOOD, 60) && AlchemyPills.load(player) == 20, "20 after one Blood Pill");
        h.assertTrue(AlchemyPills.swallow(player, AlchemyPills.Kind.BLOOD, 97) && AlchemyPills.load(player) == 30, "A flawless one weighs half");
        AlchemyPills.setLoad(player, 95);
        h.assertTrue(AlchemyPills.swallow(player, AlchemyPills.Kind.SOLDIER, 60), "Under a hundred it still goes down");
        h.assertTrue(player.hasEffect(MobEffects.CONFUSION), "Over sixty the stomach turns");
        h.assertTrue(!AlchemyPills.swallow(player, AlchemyPills.Kind.SOLDIER, 60) && player.hasEffect(MobEffects.POISON), "Over a hundred: poison");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "alchemy_pills")
    public static void pillsDoWhatTheySay(GameTestHelper h) {
        FakePlayer player = alchemist(h, "Patient");
        player.setHealth(4.0F);
        AlchemyPills.apply(player, player, AlchemyPills.Kind.BLOOD, 60);
        h.assertTrue(player.getHealth() >= 12.0F && player.hasEffect(MobEffects.REGENERATION), "Blood Pill: 4 hearts, got " + player.getHealth());
        MobEffectInstance regen = player.getEffect(MobEffects.REGENERATION);
        h.assertTrue(!regen.isVisible(), "No particles (user rule)");
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        AlchemyPills.apply(player, player, AlchemyPills.Kind.ANTIDOTE, 60);
        h.assertTrue(!player.hasEffect(MobEffects.POISON), "Antidote ends poison");
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        h.assertTrue(!player.hasEffect(MobEffects.POISON), "And keeps it off for a while");
        AlchemyPills.apply(player, player, AlchemyPills.Kind.THREE_COLOR, 60);
        h.assertTrue(player.hasEffect(MobEffects.DAMAGE_BOOST) && player.getPersistentData().getLong(AlchemyPills.CRASH_AT) > 0, "Three-Colour: strength now, a crash later");
        // a poisoned sword poisons a pig, one blow fewer each time
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.getOrCreateTag().putInt(AlchemyPills.POISON_TAG, 2);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(3, 2, 3));
        pig.hurt(player.damageSources().playerAttack(player), 1.0F);
        h.assertTrue(pig.hasEffect(MobEffects.POISON) && sword.getTag().getInt(AlchemyPills.POISON_TAG) == 1, "Poisoned blade: the pig is poisoned, one blow left");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100, batch = "alchemy_pills")
    public static void aSteadyHandMakesItFlawlessAndTheCauldronBoils(GameTestHelper h) {
        FakePlayer player = alchemist(h, "Master");
        player.getAbilities().instabuild = true;
        GeneticData.setTitle(player, 3);
        BlockPos at = new BlockPos(1, 2, 1);
        h.setBlock(at, ModBlocks.ALCHEMY_TABLE.get());
        AlchemyTableBlock.Menu menu = new AlchemyTableBlock.Menu(0, player.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(at)));
        // three perfect strokes on a balanced brew: 75 + 20 = 95, flawless, signed
        menu.getSlot(0).set(new ItemStack(Items.INK_SAC));
        menu.getSlot(1).set(new ItemStack(Items.HONEY_BOTTLE));
        h.assertTrue(menu.clickMenuButton(player, AlchemyTableBlock.Menu.FLOW_BUTTON + 20), "The stirring's score is taken");
        ItemStack flawless = menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem();
        h.assertTrue(AlchemyItems.purity(flawless) == 95 && AlchemyPills.tier(95) == 3 && "Master".equals(flawless.getTag().getString("Maker")),
                "Flawless and signed, got " + flawless.getTag());
        h.assertTrue(h.getBlockState(at).getValue(AlchemyTableBlock.BREWING), "The cauldron boils");
        // Shift: at once, ten less
        menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).set(ItemStack.EMPTY);
        menu.getSlot(0).set(new ItemStack(Items.BREAD));
        menu.getSlot(1).set(new ItemStack(Items.WHEAT));
        menu.clickMenuButton(player, AlchemyTableBlock.Menu.QUICK_BUTTON);
        h.assertTrue(AlchemyItems.purity(menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem()) == 50, "Quick mix: 60 - 10");
        // a made-up score is refused
        menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).set(ItemStack.EMPTY);
        menu.getSlot(0).set(new ItemStack(Items.BREAD));
        menu.getSlot(1).set(new ItemStack(Items.WHEAT));
        h.assertTrue(!menu.clickMenuButton(player, AlchemyTableBlock.Menu.FLOW_BUTTON + 50)
                && menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem().isEmpty(), "No score above twenty");
        h.runAfterDelay(70, () -> {
            h.assertTrue(!h.getBlockState(at).getValue(AlchemyTableBlock.BREWING), "It settles after three seconds");
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_herbs")
    public static void herbsHoldCleanEssencesAndGrowWhereTheyBelong(GameTestHelper h) {
        ItemStack crystal = new ItemStack(ModItems.HERBS.get(AlchemyHerbs.Herb.CHAKRA_CRYSTAL).get());
        h.assertTrue(AlchemyTraits.has(crystal) && AlchemyTraits.of(crystal)[AlchemyTraits.Nature.LIGHTNING.ordinal()] == 2, "Chakra Crystal: Lightning 2");
        AlchemyRecipes.Result pill = AlchemyRecipes.mix(List.of(crystal, crystal.copy()));
        h.assertTrue(pill.output().getItem() instanceof AlchemyPills.PillItem p && p.kind == AlchemyPills.Kind.CHAKRA
                && AlchemyItems.purity(pill.output()) == 60, "Two crystals: a clean Chakra Pill, got " + pill.output());
        h.assertTrue(AlchemyTraits.catalogue().size() == 53 + AlchemyHerbs.Herb.values().length, "Every herb in the encyclopedia");
        // where they may stand: the sand rose on sand, not on stone; anything on Alchemy Soil
        h.setBlock(new BlockPos(1, 1, 1), net.minecraft.world.level.block.Blocks.SAND);
        h.setBlock(new BlockPos(3, 1, 1), net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(new BlockPos(5, 1, 1), ModBlocks.ALCHEMY_SOIL.get());
        var rose = ModBlocks.HERBS.get(AlchemyHerbs.Herb.SAND_ROSE).get().defaultBlockState();
        h.assertTrue(rose.canSurvive(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 1))), "Sand Rose on sand");
        h.assertTrue(!rose.canSurvive(h.getLevel(), h.absolutePos(new BlockPos(3, 2, 1))), "Not on stone");
        h.assertTrue(rose.canSurvive(h.getLevel(), h.absolutePos(new BlockPos(5, 2, 1))), "Anything grows on Alchemy Soil");
        // Alchemy Soil from the table
        AlchemyRecipes.Result soil = AlchemyRecipes.mix(List.of(s(Items.DIRT), s(Items.BONE_MEAL), new ItemStack(ModItems.SEPARATING_SALT.get())));
        h.assertTrue(soil.success() && soil.output().is(ModItems.ALCHEMY_SOIL.get()) && soil.output().getCount() == 4, "Four soil");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_herbs")
    public static void aHerbOnAlchemySoilSpreadsToTheSoilBeside(GameTestHelper h) {
        for (int x = 1; x <= 3; x++) h.setBlock(new BlockPos(x, 1, 2), ModBlocks.ALCHEMY_SOIL.get());
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at, ModBlocks.HERBS.get(AlchemyHerbs.Herb.WIND_GRASS).get());
        AlchemyHerbs.HerbBlock grass = (AlchemyHerbs.HerbBlock) ModBlocks.HERBS.get(AlchemyHerbs.Herb.WIND_GRASS).get();
        for (int i = 0; i < 60; i++) grass.spread(h.getLevel(), h.absolutePos(at), h.getLevel().random);
        h.assertBlockPresent(grass, new BlockPos(1, 2, 2));
        h.assertBlockPresent(grass, new BlockPos(3, 2, 2));
        h.assertBlockNotPresent(grass, new BlockPos(2, 2, 3));   // no soil there: nothing
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_herbs")
    public static void aMysteryBottleIsIdentifiedAtTheTable(GameTestHelper h) {
        FakePlayer player = alchemist(h, "Curious");
        player.getAbilities().instabuild = true;
        GeneticData.setTitle(player, 1);
        AlchemyTableBlock.Menu menu = new AlchemyTableBlock.Menu(0, player.getInventory(), ContainerLevelAccess.NULL);
        ItemStack bottle = new ItemStack(ModItems.MYSTERY_BOTTLE.get());
        bottle.getOrCreateTag().putString("Hidden", AlchemyPills.Kind.WIND_STEP.key);
        menu.getSlot(2).set(bottle);
        menu.clickMenuButton(player, AlchemyTableBlock.Menu.MIX_BUTTON);
        ItemStack out = menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem();
        h.assertTrue(out.getItem() instanceof AlchemyPills.PillItem p && p.kind == AlchemyPills.Kind.WIND_STEP && AlchemyItems.purity(out) == 50,
                "The bottle was Wind Step Powder, got " + out);
        h.assertTrue(menu.getSlot(2).getItem().isEmpty() && GeneticData.knows(player, "pill_wind_step"), "Bottle used, recipe learned");
        // an unmarked one gets a pill the first time anyone looks
        ItemStack fresh = new ItemStack(ModItems.MYSTERY_BOTTLE.get());
        AlchemyPills.Kind kind = AlchemyPills.MysteryBottleItem.hidden(fresh, h.getLevel().random);
        h.assertTrue(kind != null && kind == AlchemyPills.MysteryBottleItem.hidden(fresh, h.getLevel().random), "And keeps it");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_lab")
    public static void theLaboratoryAroundTheTablePurifiesAndPresses(GameTestHelper h) {
        FakePlayer player = alchemist(h, "Laboratory");
        player.getAbilities().instabuild = true;
        GeneticData.setTitle(player, 3);
        BlockPos table = new BlockPos(4, 2, 4);
        h.setBlock(table, ModBlocks.ALCHEMY_TABLE.get());
        h.setBlock(new BlockPos(6, 2, 4), ModBlocks.LAB.get(AlchemyLab.Module.DISTILLER).get());
        h.setBlock(new BlockPos(4, 2, 7), ModBlocks.LAB.get(AlchemyLab.Module.PILL_PRESS).get());
        java.util.function.Supplier<ItemStack> brew = () -> {
            AlchemyTableBlock.Menu menu = new AlchemyTableBlock.Menu(0, player.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(table)));
            menu.getSlot(0).set(new ItemStack(Items.INK_SAC));
            menu.getSlot(1).set(new ItemStack(Items.HONEY_BOTTLE));
            menu.clickMenuButton(player, AlchemyTableBlock.Menu.MIX_BUTTON);
            return menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem();
        };
        ItemStack two = brew.get();
        h.assertTrue(AlchemyItems.purity(two) == 80 && two.getCount() == 3, "Distiller +5 (80) and a master's press: 3 pills; got " + two);
        // the other two working modules: a full laboratory, three more
        h.setBlock(new BlockPos(2, 2, 4), ModBlocks.LAB.get(AlchemyLab.Module.COLD_CABINET).get());
        h.setBlock(new BlockPos(4, 2, 1), ModBlocks.LAB.get(AlchemyLab.Module.DRYING_RACK).get());
        int mask = AlchemyLab.scan(h.getLevel(), h.absolutePos(table));
        h.assertTrue(AlchemyLab.full(mask), "Four working modules: a full lab");
        h.assertTrue(AlchemyItems.purity(brew.get()) == 83, "75 + 5 + 3");
        // too far away does not count
        h.setBlock(new BlockPos(4, 2, 1), net.minecraft.world.level.block.Blocks.AIR);
        h.setBlock(new BlockPos(4, 2, 9), ModBlocks.LAB.get(AlchemyLab.Module.DRYING_RACK).get());
        h.assertTrue(!AlchemyLab.has(AlchemyLab.scan(h.getLevel(), h.absolutePos(table)), AlchemyLab.Module.DRYING_RACK), "Five blocks off: not part of it");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_lab")
    public static void theColdCabinetStopsTheClockAndTheRackDries(GameTestHelper h) {
        long day = 24000L;
        ItemStack tube = AlchemyItems.BloodSampleItem.of(ShinobiClan.UZUMAKI, "Test", 90, false);
        AlchemyItems.BloodSampleItem.stamp(tube, 1000L);
        AlchemyItems.BloodSampleItem.freeze(tube, 1000L + 2 * day);   // in after two days (still fresh)
        h.assertTrue(AlchemyItems.BloodSampleItem.quality(tube, 1000L + 20 * day) == 90, "Twenty days in the cold: still 90");
        AlchemyItems.BloodSampleItem.thaw(tube, 1000L + 20 * day);    // out: two days gone by, as before
        h.assertTrue(AlchemyItems.BloodSampleItem.quality(tube, 1000L + 21 * day) == 90
                && AlchemyItems.BloodSampleItem.quality(tube, 1000L + 22 * day) == 80, "After it the clock goes on from two days");
        // the rack: a herb hung up dries in half a day
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at, ModBlocks.LAB.get(AlchemyLab.Module.DRYING_RACK).get());
        AlchemyLab.DryingRackEntity rack = (AlchemyLab.DryingRackEntity) h.getLevel().getBlockEntity(h.absolutePos(at));
        ItemStack moss = new ItemStack(ModItems.HERBS.get(AlchemyHerbs.Herb.RED_MOSS).get());
        h.assertTrue(rack.hang(moss, h.getLevel().getGameTime()), "Hung up");
        h.assertTrue(h.getBlockState(at).getValue(AlchemyLab.DryingRackBlock.HANGING) == 1, "One bundle shows");
        rack.age(AlchemyLab.DryingRackBlock.DRYING_TICKS);
        rack.refresh();
        h.assertTrue(h.getBlockState(at).getValue(AlchemyLab.DryingRackBlock.DRY), "It shows dry");
        ItemStack dried = rack.take();
        h.assertTrue(AlchemyLab.isDried(dried) && AlchemyTraits.of(dried)[AlchemyTraits.Nature.YANG.ordinal()] == 3
                && AlchemyTraits.of(dried)[AlchemyTraits.Nature.FIRE.ordinal()] == 2, "Dried Red Moss: Yang 3, Fire 2");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_pills")
    public static void theTableBrewsAnalysesAndTeaches(GameTestHelper h) {
        FakePlayer player = alchemist(h, "Herbalist");
        player.getAbilities().instabuild = true;   // no chakra needed
        GeneticData.setTitle(player, 1);
        AlchemyTableBlock.Menu menu = new AlchemyTableBlock.Menu(0, player.getInventory(), ContainerLevelAccess.NULL);
        // one thing alone: analysed, not used up
        menu.getSlot(0).set(new ItemStack(Items.COPPER_INGOT));
        menu.clickMenuButton(player, AlchemyTableBlock.Menu.MIX_BUTTON);
        h.assertTrue(GeneticData.knows(player, "trait:minecraft:copper_ingot") && menu.getSlot(0).getItem().is(Items.COPPER_INGOT)
                && menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem().isEmpty(), "Analysis: copper's essences known, the copper still there");
        // a Soldier Pill
        menu.getSlot(0).set(new ItemStack(Items.BREAD));
        menu.getSlot(1).set(new ItemStack(Items.WHEAT));
        menu.clickMenuButton(player, AlchemyTableBlock.Menu.MIX_BUTTON);
        ItemStack out = menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem();
        h.assertTrue(out.getItem() instanceof AlchemyPills.PillItem pill && pill.kind == AlchemyPills.Kind.SOLDIER, "A Soldier Pill, got " + out);
        h.assertTrue(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().isEmpty(), "Bread and wheat used up");
        h.assertTrue(GeneticData.knows(player, "pill_soldier_pill") && GeneticData.knows(player, "trait:minecraft:bread"), "Recipe and essences learned");
        // a journeyman's pill is refused to an apprentice, and nothing is spent
        player.getAbilities().instabuild = false;
        menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).set(ItemStack.EMPTY);
        menu.getSlot(0).set(new ItemStack(Items.INK_SAC));
        menu.getSlot(1).set(new ItemStack(Items.HONEY_BOTTLE));
        menu.clickMenuButton(player, AlchemyTableBlock.Menu.MIX_BUTTON);
        h.assertTrue(menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem().isEmpty() && !menu.getSlot(0).getItem().isEmpty(),
                "An apprentice cannot make the Antidote; the ink stays");
        h.succeed();
    }
}
