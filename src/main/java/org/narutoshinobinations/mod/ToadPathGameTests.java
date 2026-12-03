package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The Toad Path (PLAN_SENJUTSU.md S3): contract, the four steps, the bond's gates, Gamakichi's growth, the toad's agility. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ToadPathGameTests {
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "toad_path")
    public static void fromContractToImperfectSage(GameTestHelper h) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "ToadKid"));
        p.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        p.setHealth(20);
        h.assertTrue(SageTraining.sign(p) && Senjutsu.path(p) == Senjutsu.Path.TOAD && SageTraining.step(p) == SageTraining.FEEL
                && SageTraining.bond(p) == 1, "Signed in blood: a toad student, first step, one heart (a FakePlayer cannot bleed; the self-test checks that)");
        h.assertTrue(SageRealm.Data.get(h.getLevel().getServer()).signers(SageRealm.Land.TOAD).contains("ToadKid"), "The name is in the Lectern");
        SageTraining.onFull(p);
        h.assertTrue(SageTraining.step(p) == SageTraining.FEEL, "A full bar off the oil does not count");
        h.getLevel().setBlock(p.blockPosition(), SageRealm.block(SageRealm.Kind.SACRED_OIL).defaultBlockState(), 3);
        SageTraining.onFull(p);
        h.assertTrue(SageTraining.step(p) == SageTraining.BALANCE, "Felt nature in the oil");
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        SageTraining.data(p).putInt("Bond", 2);
        SageTraining.onRelease(p);
        h.assertTrue(SageTraining.data(p).getInt("Balance") == 0, "Two hearts are not enough for the balance lesson");
        SageTraining.data(p).putInt("Bond", 3);
        for (int i = 0; i < 3; i++) {
            Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
            SageTraining.onRelease(p);
        }
        h.assertTrue(SageTraining.step(p) == SageTraining.KATA, "Three balances: the kata comes next");
        SageBeastEntity fukasaku = SageTraining.beast(h.getLevel(), SageBeastEntity.Kind.FUKASAKU, h.absolutePos(new BlockPos(5, 2, 5)));
        SageTraining.startTrial(p, fukasaku, SageTraining.KATA_TICKS, "message.sage.kata.start");
        Vec3 before = fukasaku.position();
        for (int i = 0; i < 3; i++) {
            LivingAttackEvent hit = new LivingAttackEvent(fukasaku, p.damageSources().playerAttack(p), 2F);
            SageTraining.onAttack(hit);
            h.assertTrue(hit.isCanceled(), "Fukasaku takes no harm");
        }
        h.assertTrue(SageTraining.step(p) == SageTraining.APPROVE && !fukasaku.position().equals(before), "Caught three times (he hopped): approval next");
        SageTraining.approve(p);
        h.assertTrue(Senjutsu.stage(p) == Senjutsu.IMPERFECT && SageTraining.step(p) == SageTraining.PERFECT_TRIAL, "Imperfect Sage Mode");
        Senjutsu.open(p);
        h.assertTrue(p.getAttributeValue(ForgeMod.ENTITY_REACH.get()) >= 4.4D && Senjutsu.smallBody(p), "Longer reach, a smaller body");
        h.assertTrue(SageTraining.kichiGrowth(0) < 0.4F && SageTraining.kichiGrowth(10) > 1.5F, "Gamakichi grows from palm-sized with the bond");
        fukasaku.discard();
        h.succeed();
    }
}
