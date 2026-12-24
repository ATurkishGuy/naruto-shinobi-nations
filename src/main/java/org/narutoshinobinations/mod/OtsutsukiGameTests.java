package org.narutoshinobinations.mod;

import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The Ōtsutsuki rework (OTSUTSUKI_PLAN.md): the line follows the clan, old saves are refunded once, the removed drafts too. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OtsutsukiGameTests {
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100)
    public static void lineFollowsClanAndOldJutsuAreRefunded(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "OldOtsutsuki"));
        PlayerShinobiData.setJutsuPoints(p, 0);
        PlayerJutsuUnlockData.unlockKey(p, "otsutsuki_space_rift");
        PlayerJutsuUnlockData.unlockKey(p, "otsutsuki_gravity_palm");
        PlayerJutsuUnlockData.unlockKey(p, "otsutsuki_kinshiki_weapon");   // a removed draft (10 Dec): 50 back
        PlayerJutsuUnlockData.unlock(p, JutsuType.HYUGA_BYAKUGAN);
        PlayerShinobiData.setClan(p, ShinobiClan.OUTSUSUKI);
        h.assertTrue(OtsutsukiLineage.of(p) != null && OtsutsukiLineage.PLAYABLE.contains(OtsutsukiLineage.of(p)), "The clan rolls a line: " + OtsutsukiLineage.of(p));
        h.assertTrue(PlayerShinobiData.getJutsuPoints(p) == 190 + 300 + 50, "Old jutsu points come back: " + PlayerShinobiData.getJutsuPoints(p));
        h.assertTrue(!PlayerJutsuUnlockData.hasUnlockedKey(p, "otsutsuki_space_rift") && !PlayerJutsuUnlockData.hasUnlockedKey(p, "otsutsuki_kinshiki_weapon"),
                "Old keys leave the save");
        OtsutsukiLineage first = OtsutsukiLineage.of(p);
        OtsutsukiLineage.ensure(p);
        h.assertTrue(OtsutsukiLineage.of(p) == first && PlayerShinobiData.getJutsuPoints(p) == 540, "Rolled and refunded once only");
        PlayerShinobiData.setJutsuPoints(p, 100);
        for (SkillType s : new SkillType[] {SkillType.TAIJUTSU, SkillType.NINJUTSU, SkillType.DOJUTSU}) PlayerSkillData.setLevel(p, s, 1000);
        OtsutsukiArts.scroll(p);   // the scroll's first gift: that line's form
        var form = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(KinshikiFormItem.formAction(OtsutsukiLineage.of(p))));
        h.assertTrue(p.getInventory().contains(new net.minecraft.world.item.ItemStack(form)) && PlayerShinobiData.getJutsuPoints(p) == 50,
                "The scroll gives the line's form for 50 JP");
        PlayerShinobiData.setClan(p, ShinobiClan.NAMIKAZE);
        h.assertTrue(OtsutsukiLineage.of(p) == null, "Another clan clears the line");
        h.succeed();
    }

    /** Every art goes into the bar and out again like any jutsu item: without the form, and out even off the line. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100)
    public static void artsLeaveTheBarAndComeBackWithRecover(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "BarOtsutsuki"));
        PlayerShinobiData.setClan(p, ShinobiClan.OUTSUSUKI);
        for (SkillType s : new SkillType[] {SkillType.TAIJUTSU, SkillType.NINJUTSU, SkillType.DOJUTSU, SkillType.FUINJUTSU}) PlayerSkillData.setLevel(p, s, 2000);
        OtsutsukiArts.testLearned(p, false);
        for (OtsutsukiLineage line : OtsutsukiLineage.PLAYABLE) {
            OtsutsukiLineage.force(p, line);
            var items = OtsutsukiArts.ownedItems(p);
            h.assertTrue(items.size() == OtsutsukiArts.line(line).size(), "Recover knows every art of " + line);
            for (var item : items) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(item));
                Runnable use = () -> item.use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
                use.run();
                h.assertTrue(PlayerJutsuData.getSelectedSlotKey(p).startsWith(NarutoShinobiNationsMod.MOD_ID), item + " goes into the bar without the form");
                use.run();
                h.assertTrue(PlayerJutsuData.getSelectedSlotKey(p).isEmpty(), item + " leaves the bar");
                use.run();
                OtsutsukiLineage.force(p, line == OtsutsukiLineage.TONERI ? OtsutsukiLineage.INDRA : OtsutsukiLineage.TONERI);   // another line, nothing learned: it must still come out
                OtsutsukiArts.testLearned(p, true);
                use.run();
                h.assertTrue(PlayerJutsuData.getSelectedSlotKey(p).isEmpty(), item + " leaves the bar even off the line");
                OtsutsukiArts.testLearned(p, false);
                OtsutsukiLineage.force(p, line);
            }
            p.getInventory().clearContent();
            NarutoShinobiNationsEvents.recoverOwnedItems(p);
            for (var item : items) h.assertTrue(p.getInventory().contains(new net.minecraft.world.item.ItemStack(item)), "Recover gives back " + item);
        }
        h.succeed();
    }

    /** Every line learns form, art, gate, three arts for 50/110/190/300/420/650; each art casts in the form only and pays its chakra. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 200, batch = "otsutsuki_arts")   // alone: blasts of 32 blocks reach the neighbours
    public static void everyArtCastsInItsFormOnly(GameTestHelper h) {
        for (OtsutsukiLineage line : OtsutsukiLineage.PLAYABLE) {
            if (line == OtsutsukiLineage.KINSHIKI || line == OtsutsukiLineage.KAGUYA) continue;
            h.assertTrue(OtsutsukiArts.line(line).stream().map(OtsutsukiArts.Step::jp).toList().equals(java.util.List.of(50, 110, 190, 300, 420, 650)), "The ladder of " + line);
        }
        for (OtsutsukiTechniques.Art art : OtsutsukiTechniques.Art.values()) for (boolean ctrl : new boolean[] {false, true}) {
            var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Art" + art.ordinal()));
            var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 3, 1.5));
            p.moveTo(at.x, at.y, at.z, 0, 0);
            PlayerShinobiData.setClan(p, ShinobiClan.OUTSUSUKI);
            for (SkillType s : new SkillType[] {SkillType.TAIJUTSU, SkillType.NINJUTSU, SkillType.DOJUTSU, SkillType.FUINJUTSU}) PlayerSkillData.setLevel(p, s, 2000);
            OtsutsukiLineage.force(p, art.line);
            OtsutsukiArts.testLearned(p, false);
            PlayerSkillData.restoreChakra(p, 1000000);
            int full = PlayerSkillData.getChakra(p);
            h.assertTrue(!OtsutsukiTechniques.testCast(p, art, ctrl) && PlayerSkillData.getChakra(p) == full, art + " does nothing out of the form");
            for (int kind = KinshikiForm.MOMOSHIKI; kind <= KinshikiForm.ASURA; kind++) if (KinshikiForm.line(kind) == art.line) p.getPersistentData().putByte("NsnKinshikiForm", (byte) kind);
            boolean targeted = switch (art) {   // nobody is looked at here, nothing marked, no past
                case MOMOSHIKI_CAGE, ASURA_BONDS, URASHIKI_REWIND, TONERI_PUPPET -> true;
                case HAGOROMO_SHINRA -> ctrl;
                case HAMURA_TELEPORT -> !ctrl;
                default -> false;
            };
            if (art == OtsutsukiTechniques.Art.ASURA_HANDS || art == OtsutsukiTechniques.Art.HAGOROMO_CHIBAKU || art == OtsutsukiTechniques.Art.HAMURA_CHIBAKU || art == OtsutsukiTechniques.Art.HAGOROMO_SHINRA && !ctrl || full < art.chakra) continue;   // their own systems have their own tests
            if (art == OtsutsukiTechniques.Art.URASHIKI_HOOK) continue;   // it catches a block too: whether one is ahead depends on where the test stands
            boolean cast = OtsutsukiTechniques.testCast(p, art, ctrl);
            h.assertTrue(cast != targeted, art + (ctrl ? " (Ctrl)" : "") + " cast: " + cast);
            boolean free = art == OtsutsukiTechniques.Art.HAMURA_TELEPORT || art == OtsutsukiTechniques.Art.INDRA_SUSANOO && ctrl;
            if (cast) h.assertTrue(free == (PlayerSkillData.getChakra(p) == full), art + " pays its chakra: " + full + " -> " + PlayerSkillData.getChakra(p));
            SusanooManager.deactivate(p, false);
        }
        h.runAfterDelay(140, h::succeed);   // the shots, cubes and serpents run out without an error
    }

    /** A form is a god's body: it flies, takes little, hits hard, and the last arts destroy; all of it ends with the form. Urashiki cheats death once he has a past. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100)
    public static void theFormIsAGodsBody(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "GodOtsutsuki"));
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        PlayerShinobiData.setClan(p, ShinobiClan.OUTSUSUKI);
        OtsutsukiLineage.force(p, OtsutsukiLineage.URASHIKI);
        OtsutsukiArts.testLearned(p, false);
        for (SkillType s : new SkillType[] {SkillType.TAIJUTSU, SkillType.NINJUTSU, SkillType.DOJUTSU, SkillType.FUINJUTSU}) PlayerSkillData.setLevel(p, s, 2000);
        PlayerSkillData.restoreChakra(p, 1000000);
        p.getPersistentData().putByte("NsnKinshikiForm", (byte) KinshikiForm.URASHIKI);
        for (int i = 0; i <= 21; i++) {
            p.tickCount = i * 5;
            OtsutsukiTechniques.playerTick(new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END, p));
        }
        h.assertTrue(p.getAbilities().mayfly, "The form flies");
        var cow = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, 1, 2, 1);
        var taken = new net.minecraftforge.event.entity.living.LivingHurtEvent(p, h.getLevel().damageSources().mobAttack(cow), 10);
        OtsutsukiTechniques.hurt(taken);
        h.assertTrue(Math.abs(taken.getAmount() - 4) < 0.01, "Takes 40%: " + taken.getAmount());
        var dealt = new net.minecraftforge.event.entity.living.LivingHurtEvent(cow, h.getLevel().damageSources().playerAttack(p), 10);
        OtsutsukiTechniques.hurt(dealt);
        h.assertTrue(Math.abs(dealt.getAmount() - 30) < 0.01, "Hits threefold: " + dealt.getAmount());
        var fatal = new net.minecraftforge.event.entity.living.LivingDamageEvent(p, h.getLevel().damageSources().mobAttack(cow), 1000);
        OtsutsukiTechniques.fatal(fatal);
        h.assertTrue(fatal.isCanceled(), "Urashiki goes back before the killing blow");
        var again = new net.minecraftforge.event.entity.living.LivingDamageEvent(p, h.getLevel().damageSources().mobAttack(cow), 1000);
        OtsutsukiTechniques.fatal(again);
        h.assertTrue(!again.isCanceled(), "but not twice in five seconds");
        OtsutsukiTechniques.ruin(p, cow, 10);
        h.assertTrue(!cow.isAlive(), "What a last art meets is gone");
        p.getPersistentData().remove("NsnKinshikiForm");
        OtsutsukiTechniques.playerTick(new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END, p));
        h.assertTrue(!p.getAbilities().mayfly, "The flight ends with the form");
        var plain = new net.minecraftforge.event.entity.living.LivingHurtEvent(p, h.getLevel().damageSources().mobAttack(cow), 10);
        OtsutsukiTechniques.hurt(plain);
        h.assertTrue(plain.getAmount() == 10, "and so does the hard skin");
        h.succeed();
    }

    /** User, 23 Dec 2026: against 760 hearts an ordinary art takes 150-250, a great one about 500, a last one kills. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100)
    public static void artsHitLikeGods(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "BalanceOtsutsuki"));
        PlayerShinobiData.setClan(p, ShinobiClan.OUTSUSUKI);
        p.getPersistentData().putByte("NsnKinshikiForm", (byte) KinshikiForm.INDRA);
        var cow = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, 1, 2, 1);
        cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1520);
        var at = cow.getBoundingBox().getCenter();
        p.moveTo(at.x + 1, at.y, at.z, 0, 0);
        cow.setHealth(1520);
        OtsutsukiTechniques.blast(p, at, 2, 160, 0);
        float ordinary = (1520 - cow.getHealth()) / 2;
        h.assertTrue(ordinary >= 150 && ordinary <= 250, "An ordinary art, in hearts: " + ordinary);
        cow.setHealth(1520);
        OtsutsukiTechniques.blast(p, at, 2, OtsutsukiTechniques.GREAT, 0);
        float great = (1520 - cow.getHealth()) / 2;
        h.assertTrue(great >= 450 && great <= 550, "A great art, in hearts: " + great);
        cow.setHealth(1520);
        OtsutsukiTechniques.lastBlast(p, at, 2, 0, java.util.List.of(cow));
        h.assertTrue(cow.getHealth() == 1520, "Whom its heart met is not hit again");
        OtsutsukiTechniques.lastBlast(p, at, 2, 0, java.util.List.of());
        h.assertTrue(!cow.isAlive(), "A last art kills 760 hearts");
        h.succeed();
    }
}
