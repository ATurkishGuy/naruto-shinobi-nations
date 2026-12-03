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
public final class PermanentKageGameTests {
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=60,batch="permanent_kage")
    @SuppressWarnings("unchecked")
    public static void firstToReachKageKeepsTheOffice(GameTestHelper h) throws ReflectiveOperationException {
        var settings=ShinobiWorldSettingsData.get(h.getLevel());
        var governance=VillageGovernanceData.get(h.getLevel());
        // only this test's two members count: earlier tests' Kage candidates in the shared world made it fail
        var field=VillageGovernanceData.class.getDeclaredField("candidates");field.setAccessible(true);
        var candidates=(java.util.Map<UUID,Object>)field.get(governance);
        var savedCandidates=new java.util.HashMap<>(candidates);candidates.clear();
        boolean original=settings.permanentKage();
        if(original) settings.togglePermanentKage();
        var first=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"FirstKage"));
        var second=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"SecondKage"));
        PlayerNinjaProgressData.setVillage(first,ShinobiVillage.MIST);
        PlayerNinjaProgressData.setVillage(second,ShinobiVillage.MIST);
        h.runAtTickTime(1,()->PlayerNinjaProgressData.addMissionPoints(first,NinjaRank.KAGE.requiredMissionPoints()));
        h.runAtTickTime(10,()->PlayerNinjaProgressData.addMissionPoints(second,NinjaRank.KAGE.requiredMissionPoints()+2000));
        h.runAtTickTime(20,()->{
            try {
                h.assertTrue(second.getUUID().equals(governance.activePlayerKage(ShinobiVillage.MIST)),
                        "Normally the member with the most mission points is Kage (now: " + governance.activePlayerKage(ShinobiVillage.MIST) + ")");
                settings.togglePermanentKage();
                h.assertTrue(first.getUUID().equals(governance.activePlayerKage(ShinobiVillage.MIST)),
                        "With Permanent Kage on, the first to reach Kage holds it");
                PlayerNinjaProgressData.addMissionPoints(second,5000);
                h.assertTrue(first.getUUID().equals(governance.activePlayerKage(ShinobiVillage.MIST)),
                        "More points no longer take the office");
                h.assertTrue(governance.setPermanentKage(ShinobiVillage.MIST,second.getUUID())
                        &&second.getUUID().equals(governance.activePlayerKage(ShinobiVillage.MIST)),
                        "An operator can hand the office to another member");
                h.assertTrue(!governance.setPermanentKage(ShinobiVillage.SAND,first.getUUID()),
                        "Only a member of that village can be made its Kage");
                settings.togglePermanentKage();
                governance.clearPermanentKage();
                h.assertTrue(second.getUUID().equals(governance.activePlayerKage(ShinobiVillage.MIST)),
                        "Turned off, the most mission points rule again");
            } finally {
                if(settings.permanentKage()!=original) settings.togglePermanentKage();
                candidates.clear();candidates.putAll(savedCandidates);governance.setDirty();
            }
            h.succeed();
        });
    }
}
