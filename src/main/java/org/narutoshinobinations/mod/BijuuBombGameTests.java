package org.narutoshinobinations.mod;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BijuuBombGameTests {
    /** A beast's bomb gathers before its jaws, moves with it, and flies only when it is full. */
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=60)
    public static void bombGathersAtTheMouth(GameTestHelper h) {
        var beast=ModEntities.BIJUU.get().create(h.getLevel());
        beast.setBijuuType(BijuuType.KURAMA); beast.setNoAi(true); beast.setNoGravity(true);
        beast.setPos(h.absoluteVec(new Vec3(1,1,1)).with(net.minecraft.core.Direction.Axis.Y,250));   // open sky: the test world has hills
        h.getLevel().addFreshEntity(beast);
        var ball=new BijuuBombEntity(ModEntities.BIJUU_BOMB.get(),h.getLevel());
        ball.configure(beast,new Vec3(0,1,0),20,1); ball.setPos(beast.position());
        h.getLevel().addFreshEntity(ball);
        h.runAfterDelay(10,()->{
            h.assertTrue(ball.isCharging(),"Still gathering");
            h.assertTrue(ball.position().distanceTo(beast.mouth())<=ball.visualRadius()+.1,"Hangs at the jaws: "+ball.position().distanceTo(beast.mouth()));
        });
        h.runAfterDelay(26,()->{
            h.assertTrue(!ball.isCharging() && ball.position().y>beast.mouth().y+2,"Fired upwards: charging "+ball.isCharging()+" gone "+ball.isRemoved()+" up "+(ball.position().y-beast.mouth().y)+" in "+h.getLevel().getBlockState(ball.blockPosition())+" at "+ball.position()+" near "+h.getLevel().getEntities(ball,ball.getBoundingBox().inflate(6)));
            ball.discard(); beast.discard(); h.succeed();
        });
    }
    /** The sixth Susanoo lives through a Ten-Tails bomb of up to 80%; a bomb is not multiplied like a left click. */
    @GameTest(templateNamespace="forge",template="empty")
    public static void bombAgainstPerfectSusanoo(GameTestHelper h) {
        float eighty=SusanooManager.bombShare(6,BijuuBombPower.damage(.8,true),1),nine=SusanooManager.bombShare(6,BijuuBombPower.damage(1,false),1);
        h.assertTrue(eighty>.85F && eighty<.95F,"Ten-Tails at 80% nearly kills: "+eighty);
        h.assertTrue(nine<.15F,"A full ordinary bomb hurts far less: "+nine);
        for(int s=2;s<=6;s++) h.assertTrue(SusanooManager.bombShare(s,1000,1)<SusanooManager.bombShare(s-1,1000,1),"Each stage bears a bomb better: "+s);
        h.assertTrue(BijuuBombPower.damage(.86,true)>BijuuBombPower.damage(.8,true),"Above 80% it is not withstood");
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"BombOwner"));
        PlayerBijuuData.seal(p,BijuuType.KURAMA);PlayerBijuuData.setUnlockedStage(p,BijuuType.KURAMA,4);PlayerBijuuData.select(p,BijuuType.KURAMA);BijuuManager.activate(p,4);
        var cow=net.minecraft.world.entity.EntityType.COW.create(h.getLevel());
        var blow=new net.minecraftforge.event.entity.living.LivingHurtEvent(cow,h.getLevel().damageSources().explosion(p,p),1000);
        BijuuEvents.onLivingHurt(blow);
        h.assertTrue(blow.getAmount()<1100,"No left-click multiplier on a bomb: "+blow.getAmount());
        BijuuManager.deactivate(p);
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=200)
    public static void filledSphereAndBlockEntity(GameTestHelper h) {
        var level=h.getLevel();
        BlockPos reference=h.absolutePos(new BlockPos(100,30,100));
        BlockPos origin=new BlockPos((reference.getX()>>4)*16+15,reference.getY(),(reference.getZ()>>4)*16+15);
        Vec3 center=origin.getCenter();
        for(int x=-4;x<=4;x++) for(int y=-4;y<=4;y++) for(int z=-4;z<=4;z++)
            level.setBlock(origin.offset(x,y,z),Blocks.STONE.defaultBlockState(),18);
        level.setBlock(origin,Blocks.CHEST.defaultBlockState(),18);
        level.setBlock(origin.offset(1,0,0),Blocks.BEDROCK.defaultBlockState(),18);
        BijuuBombDestructionManager.detonateInstant(level,center,3,1,null);
        for(int x=-4;x<=4;x++) for(int y=-4;y<=4;y++) for(int z=-4;z<=4;z++) {
            BlockPos p=origin.offset(x,y,z);
            if(p.equals(origin.offset(1,0,0))) {
                h.assertTrue(level.getBlockState(p).is(Blocks.BEDROCK),"Unbreakable preserved");
            } else if(x*x+y*y+z*z<=9) h.assertTrue(level.getBlockState(p).isAir(),"Filled sphere has no residual block: "+p);
            else h.assertTrue(level.getBlockState(p).is(Blocks.STONE),"No damage outside sphere");
        }
        h.assertTrue(level.getBlockEntity(origin)==null,"Chest block entity removed");
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void slotEscrowAndHumanFormRestriction(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"BombSlotTest"));
        p.setPos(h.absoluteVec(new Vec3(1,2,1)));
        PlayerBijuuData.seal(p,BijuuType.JUUBI,UUID.randomUUID());
        PlayerBijuuData.setActiveStage(p,5);
        p.getInventory().selected=2;
        p.getInventory().setItem(2,new ItemStack(Items.DIAMOND,17));
        h.assertTrue(!BijuuManager.startBombCharge(p),"Human Juubi cannot charge a bomb");
        JuubiOrbEquipment.equip(p,0,false);
        h.assertTrue(p.getMainHandItem().is(ModItems.JUUBI_ORB_ROD.get()),"Rod appears in hotbar");
        p.inventoryMenu.clicked(38,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(p.inventoryMenu.getCarried().isEmpty() && p.getMainHandItem().is(ModItems.JUUBI_ORB_ROD.get()),"Orb cannot be carried out of its slot");
        p.inventoryMenu.clicked(9,2,net.minecraft.world.inventory.ClickType.SWAP,p);
        h.assertTrue(p.getMainHandItem().is(ModItems.JUUBI_ORB_ROD.get()),"Hotbar swap cannot move an orb");
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND)==0,"Escrow must not duplicate the displaced stack");
        JuubiOrbEquipment.equip(p,0,true);
        h.assertTrue(p.getMainHandItem().is(ModItems.JUUBI_ORB_SHIELD.get()),"Shield replaces rod");
        JuubiOrbEquipment.restore(p);
        h.assertTrue(p.getInventory().getItem(2).is(Items.DIAMOND) && p.getInventory().getItem(2).getCount()==17,"Original slot restored");
        JuubiOrbEquipment.restore(p);
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND)==17,"Repeated restore cannot duplicate");
        JuubiOrbEquipment.equip(p,1,false);
        JuubiOrbEquipment.death(new net.minecraftforge.event.entity.living.LivingDeathEvent(p,p.damageSources().generic()));
        h.assertTrue(p.getInventory().getItem(2).getCount()==17,"Death restores escrow");
        JuubiOrbEquipment.equip(p,1,false);
        JuubiOrbEquipment.login(new net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(p));
        h.assertTrue(p.getInventory().getItem(2).is(Items.DIAMOND) && p.getInventory().getItem(2).getCount()==17,"Login recovers serialized escrow");
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=20000)
    public static void maximumSphereBenchmark(GameTestHelper h) {
        if(!Boolean.getBoolean("naruto.bombBenchmark")) { h.succeed(); return; }
        Vec3 center=h.absoluteVec(new Vec3(2000,10,2000));
        // Disposable GameTest world, never a player's save.
        BijuuBombDestructionManager.detonateInstant(h.getLevel(),center,BijuuBombPower.radius(1,false),0,null);
        BijuuBombDestructionManager.detonateInstant(h.getLevel(),center.add(2000,0,0),BijuuBombPower.radius(1,true),0,null);
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void collisionAndExplosionCancellation(GameTestHelper h) {
        var level=h.getLevel();
        BlockPos origin=h.absolutePos(new BlockPos(200,30,200));
        Vec3 center=origin.getCenter();
        level.setBlock(origin,Blocks.STONE.defaultBlockState(),18);
        java.util.function.Consumer<net.minecraftforge.event.level.ExplosionEvent.Start> cancel=e->{
            if(e.getExplosion().getPosition().distanceToSqr(center)<.001) e.setCanceled(true);
        };
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                net.minecraftforge.eventbus.api.EventPriority.NORMAL,false,
                net.minecraftforge.event.level.ExplosionEvent.Start.class,cancel);
        try {
            BijuuBombDestructionManager.detonateInstant(level,center,3,1,null);
            h.assertTrue(level.getBlockState(origin).is(Blocks.STONE),"Canceled explosion cannot change terrain");
        } finally { net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(cancel); }
        // The GameTest origin can be below terrain; make an air corridor to the intended first hit.
        for(int x=-14;x<0;x++) level.setBlock(origin.offset(x,0,0),Blocks.AIR.defaultBlockState(),18);
        var owner=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"BombCollision"));
        PlayerBijuuData.seal(owner,BijuuType.JUUBI,UUID.randomUUID());
        PlayerBijuuData.setActiveStage(owner,4);
        var bomb=new BijuuBombEntity(ModEntities.BIJUU_BOMB.get(),level);
        bomb.beginCharge(owner,200,4);
        net.minecraft.nbt.CompoundTag data=new net.minecraft.nbt.CompoundTag();
        data.putInt("FormStage",4);data.putBoolean("Launched",true);data.putFloat("ReleasedProgress",0);
        data.putInt("ReleasePercent",0);data.putInt("ReleaseTicks",-1);data.putBoolean("TenTails",false);
        bomb.readAdditionalSaveData(data);
        bomb.setPos(center.add(-12,0,0));bomb.setDeltaMovement(new Vec3(20,0,0));
        level.addFreshEntity(bomb);
        bomb.tick();
        h.assertTrue(bomb.isRemoved() && level.getBlockState(origin).isAir(),"Fast bomb detonates on first collision in the same tick");
        bomb.tick();
        h.assertTrue(bomb.isRemoved(),"Removed bomb cannot detonate twice");
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void protectedExplosionDoesNotLoadChunks(GameTestHelper h) {
        var level=h.getLevel().getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        var settings=ShinobiWorldSettingsData.get(level);
        boolean old=settings.mapTerrainProtection();
        if(!old) settings.toggleMapTerrainProtection();
        try {
            int before=level.getChunkSource().getLoadedChunksCount();
            BijuuBombDestructionManager.detonateInstant(level,new Vec3(2000,70,-2000),48,0,null);
            h.assertTrue(level.getChunkSource().getLoadedChunksCount()==before,
                    "Fully protected explosion must not load or generate terrain chunks");
        } finally {if(settings.mapTerrainProtection()!=old) settings.toggleMapTerrainProtection();}
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void exactRainVillageProtection(GameTestHelper h) {
        var level=h.getLevel().getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        var settings=ShinobiWorldSettingsData.get(level);
        boolean map=settings.mapTerrainProtection(),village=settings.villageTerrainProtection();
        if(map) settings.toggleMapTerrainProtection();
        if(!village) settings.toggleVillageTerrainProtection();
        try {
            var guard=ShinobiTerrainProtection.bombGuard(level);
            for(int x=-347;x<=-343;x++) for(int z=-1277;z<=-1273;z++) {
                var pos=new BlockPos(x,70,z);
                h.assertTrue(guard.protects(pos)==ShinobiTerrainProtection.protects(level,pos),
                        "Explosion guard must preserve exact Amegakure boundary: "+pos);
            }
        } finally {
            if(settings.mapTerrainProtection()!=map) settings.toggleMapTerrainProtection();
            if(settings.villageTerrainProtection()!=village) settings.toggleVillageTerrainProtection();
        }
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void destroyedWorkstationRemovesPoi(GameTestHelper h) {
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(400,30,400));
        level.setBlock(pos,Blocks.BLAST_FURNACE.defaultBlockState(),18);
        h.runAtTickTime(2,()->{
            h.assertTrue(level.getPoiManager().getType(pos).isPresent(),"Workstation initially registered");
            BijuuBombDestructionManager.detonateInstant(level,pos.getCenter(),2,0,null);
        });
        h.runAtTickTime(4,()->{
            h.assertTrue(level.getPoiManager().getType(pos).isEmpty(),"Destroyed workstation cannot leave stale POI");
            h.succeed();
        });
    }
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> LEGACY_DAMAGE_TEST =
            net.minecraft.server.level.TicketType.create("nsn_legacy_damage_test",
                    java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong), 80);

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void legacyDamageRetainedWithHalfRange(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(600, 0, 600));
        Vec3 first = new Vec3(origin.getX(), 300, origin.getZ());
        Vec3 second = first.add(40, 0, 0);

        // These fixtures are far outside the structure's ticking chunks. Pin both blast areas
        // and let the entity sections become accessible before comparing damage.
        for (Vec3 center : java.util.List.of(first, second)) {
            var chunk = new net.minecraft.world.level.ChunkPos(BlockPos.containing(center));
            level.getChunkSource().addRegionTicket(LEGACY_DAMAGE_TEST, chunk, 2, chunk);
            level.getChunk(chunk.x, chunk.z);
        }

        h.runAfterDelay(8, () -> {
            var positions = java.util.List.of(first.add(0, 0, 1.5), second.add(0, 0, 1.5),
                    second.add(0, 0, 5), second.add(0, 0, 3));
            var pigs = new java.util.ArrayList<net.minecraft.world.entity.animal.Pig>();
            try {
                for (Vec3 position : positions) {
                    var pig = net.minecraft.world.entity.EntityType.PIG.create(level);
                    pigs.add(pig);
                    pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
                    pig.setHealth(1000);
                    pig.setNoAi(true);
                    pig.setPos(position);
                    h.assertTrue(level.addFreshEntity(pig), "The explosion target must spawn in the fixture");
                }
                level.explode(null, first.x, first.y, first.z, 4, net.minecraft.world.level.Level.ExplosionInteraction.MOB);
                BijuuBombDestructionManager.detonateLegacy(level, second, 4, null);
                float vanilla = pigs.get(0).getHealth(), legacy = pigs.get(1).getHealth();
                h.assertTrue(vanilla < 1000 && Math.abs(vanilla - legacy) < 0.001F,
                        "Halved legacy range must preserve damage at the same distance: vanilla=" + vanilla + ", legacy=" + legacy);
                h.assertTrue(pigs.get(2).getHealth() == 1000, "Legacy affected entities restricted to half radius");
                h.assertTrue(pigs.get(3).getHealth() < 1000, "Half vanilla entity range is original power, not a quarter-range");
            } finally {
                pigs.forEach(net.minecraft.world.entity.Entity::discard);
            }
            h.succeed();
        });
    }
}
