package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The Slug Path (PLAN_SENJUTSU.md S5): Tsunade's contract, the spring, healing three, and Katsuyu's Thousand Pieces at work. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SlugPathGameTests {
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "slug_path")
    public static void fromTsunadeToThousandPieces(GameTestHelper h) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Healer"));
        p.moveTo(h.absoluteVec(new Vec3(3.5, 2, 3.5)));
        p.setHealth(20);
        SlugPath.choose(p, p, "slug_accept");
        h.assertFalse(SlugPath.data(p).getBoolean("SlugInvited"), "Only a Master Alchemist is invited");
        GeneticData.setTitle(p, 3);
        SlugPath.choose(p, p, "slug_accept");
        SlugPath.useContract(p);
        h.assertTrue(Senjutsu.path(p) == Senjutsu.Path.SLUG && SageTraining.step(p) == SageTraining.FEEL, "Signed: the slugs' student");
        SlugPath.onFull(p);
        h.assertTrue(SageTraining.step(p) == SageTraining.FEEL, "Not in a spring: not yet");
        h.getLevel().setBlock(p.blockPosition(), SageRealm.block(SageRealm.Kind.HEALING_SPRING).defaultBlockState(), 3);
        SlugPath.onFull(p);
        h.assertTrue(SageTraining.step(p) == SlugPath.HEAL, "Felt nature in the spring");
        SageTraining.data(p).putInt("Bond", 3);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        for (int i = 0; i < 3; i++) {
            Villager hurt = h.spawn(EntityType.VILLAGER, new net.minecraft.core.BlockPos(1 + i, 2, 6));
            hurt.setHealth(5);
            SlugPath.healTouch(p, hurt);
            h.assertTrue(hurt.getHealth() > 5, "A wounded villager is healed");
        }
        h.assertTrue(SageTraining.step(p) == SageTraining.APPROVE, "Three healed: approval next");
        SlugPath.approve(p);
        SlugPath.perfect(p);
        h.assertTrue(Senjutsu.stage(p) == Senjutsu.PERFECT, "Perfect Sage Mode");
        // the Thousand Pieces on oneself
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        h.assertTrue(SlugPath.split(p), "Katsuyu splits");
        SlugPath.Bond bond = SlugPath.BONDS.get(p.getUUID());
        h.assertTrue(bond != null && bond.pieces.get(p.getUUID()) == 20, "20 pieces, all on the summoner");
        LivingHurtEvent blow = new LivingHurtEvent(p, p.damageSources().generic(), 10F);
        SlugPath.onHurt(blow);
        h.assertTrue(Math.abs(blow.getAmount() - 4F) < 0.01F && bond.pieces.get(p.getUUID()) == 19, "60% soaked, one piece used up: " + blow.getAmount());
        p.setHealth(2);
        LivingHurtEvent lethal = new LivingHurtEvent(p, p.damageSources().generic(), 100F);
        SlugPath.onHurt(lethal);
        h.assertTrue(lethal.getAmount() == 0F && p.getHealth() == 8F && bond.pieces.get(p.getUUID()) == 0, "The pieces give themselves up; still standing");
        h.assertFalse(SlugPath.split(p), "Then Katsuyu rests");
        SlugPath.BONDS.remove(p.getUUID());
        h.assertTrue(SlugPath.pieceCount(p) == 20, "20 pieces at Senjutsu 0");
        h.succeed();
    }
}
