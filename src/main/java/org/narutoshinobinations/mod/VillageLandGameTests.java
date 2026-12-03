package org.narutoshinobinations.mod;

import java.util.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VillageLandGameTests {
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void standardVillageColorsAndAuthority(GameTestHelper h) {
        var level=h.getLevel().getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        var data=new VillageLandData();
        int[] defaults={0xE53935,0xE0B53B,0x55C9EA,0xF1D04B,0x9B6A4A};
        int index=0;
        for(var village:ShinobiVillage.values()) {
            var kage=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"ColorKage"));
            var successor=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"ColorNew"));
            try {
                PlayerNinjaProgressData.setVillage(kage,village);
                PlayerNinjaProgressData.setVillage(successor,village);
                h.assertTrue(data.setColor(kage,0x123456).equals("permission"),"Ordinary member cannot recolor");
                PlayerNinjaProgressData.addMissionPoints(kage,100000000);
                h.assertTrue(DiplomacyVillageRef.forPlayer(kage).isActiveKage(kage),"Test player is current kage");
                h.assertTrue(data.color(village.key())==defaults[index++],"Standard village retains legacy default");
                if(village==ShinobiVillage.LEAF) {
                    kage.getInventory().setItem(0,new ItemStack(ModItems.RYO.get(),32));
                    h.assertTrue(data.buy(kage,Set.of(chunk(46,-90))).equals("ok"),"First standard purchase succeeds");
                    h.assertTrue(data.color("leaf")==0xE53935,"First purchase must not replace red with green");
                }
                h.assertTrue(data.setColor(kage,0x123456).equals("ok"),"All five active kages can recolor");
                var restored=VillageLandData.load(data.save(new net.minecraft.nbt.CompoundTag()));
                h.assertTrue(restored.color(village.key())==0x123456,"HEX survives save/load");
                PlayerNinjaProgressData.addMissionPoints(successor,100000001);
                h.assertTrue(data.setColor(kage,0xABCDEF).equals("permission"),"Former kage cannot recolor");
                h.assertTrue(data.setColor(successor,0xABCDEF).equals("ok"),"New kage controls own color");
            } finally {
                PlayerNinjaProgressData.clearVillage(kage);
                PlayerNinjaProgressData.clearVillage(successor);
            }
        }
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void colorCommandOutsideShinobiAndInvalidArguments(GameTestHelper h) throws Exception {
        var p=founder(h,AffiliationWorldData.GroupKind.VILLAGE);
        var organization=founder(h,AffiliationWorldData.GroupKind.ORGANIZATION);
        try {
            var outside=new FakePlayer(h.getLevel().getServer().overworld(),p.getGameProfile());
            PlayerNinjaProgressData.setCustomGroup(outside,PlayerNinjaProgressData.customGroup(p));
            var dispatcher=h.getLevel().getServer().getCommands().getDispatcher();
            var source=outside.createCommandSourceStack();
            String key=DiplomacyVillageRef.forPlayer(p).key();
            var data=VillageLandData.get(p.serverLevel());
            h.assertTrue(dispatcher.execute("naruto_shinobi_nations village color &a",source)==1 && data.color(key)==0x55FF55,
                    "Unquoted ampersand command works outside Shinobi World");
            h.assertTrue(dispatcher.execute("naruto_shinobi_nations village color #12aB34",source)==1 && data.color(key)==0x12AB34,
                    "Unquoted HEX command shares server save");
            for(String suffix:new String[]{"", " &g", " #bad", " &a leaf", " #123456 extra"})
                h.assertTrue(dispatcher.execute("naruto_shinobi_nations village color"+suffix,source)==0 && data.color(key)==0x12AB34,
                        "Invalid or target argument cannot mutate color");
            var restored=VillageLandData.load(data.save(new net.minecraft.nbt.CompoundTag()));
            h.assertTrue(restored.color(key)==0x12AB34,"Command color persists");
            h.assertTrue(dispatcher.execute("naruto_shinobi_nations village color &c",organization.createCommandSourceStack().withPermission(4))==0,
                    "OP organization leader has no village color authority");
            var stranger=new FakePlayer(h.getLevel().getServer().overworld(),new GameProfile(UUID.randomUUID(),"ColorGuest"));
            h.assertTrue(dispatcher.execute("naruto_shinobi_nations village color &c",stranger.createCommandSourceStack().withPermission(4))==0,
                    "OP alone cannot recolor villages");
            var member=new FakePlayer(h.getLevel().getServer().overworld(),new GameProfile(UUID.randomUUID(),"ColorMember"));
            PlayerNinjaProgressData.setCustomGroup(member,PlayerNinjaProgressData.customGroup(p));
            h.assertTrue(data.setColor(member,0x555555).equals("permission") && data.color(key)==0x12AB34,
                    "Custom village member cannot submit forged palette change");
            h.assertTrue(data.setColor(outside,-1).equals("selection") && data.setColor(outside,0x1000000).equals("selection"),
                    "Palette RGB range checked on server");
        } finally {cleanup(p);cleanup(organization);}
        h.succeed();
    }
    private static long chunk(int x,int z) {return VillageLandRules.pack(x,z);}
    private static FakePlayer founder(GameTestHelper h,AffiliationWorldData.GroupKind kind) {
        var level=h.getLevel().getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        if(level==null) throw new AssertionError("Shinobi dimension missing");
        var p=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"LandTest"));
        var group=AffiliationWorldData.get(level).createGroup(p.getUUID(),"LandTest","Test "+p.getUUID(),kind);
        PlayerNinjaProgressData.setCustomGroup(p,group.id());return p;
    }
    private static void cleanup(FakePlayer p) {
        UUID id=PlayerNinjaProgressData.customGroup(p);
        VillageLandData.get(p.serverLevel()).remove(DiplomacyVillageRef.customKey(id));
        AffiliationWorldData.get(p.serverLevel()).removeGroup(id);
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void paymentConnectionAndRelease(GameTestHelper h) {
        var p=founder(h,AffiliationWorldData.GroupKind.VILLAGE);
        try {
            var data=VillageLandData.get(p.serverLevel());String key=DiplomacyVillageRef.forPlayer(p).key();
            p.getInventory().setItem(0,new ItemStack(ModItems.RYO.get(),64));
            p.getInventory().setItem(1,new ItemStack(ModItems.RYO.get(),64));
            long a=chunk(-90,-180),b=chunk(-89,-180),c=chunk(-88,-180);
            h.assertTrue(data.buy(p,Set.of(a)).equals("ok"),"Paid custom center");
            h.assertTrue(p.getInventory().countItem(ModItems.RYO.get())==96,"Exactly 32 ryo consumed");
            h.assertTrue(data.buy(p,Set.of(b,c)).equals("ok"),"Connected batch purchase");
            h.assertTrue(p.getInventory().countItem(ModItems.RYO.get())==32,"32 ryo per chunk");
            h.assertTrue(data.release(p,Set.of(b)).equals("disconnected"),"Cannot cut connecting bridge");
            h.assertTrue(data.release(p,Set.of(a)).equals("base_locked"),"Custom center cannot be released");
            h.assertTrue(data.release(p,Set.of(c)).equals("ok") && p.getInventory().countItem(ModItems.RYO.get())==32,"Release has no refund");
            h.assertTrue(data.buy(p,Set.of(chunk(-88,-179))).equals("disconnected"),"Corner-only connection rejected");
            h.assertTrue(data.buy(p,Set.of(c,chunk(-87,-180))).equals("funds"),"Insufficient funds reject whole batch");
            h.assertTrue(data.count(key)==2 && p.getInventory().countItem(ModItems.RYO.get())==32,"Failed buy cannot mutate land or money");
            h.assertTrue(data.setColor(p,VillageLandData.COLORS[3]).equals("ok"),"Founder can change color");
            h.assertTrue(data.setColor(p,0x1000000).equals("selection"),"Non-RGB colors rejected");
            var saved=data.save(new net.minecraft.nbt.CompoundTag());var restored=VillageLandData.load(saved);
            h.assertTrue(restored.all(key).equals(data.all(key)) && restored.color(key)==VillageLandData.COLORS[3],"Save/load preserves land and color");
            h.assertTrue(restored.validateRelease(key,Set.of(a)).equals("base_locked"),"Center survives restart");
            h.assertTrue(new VillageLandData().count(key)==0,"Separate save cannot inherit custom claims");
            h.assertTrue(data.validatePurchase("leaf",Set.of(VillageLandData.base("sand").iterator().next())).equals("occupied"),"Other villages reserved");
            h.assertTrue(VillageLandData.base("leaf").size()==832,"Konoha baseline is 832 chunks");
            Set<Long> exactLimit=new HashSet<>();
            for(int x=46;x<=77;x++) for(int z=-90;z<=-65;z++) exactLimit.add(chunk(x,z));
            h.assertTrue(data.validatePurchase("leaf",exactLimit).equals("ok"),"Exactly 1664 total chunks is allowed");
            Set<Long> tooMany=new HashSet<>();for(int i=0;i<833;i++) tooMany.add(chunk(i,-180));
            h.assertTrue(data.validatePurchase("leaf",tooMany).equals("limit"),"Fixed total cap includes base land");
            var other=founder(h,AffiliationWorldData.GroupKind.VILLAGE);
            try {h.assertTrue(data.buy(other,Set.of(a)).equals("occupied"),"A chunk cannot have two owners");}
            finally {cleanup(other);}
            data.remove(key);h.assertTrue(data.owner(a)==null,"Deleted village releases purchased land");
        } finally {cleanup(p);}
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void authorityAndProtection(GameTestHelper h) {
        var organization=founder(h,AffiliationWorldData.GroupKind.ORGANIZATION);
        var owner=founder(h,AffiliationWorldData.GroupKind.VILLAGE);
        try {
            var data=VillageLandData.get(owner.serverLevel());
            organization.getInventory().setItem(0,new ItemStack(ModItems.RYO.get(),64));
            h.assertTrue(data.buy(organization,Set.of(chunk(-80,-180))).equals("permission"),"Organizations cannot buy land");
            var member=new FakePlayer(owner.serverLevel(),new GameProfile(UUID.randomUUID(),"LandMember"));
            PlayerNinjaProgressData.setCustomGroup(member,PlayerNinjaProgressData.customGroup(owner));
            h.assertTrue(data.buy(member,Set.of(chunk(-80,-180))).equals("permission"),"A member cannot spoof the founder");
            owner.getInventory().setItem(0,new ItemStack(ModItems.RYO.get(),64));
            h.assertTrue(data.buy(owner,Set.of(chunk(-80,-180))).equals("ok"),"Authorized land purchase");
            h.assertTrue(data.ownerAt(new net.minecraft.core.BlockPos(-1280,70,-2880))!=null,"Block query sees the claimed chunk");
        } finally {cleanup(owner);cleanup(organization);}
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40)
    public static void goldRyoRecipe(GameTestHelper h) {
        var crafter=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"RyoCrafter"));
        var grid=new TransientCraftingContainer(crafter.inventoryMenu,3,3);
        for(int slot:new int[]{1,3,5,7}) grid.setItem(slot,new ItemStack(Items.GOLD_INGOT));
        var match=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel());
        h.assertTrue(match.isPresent(),"Cross gold recipe exists");
        var result=match.get().assemble(grid,h.getLevel().registryAccess());
        h.assertTrue(result.is(ModItems.RYO.get()) && result.getCount()==4,"Four gold ingots make four ryo (26 Nov: was sixteen)");
        grid.setItem(4,new ItemStack(Items.GOLD_INGOT));
        h.assertTrue(h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).isEmpty(),"Filled center must not match");
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void standardKageAndTerrainGuard(GameTestHelper h) throws Exception {
        var level=h.getLevel().getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        // Isolate governance without changing production APIs or leaking fake candidates across runs.
        var governance=VillageGovernanceData.get(level);
        var field=VillageGovernanceData.class.getDeclaredField("candidates");field.setAccessible(true);
        @SuppressWarnings("unchecked") var candidates=(Map<UUID,Object>)field.get(governance);
        var savedCandidates=new HashMap<>(candidates);candidates.clear();
        var old=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"OldKage"));
        var current=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"NewKage"));
        PlayerNinjaProgressData.setVillage(old,ShinobiVillage.LEAF);
        PlayerNinjaProgressData.setVillage(current,ShinobiVillage.LEAF);
        PlayerNinjaProgressData.addMissionPoints(old,NinjaRank.KAGE.requiredMissionPoints());
        PlayerNinjaProgressData.addMissionPoints(current,NinjaRank.KAGE.requiredMissionPoints()+100);
        var data=VillageLandData.get(level);long extension=chunk(46,-80);
        old.getInventory().setItem(0,new ItemStack(ModItems.RYO.get(),32));
        current.getInventory().setItem(0,new ItemStack(ModItems.RYO.get(),32));
        var settings=ShinobiWorldSettingsData.get(level);
        boolean villages=settings.villageTerrainProtection(),map=settings.mapTerrainProtection();
        try {
            h.assertTrue(data.buy(old,Set.of(extension)).equals("permission"),"Former Kage has no purchase authority");
            h.assertTrue(data.buy(current,Set.of(extension)).equals("ok"),"Current Kage may extend the starting village");
            if(!settings.villageTerrainProtection()) settings.toggleVillageTerrainProtection();
            if(settings.mapTerrainProtection()) settings.toggleMapTerrainProtection();
            var pos=new net.minecraft.core.BlockPos(46*16,70,-80*16);
            h.assertTrue(ShinobiTerrainProtection.protects(level,pos),"Village protection follows purchased territory");
            var outsider=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"BorderVisitor"));
            outsider.setPos(755,70,-1280);VillageBoundaryManager.tick(outsider);
            h.assertTrue(PlayerNinjaProgressData.borderWarningTime(outsider,ShinobiVillage.LEAF)!=Long.MIN_VALUE,
                    "Approach warning follows the purchased boundary");
            h.assertTrue(data.release(current,Set.of(extension)).equals("ok"),"Standard village extension can be released");
            h.assertTrue(!ShinobiTerrainProtection.protects(level,pos),"Released extension loses village protection");
            h.assertTrue(data.release(current,Set.of(chunk(29,-77))).equals("base_locked"),"Starting Konoha cannot be released");
        } finally {
            data.remove("leaf");
            if(settings.villageTerrainProtection()!=villages) settings.toggleVillageTerrainProtection();
            if(settings.mapTerrainProtection()!=map) settings.toggleMapTerrainProtection();
            PlayerNinjaProgressData.clearVillage(old);PlayerNinjaProgressData.clearVillage(current);
            candidates.clear();candidates.putAll(savedCandidates);governance.setDirty();
        }
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40)
    public static void landPacketBounds(GameTestHelper h) {
        var buffer=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            var original=new ServerboundVillageLandPacket(1,List.of(chunk(-90,-180)),0);
            ServerboundVillageLandPacket.encode(original,buffer);
            h.assertTrue(ServerboundVillageLandPacket.decode(buffer).equals(original),"Land request round trip");
            buffer.clear();buffer.writeVarInt(1);buffer.writeVarInt(1665);
            boolean rejected=false;
            try {ServerboundVillageLandPacket.decode(buffer);} catch(IllegalArgumentException e) {rejected=true;}
            h.assertTrue(rejected,"Oversized hostile requests rejected before allocation");
        } finally {buffer.release();}
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void mixedSelectionsAndIdempotence(GameTestHelper h) {
        var p=founder(h,AffiliationWorldData.GroupKind.VILLAGE);
        var other=founder(h,AffiliationWorldData.GroupKind.VILLAGE);
        try {
            var data=VillageLandData.get(p.serverLevel());
            long a=chunk(-70,-180),b=chunk(-69,-180),c=chunk(-68,-180),foreign=chunk(-65,-180);
            p.getInventory().setItem(0,new ItemStack(ModItems.RYO.get(),64));
            h.assertTrue(data.buy(p,Set.of(a)).equals("ok"),"Create mixed selection center");
            h.assertTrue(data.buy(p,Set.of(a,b)).equals("ok"),"Existing own land is skipped in a mixed purchase");
            h.assertTrue(p.getInventory().countItem(ModItems.RYO.get())==0,"Mixed purchase charges only one new chunk");
            h.assertTrue(data.buy(p,Set.of(a,b)).equals("already_owned"),"Repeated request is harmless");
            other.getInventory().setItem(0,new ItemStack(ModItems.RYO.get(),32));
            data.buy(other,Set.of(foreign));
            p.getInventory().setItem(0,new ItemStack(ModItems.RYO.get(),64));
            h.assertTrue(data.buy(p,Set.of(c,foreign)).equals("occupied"),"Foreign land rejects the whole purchase");
            h.assertTrue(data.owner(c)==null && p.getInventory().countItem(ModItems.RYO.get())==64,"Rejected mixed purchase cannot charge or mutate");
            h.assertTrue(data.release(p,Set.of(b,c,foreign)).equals("ok"),"Release ignores unowned and foreign land");
            h.assertTrue(data.owner(b)==null && data.owner(foreign)!=null,"Release changes only own extension");
            h.assertTrue(data.release(p,Set.of(c)).equals("nothing_owned"),"Empty land removal is a no-op");
            h.assertTrue(data.release(p,Set.of(a,c)).equals("base_locked"),"Center still blocks entire release");
        } finally {cleanup(p);cleanup(other);}
        h.succeed();
    }
}
