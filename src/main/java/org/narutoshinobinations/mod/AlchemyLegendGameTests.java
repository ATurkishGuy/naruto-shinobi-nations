package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The Herb Way's last phases (PLAN_SIMYA_FAZ4.md 4e-4h): thrown pills, orders, Lost Recipes, mutations, kekkei genkai serums. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AlchemyLegendGameTests {
    private static FakePlayer player(GameTestHelper h, String name) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        return player;
    }

    private static int count(FakePlayer player, net.minecraft.world.item.Item item) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.is(item)) n += stack.getCount();
        return n;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 200, batch = "alchemy_legends")
    public static void smokeHidesThenThinsAndDustStopsChakra(GameTestHelper h) {
        AlchemyRecipes.Result smoke = AlchemyRecipes.mix(List.of(new ItemStack(ModItems.HERBS.get(AlchemyHerbs.Herb.SAND_ROSE).get()), new ItemStack(Items.FEATHER)));
        h.assertTrue(smoke.output().getItem() instanceof AlchemyPills.PillItem p && p.kind == AlchemyPills.Kind.SMOKE_BOMB, "Sand Rose and a feather: a Smoke Bomb");
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(4, 2, 4));
        AlchemyThrown.smoke(h.getLevel(), h.absoluteVec(new Vec3(4.5, 3.5, 4.5)), 60);
        h.assertBlockPresent(ModBlocks.SMOKE.get(), new BlockPos(4, 3, 4));
        h.assertTrue(pig.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY), "Whoever is inside is unseen");
        Pig other = h.spawn(EntityType.PIG, new BlockPos(1, 2, 8));
        AlchemyThrown.suppress(h.getLevel(), other.position(), 60, null);
        h.assertTrue(other.getPersistentData().getLong("NsnChakraBlockedUntil") > h.getLevel().getGameTime(), "The dust blocks chakra");
        h.runAfterDelay(170, () -> {
            h.assertBlockNotPresent(ModBlocks.SMOKE.get(), new BlockPos(4, 3, 4));
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_legends")
    public static void theBoardPaysForOrdersAndTheUrgentOne(GameTestHelper h) {
        FakePlayer player = player(h, "Supplier");
        BlockPos board = h.absolutePos(new BlockPos(1, 2, 1));
        List<AlchemyOrders.Order> orders = AlchemyOrders.orders(board, 7);
        h.assertTrue(orders.size() == 3 && orders.equals(AlchemyOrders.orders(board, 7)), "Three orders, the same all day");
        long day = AlchemyOrders.day(h.getLevel());
        AlchemyOrders.Order first = AlchemyOrders.orders(board, day).get(0);
        ItemStack pills = first.kind().stack(97);
        pills.setCount(first.count());
        player.getInventory().add(pills);
        h.assertTrue(AlchemyOrders.deliver(player, board), "The first order delivered");
        h.assertTrue(count(player, ModItems.RYO.get()) == first.ryo() && GeneticData.ordersDone(player) == 1, "Paid " + first.ryo() + " ryo");
        // the urgent order: an Antidote to any board
        AlchemyOrders.urgentUntil = h.getLevel().getGameTime() + 100;
        player.getInventory().add(AlchemyPills.Kind.ANTIDOTE.stack(40));
        h.assertTrue(AlchemyOrders.deliver(player, board) && AlchemyOrders.urgentUntil == 0, "The urgent Antidote won");
        h.assertTrue(count(player, ModItems.LOST_RECIPE_FRAGMENT.get()) == 1, "And a Lost Recipe fragment");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_legends")
    public static void threeFragmentsTeachALostRecipeAndOnlyThenItBrews(GameTestHelper h) {
        FakePlayer player = player(h, "Seeker");
        GeneticData.setTitle(player, 3);
        PlayerSkillData.restoreChakra(player, 1000);
        AlchemyTableBlock.Menu menu = new AlchemyTableBlock.Menu(0, player.getInventory(), ContainerLevelAccess.NULL);
        java.util.function.Supplier<ItemStack> brew = () -> {
            menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).set(ItemStack.EMPTY);
            menu.getSlot(0).set(new ItemStack(Items.GOLDEN_APPLE));
            menu.getSlot(1).set(new ItemStack(Items.GHAST_TEAR));
            menu.getSlot(2).set(AlchemyItems.BloodSampleItem.of(ShinobiClan.UCHIHA, "Test"));
            menu.getSlot(3).set(new ItemStack(ModItems.HERBS.get(AlchemyHerbs.Herb.CHAKRA_CRYSTAL).get()));
            menu.getSlot(4).set(new ItemStack(ModItems.CHAKRA_CATALYST.get()));
            PlayerSkillData.restoreChakra(player, 1000);
            menu.clickMenuButton(player, AlchemyTableBlock.Menu.MIX_BUTTON);
            return menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem();
        };
        h.assertTrue(brew.get().isEmpty(), "Unknown: the table will not brew it");
        for (int part = 1; part <= 3; part++) {
            ItemStack fragment = AlchemyLegends.fragment(AlchemyLegends.Legend.REBIRTH, part);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, fragment);
            fragment.getItem().use(h.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        h.assertTrue(GeneticData.knows(player, "legend_rebirth"), "Three fragments read: the recipe is known");
        h.assertTrue(brew.get().is(ModItems.LEGENDS.get(AlchemyLegends.Legend.REBIRTH).get()), "Now it brews a Rebirth Pill");
        // the pill turns one death back
        player.getPersistentData().putBoolean("NsnRebirth", true);
        var death = new net.minecraftforge.event.entity.living.LivingDeathEvent(player, player.damageSources().genericKill());
        AlchemyLegends.onPlayerDeath(death);   // a fake player cannot be hurt, so its death is handed in directly
        h.assertTrue(death.isCanceled() && player.getHealth() == 2.0F && !player.getPersistentData().getBoolean("NsnRebirth"), "Reborn with one heart");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_legends")
    public static void aMasterWithAllFiveAndThirtyOrdersBecomesALegend(GameTestHelper h) {
        FakePlayer player = player(h, "Legend");
        GeneticData.setTitle(player, 3);
        for (AlchemyLegends.Legend legend : AlchemyLegends.Legend.values()) GeneticData.learn(player, legend.recipeKey());
        for (int i = 0; i < 29; i++) GeneticData.addOrderDone(player);
        AlchemyLegends.checkLegend(player);
        h.assertTrue(GeneticData.title(player) == 3, "Twenty-nine orders: not yet");
        GeneticData.addOrderDone(player);
        AlchemyLegends.checkLegend(player);
        h.assertTrue(GeneticData.title(player) == 4 && count(player, ModItems.ALCHEMIST_ROBE.get()) == 1, "A Legendary Alchemist, with the robe");
        h.assertTrue(GeneticData.purityCap(GeneticData.perkRank(player)) == 100, "Purity up to 100");
        // the Water of Forgetting gives the points back
        PlayerSkillData.setAvailablePoints(player, 0);
        PlayerSkillData.setLevel(player, SkillType.values()[0] == SkillType.GENETIC_RESISTANCE ? SkillType.values()[1] : SkillType.values()[0], 3);
        int back = AlchemyLegends.forget(player);
        h.assertTrue(back > 0 && PlayerSkillData.getAvailablePoints(player) == back, "Points back: " + back);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_legends")
    public static void mutationsGrowAreFixedAndCleansed(GameTestHelper h) {
        FakePlayer player = player(h, "Mutant");
        AlchemyMutations.Mutation first = AlchemyMutations.mutate(player);
        h.assertTrue(first != null && AlchemyMutations.stage(player, first) == 1, "A mutation begins");
        for (int i = 0; i < 40; i++) AlchemyMutations.mutate(player);
        for (AlchemyMutations.Mutation m : AlchemyMutations.Mutation.values()) {
            h.assertTrue(AlchemyMutations.stage(player, m) == AlchemyMutations.MAX_STAGE, m + " grew to the full");
        }
        h.assertTrue(AlchemyMutations.mutate(player) == null, "Nothing more to change");
        h.assertTrue(AlchemyMutations.lockAll(player) && AlchemyMutations.locked(player, first), "The Stability Seal fixes them");
        h.assertTrue(AlchemyMutations.cleanseOne(player), "Blood Cleansing takes one away");
        int left = 0;
        for (AlchemyMutations.Mutation m : AlchemyMutations.Mutation.values()) if (AlchemyMutations.stage(player, m) > 0) left++;
        h.assertTrue(left == AlchemyMutations.Mutation.values().length - 1, "Five left");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "alchemy_legends")
    public static void kekkeiGenkaiSerumsWantALegendsBloodAndAMaster(GameTestHelper h) {
        List<ItemStack> sharingan = List.of(AlchemyItems.DnaEssenceItem.of(ShinobiClan.UCHIHA, 92), AlchemyItems.BloodSampleItem.of(ShinobiClan.UCHIHA, "Itachi", 95, true),
                new ItemStack(ModItems.CHAKRA_CATALYST.get()), new ItemStack(Items.ENDER_EYE), new ItemStack(ModItems.EMPTY_SYRINGE.get()));
        AlchemyRecipes.Result made = AlchemyRecipes.mix(sharingan);
        h.assertTrue(made.success() && made.output().getItem() instanceof AlchemyItems.DnaSerumItem && AlchemyItems.purity(made.output()) == 92,
                "A Sharingan serum as pure as the essence, got " + made.output().getTag());
        List<ItemStack> common = List.of(AlchemyItems.DnaEssenceItem.of(ShinobiClan.UCHIHA, 92), AlchemyItems.BloodSampleItem.of(ShinobiClan.UCHIHA, "Nobody", 95, false),
                new ItemStack(ModItems.CHAKRA_CATALYST.get()), new ItemStack(Items.ENDER_EYE), new ItemStack(ModItems.EMPTY_SYRINGE.get()));
        h.assertTrue(!AlchemyRecipes.mix(common).success(), "Common blood will not do");
        FakePlayer journeyman = player(h, "Journeyman");
        GeneticData.setTitle(journeyman, 2);
        PlayerSkillData.restoreChakra(journeyman, 1000);
        AlchemyTableBlock.Menu menu = new AlchemyTableBlock.Menu(0, journeyman.getInventory(), ContainerLevelAccess.NULL);
        for (int i = 0; i < sharingan.size(); i++) menu.getSlot(i).set(sharingan.get(i).copy());
        menu.clickMenuButton(journeyman, AlchemyTableBlock.Menu.MIX_BUTTON);
        h.assertTrue(menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem().isEmpty() && !menu.getSlot(0).getItem().isEmpty(), "Not for a journeyman");
        h.succeed();
    }
}
