package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The Snake Path (PLAN_SENJUTSU.md S4): Orochimaru's offer, the contract, the crystals, the blind trial, the price, Earth Ripping. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SnakePathGameTests {
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "snake_path")
    public static void fromOrochimarusOfferToHisPrice(GameTestHelper h) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "NoVillage"));
        p.moveTo(h.absoluteVec(new Vec3(4.5, 2, 4.5)));
        NarutoNpcEntity oro = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        oro.setVariant(NarutoNpcVariant.OROCHIMARU);
        oro.moveTo(h.absoluteVec(new Vec3(1.5, 2, 1.5)));
        h.assertTrue(Senjutsu.spared(oro, p), "Orochimaru spares a ninja with no village");
        SnakePath.useContract(p);
        h.assertTrue(Senjutsu.path(p) == Senjutsu.Path.NONE, "A contract nobody gave does not sign");
        SnakePath.choose(p, oro, "oro_accept");
        h.assertTrue(SnakePath.data(p).getBoolean("OroAccepted"), "Accepted as his");
        h.assertTrue(SnakePath.sign(p) && Senjutsu.path(p) == Senjutsu.Path.SNAKE && SageTraining.step(p) == SageTraining.FEEL, "Signed: the snakes' student");
        SnakePath.onFull(p);
        h.assertTrue(SageTraining.step(p) == SageTraining.FEEL, "A full bar unwatched does not count");
        h.getLevel().setBlock(p.blockPosition().east(2), SageRealm.block(SageRealm.Kind.SAGE_EYE_CRYSTAL).defaultBlockState(), 3);
        SnakePath.onFull(p);
        h.assertTrue(SageTraining.step(p) == SnakePath.BLIND, "Watched by a crystal: the blind trial next");
        SnakePath.startBlind(p);
        for (int i = 0; i < SnakePath.BLIND_HITS; i++) {
            float yaw = -150 + i * 70;
            SnakePath.strike(p, yaw);
            p.setYRot(yaw + 10);
            SnakePath.tickBlind(p);
        }
        h.assertTrue(SageTraining.step(p) == SageTraining.APPROVE, "Five felt attacks faced: approval next");
        SnakePath.approve(p);
        h.assertTrue(Senjutsu.stage(p) == Senjutsu.IMPERFECT && AlchemyMutations.stage(p, AlchemyMutations.Mutation.SNAKE_EYE) == 1,
                "Imperfect Sage Mode, and the Snake Eye grows");
        boolean art = false;
        for (var s : p.getInventory().items) art |= s.is(SageRealm.EARTH_RIP.get());
        h.assertTrue(art, "Earth Ripping is given");
        // Earth Ripping: a 3x3 floor of dirt ahead tears loose and floats
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        BlockPos ground = h.absolutePos(new BlockPos(4, 1, 8));
        for (BlockPos q : BlockPos.betweenClosed(ground.offset(-1, 0, -1), ground.offset(1, 0, 1))) h.getLevel().setBlock(q, Blocks.DIRT.defaultBlockState(), 3);
        p.moveTo(ground.getX() + 0.5, ground.getY() + 1, ground.getZ() - 3.5, 0, 35);   // facing south and down at the dirt
        int torn = SnakePath.rip(p);
        h.assertTrue(torn > 0 && torn <= SnakePath.ripSize(Senjutsu.IMPERFECT), "A clump tore loose: " + torn);
        h.assertTrue(!h.getLevel().getEntitiesOfClass(FallingBlockEntity.class, p.getBoundingBox().inflate(12)).isEmpty(), "It floats");
        SnakePath.fling(p);
        // the price: refused
        SageTraining.setStep(p, SageTraining.PERFECT_TRIAL);
        PlayerSkillData.setLevel(p, SkillType.SENJUTSU, SageTraining.PERFECT_SKILL);
        SageTraining.data(p).putInt("Bond", 8);
        SnakePath.choose(p, oro, "oro_refuse");
        h.assertTrue(Senjutsu.stage(p) == Senjutsu.PERFECT && !Senjutsu.spared(oro, p), "Perfect Sage Mode; refused, Orochimaru is no friend any more");
        h.succeed();
    }
}
