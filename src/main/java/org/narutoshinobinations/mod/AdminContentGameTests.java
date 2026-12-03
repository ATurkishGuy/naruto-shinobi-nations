package org.narutoshinobinations.mod;

import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AdminContentGameTests {
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void suspendedClanRetainsOwnershipButBlocksBenefits(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"ClanPolicy"));
        PlayerShinobiData.setClan(p,ShinobiClan.NAMIKAZE);
        var storage=AdminContentPolicy.get(h.getLevel());
        var old=storage.save(new CompoundTag());
        try {
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",fixture("clan","namikaze","suspend",null));
            h.assertTrue(!PlayerShinobiData.hasClan(p,ShinobiClan.NAMIKAZE),"Suspended clan must not grant benefits");
            h.assertTrue(PlayerShinobiData.getOwnedClans(p).contains(ShinobiClan.NAMIKAZE),"Suspension must retain ownership");
            h.assertTrue(!PlayerShinobiData.addClan(p,ShinobiClan.NAMIKAZE),"Disabled clan cannot be reacquired");
        } finally { h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",AdminContentPolicy.load(old)); }
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void suspendedJutsuCannotBeUnlockedEvenByItem(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"JutsuPolicy"));
        var old=AdminContentPolicy.get(h.getLevel()).save(new CompoundTag());
        try {
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",fixture("jutsu","kage_bunshin_level_1","suspend",null));
            // Use the actual key to cover naming changes independently from the fixture's literal.
            var j=JutsuType.KAGE_BUNSHIN_LEVEL_1;
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",fixture("jutsu",j.key(),"suspend",null));
            h.assertTrue(!PlayerJutsuUnlockData.unlock(p,j),"Direct item/command unlock must respect disabled jutsu");
        } finally { h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",AdminContentPolicy.load(old)); }
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void preserveGrantsOnlySnapshotOwner(GameTestHelper h) {
        var owner=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"OldOwner"));
        var newer=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"NewOwner"));
        var policy=fixture("clan","uchiha","preserve",owner.getUUID());
        h.assertTrue(policy.canUse(owner,"clan","uchiha"),"Existing owner retains use");
        h.assertTrue(!policy.canUse(newer,"clan","uchiha"),"New or injected ownership must not bypass policy");
        h.assertTrue(!policy.canAcquire("clan","uchiha"),"Preservation does not reopen acquisition");
        var loaded=AdminContentPolicy.load(policy.save(new CompoundTag()));
        h.assertTrue(loaded.canUse(owner,"clan","uchiha") && !loaded.canUse(newer,"clan","uchiha"),"Owner snapshot must survive save/load");
        h.succeed();
    }
    private static AdminContentPolicy fixture(String category,String key,String mode,UUID owner) {
        CompoundTag tag=new CompoundTag(),rules=new CompoundTag(),rule=new CompoundTag(),owners=new CompoundTag();
        if (owner!=null) owners.putBoolean(owner.toString(),true);
        rule.putString("mode",mode); rule.put("owners",owners); rules.put(category+"/"+key,rule); tag.put("rules",rules);
        return AdminContentPolicy.load(tag);
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void paidJutsuRefundsOnceButFreeJutsuDoesNot(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"RefundTest"));
        var old=AdminContentPolicy.get(h.getLevel()).save(new CompoundTag());
        var j=JutsuType.KAGE_BUNSHIN_LEVEL_1;
        try {
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",new AdminContentPolicy());
            PlayerShinobiData.setJutsuPoints(p,100);
            h.assertTrue(PlayerJutsuUnlockData.unlockForCost(p,j),"Paid unlock fixture must succeed");
            h.assertTrue(PlayerShinobiData.getJutsuPoints(p)==60,"Actual purchase costs 40 JP");
            var policy=fixture("jutsu",j.key(),"remove",p.getUUID());
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",policy);
            policy.applyPending(p); policy.applyPending(p);
            h.assertTrue(PlayerShinobiData.getJutsuPoints(p)==100,"Removal returns actual payment once only");
            h.assertTrue(!PlayerJutsuUnlockData.hasUnlockedKey(p,j.key()),"Removal must clear stored unlock");
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",new AdminContentPolicy());
            PlayerJutsuUnlockData.unlock(p,j);
            policy=fixture("jutsu",j.key(),"remove",p.getUUID());
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",policy);
            policy.applyPending(p);
            h.assertTrue(PlayerShinobiData.getJutsuPoints(p)==100,"Free unlock must not mint a refund");
        } finally { h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",AdminContentPolicy.load(old)); }
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void disabledMobBlocksFreshSpawnAndKeepsExisting(GameTestHelper h) {
        var old=AdminContentPolicy.get(h.getLevel()).save(new CompoundTag());
        try {
            var policy=fixture("mob","minecraft:cow","preserve",null);
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",policy);
            var cow=net.minecraft.world.entity.EntityType.COW.create(h.getLevel());
            h.assertTrue(cow!=null && !h.getLevel().addFreshEntity(cow),"Disabled type cannot spawn through entity insertion");
            h.assertTrue(policy.allowEntity(net.minecraft.world.entity.EntityType.COW.create(h.getLevel()),true),"Existing saved mob survives preservation");
            var removed=fixture("mob","minecraft:cow","remove",null);
            h.assertTrue(!removed.allowEntity(net.minecraft.world.entity.EntityType.COW.create(h.getLevel()),true),"Remove policy also rejects saved mobs");
        } finally { h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",AdminContentPolicy.load(old)); }
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void removingOneClanKeepsOthersAndGrantsSingleToken(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"MultiClan"));
        PlayerShinobiData.setClan(p,ShinobiClan.UCHIHA); PlayerShinobiData.addClan(p,ShinobiClan.NAMIKAZE);
        var policy=fixture("clan","namikaze","remove",p.getUUID());
        policy.applyPending(p); policy.applyPending(p);
        h.assertTrue(PlayerShinobiData.getOwnedClans(p).equals(java.util.List.of(ShinobiClan.UCHIHA)),"Only selected clan is removed");
        int count=0;
        for (var stack:p.getInventory().items) if (stack.is(ModItems.ADMIN_CLAN_REPLACEMENT.get())) count+=stack.getCount();
        h.assertTrue(count==1,"Exactly one compensation item even when pending action repeats");
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void unauthorizedChangeCannotMutateWorld(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"NotAnOp"));
        var policy=new AdminContentPolicy();
        h.assertTrue(!policy.change(p,"clan","namikaze","suspend",0),"Normal member cannot change settings");
        h.assertTrue(policy.canAcquire("clan","namikaze") && policy.revision()==0,"Rejected request has no side effects");
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void offlineOwnerAndRemovalSurviveReopening(GameTestHelper h) throws java.io.IOException {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"OfflineOwner"));
        var op=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"TestOperator")) {
            @Override public boolean hasPermissions(int level) { return level<=2; }
        };
        PlayerShinobiData.setClan(p,ShinobiClan.NAMIKAZE);
        var directory=h.getLevel().getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.PLAYER_DATA_DIR);
        java.nio.file.Files.createDirectories(directory);
        var file=directory.resolve(p.getStringUUID()+".dat");
        CompoundTag saved=new CompoundTag(); saved.put("ForgeData",p.getPersistentData().copy());
        NbtIo.writeCompressed(saved,file.toFile());
        var old=AdminContentPolicy.get(h.getLevel()).save(new CompoundTag());
        try {
            var policy=new AdminContentPolicy();
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",policy);
            h.assertTrue(policy.change(op,"clan","namikaze","preserve",0),"Operator changes policy");
            h.assertTrue(policy.canUse(p,"clan","namikaze"),"Offline disk owner is grandfathered");
            h.assertTrue(!policy.change(op,"clan","namikaze","remove",0),"Stale policy request must fail");
            h.assertTrue(policy.mode("clan","namikaze").equals("preserve"),"Stale removal has no effect");
            h.assertTrue(policy.change(op,"clan","namikaze","remove",1),"Current revision can remove");
            h.assertTrue(policy.change(op,"clan","namikaze","enabled",2),"Reopening is permitted");
            policy=AdminContentPolicy.load(policy.save(new CompoundTag()));
            policy.applyPending(p); policy.applyPending(p);
            h.assertTrue(!PlayerShinobiData.getOwnedClans(p).contains(ShinobiClan.NAMIKAZE),"Offline removal survives reopen and save/load");
            int count=0;
            for(var stack:p.getInventory().items) if(stack.is(ModItems.ADMIN_CLAN_REPLACEMENT.get())) count+=stack.getCount();
            h.assertTrue(count==1,"Offline action compensates only once");
        } finally {
            java.nio.file.Files.deleteIfExists(file);
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",AdminContentPolicy.load(old));
        }
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void suspensionDoesNotDestroyTrainedSpeed(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"RetainSpeed"));
        PlayerShinobiData.setClan(p,ShinobiClan.NAMIKAZE); PlayerSkillData.setLevel(p,SkillType.SPEED,1000);
        var old=AdminContentPolicy.get(h.getLevel()).save(new CompoundTag());
        try {
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",fixture("clan","namikaze","suspend",null));
            h.assertTrue(PlayerSkillData.get(p,SkillType.SPEED)==300,"Suspension removes clan-specific effective cap");
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",new AdminContentPolicy());
            h.assertTrue(PlayerSkillData.get(p,SkillType.SPEED)==1000,"Reopening restores actual trained points");
        } finally { h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",AdminContentPolicy.load(old)); }
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void suspendedSkillAdjustmentPreservesHiddenTraining(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"AdjustSpeed"));
        PlayerShinobiData.setClan(p,ShinobiClan.NAMIKAZE); PlayerSkillData.setLevel(p,SkillType.SPEED,1000);
        var old=AdminContentPolicy.get(h.getLevel()).save(new CompoundTag());
        try {
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",fixture("clan","namikaze","suspend",null));
            PlayerSkillData.change(p,SkillType.SPEED,-1);
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",new AdminContentPolicy());
            h.assertTrue(PlayerSkillData.get(p,SkillType.SPEED)==999,"One decrease must remove one trained point, not hidden clan levels");
        } finally { h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",AdminContentPolicy.load(old)); }
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void disabledIzanagiCannotPreventDeath(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"NoIzanagi"));
        var old=AdminContentPolicy.get(h.getLevel()).save(new CompoundTag());
        try {
            h.assertTrue(IzanagiManager.toggle(p),"Izanagi starts in enabled world");
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",fixture("jutsu",JutsuType.UCHIHA_IZANAGI.key(),"suspend",null));
            var event=new net.minecraftforge.event.entity.living.LivingDeathEvent(p,p.damageSources().magic());
            h.assertTrue(!IzanagiManager.preventDeath(p,event) && !event.isCanceled(),"Disabled active Izanagi cannot cancel death");
        } finally { h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",AdminContentPolicy.load(old)); }
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void suspendedLeeCannotKeepOpenGates(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"NoGates"));
        PlayerShinobiData.setClan(p,ShinobiClan.LEE); PlayerJutsuUnlockData.unlock(p,JutsuType.LEE_EIGHT_GATES);
        h.assertTrue(LegacySkillJutsuManager.changeGate(p,1,false),"Gate opens before suspension");
        var old=AdminContentPolicy.get(h.getLevel()).save(new CompoundTag());
        try {
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",fixture("clan","lee","suspend",null));
            LegacySkillJutsuManager.tick(p);
            h.assertTrue(LegacySkillJutsuManager.gateStage(p)==0,"Suspended clan's ongoing gate bonuses must stop");
        } finally { h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",AdminContentPolicy.load(old)); }
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void susanooStageOwnershipObeysSuspensionAndRefund(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"SusanooCost"));
        var old=AdminContentPolicy.get(h.getLevel()).save(new CompoundTag());
        try {
            PlayerShinobiData.setJutsuPoints(p,1000);
            h.assertTrue(PlayerJutsuUnlockData.unlockNextSusanooStage(p),"First stage purchase succeeds");
            h.assertTrue(PlayerShinobiData.getJutsuPoints(p)==100,"First stage costs 900 JP");
            var j=JutsuType.UCHIHA_SUSANOO;
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",fixture("jutsu",j.key(),"suspend",p.getUUID()));
            h.assertTrue(PlayerJutsuUnlockData.getUnlockedSusanooStage(p)==0,"Suspended aggregate ability cannot expose stage unlocks");
            var policy=fixture("jutsu",j.key(),"remove",p.getUUID());
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",policy);
            policy.applyPending(p); policy.applyPending(p);
            h.assertTrue(PlayerShinobiData.getJutsuPoints(p)==1000,"Actual stage payments refunded once when aggregate jutsu removed");
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",new AdminContentPolicy());
            h.assertTrue(PlayerJutsuUnlockData.getUnlockedSusanooStage(p)==0,"Removal clears stage ownership even after reopening");
        } finally { h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",AdminContentPolicy.load(old)); }
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void advancedEyeCannotReactivateAfterClanSuspension(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"NoAdvancedEye"));
        PlayerShinobiData.setClan(p,ShinobiClan.UCHIHA);
        PlayerShinobiData.addKekkeiGenkai(p,KekkeiGenkai.MANGEKYOU_SHARINGAN);
        PlayerSkillData.setLevel(p,SkillType.DOJUTSU,2000);
        PlayerSkillData.setLevel(p,SkillType.NINJUTSU,2000); PlayerSkillData.restoreChakra(p,5000);
        var old=AdminContentPolicy.get(h.getLevel()).save(new CompoundTag());
        try {
            ClanJutsuManager.handleEyeKey(p,false);
            h.assertTrue(ClanJutsuManager.isMangekyouActive(p),"Advanced eye can activate before suspension");
            ClanJutsuManager.clearTransientState(p);
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",fixture("clan","uchiha","suspend",null));
            ClanJutsuManager.handleEyeKey(p,false);
            h.assertTrue(!ClanJutsuManager.isMangekyouActive(p),"Eye key cannot reactivate suspended clan powers");
        } finally {
            ClanJutsuManager.clearTransientState(p);
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_admin_content",AdminContentPolicy.load(old));
        }
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void removingWildBijuuFreesItsUniqueWorldRecord(GameTestHelper h) {
        var level=h.getLevel();
        var store=level.getServer().overworld().getDataStorage();
        var originalPolicy=AdminContentPolicy.get(level);
        var originalBijuu=BijuuWorldData.get(level);
        var policy=new AdminContentPolicy();
        var index=new BijuuWorldData();
        var op=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"MobOperator")) {
            @Override public boolean hasPermissions(int rank) { return rank<=2; }
        };
        var beast=ModEntities.BIJUU.get().create(level);
        try {
            store.set("naruto_admin_content",policy);
            store.set("naruto_shinobi_nations_bijuu_world",index);
            beast.setBijuuType(BijuuType.SHUKAKU);
            beast.setPos(h.absolutePos(new net.minecraft.core.BlockPos(2,2,2)).getCenter());
            h.assertTrue(level.addFreshEntity(beast),"Fixture wild Bijuu must spawn");
            h.assertTrue(index.entry(beast.lineageId()).isPresent(),"Spawn registers unique lineage");
            h.assertTrue(policy.change(op,"mob","bijuu:shukaku","remove",0),"Operator removes wild variant");
            h.assertTrue(beast.isRemoved(),"Existing wild entity is removed");
            h.assertTrue(index.entry(beast.lineageId()).isEmpty(),"Removing entity must not leave a phantom unique holder blocking future spawns");
        } finally {
            if(beast!=null) beast.discard();
            store.set("naruto_admin_content",originalPolicy);
            store.set("naruto_shinobi_nations_bijuu_world",originalBijuu);
        }
        h.succeed();
    }
}
