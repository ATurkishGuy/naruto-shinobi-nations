package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The bare-hand combo: a style's blows in a row, each at least as hard as the last, then it starts over; only styles left on. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MeleeComboGameTests {
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "combo")
    public static void blowsRiseAndStartOver(GameTestHelper h) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Brawler"));
        player.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        player.getPersistentData().putInt("NsnComboMask", 1 << 2);   // only the muay thai style left on
        Zombie target = h.spawn(EntityType.ZOMBIE, 3, 2, 3);
        int length = MeleeCombo.LENGTHS[2];
        float last = 0;
        for (int i = 0; i < length; i++) {
            punch(h, player, i > 0);
            float damage = MeleeCombo.hit(player, target, 1.0F);
            h.assertTrue(player.getPersistentData().getInt("NsnComboSet") == 2, "Blow " + (i + 1) + " is of the one style left on");
            h.assertTrue(player.getPersistentData().getInt("NsnComboStep") == i, "Blow " + (i + 1) + " is step " + i);
            h.assertTrue(damage >= last, "Blow " + (i + 1) + " hits no softer than the one before");
            last = damage;
        }
        h.assertTrue(MeleeCombo.hit(player, target, 1.0F) == 1.0F, "A hit no swing carried (jutsu damage) is not a combo blow");
        punch(h, player, true);
        MeleeCombo.hit(player, target, 1.0F);
        h.assertTrue(player.getPersistentData().getInt("NsnComboStep") == 0, "After the finisher the combo starts over");
        h.assertTrue(player.getPersistentData().getInt("NsnComboStreak") == length + 1, "Every landed blow adds to the hit streak");
        h.assertTrue(Math.abs(MeleeCombo.rhythm(1) - 1) < 1e-4 && Math.abs(MeleeCombo.rhythm(50) - 1.6F) < 1e-4, "The streak bonus starts at 0 and stops at +60%");
        h.assertTrue(player.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST) == (length + 1 >= 5), "Five hits in a row give Strength");
        for (int i = 0; i < 64; i++) h.assertTrue(MeleeCombo.pick(0b1010_0000, player.getRandom(), MeleeCombo.REGULAR) >= 5, "Only styles left on come up");
        player.getPersistentData().putLong("NsnComboAt", -100);
        MeleeCombo.swing(player, MeleeCombo.ALL, 12);   // Ctrl held: the dash special
        h.assertTrue(player.getPersistentData().getInt("NsnComboSet") == 12 && player.getPersistentData().getInt("NsnComboStep") == 0, "Ctrl starts the dash");
        player.getPersistentData().putLong("NsnComboAt", -100);
        MeleeCombo.swing(player, MeleeCombo.ALL & ~(1 << 13), 13);   // the sweep turned off
        h.assertTrue(player.getPersistentData().getInt("NsnComboSet") < MeleeCombo.REGULAR, "A special turned off falls back to a plain combo");
        h.succeed();
    }

    /** A bare-hand swing as the client sends it, past the four-tick spam guard (game time does not move inside a test). */
    private static void punch(GameTestHelper h, FakePlayer player, boolean going) {
        if (going) player.getPersistentData().putLong("NsnComboAt", h.getLevel().getGameTime() - 10);
        MeleeCombo.swing(player, 1 << 2, -1);
    }
}
