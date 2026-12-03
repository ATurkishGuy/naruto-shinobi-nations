package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativityGameTests {
    @GameTest(templateNamespace="forge", template="empty", timeoutTicks=40)
    public static void forestChargesDoublePrice(GameTestHelper h) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "ForestCost"));
        p.setPos(h.absolutePos(net.minecraft.core.BlockPos.ZERO).getCenter());
        PlayerSkillData.grantLevels(p, SkillType.NINJUTSU, 1000);
        PlayerSkillData.drainChakra(p, Integer.MAX_VALUE);
        PlayerSkillData.restoreChakra(p, 579);
        try {
            h.assertTrue(!WoodReleaseManager.startNativity(p), "579 chakra must not start the expanded forest");
            h.assertTrue(PlayerSkillData.getChakra(p)==579, "Failed start must not take payment");
            PlayerSkillData.restoreChakra(p, 1);
            h.assertTrue(WoodReleaseManager.startNativity(p), "580 chakra must start the expanded forest");
            h.assertTrue(PlayerSkillData.getChakra(p)==0, "Start must take exactly 580 chakra");
        } finally { WoodReleaseManager.stopNativity(p); }
        h.succeed();
    }
    @GameTest(templateNamespace="forge", template="empty", timeoutTicks=40)
    public static void forestFootprintTriplesWithoutGrowingTrees(GameTestHelper h) throws Exception {
        java.lang.reflect.Method inner, outer;
        try {
            inner=WoodReleaseManager.class.getDeclaredMethod("nativityInnerRadius",int.class);
            outer=WoodReleaseManager.class.getDeclaredMethod("nativityOuterRadius",int.class);
        } catch (NoSuchMethodException missing) {
            h.assertTrue(false,"Expanded forest radius calculation is not implemented"); return;
        }
        inner.setAccessible(true); outer.setAccessible(true);
        int[][] expected={{0,42,252},{1,156,300},{2,204,348},{5,348,492},{20,348,492}};
        for(int[] row:expected) {
            h.assertTrue((int)inner.invoke(null,row[0])==row[1],"Inner radius at wave "+row[0]);
            h.assertTrue((int)outer.invoke(null,row[0])==row[2],"Outer radius at wave "+row[0]);
        }
        h.succeed();
    }
}
