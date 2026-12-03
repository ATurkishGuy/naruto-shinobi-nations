package org.narutoshinobinations.mod;

import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NaraClanGameTests {
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="nara_clan")
    public static void naraClanIsWiredLikeTheOtherHeritageClans(GameTestHelper h) {
        h.assertTrue(ShinobiClan.fromKey("nara_clan")==ShinobiClan.NARA,"The clan key resolves");
        var jutsus=PlayerJutsuUnlockData.NARA_CLAN_JUTSUS;
        h.assertTrue(jutsus.size()==8&&AdminContentPolicy.clanJutsus(ShinobiClan.NARA)==jutsus,"Eight jutsu (four plus the 10/15/20/50 threads): no traps, no Shadow Gathering, no medicine");
        for(var type:jutsus){
            h.assertTrue(type.isClanJutsu()&&HeritageClanJutsuManager.isHeritage(type),type.key()+" casts through the heritage path");
            h.assertTrue(ModItems.CLAN_JUTSU_ITEMS.containsKey(type)&&PlayerJutsuUnlockData.unlockCost(type)>0,type.key()+" has an item and a price");
        }
        h.assertTrue(ModItems.scrollFor(ShinobiClan.NARA)==ModItems.NARA_CLAN_SCROLL.get(),"The clan has its scroll");
        h.assertTrue(ClanSkillAffinity.growthMultiplier(ShinobiClan.NARA,SkillType.FUINJUTSU)==2
                &&ClanSkillAffinity.growthMultiplier(ShinobiClan.NARA,SkillType.NINJUTSU)==2,"The two skills behind the shadow grow twice as fast");
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="nara_clan")
    public static void shadowReachAndCostFollowTheChakraGap(GameTestHelper h) {
        h.assertTrue(Math.abs(NaraClanJutsuManager.range(100,15)-12)<1e-9,"100 Chakra in daylight reaches 12 blocks");
        h.assertTrue(NaraClanJutsuManager.range(50_000,15)>43&&NaraClanJutsuManager.range(50_000,15)<45,"A huge Chakra pool reaches about 44");
        h.assertTrue(Math.abs(NaraClanJutsuManager.range(100,0)-18)<1e-9,"Darkness stretches the shadow by half");
        h.assertTrue(NaraClanJutsuManager.range(1e9,0)==64,"Never past 64 blocks");
        double[][] percent={{1000,1000,2},{2000,1000,1},{4000,1000,0.5},{1000,2000,4},{1000,4000,8},{1000,8000,16},{8000,1000,0.25},{1000,1e6,16},{1e6,1000,0.25},{0,500,16}};
        for(double[] c:percent)
            h.assertTrue(Math.abs(NaraClanJutsuManager.holdPercent(c[0],c[1])-c[2])<1e-9,"Hold costs "+c[2]+"% a second at "+c[0]+" vs "+c[1]+" Chakra");
        double[][] resist={{1000,1000,1},{4000,1000,1},{1000,2000,0.95},{1000,4000,0.8},{1000,8000,0.5},{1000,1e6,0.5},{1000,3000,0.95-0.15*(Math.log(1.5)/Math.log(2))}};
        for(double[] c:resist)
            h.assertTrue(Math.abs(NaraClanJutsuManager.escapeResistance(c[0],c[1])-c[2])<1e-9,"Shadow swallows "+c[2]+" of a struggle at "+c[0]+" vs "+c[1]+" Chakra");
        double[][] reach={{0.5,1},{1,1},{1.5,2},{2,3},{2.5,4},{5,9}};
        for(double[] c:reach)
            h.assertTrue(NaraClanJutsuManager.reachCost(c[0])==c[1],"Shadow Imitation at "+c[0]+"x range costs "+c[1]+"x");
        h.assertTrue(NaraClanJutsuManager.THREAD_COUNTS.get(JutsuType.NARA_SHADOW_THREADS_50)==50
                &&JutsuType.NARA_SHADOW_THREADS_50.chakraCost()==10*JutsuType.NARA_SHADOW_THREADS_10.chakraCost()
                &&JutsuType.NARA_SHADOW_THREADS_20.chakraCost()==3*JutsuType.NARA_SHADOW_THREADS_10.chakraCost()
                &&JutsuType.NARA_SHADOW_THREADS_15.chakraCost()==2*JutsuType.NARA_SHADOW_THREADS_10.chakraCost(),
                "Threads: 10/15/20/50 enemies at 1x/2x/3x/10x the price");
        h.assertTrue(NaraClanJutsuManager.airReach(1)==0.6&&Math.abs(NaraClanJutsuManager.airReach(3)-5.1)<1e-9&&NaraClanJutsuManager.airReach(100)==8,
                "Airborne targets are caught only with far more Chakra, at most 8 blocks up");
        h.assertTrue(java.util.Arrays.equals(NaraClanJutsuManager.CIRCLE_RADII,new double[]{3,5,10}),"The circle widens 3, 5, 10 blocks");
        var path=new java.util.ArrayList<>(java.util.List.of(Vec3.ZERO,new Vec3(3,0,0),new Vec3(3,0,4)));
        h.assertTrue(NaraClanJutsuManager.length(path)==7,"Path length adds its segments");
        NaraClanJutsuManager.shorten(path,5);
        h.assertTrue(path.size()==2&&path.get(1).distanceTo(new Vec3(2,0,0))<1e-9,"Drawing back eats the path from its tip");
        NaraClanJutsuManager.shorten(path,100);
        h.assertTrue(path.size()==1,"Fully drawn back, only the caster's end is left");
        var toward=NaraClanJutsuManager.mirroredStep(new Vec3(0,0,1),0,180); // caster faces south and steps forward; target faces north
        h.assertTrue(Math.abs(toward.z+1)<1e-6&&Math.abs(toward.x)<1e-6,"Face to face, a step forward walks the target forward, toward the caster");
        var side=NaraClanJutsuManager.mirroredStep(new Vec3(-1,0,0),0,180); // caster steps to their right (west)
        h.assertTrue(Math.abs(side.x-1)<1e-6&&Math.abs(side.z)<1e-6,"A step to the caster's right is a step to the target's own right");
        var level=h.getLevel();
        var zombie=EntityType.ZOMBIE.create(level);
        h.assertTrue(EntityChakra.max(zombie)==100&&EntityChakra.get(zombie)==100,"A zombie's 10 hearts hold 100 Chakra, full at first");
        h.assertTrue(EntityChakra.drain(zombie,30)==30&&EntityChakra.get(zombie)==70&&EntityChakra.drain(zombie,500)==70&&EntityChakra.get(zombie)==0,
                "Mob Chakra drains and never goes below zero");
        var caster=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"Shikamaru"));
        PlayerSkillData.drainChakra(caster,Integer.MAX_VALUE);
        h.assertTrue(NaraClanJutsuManager.chakraRatio(caster,zombie)==0.125,"Below one eighth counts as one eighth");
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="nara_clan")
    public static void shadowsCastAndLetGo(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"NaraShikamaru"));
        p.moveTo(h.absoluteVec(new Vec3(2,2,2)));
        h.assertTrue(!NaraClanJutsuManager.cast(p,JutsuType.NARA_KAGE_NUI),"No needles without an enemy in reach");
        h.assertTrue(!NaraClanJutsuManager.release(p),"Nothing to let go of");
        h.assertTrue(NaraClanJutsuManager.cast(p,JutsuType.NARA_KAGE_MANE),"Shadow Imitation needs no target: it is steered");
        h.assertTrue(NaraClanJutsuManager.recast(p,JutsuType.NARA_KAGE_MANE),"Casting again lets go, for free");
        h.assertTrue(!NaraClanJutsuManager.release(p),"A shadow already drawing back has nothing left to let go of");
        h.assertTrue(!NaraClanJutsuManager.cast(p,JutsuType.NARA_KAGE_KUBI_SHIBARI)&&!NaraClanJutsuManager.strangling(p.getUUID()),
                "Neck Binding will not switch on with nobody held, so it cannot lie in wait for a later catch");
        h.assertTrue(!NaraClanJutsuManager.recast(p,JutsuType.NARA_SHADOW_REALM),"No circle out: the first cast goes through seals and cost");
        h.assertTrue(NaraClanJutsuManager.cast(p,JutsuType.NARA_SHADOW_REALM),"The circle spreads");
        p.setShiftKeyDown(true);
        h.assertTrue(NaraClanJutsuManager.recast(p,JutsuType.NARA_SHADOW_REALM),"Shift widens it for free");
        p.setShiftKeyDown(false);
        h.assertTrue(NaraClanJutsuManager.recast(p,JutsuType.NARA_SHADOW_REALM),"A plain press lets go");
        h.assertTrue(!NaraClanJutsuManager.recast(p,JutsuType.NARA_SHADOW_REALM),"A circle drawing back is not widened again");
        NaraClanJutsuManager.tickLevel(h.getLevel());
        NaraClanJutsuManager.clearPlayer(p);
        h.succeed();
    }
}
