package org.narutoshinobinations.mod;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AburameClanGameTests {
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="aburame_clan")
    public static void hiveAndDomeNumbers(GameTestHelper h) {
        h.assertTrue(ShinobiClan.fromKey("aburame_clan")==ShinobiClan.ABURAME
                &&AdminContentPolicy.clanJutsus(ShinobiClan.ABURAME).equals(java.util.List.of(JutsuType.ABURAME_INSECT_DOME,JutsuType.ABURAME_INSECT_WAVE,JutsuType.ABURAME_INSECT_RAM,JutsuType.ABURAME_MEDICAL_INSECTS))
                &&ModItems.scrollFor(ShinobiClan.ABURAME)==ModItems.ABURAME_CLAN_SCROLL.get(),"Clan, jutsu and scroll are wired");
        h.assertTrue(SkillType.BUG_CAPACITY.aburameOnly()&&SkillType.BUG_CAPACITY.maximum()==200_000
                &&SkillType.BUG_REGEN.maximum()==2000,"Capacity stops at 200,000, regeneration stops at 2000");
        h.assertTrue(Math.abs(AburameClanJutsuManager.regenPerSecond(10000,2000)-3.5*AburameClanJutsuManager.regenPerSecond(10000,0))<1e-9,
                "2000 regeneration points breed insects 250% faster");
        h.assertTrue(AburameClanJutsuManager.bugsFor(4,true,false)<AburameClanJutsuManager.bugsFor(4,false,false)
                &&AburameClanJutsuManager.bugsFor(4,false,true)==3*AburameClanJutsuManager.bugsFor(4,false,false),
                "Explosions kill fewer insects, fire three times as many");
        h.assertTrue(AburameClanJutsuManager.regenPerSecond(0,2000)==0&&AburameClanJutsuManager.regenPerSecond(5000,0)==25,
                "Only insects in the body breed");
        var poison=AburameClanJutsuManager.shortened(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON,400,1));
        h.assertTrue(poison!=null&&poison.getDuration()==300&&poison.getAmplifier()==1
                &&AburameClanJutsuManager.shortened(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON,6))==null,
                "Medical insects cut a harmful effect by a quarter each time");
        h.assertTrue(AburameClanJutsuManager.domeBugs(1)==5000&&AburameClanJutsuManager.domeBugs(2)==20000&&AburameClanJutsuManager.domeBugs(3)==45000,
                "A dome twice or three times the size needs four or nine times the insects");
        h.assertTrue(AburameClanJutsuManager.waveBugs(1)==3000&&AburameClanJutsuManager.waveBugs(1.5F)==6750&&AburameClanJutsuManager.waveBugs(2)==12000,
                "A wave 1.5 or 2 times the size needs 2.25 or 4 times the insects");
        h.succeed();
    }
}
