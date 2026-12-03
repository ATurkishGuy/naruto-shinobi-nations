package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Senjutsu S1 (PLAN_SENJUTSU.md): the bar, the mode and its buffs, piercing the Six Paths, a master sparing his student. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SenjutsuGameTests {
    private static FakePlayer player(GameTestHelper h, String name) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        return player;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "senjutsu")
    public static void gatherOpenDrainAndTire(GameTestHelper h) {
        FakePlayer sage = player(h, "Sage");
        Senjutsu.press(sage, Senjutsu.GATHER);
        h.assertFalse(Senjutsu.gathering(sage), "No senjutsu, no gathering");
        Senjutsu.set(sage, Senjutsu.Path.TOAD, Senjutsu.IMPERFECT);
        Senjutsu.press(sage, Senjutsu.TOGGLE);
        h.assertFalse(Senjutsu.active(sage), "An empty bar does not open");
        Senjutsu.press(sage, Senjutsu.GATHER);
        for (int i = 0; i < 200; i++) Senjutsu.tick(sage);
        h.assertTrue(Senjutsu.energy(sage) == Senjutsu.MAX_ENERGY, "Ten seconds of standing still fill the bar: " + Senjutsu.energy(sage));
        Senjutsu.press(sage, Senjutsu.STOP);
        double armour = sage.getAttributeValue(Attributes.ARMOR);
        Senjutsu.press(sage, Senjutsu.TOGGLE);
        h.assertTrue(Senjutsu.active(sage) && sage.getAttributeValue(Attributes.ARMOR) == armour + 4, "Open: +4 armour");
        h.assertTrue(Senjutsu.chakraRegenMultiplier(sage) == 1.5D, "Chakra comes back 1.5 times faster");
        Senjutsu.setEnergy(sage, 1);
        Senjutsu.tick(sage);
        h.assertTrue(!Senjutsu.active(sage) && Senjutsu.tired(sage) && sage.getAttributeValue(Attributes.ARMOR) == armour,
                "An empty bar closes the mode, takes the buffs and tires the body");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "senjutsu")
    public static void holdingPastFullTurnsToStone(GameTestHelper h) {
        FakePlayer sage = player(h, "Stone");
        Senjutsu.set(sage, Senjutsu.Path.TOAD, Senjutsu.PERFECT);
        Senjutsu.setEnergy(sage, Senjutsu.MAX_ENERGY);
        Senjutsu.press(sage, Senjutsu.GATHER);
        for (int i = 0; i < Senjutsu.OVERFLOW_TICKS + 1; i++) Senjutsu.tick(sage);
        h.assertTrue(Senjutsu.petrified(sage) && Senjutsu.energy(sage) == Senjutsu.MAX_ENERGY / 2, "Held past full: stone, half the bar gone");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "senjutsu")
    public static void senjutsuPiercesTheSixPaths(GameTestHelper h) {
        FakePlayer sage = player(h, "Naruto"), plain = player(h, "Plain"), six = player(h, "Obito");
        Senjutsu.set(sage, Senjutsu.Path.TOAD, Senjutsu.PERFECT);
        Senjutsu.setEnergy(sage, Senjutsu.MAX_ENERGY);
        Senjutsu.open(sage);
        DamageSource bySage = sage.damageSources().playerAttack(sage), byPlain = plain.damageSources().playerAttack(plain);
        h.assertTrue(Senjutsu.beastArmour(0.05F, true, byPlain, six) == 0.05F, "Without senjutsu the Juubi body keeps 95%");
        h.assertTrue(Senjutsu.beastArmour(0.05F, true, bySage, six) == 1.0F, "Senjutsu goes through the Juubi body whole");
        h.assertTrue(Senjutsu.beastArmour(0.05F, false, bySage, six) == 0.25F, "Other tailed-beast forms keep 75%");
        h.assertTrue(Senjutsu.orbProtection(0.8D, bySage, six) == 0D && Senjutsu.orbProtection(0.8D, byPlain, six) == 0.8D, "The orbs' cover does not hold");
        h.assertTrue(Senjutsu.passesOrbShield(bySage, six) && !Senjutsu.passesOrbShield(byPlain, six), "Senjutsu passes the orb shield");
        Senjutsu.set(six, Senjutsu.Path.SNAKE, Senjutsu.SIX_PATHS);
        Senjutsu.setEnergy(six, Senjutsu.MAX_ENERGY);
        Senjutsu.open(six);
        h.assertTrue(Math.abs(Senjutsu.beastArmour(0.05F, true, bySage, six) - 0.525F) < 1e-4 && !Senjutsu.passesOrbShield(bySage, six),
                "Against a sage, half the defence holds and the shield holds");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "senjutsu")
    public static void orochimaruSparesHisStudent(GameTestHelper h) {
        FakePlayer student = player(h, "Student"), stranger = player(h, "Stranger"), rogue = player(h, "Rogue");
        PlayerNinjaProgressData.setVillage(student, ShinobiVillage.values()[0]);
        PlayerNinjaProgressData.setVillage(stranger, ShinobiVillage.values()[0]);
        Senjutsu.set(student, Senjutsu.Path.SNAKE, 0);   // still learning
        NarutoNpcEntity orochimaru = ModEntities.NARUTO_NPC.get().create(h.getLevel()), sound = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        h.assertTrue(orochimaru != null && sound != null, "NPCs spawn");
        orochimaru.setVariant(NarutoNpcVariant.OROCHIMARU);
        sound.setVariant(NarutoNpcVariant.DOSU_KINUTA);
        h.assertTrue(Senjutsu.spared(orochimaru, student) && Senjutsu.spared(sound, student), "Orochimaru and his men spare the student");
        h.assertFalse(Senjutsu.spared(orochimaru, stranger), "A village ninja who is not his student is fair game");
        h.assertTrue(Senjutsu.spared(orochimaru, rogue) && !Senjutsu.spared(sound, rogue), "Orochimaru spares a ninja with no village; his men do not");
        sound.getPersistentData().putString("NsnProvokedBy", student.getUUID().toString());
        sound.getPersistentData().putLong("NsnProvokedAt", h.getLevel().getGameTime());
        h.assertTrue(!Senjutsu.spared(sound, student) && Senjutsu.spared(orochimaru, student), "A man the student struck hits back; the master never");
        Senjutsu.set(student, Senjutsu.Path.TOAD, 1);
        h.assertFalse(Senjutsu.spared(orochimaru, student), "A toad student is no snake's student");
        h.succeed();
    }
}
