package org.narutoshinobinations.mod;

import net.minecraft.gametest.framework.*;
import net.minecraftforge.gametest.*;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HandSealGameTests {
    private static net.minecraftforge.common.util.FakePlayer player(GameTestHelper h,String name){
        return new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),name));
    }
    private static net.minecraft.nbt.CompoundTag rule(String key,int ms){
        var t=new net.minecraft.nbt.CompoundTag();t.putString("key",key);var r=new net.minecraft.nbt.CompoundTag();r.putBoolean("enabled",true);
        var list=new net.minecraft.nbt.ListTag();var step=new net.minecraft.nbt.CompoundTag();step.putString("seal","ram");step.putInt("ms",ms);list.add(step);r.put("steps",list);t.put("rule",r);return t;
    }
    private static HandSealSettings settings(GameTestHelper h){
        var t=new net.minecraft.nbt.CompoundTag();t.putBoolean("enabled",true);var s=HandSealSettings.load(t);
        h.getLevel().getServer().overworld().getDataStorage().set(HandSealSettings.DATA_NAME,s);return s;
    }
    private static void preparePlayer(net.minecraft.server.level.ServerPlayer p){
        PlayerSkillData.grantLevels(p,SkillType.NINJUTSU,1000);PlayerJutsuUnlockData.unlock(p,JutsuType.KAGE_BUNSHIN_LEVEL_1);
        PlayerSkillData.restoreChakra(p,50000);PlayerJutsuData.assignSelectedSlot(p,JutsuType.KAGE_BUNSHIN_LEVEL_1);
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void personalChangesCannotOverrideOpStandard(GameTestHelper h){
        var p=player(h,"SealMember");var old=HandSealSettings.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());var s=settings(h);
        try{
            var patch=rule(JutsuType.KAGE_BUNSHIN_LEVEL_1.key(),0);
            h.assertTrue(!s.change(p,false,patch,s.revision()),"Player cannot bypass OP standard with forged settings");
            patch=new net.minecraft.nbt.CompoundTag();patch.putBoolean("enabled",false);
            h.assertTrue(!s.change(p,true,patch,s.revision()),"Non-OP cannot change system state");
            patch=new net.minecraft.nbt.CompoundTag();patch.putBoolean("narutoRun",false);
            h.assertTrue(s.change(p,false,patch,s.revision())&&!s.narutoRun(p.getUUID()),"Personal run toggle works independently");
            h.assertTrue(!s.change(p,false,patch,0),"Repeated stale edit is rejected");
        }finally{h.getLevel().getServer().overworld().getDataStorage().set(HandSealSettings.DATA_NAME,HandSealSettings.load(old));}
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void personalPreferencesPersistAndOpModeTakesPriority(GameTestHelper h){
        var p=player(h,"SealPrefs");var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("enabled",true);tag.putBoolean("personalAllowed",true);
        var s=HandSealSettings.load(tag);var patch=rule(JutsuType.KAGE_BUNSHIN_LEVEL_1.key(),51);
        h.assertTrue(s.change(p,false,patch,0),"Personal recipe accepted when permitted");
        h.assertTrue(s.rule(p.getUUID(),JutsuType.KAGE_BUNSHIN_LEVEL_1).ticks()==2,"51ms must round UP to two server steps");
        var saved=s.save(new net.minecraft.nbt.CompoundTag());saved.putBoolean("personalAllowed",false);s=HandSealSettings.load(saved);
        h.assertTrue(s.rule(p.getUUID(),JutsuType.KAGE_BUNSHIN_LEVEL_1).ticks()==3,"OP standard overrides personal51ms");
        saved=s.save(new net.minecraft.nbt.CompoundTag());saved.putBoolean("personalAllowed",true);s=HandSealSettings.load(saved);
        h.assertTrue(s.rule(p.getUUID(),JutsuType.KAGE_BUNSHIN_LEVEL_1).ticks()==2,"Stored personal recipe returns after permission reopened");
        patch=rule(JutsuType.KAGE_BUNSHIN_LEVEL_1.key(),-1);h.assertTrue(!s.change(p,false,patch,s.revision()),"Negative duration rejected atomically");
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void sameJutsuCancelsWithoutChargingOrCreatingClones(GameTestHelper h){
        var p=player(h,"SealCancel");var old=HandSealSettings.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());
        try{settings(h);preparePlayer(p);int chakra=PlayerSkillData.getChakra(p);
            h.assertTrue(PlayerJutsuData.castSelectedSlot(p)&&HandSealManager.pending(p)!=null,"First press prepares instead of casting");
            HandSealManager.release(p);p.setSprinting(true);p.setHealth(1);HandSealManager.tick(p);
            h.assertTrue(HandSealManager.pending(p)!=null,"Release, movement and damage must retain nonhold preparation");
            PlayerJutsuData.castSelectedSlot(p);
            h.assertTrue(HandSealManager.pending(p)==null,"Same jutsu press cancels");
            h.assertTrue(PlayerSkillData.getChakra(p)==chakra,"Cancellation spends no chakra");
        }finally{HandSealManager.logout(p);h.getLevel().getServer().overworld().getDataStorage().set(HandSealSettings.DATA_NAME,HandSealSettings.load(old));}
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void completionCastsOriginalJutsuOnceAndChargesOnce(GameTestHelper h){
        var p=player(h,"SealFinish");var old=HandSealSettings.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());settings(h);preparePlayer(p);
        int chakra=PlayerSkillData.getChakra(p);PlayerJutsuData.castSelectedSlot(p);
        h.assertTrue(HandSealManager.pending(p)!=null,"Preparation should exist");
        PlayerJutsuData.moveSelectedSlot(p,1);
        h.assertTrue(HandSealManager.pending(p)!=null,"Only moving to another slot keeps the preparation; it still casts its own jutsu");
        h.runAfterDelay(4,()->{
            try{HandSealManager.tick(p);int spent=chakra-PlayerSkillData.getChakra(p);
                h.assertTrue(spent>0,"Completed clone cast spends chakra");HandSealManager.tick(p);
                h.assertTrue(PlayerSkillData.getChakra(p)==chakra-spent,"Repeated tick cannot cast/charge twice");
                h.assertTrue(HandSealManager.pending(p)==null,"Preparation removed after completion");h.succeed();
            }finally{HandSealManager.logout(p);h.getLevel().getServer().overworld().getDataStorage().set(HandSealSettings.DATA_NAME,HandSealSettings.load(old));}
        });
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void malformedRecipeIsRejectedWithoutPartialGlobalChange(GameTestHelper h){
        var p=player(h,"SealMalformed");var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("enabled",true);tag.putBoolean("personalAllowed",true);
        var s=HandSealSettings.load(tag);var patch=rule(JutsuType.KAGE_BUNSHIN_LEVEL_1.key(),150);
        var wrong=new net.minecraft.nbt.ListTag();wrong.add(net.minecraft.nbt.StringTag.valueOf("not a step"));patch.getCompound("rule").put("steps",wrong);
        h.assertTrue(!s.change(p,false,patch,0),"Malformed step list must not silently become an immediate cast");
        h.assertTrue(s.revision()==0,"Rejected recipe must not advance revision or mutate settings");h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void explicitEyeRecipeIsRespectedByEyeKey(GameTestHelper h){
        var p=player(h,"SealEye");var old=HandSealSettings.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());
        try{
            PlayerShinobiData.setClan(p,ShinobiClan.UCHIHA);PlayerSkillData.grantLevels(p,SkillType.DOJUTSU,1000);
            PlayerJutsuUnlockData.unlock(p,JutsuType.UCHIHA_SHARINGAN);PlayerSkillData.restoreChakra(p,100000);
            var saved=new net.minecraft.nbt.CompoundTag();saved.putBoolean("enabled",true);var rules=new net.minecraft.nbt.CompoundTag();
            rules.put(JutsuType.UCHIHA_SHARINGAN.key(),rule(JutsuType.UCHIHA_SHARINGAN.key(),150).getCompound("rule"));saved.put("rules",rules);
            h.getLevel().getServer().overworld().getDataStorage().set(HandSealSettings.DATA_NAME,HandSealSettings.load(saved));
            int chakra=PlayerSkillData.getChakra(p);ClanJutsuManager.handleEyeKey(p,false);
            h.assertTrue(HandSealManager.pending(p)!=null,"Explicit OP eye recipe must run before activation/payment through eye key");
            h.assertTrue(PlayerSkillData.getChakra(p)==chakra,"Eye opening is not paid until seals finish");
        }finally{HandSealManager.logout(p);ClanJutsuManager.clearTransientState(p);h.getLevel().getServer().overworld().getDataStorage().set(HandSealSettings.DATA_NAME,HandSealSettings.load(old));}
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void independentBijuuControlsAreNotBlockedByPreparation(GameTestHelper h){
        var p=player(h,"SealBijuu");var old=HandSealSettings.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());
        try{settings(h);preparePlayer(p);PlayerJutsuData.castSelectedSlot(p);
            h.assertTrue(!HandSealManager.blockBarPress(p,PlayerJutsuData.BIJUU_STAGE_ACTION),"Independent transformation control is not a second seal jutsu");
            h.assertTrue(HandSealManager.pending(p)!=null,"Independent control does not cancel seals");
        }finally{HandSealManager.logout(p);h.getLevel().getServer().overworld().getDataStorage().set(HandSealSettings.DATA_NAME,HandSealSettings.load(old));}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void anotherSlotsJutsuReplacesPendingSeals(GameTestHelper h){
        var p=player(h,"SealSwitch");var old=HandSealSettings.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());
        try{settings(h);preparePlayer(p);PlayerJutsuData.castSelectedSlot(p);
            h.assertTrue(HandSealManager.pending(p)!=null,"Seals started");
            h.assertTrue(!HandSealManager.blockBarPress(p,JutsuType.RASENGAN.key()),"Another slot's jutsu is not blocked");
            h.assertTrue(HandSealManager.pending(p)==null,"Its cast replaces the half-made seals");
            PlayerJutsuData.castSelectedSlot(p);
            h.assertTrue(HandSealManager.blockBarPress(p,JutsuType.KAGE_BUNSHIN_LEVEL_1.key())&&HandSealManager.pending(p)==null,"The same jutsu still cancels");
        }finally{HandSealManager.logout(p);h.getLevel().getServer().overworld().getDataStorage().set(HandSealSettings.DATA_NAME,HandSealSettings.load(old));}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void releaseDuringSealsStopsExistingChannel(GameTestHelper h){
        var p=player(h,"SealChannel");var old=HandSealSettings.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());
        try{settings(h);preparePlayer(p);h.assertTrue(WoodReleaseManager.startNativity(p),"Existing channel fixture starts");
            PlayerJutsuData.castSelectedSlot(p);PlayerJutsuData.releaseCast(p);
            int chakra=PlayerSkillData.getChakra(p);h.assertTrue(WoodReleaseManager.startNativity(p),"Restart should succeed");
            h.assertTrue(chakra-PlayerSkillData.getChakra(p)==580,"Release must close old channel even while seals are pending; restart pays expanded opening cost");
        }finally{WoodReleaseManager.stopNativity(p);HandSealManager.logout(p);h.getLevel().getServer().overworld().getDataStorage().set(HandSealSettings.DATA_NAME,HandSealSettings.load(old));}h.succeed();
    }
    @GameTest(templateNamespace="forge", template="empty", timeoutTicks=100)
    public static void handSealSettingsDefaultDisabled(GameTestHelper h) throws Exception {
        Class<?> settings;
        try { settings=Class.forName("org.narutoshinobinations.mod.HandSealSettings"); }
        catch (ClassNotFoundException e) { h.fail("Hand seal server settings have not been implemented"); return; }
        Object instance=settings.getConstructor().newInstance();
        var saved=(net.minecraft.nbt.CompoundTag)settings.getMethod("save",net.minecraft.nbt.CompoundTag.class)
                .invoke(instance,new net.minecraft.nbt.CompoundTag());
        h.assertTrue(!saved.getBoolean("enabled"),"Hand seals must default OFF for existing worlds");
        h.succeed();
    }
}
