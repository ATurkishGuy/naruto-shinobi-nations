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

/** Senjutsu S6 (PLAN_SENJUTSU.md 2e, 4c, 9e): a second path and switching, the Senju discount, the Natural Energy Pill. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SageExtrasGameTests {
    private static FakePlayer player(GameTestHelper h, String name) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        p.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        return p;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "sage_extras")
    public static void aSecondPathAndSwitching(GameTestHelper h) {
        FakePlayer p = player(h, "TwoPaths");
        h.assertTrue(SageExtras.canStart(p, Senjutsu.Path.SNAKE), "A newcomer may start any path");
        Senjutsu.set(p, Senjutsu.Path.TOAD, Senjutsu.PERFECT);
        SageTraining.setStep(p, SageTraining.FEEL);
        h.assertFalse(SageExtras.canStart(p, Senjutsu.Path.SNAKE), "Not while the first path is unfinished");
        SageTraining.setStep(p, SageTraining.DONE);
        h.assertTrue(SageExtras.canStart(p, Senjutsu.Path.SNAKE) && !SageExtras.canStart(p, Senjutsu.Path.TOAD), "A finished toad sage may begin the snakes");
        SnakePath.data(p).putBoolean("OroAccepted", true);
        SnakePath.sign(p);
        h.assertTrue(Senjutsu.path(p) == Senjutsu.Path.SNAKE && Senjutsu.stage(p) == 0 && SageExtras.learned(p).getInt("toad") == Senjutsu.PERFECT
                && SageExtras.hardness(p) == 2, "Now a snake student; the toad path kept; its trial twice as long");
        SageExtras.switchPath(p);
        h.assertTrue(Senjutsu.path(p) == Senjutsu.Path.SNAKE, "No switching in the middle of training");
        SageTraining.setStep(p, SageTraining.DONE);
        Senjutsu.set(p, Senjutsu.Path.SNAKE, Senjutsu.IMPERFECT);
        SageExtras.switchPath(p);
        h.assertTrue(Senjutsu.path(p) == Senjutsu.Path.TOAD && Senjutsu.stage(p) == Senjutsu.PERFECT && SageExtras.learned(p).getInt("snake") == Senjutsu.IMPERFECT,
                "Shift+Y: back to the toads at their stage, the snakes kept");
        SageExtras.switchPath(p);
        h.assertTrue(Senjutsu.path(p) == Senjutsu.Path.SNAKE && Senjutsu.stage(p) == Senjutsu.IMPERFECT, "And round again");
        boolean guide = false;
        for (ItemStack s : p.getInventory().items) guide |= s.is(net.minecraft.world.item.Items.WRITTEN_BOOK);
        h.assertTrue(guide, "The Sage's Guide came with the first contract");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "sage_extras")
    public static void senjuWoodDiscountAndTheNaturePill(GameTestHelper h) {
        FakePlayer p = player(h, "Hashirama");
        PlayerShinobiData.addClan(p, ShinobiClan.SENJU);
        Senjutsu.set(p, Senjutsu.Path.TOAD, Senjutsu.PERFECT);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        SageExtras.CASTING.put(p.getUUID(), JutsuType.WOOD_WORLD_OF_TREES_WALL);
        h.assertTrue(SageExtras.costFactor(p) == 0.7D, "Wood Release costs 30% less for a Senju sage");
        SageExtras.CASTING.put(p.getUUID(), JutsuType.RASENGAN);
        h.assertTrue(SageExtras.costFactor(p) == 1.0D, "Other jutsu cost as ever");
        SageExtras.CASTING.remove(p.getUUID());
        AlchemyRecipes.Result pill = AlchemyRecipes.mix(List.of(new ItemStack(SageRealm.TOAD_OIL.get()), new ItemStack(SageRealm.SNAKE_SKIN.get()),
                new ItemStack(SageRealm.SLUG_PEARL.get())));
        h.assertTrue(pill.success() && pill.output().getItem() instanceof AlchemyPills.PillItem item && item.kind == AlchemyPills.Kind.NATURE_PILL,
                "Oil, skin and pearl make a Natural Energy Pill: " + pill.output());
        Senjutsu.setEnergy(p, 0);
        AlchemyPills.apply(p, p, AlchemyPills.Kind.NATURE_PILL, 60);
        h.assertTrue(Senjutsu.energy(p) == 300, "A clean pill fills a third of the bar: " + Senjutsu.energy(p));
        h.succeed();
    }
}
