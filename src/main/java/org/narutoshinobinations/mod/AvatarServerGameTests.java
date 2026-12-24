package org.narutoshinobinations.mod;

import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AvatarServerGameTests {
    private static FakePlayer player(GameTestHelper h,String name){
        // Forge FakePlayer hardcodes canHarmPlayer=false. Model a PvP-enabled player here;
        // production still calls its real server/team checks before accepting a target.
        return new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),name)){
            @Override public boolean canHarmPlayer(net.minecraft.world.entity.player.Player other){return true;}
        };
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_player_policy")
    public static void dragonGrapplesAnyEnemyCreature(GameTestHelper h){
        var owner=player(h,"WoodOwner");var target=player(h,"DragonTarget");
        h.assertTrue(WoodHumanDragonEntity.canGrapple(owner,target),"Enemy player can be coiled");
        h.assertTrue(!WoodHumanDragonEntity.canGrapple(owner,owner),"Owner never coils itself");
        var pig=EntityType.PIG.create(h.getLevel());var bijuu=ModEntities.BIJUU.get().create(h.getLevel());
        h.assertTrue(pig!=null&&WoodHumanDragonEntity.canGrapple(owner,pig),"Ordinary mobs included");
        h.assertTrue(bijuu!=null&&WoodHumanDragonEntity.canGrapple(owner,bijuu),"Bijuu NPC included");h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40)
    public static void impactSkipsStorageUnbreakableAndLiquids(GameTestHelper h){
        var level=h.getLevel();BlockPos pos=h.absolutePos(new BlockPos(1,2,1));
        level.setBlock(pos,Blocks.STONE.defaultBlockState(),3);h.assertTrue(AvatarImpactQueue.allowed(level,pos),"Stone may be damaged");
        level.setBlock(pos,Blocks.CHEST.defaultBlockState(),3);h.assertTrue(!AvatarImpactQueue.allowed(level,pos),"Storage must survive");
        level.setBlock(pos,Blocks.BEDROCK.defaultBlockState(),3);h.assertTrue(!AvatarImpactQueue.allowed(level,pos),"Unbreakable blocks survive");
        level.setBlock(pos,Blocks.WATER.defaultBlockState(),3);h.assertTrue(!AvatarImpactQueue.allowed(level,pos),"Liquids are not impact blocks");
        level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40)
    public static void unauthorizedControlCannotCreateAnAvatar(GameTestHelper h){
        var p=player(h,"ForgedPilot");AvatarCombatManager.acceptInput(p,new AvatarInput(1,1,0,0,true,true,true,true,100));
        h.assertTrue(!AvatarCombatManager.eligible(p),"Control packet cannot activate a form");
        h.assertTrue(!WoodHumanManager.cast(p),"Mokuton requirement is enforced before payment");h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40)
    public static void impactChecksCurrentTerrainSettings(GameTestHelper h){
        var level=h.getLevel().getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        h.assertTrue(level!=null,"Shinobi test dimension exists");
        var settings=ShinobiWorldSettingsData.get(level);boolean original=settings.mapTerrainProtection();
        BlockPos pos=new BlockPos(0,80,-16);
        try{
            if(!settings.mapTerrainProtection())settings.toggleMapTerrainProtection();
            h.assertTrue(!AvatarImpactQueue.allowed(level,pos),"Map protection is honored without loading a chunk");
        }finally{if(settings.mapTerrainProtection()!=original)settings.toggleMapTerrainProtection();}
        h.succeed();
    }
    @SuppressWarnings("unchecked")
    private static WoodHumanEntity pilotFixture(GameTestHelper h,FakePlayer p)throws Exception{
        p.setPos(h.absolutePos(new BlockPos(1,2,1)).getCenter());
        var e=ModEntities.WOOD_HUMAN.get().create(h.getLevel());e.setOwner(p);e.setPos(p.position());
        var field=WoodHumanManager.class.getDeclaredField("ACTIVE");field.setAccessible(true);
        ((java.util.Map<UUID,WoodHumanEntity>)field.get(null)).put(p.getUUID(),e);return e;
    }
    private static void cleanup(GameTestHelper h,FakePlayer p){
        WoodHumanManager.deactivate(p);AvatarCombatManager.clear(p.getUUID());p.discard();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_control")
    public static void repeatedAndMalformedInputsDoNotMovePilot(GameTestHelper h)throws Exception{
        var p=player(h,"InputPilot");var e=pilotFixture(h,p);
        try{
            AvatarCombatManager.acceptInput(p,new AvatarInput(0,0,45,0,false,false,false,false,10));
            h.assertTrue(e.getYRot()==45,"First validated intention applied");
            AvatarCombatManager.acceptInput(p,new AvatarInput(0,0,90,0,false,false,false,false,9));
            h.assertTrue(e.getYRot()==45,"Old packet cannot turn the avatar");
            AvatarCombatManager.acceptInput(p,new AvatarInput(0,0,Float.NaN,0,false,false,false,false,11));
            h.assertTrue(e.getYRot()==45,"NaN packet cannot poison orientation");
            AvatarCombatManager.acceptInput(p,new AvatarInput(0,0,90,0,false,false,false,false,11));
            h.assertTrue(e.getYRot()==90,"Next valid sequence still works");
        }finally{cleanup(h,p);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_impact")
    public static void diveCraterIsBudgetedAndCarvesTheBowl(GameTestHelper h)throws Exception{
        var p=player(h,"CraterPilot");pilotFixture(h,p);var level=h.getLevel();
        var blocks=new java.util.ArrayList<BlockPos>();var center=h.absolutePos(new BlockPos(4,4,4));
        try{
            for(int x=-4;x<=4;x++)for(int y=-2;y<=0;y++)for(int z=-4;z<=4;z++){
                var pos=center.offset(x,y,z);level.setBlock(pos,Blocks.STONE.defaultBlockState(),3);blocks.add(pos);
            }
            AvatarImpactQueue.crater(level,p,center.getCenter(),4,200);
            AvatarImpactQueue.crater(level,p,center.getCenter(),4,200);
            AvatarImpactQueue.tick(level);
            long removed=blocks.stream().filter(pos->level.getBlockState(pos).isAir()).count();
            h.assertTrue(removed>0&&removed<=AvatarImpactQueue.CRATER_REMOVE_PER_TICK,"Crater removal is budgeted per tick");
            for(int i=0;i<5;i++)AvatarImpactQueue.tick(level);
            h.assertTrue(level.getBlockState(center).isAir()&&level.getBlockState(center.below()).isAir(),"Bowl centre is carved");
            h.assertTrue(!level.getBlockState(center.offset(4,-2,4)).isAir(),"Corners outside the radius survive");
        }finally{AvatarImpactQueue.clear(p.getUUID());for(var pos:blocks)level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);cleanup(h,p);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_impact")
    public static void impactBudgetAndRepeatDeduplication(GameTestHelper h)throws Exception{
        var p=player(h,"ImpactPilot");pilotFixture(h,p);var level=h.getLevel();
        var blocks=new java.util.ArrayList<BlockPos>();var center=h.absolutePos(new BlockPos(3,4,3));
        try{
            for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
                var pos=center.offset(x,y,z);level.setBlock(pos,Blocks.STONE.defaultBlockState(),3);blocks.add(pos);
            }
            AvatarImpactQueue.enqueue(level,p,center.getCenter(),5,100);
            AvatarImpactQueue.enqueue(level,p,center.getCenter(),5,100);
            AvatarImpactQueue.tick(level);
            long removed=blocks.stream().filter(pos->level.getBlockState(pos).isAir()).count();
            h.assertTrue(removed>0&&removed<=128,"One dimension tick cannot remove more than 128 blocks");
            AvatarImpactQueue.clear(p.getUUID());AvatarImpactQueue.tick(level);
            h.assertTrue(blocks.stream().filter(pos->level.getBlockState(pos).isAir()).count()==removed,"Cleanup cancels pending destruction");
        }finally{AvatarImpactQueue.clear(p.getUUID());for(var pos:blocks)level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);cleanup(h,p);}h.succeed();
    }
    @SuppressWarnings("unchecked")
    private static WoodHumanDragonEntity bind(GameTestHelper h,FakePlayer p,WoodHumanEntity wood,BijuuEntity target)throws Exception{
        target.setPos(p.position().add(5,0,0));target.setNoAi(true);target.setNoGravity(true);
        BijuuWorldData.get(h.getLevel()).setUnlimited(true);
        h.assertTrue(h.getLevel().addFreshEntity(target),"Fixture bypasses population uniqueness only in the isolated test world");
        WoodHumanDragonEntity.launch(p,wood,target);
        var field=WoodHumanDragonEntity.class.getDeclaredField("OWNED");field.setAccessible(true);
        var dragon=((java.util.Map<UUID,WoodHumanDragonEntity>)field.get(null)).get(p.getUUID());
        h.assertTrue(dragon!=null,"Dragon starts once for owner");
        for(int i=0;i<30&&!dragon.bound()&&!dragon.isRemoved();i++)dragon.tick();
        h.assertTrue(dragon.bound()&&!dragon.isRemoved(),"Dragon must reach and bind an eligible loaded target");return dragon;
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_grapple")
    public static void dragonHeadBreakRestoresMovementAndPreventsImmediateRegrab(GameTestHelper h)throws Exception{
        var p=player(h,"HeadPilot");var wood=pilotFixture(h,p);var target=ModEntities.BIJUU.get().create(h.getLevel());
        var oldWorld=BijuuWorldData.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());
        try{
            double speed=target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getValue();
            var dragon=bind(h,p,wood,target);
            h.assertTrue(target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getValue()<speed*.31,"Bound target retains 30 percent speed");
            dragon.hurt(p.damageSources().generic(),100);
            h.assertTrue(dragon.isRemoved(),"100 damage breaks the head");
            h.assertTrue(Math.abs(target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getValue()-speed)<.0001,"Head break restores speed");
            WoodHumanDragonEntity.launch(p,wood,target);
            h.assertTrue(!WoodHumanDragonEntity.releaseOwner(p.getUUID()),"Grace period prevents immediate regrab");
        }finally{target.discard();cleanup(h,p);restoreWorld(h,oldWorld);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_grapple")
    public static void expiredDragonAndForcedRemovalCleanTheirModifiers(GameTestHelper h)throws Exception{
        var p=player(h,"ExpiryPilot");var wood=pilotFixture(h,p);var target=ModEntities.BIJUU.get().create(h.getLevel());
        var oldWorld=BijuuWorldData.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());
        try{
            var dragon=bind(h,p,wood,target);
            for(int i=0;i<120;i++)dragon.tick();
            h.assertTrue(dragon.bound()&&!dragon.isRemoved(),"The bind holds while the target stays within the leash");
            target.setPos(wood.position().add(WoodHumanDragonEntity.LEASH+4,0,0));dragon.tick();
            h.assertTrue(dragon.returning()&&!dragon.bound(),"Leaving the leash snaps the bind and the head flies home");
            for(int i=0;i<120&&!dragon.isRemoved();i++)dragon.tick();
            h.assertTrue(dragon.isRemoved(),"The head is reabsorbed at the shoulder");
            h.assertTrue(target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getModifiers().stream().noneMatch(m->m.getName().equals("Wood dragon restraint")),"Snapping leaves no modifier");
        }finally{target.discard();cleanup(h,p);restoreWorld(h,oldWorld);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_pilot")
    public static void woodHumanConsumesActivationMaintenanceAndBodyDamage(GameTestHelper h){
        var p=player(h,"WoodEconomy");p.setPos(h.absolutePos(new BlockPos(1,240,1)).getCenter());
        PlayerSkillData.grantLevels(p,SkillType.NINJUTSU,4000);PlayerShinobiData.addKekkeiGenkai(p,KekkeiGenkai.MOKUTON);PlayerJutsuUnlockData.unlock(p,JutsuType.WOOD_HUMAN);
        PlayerSkillData.restoreChakra(p,20000);
        try{
            int before=PlayerSkillData.getChakra(p);h.assertTrue(WoodHumanManager.cast(p),"Qualified player can summon in open space");
            h.assertTrue(before-PlayerSkillData.getChakra(p)==4200,"Activation pays once");
            var wood=WoodHumanManager.active(p);h.assertTrue(p.getVehicle()==wood,"Owner mounts the nose attachment");
            before=PlayerSkillData.getChakra(p);wood.tick();
            h.assertTrue(before-PlayerSkillData.getChakra(p)==50,"One active server tick costs 50");
            before=PlayerSkillData.getChakra(p);wood.hurt(p.damageSources().generic(),10);
            h.assertTrue(before-PlayerSkillData.getChakra(p)==1000,"Body damage spends chakra rather than owner health");
        }finally{cleanup(h,p);}h.succeed();
    }
    private static void restoreWorld(GameTestHelper h,net.minecraft.nbt.CompoundTag snapshot){
        try{var loader=BijuuWorldData.class.getDeclaredMethod("load",net.minecraft.nbt.CompoundTag.class);loader.setAccessible(true);
            h.getLevel().getServer().overworld().getDataStorage().set("naruto_shinobi_nations_bijuu_world",(BijuuWorldData)loader.invoke(null,snapshot));
        }catch(ReflectiveOperationException e){throw new AssertionError("Could not restore test-world population data",e);}
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_review")
    public static void dragonCleanupSurvivesTargetIdDisappearing(GameTestHelper h)throws Exception{
        var p=player(h,"LostTarget");var wood=pilotFixture(h,p);var target=ModEntities.BIJUU.get().create(h.getLevel());
        var old=BijuuWorldData.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());
        try{
            double speed=target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getValue();
            var dragon=bind(h,p,wood,target);target.discard();dragon.release();
            h.assertTrue(Math.abs(target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getValue()-speed)<.0001,"Cleanup cannot depend on the old level's entity-ID lookup");
        }finally{target.discard();cleanup(h,p);restoreWorld(h,old);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_review")
    public static void dragonReleasesWhenOneEligibleBeastChangesToAnother(GameTestHelper h)throws Exception{
        var p=player(h,"ChangedForm");var wood=pilotFixture(h,p);var target=ModEntities.BIJUU.get().create(h.getLevel());
        var old=BijuuWorldData.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());
        try{
            var dragon=bind(h,p,wood,target);target.setBijuuType(BijuuType.MATATABI);dragon.tick();
            h.assertTrue(!dragon.bound()&&dragon.returning(),"A different eligible form must still release the captured form");
            h.assertTrue(target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getModifiers().stream().noneMatch(m->m.getName().equals("Wood dragon restraint")),"Letting go removes the restraint at once");
        }finally{target.discard();cleanup(h,p);restoreWorld(h,old);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_melee")
    @SuppressWarnings("unchecked")
    public static void punchDoesNotDamageTheAvatarsCentralTorso(GameTestHelper h)throws Exception{
        var p=player(h,"FistContact");var actor=pilotFixture(h,p);var body=EntityType.COW.create(h.getLevel());var hand=EntityType.COW.create(h.getLevel());
        try{
            AvatarCombatManager.acceptInput(p,new AvatarInput(0,0,0,0,false,false,false,false,1));
            var field=AvatarCombatManager.class.getDeclaredField("STATES");field.setAccessible(true);
            var state=((java.util.Map<UUID,AvatarCombatManager.State>)field.get(null)).get(p.getUUID());long now=h.getLevel().getGameTime();
            state.action.startPunch(now-6);
            var fist=AvatarCombatManager.class.getDeclaredMethod("fist",net.minecraft.world.entity.Entity.class,net.minecraft.server.level.ServerPlayer.class,int.class,boolean.class,AvatarAction.Kind.class,long.class);fist.setAccessible(true);
            var at=(net.minecraft.world.phys.Vec3)fist.invoke(null,actor,p,0,true,AvatarAction.Kind.LEFT_PUNCH,6L);
            state.previousFist=(net.minecraft.world.phys.Vec3)fist.invoke(null,actor,p,0,true,AvatarAction.Kind.LEFT_PUNCH,5L);
            // The giant's fist extends outside the tiny empty template and below its floor.
            // Clear only this isolated test's contact corridor, not production collision logic.
            var corridor=new net.minecraft.world.phys.AABB(state.previousFist,at).inflate(2);
            for(var pos:net.minecraft.core.BlockPos.betweenClosed((int)Math.floor(corridor.minX),(int)Math.floor(corridor.minY),(int)Math.floor(corridor.minZ),(int)Math.ceil(corridor.maxX),(int)Math.ceil(corridor.maxY),(int)Math.ceil(corridor.maxZ)))h.getLevel().setBlock(pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
            var obstruction=h.getLevel().clip(new net.minecraft.world.level.ClipContext(state.previousFist,at,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,actor));
            h.assertTrue(obstruction.getType()==net.minecraft.world.phys.HitResult.Type.MISS,"Fist fixture must have a clear sweep: "+obstruction.getBlockPos());
            body.setPos(AvatarCombatManager.punchOrigin(actor,p,true));hand.setPos(at.add(0,-.5,0));
            body.setNoAi(true);hand.setNoAi(true);body.setNoGravity(true);hand.setNoGravity(true);
            h.assertTrue(h.getLevel().addFreshEntity(body)&&h.getLevel().addFreshEntity(hand),"Contact fixtures must enter the entity index");
            float bodyHealth=body.getHealth(),handHealth=hand.getHealth();AvatarCombatManager.tick(h.getLevel());
            h.assertTrue(body.getHealth()==bodyHealth,"A left fist does not hit an entity at the central shoulder origin");
            h.assertTrue(hand.getHealth()<handHealth,"An actual fist contact must still apply damage; kind="+state.action.kind()+", hit="+state.hit.size()+", at="+at+", indexed="+(h.getLevel().getEntity(hand.getId())==hand)+", enemy="+AvatarCombatManager.enemy(p,hand));
        }finally{body.discard();hand.discard();cleanup(h,p);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_physics")
    @SuppressWarnings("unchecked")
    public static void divePreventsItsOwnLandingDamageOnly(GameTestHelper h)throws Exception{
        var p=player(h,"DiveSafety");pilotFixture(h,p);
        try{
            AvatarCombatManager.acceptInput(p,new AvatarInput(0,0,0,0,false,false,false,false,1));
            var field=AvatarCombatManager.class.getDeclaredField("STATES");field.setAccessible(true);
            var state=((java.util.Map<UUID,AvatarCombatManager.State>)field.get(null)).get(p.getUUID());state.action.set(AvatarAction.Kind.DIVING,h.getLevel().getGameTime());
            var divingFall=new net.minecraftforge.event.entity.living.LivingFallEvent(p,30,1);net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(divingFall);
            h.assertTrue(divingFall.getDamageMultiplier()==0,"A deliberate dive must not hurt its pilot on landing");
            state.action.clear();var ordinaryFall=new net.minecraftforge.event.entity.living.LivingFallEvent(p,30,1);net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(ordinaryFall);
            h.assertTrue(ordinaryFall.getDamageMultiplier()>0,"Ordinary falling retains normal damage");
        }finally{cleanup(h,p);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_physics")
    public static void bijuuCannotOverlapAnActiveWoodHuman(GameTestHelper h)throws Exception{
        var p=player(h,"ExclusiveForms");pilotFixture(h,p);PlayerBijuuData.seal(p,BijuuType.JUUBI);
        try{
            BijuuManager.activate(p,4);
            h.assertTrue(PlayerBijuuData.activeStage(p)==0,"A different transformation cannot overlap the piloted giant");
        }finally{BijuuManager.deactivate(p);cleanup(h,p);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_followup")
    @SuppressWarnings("unchecked")
    public static void woodDiveWaitsForPreparation(GameTestHelper h)throws Exception{
        var p=player(h,"DiveDelay");var wood=pilotFixture(h,p);wood.setPos(wood.getX(),220,wood.getZ());
        PlayerSkillData.grantLevels(p,SkillType.NINJUTSU,4000);PlayerShinobiData.addKekkeiGenkai(p,KekkeiGenkai.MOKUTON);PlayerJutsuUnlockData.unlock(p,JutsuType.WOOD_HUMAN);PlayerSkillData.restoreChakra(p,20000);
        try{
            p.startRiding(wood,true);AvatarCombatManager.acceptInput(p,new AvatarInput(0,0,0,0,false,false,false,false,1));
            var field=AvatarCombatManager.class.getDeclaredField("STATES");field.setAccessible(true);
            var state=((java.util.Map<UUID,AvatarCombatManager.State>)field.get(null)).get(p.getUUID());
            state.action.set(AvatarAction.Kind.DIVE_PREPARE,h.getLevel().getGameTime());wood.tick();
            h.assertTrue(wood.getDeltaMovement().y>-.2,"Preparation must not apply the dive impulse");
            state.action.set(AvatarAction.Kind.DIVING,h.getLevel().getGameTime());wood.tick();
            h.assertTrue(wood.getDeltaMovement().y<=-2,"Actual dive still accelerates downward");
        }finally{cleanup(h,p);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_followup")
    public static void thousandHandsRejectsWoodHumanWithoutPayment(GameTestHelper h)throws Exception{
        var p=player(h,"NoGiantOverlap");pilotFixture(h,p);PlayerSkillData.grantLevels(p,SkillType.NINJUTSU,4000);PlayerSkillData.restoreChakra(p,20000);
        try{
            int before=PlayerSkillData.getChakra(p);
            h.assertTrue(before>=10000,"Fixture can afford the other giant");
            boolean cast= TrueSeveralThousandHandsManager.cast(p);
            h.assertTrue(!cast,"Thousand Hands must reject an active Wood Human");
            h.assertTrue(PlayerSkillData.getChakra(p)==before,"Rejected transformation must not charge chakra");
        }finally{if(p.getVehicle() instanceof TrueSeveralThousandHandsEntity e)e.deactivate(true);cleanup(h,p);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_followup")
    public static void woodPilotRootDoesNotMoveAcrossClips(GameTestHelper h)throws Exception{
        try(var input=AvatarServerGameTests.class.getResourceAsStream("/assets/naruto_shinobi_nations/animations/avatars/wood_human.animation.json");var reader=new java.io.InputStreamReader(input,java.nio.charset.StandardCharsets.UTF_8)){
            var clips=com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations");
            for(var clip:clips.entrySet()){
                var bones=clip.getValue().getAsJsonObject().getAsJsonObject("bones");
                if(!bones.has("root"))continue;
                for(double t:new double[]{0,.2,.4,.8,1,2}){
                    double[] r=AvatarPoseSampler.sample(bones.getAsJsonObject("root").get("rotation"),t);
                    h.assertTrue(Math.abs(r[0])+Math.abs(r[1])+Math.abs(r[2])<.00001,"Pilot-bearing root must remain fixed during "+clip.getKey());
                }
            }
        }h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_followup")
    @SuppressWarnings("unchecked")
    public static void teleportDoesNotTurnPunchIntoLongRay(GameTestHelper h)throws Exception{
        var p=player(h,"NoTeleportHit");var actor=pilotFixture(h,p);actor.setPos(actor.getX(),220,actor.getZ());var target=EntityType.COW.create(h.getLevel());
        try{
            AvatarCombatManager.acceptInput(p,new AvatarInput(0,0,0,0,false,false,false,false,1));
            var field=AvatarCombatManager.class.getDeclaredField("STATES");field.setAccessible(true);
            var state=((java.util.Map<UUID,AvatarCombatManager.State>)field.get(null)).get(p.getUUID());state.action.startPunch(h.getLevel().getGameTime()-6);
            var fist=AvatarCombatManager.class.getDeclaredMethod("fist",net.minecraft.world.entity.Entity.class,net.minecraft.server.level.ServerPlayer.class,int.class,boolean.class,AvatarAction.Kind.class,long.class);fist.setAccessible(true);
            var at=(net.minecraft.world.phys.Vec3)fist.invoke(null,actor,p,0,true,AvatarAction.Kind.LEFT_PUNCH,6L);
            state.previousFist=at.add(-100,0,0);target.setPos(at.add(-50,-.5,0));target.setNoAi(true);target.setNoGravity(true);
            h.getLevel().getChunkAt(target.blockPosition());h.assertTrue(h.getLevel().addFreshEntity(target),"Target enters entity index");
            float health=target.getHealth();AvatarCombatManager.tick(h.getLevel());
            h.assertTrue(target.getHealth()==health,"Teleport gap must never be used as an attack sweep");
        }finally{target.discard();cleanup(h,p);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_player_policy")
    public static void absorbedChakraOverflowsAndIsSpentFirst(GameTestHelper h){
        var p=player(h,"ChakraSponge");p.setPos(h.absolutePos(BlockPos.ZERO).getCenter());
        int max=PlayerSkillData.getMaxChakra(p);PlayerSkillData.restoreChakra(p,max);
        h.assertTrue(PlayerSkillData.getChakra(p)==max,"Fixture starts full");
        PlayerSkillData.absorbChakra(p,100);
        h.assertTrue(PlayerSkillData.getChakra(p)==max+100,"Absorbed chakra spills past the maximum");
        PlayerSkillData.restoreChakra(p,500);
        h.assertTrue(PlayerSkillData.getChakra(p)==max+100,"Normal restoration never adds overflow");
        h.assertTrue(PlayerSkillData.drainChakra(p,60)==60&&PlayerSkillData.getChakra(p)==max+40,"Overflow is drained first");
        PlayerSkillData.absorbChakra(p,Integer.MAX_VALUE/2);
        h.assertTrue(PlayerSkillData.getChakra(p)==2*max,"Overflow is capped at one extra bar");
        PlayerSkillData.drainChakra(p,Integer.MAX_VALUE);
        h.assertTrue(PlayerSkillData.getChakra(p)==0,"Everything can still be drained");h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_player_policy")
    public static void trueHandsRateIsClampedAndResettable(GameTestHelper h){
        var settings=PerformanceSettings.get(h.getLevel().getServer());int before=settings.trueHandsPerSecond();
        try{
            h.assertTrue(settings.change(PerformanceSettings.TRUE_HANDS_PER_SECOND,"9999")&&settings.trueHandsPerSecond()==PerformanceSettings.TRUE_HANDS_MAX,"Above the limit is refused down to the cap");
            h.assertTrue(settings.change(PerformanceSettings.TRUE_HANDS_PER_SECOND,"0")&&settings.trueHandsPerSecond()==PerformanceSettings.TRUE_HANDS_MIN,"At least one hand per second");
            h.assertTrue(!settings.change(PerformanceSettings.TRUE_HANDS_PER_SECOND,"abc")&&settings.trueHandsPerSecond()==PerformanceSettings.TRUE_HANDS_MIN,"Garbage changes nothing");
            h.assertTrue(!settings.change("chibaku_radius","5"),"Unknown keys are rejected");
            h.assertTrue(settings.change(PerformanceSettings.NATIVITY_SPEED,"5000")&&settings.value(PerformanceSettings.NATIVITY_SPEED)==400,"Nativity speed is capped at 400 percent");
            h.assertTrue(settings.change(PerformanceSettings.NATIVITY_DIAMETER,"10")&&settings.value(PerformanceSettings.NATIVITY_DIAMETER)==60,"Nativity diameter has a floor");
            h.assertTrue(settings.change(PerformanceSettings.NATIVITY_DIAMETER,"9000")&&settings.value(PerformanceSettings.NATIVITY_DIAMETER)==2000,"Nativity diameter has a ceiling");
            h.assertTrue(PerformanceSettings.NATIVITY_DIAMETER_DEFAULT==2*WoodReleaseManager.nativityOuterRadius(99),"The default diameter is the original forest");
            h.assertTrue(settings.change("reset","")&&settings.trueHandsPerSecond()==PerformanceSettings.TRUE_HANDS_DEFAULT
                    &&settings.value(PerformanceSettings.NATIVITY_SPEED)==100&&settings.value(PerformanceSettings.NATIVITY_DIAMETER)==PerformanceSettings.NATIVITY_DIAMETER_DEFAULT,"Reset restores every default on the page");
            h.assertTrue(WoodReleaseManager.scaled(128,100)==128&&WoodReleaseManager.scaled(6,400)==24&&WoodReleaseManager.scaled(6,25)==2,"100 percent is the original forest rate");
            h.assertTrue(PerformanceSettings.maxActiveHands(PerformanceSettings.TRUE_HANDS_MAX)==600&&PerformanceSettings.maxActiveHands(80)==240&&PerformanceSettings.maxActiveHands(10)==96,"Alive cap holds three seconds of launches");
            h.assertTrue(WoodDragonProjectileEntity.flightLife(0,20)==20&&WoodDragonProjectileEntity.flightLife(5000,60)==260,"Hand life follows flight time");
        }finally{settings.change("reset","");settings.change(PerformanceSettings.TRUE_HANDS_PER_SECOND,Integer.toString(before));}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="chibaku_physical")
    public static void chibakuTearsARockAndFreezesItWhenTheJutsuIsGone(GameTestHelper h){
        var level=h.getLevel();var center=h.absolutePos(new BlockPos(4,3,4));var blocks=new java.util.ArrayList<BlockPos>();
        try{
            for(int x=-4;x<=4;x++)for(int y=-3;y<=0;y++)for(int z=-4;z<=4;z++){
                var pos=center.offset(x,y,z);level.setBlock(pos,(y==0?Blocks.GRASS_BLOCK:Blocks.STONE).defaultBlockState(),3);blocks.add(pos);
            }
            var rock=ChibakuTenseiManager.tearMass(level,center,2,3,6,UUID.randomUUID(),center.getCenter().add(0,30,0),0);
            h.assertTrue(rock!=null&&rock.gridWidth()==5,"A 5x5 rock tears out of solid ground");
            h.assertTrue(level.getBlockState(center).isAir()&&level.getBlockState(center.below()).isAir(),"The hole opens where the rock was");
            h.assertTrue(!level.getBlockState(center.offset(4,0,4)).isAir(),"Ground outside the footprint stays");
            int top=rock.gridHeight()-1;
            h.assertTrue(rock.stateAt(2,top,2).is(Blocks.GRASS_BLOCK),"The rock keeps its surface on top");
            h.assertTrue(rock.getBoundingBox().maxY>=center.getY()+1-0.01,"Its solid top is where the ground was");
            var feet=new net.minecraft.world.phys.AABB(rock.getX()-0.3,0,rock.getZ()-0.3,rock.getX()+0.3,1,rock.getZ()+0.3);
            h.assertTrue(Math.abs(rock.topUnder(feet)-(center.getY()+1))<1e-6,"Standing support is the column's real top");
            h.assertTrue(Double.isNaN(rock.topUnder(feet.move(20,0,0))),"Off the rock there is no support");
            h.assertTrue(ChibakuDebrisEntity.standsOn(10.2,10.5,0.5,0.08)&&!ChibakuDebrisEntity.standsOn(12,10.5,0.5,0.08)&&!ChibakuDebrisEntity.standsOn(7,10.5,0.5,0.08),
                    "A player who sank a little into the rising top is caught, one far above or below is not");
            ChibakuTenseiManager.deposit(level,rock,UUID.randomUUID());
            h.assertTrue(rock.isRemoved()&&level.getBlockState(center).is(Blocks.GRASS_BLOCK),"With no active jutsu the rock freezes in place instead of vanishing");
        }finally{for(var pos:blocks)level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="chibaku_physical")
    public static void chibakuTakesWaterAndPacksRocksOntoTheFacingShell(GameTestHelper h){
        var level=h.getLevel();var center=h.absolutePos(new BlockPos(4,3,4));var blocks=new java.util.ArrayList<BlockPos>();
        try{
            for(int x=-3;x<=3;x++)for(int y=-2;y<=0;y++)for(int z=-3;z<=3;z++){
                var pos=center.offset(x,y,z);level.setBlock(pos,(y==0?Blocks.WATER:Blocks.STONE).defaultBlockState(),2);blocks.add(pos);
            }
            var rock=ChibakuTenseiManager.tearMass(level,center,1,2,6,UUID.randomUUID(),center.getCenter().add(0,30,0),0);
            h.assertTrue(rock!=null&&rock.stateAt(1,rock.gridHeight()-1,1).is(Blocks.WATER),"Water tears loose with the ground under it");
            h.assertTrue(level.getBlockState(center).isAir(),"The water leaves the hole");
            rock.discard();
            var shell=ChibakuTenseiManager.shellOffsets(4);var taken=new java.util.BitSet();
            var east=ChibakuTenseiManager.pickShellCells(shell,taken,new net.minecraft.world.phys.Vec3(1,0,0),6);
            h.assertTrue(east.size()==6&&east.stream().allMatch(k->shell.get(k).getX()>=3),"A rock from the east packs onto the east face of the shell");
            east.forEach(taken::set);
            var west=ChibakuTenseiManager.pickShellCells(shell,taken,new net.minecraft.world.phys.Vec3(-1,0,0),6);
            h.assertTrue(west.stream().allMatch(k->shell.get(k).getX()<=-3),"One from the west packs onto the west face");
            for(int k=0;k<shell.size();k++)taken.set(k);
            h.assertTrue(ChibakuTenseiManager.pickShellCells(shell,taken,new net.minecraft.world.phys.Vec3(0,1,0),6).isEmpty(),"A full shell gives nothing, so the next one out starts");
        }finally{for(var pos:blocks)level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);}h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="chibaku_physical")
    public static void chibakuSphereRisesOnALogCurve(GameTestHelper h){
        var a=net.minecraft.world.phys.Vec3.ZERO;var b=new net.minecraft.world.phys.Vec3(10,40,0);
        h.assertTrue(ChibakuCoreEntity.risePath(a,b,0).equals(a)&&ChibakuCoreEntity.risePath(a,b,1).distanceTo(b)<1e-9,"It leaves the hand and ends at the core");
        var half=ChibakuCoreEntity.risePath(a,b,0.5);
        h.assertTrue(Math.abs(half.x-5)<1e-9&&half.y>0.7*40&&half.y<0.8*40,"Halfway in time it is already ~74% up: log(1+9u)/log(10)");
        h.assertTrue(ChibakuCoreEntity.risePath(a,b,0.1).y-a.y>ChibakuCoreEntity.risePath(a,b,1).y-ChibakuCoreEntity.risePath(a,b,0.9).y,"Fast at first, easing at the top");
        h.assertTrue(ChibakuCoreEntity.arcParameter(a,b,0)==0&&Math.abs(ChibakuCoreEntity.arcParameter(a,b,1)-1)<1e-9,"Even speed covers the whole curve");
        var p1=ChibakuCoreEntity.risePath(a,b,ChibakuCoreEntity.arcParameter(a,b,0.25));var p2=ChibakuCoreEntity.risePath(a,b,ChibakuCoreEntity.arcParameter(a,b,0.5));var p3=ChibakuCoreEntity.risePath(a,b,ChibakuCoreEntity.arcParameter(a,b,0.75));
        h.assertTrue(Math.abs(p1.distanceTo(p2)-p2.distanceTo(p3))<0.6,"Equal time steps move equal distances along the curve");
        var hand=new net.minecraft.world.phys.Vec3(0,64,0);
        var moved=ChibakuTenseiManager.orbitCore(hand,new net.minecraft.world.phys.Vec3(1,94,0),new net.minecraft.world.phys.Vec3(0,0,1));
        h.assertTrue(Math.abs(moved.x-18)<1e-9&&moved.y==94&&moved.z==0,"A core nearly overhead moves out 0.6 of the climb, toward the focus");
        var far=new net.minecraft.world.phys.Vec3(40,94,0);
        h.assertTrue(ChibakuTenseiManager.orbitCore(hand,far,new net.minecraft.world.phys.Vec3(0,0,1))==far,"A core already out to the side stays");
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="chibaku_physical")
    public static void dojutsuSightReachFollowsTheEyeStage(GameTestHelper h){
        h.assertTrue(ClanJutsuManager.sightRange("sharingan_one")==20&&ClanJutsuManager.sightRange("sharingan_two")==40,"Sharingan 1 / 2 see 20 / 40 blocks");
        h.assertTrue(ClanJutsuManager.sightRange("rinnegan")==300,"Rinnegan sees the 300-block maximum");
        h.assertTrue(ClanJutsuManager.sightRange("byakugan")==150&&ClanJutsuManager.sightRange("byakugan_two")==300&&ClanJutsuManager.sightRange("byakugan_three")==500,"Byakugan 150 / 300 / 500");
        var settings=PerformanceSettings.get(h.getLevel().getServer());int before=settings.value(PerformanceSettings.CHIBAKU_PHYSICAL);
        try{
            h.assertTrue(before==0||before==1,"Physical Chibaku is a switch");
            h.assertTrue(settings.change(PerformanceSettings.CHIBAKU_PHYSICAL,"7")&&settings.value(PerformanceSettings.CHIBAKU_PHYSICAL)==1,"Any on value clamps to 1");
            settings.change("reset","");
            h.assertTrue(settings.value(PerformanceSettings.CHIBAKU_PHYSICAL)==0,"Physical Chibaku is off by default");
        }finally{settings.change(PerformanceSettings.CHIBAKU_PHYSICAL,Integer.toString(before));}h.succeed();
    }
}
