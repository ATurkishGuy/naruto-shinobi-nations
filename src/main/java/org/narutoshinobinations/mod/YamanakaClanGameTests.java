package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class YamanakaClanGameTests {
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="yamanaka_clan_mindNumbers")
    public static void mindNumbers(GameTestHelper h) {
        h.assertTrue(ShinobiClan.fromKey("yamanaka_clan")==ShinobiClan.YAMANAKA
                &&AdminContentPolicy.clanJutsus(ShinobiClan.YAMANAKA).equals(java.util.List.of(JutsuType.YAMANAKA_SHINTENSHIN,
                        JutsuType.YAMANAKA_TELEPATHY,JutsuType.YAMANAKA_SHINRANSHIN))
                &&ModItems.scrollFor(ShinobiClan.YAMANAKA)==ModItems.YAMANAKA_CLAN_SCROLL.get(),"Clan, jutsu and scroll are wired");
        h.assertTrue(YamanakaClanJutsuManager.forcedCostPercent(1000,1000)==5&&YamanakaClanJutsuManager.forcedCostPercent(1000,500)==5
                &&YamanakaClanJutsuManager.forcedCostPercent(1000,2000)==10&&YamanakaClanJutsuManager.forcedCostPercent(1000,4000)==20
                &&YamanakaClanJutsuManager.forcedCostPercent(1000,8000)==40&&YamanakaClanJutsuManager.forcedCostPercent(1000,100000)==100,
                "A forced message costs 5%, doubled with each doubling of the listener's Chakra");
        h.assertTrue(YamanakaClanJutsuManager.confusionWorks(5000,1000)&&!YamanakaClanJutsuManager.confusionWorks(4999,1000),
                "Mind Disturbance needs five times the target's Chakra");
        h.succeed();
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="yamanaka_clan_telepathyConsentOrder")
    public static void telepathyConsentOrder(GameTestHelper h) {
        var ino=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"InoTest"));
        var listener=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"ListenerTest"));
        var consent=TelepathyConsentData.get(h.getLevel().getServer());
        h.assertTrue(!YamanakaClanJutsuManager.letIn(ino,listener),"Strangers with no village are not let in by default");
        consent.set(listener.getUUID(),TelepathyConsentData.EVERYONE,true);
        h.assertTrue(YamanakaClanJutsuManager.letIn(ino,listener),"Opening the mind to everyone lets any Yamanaka in");
        consent.set(listener.getUUID(),ino.getUUID(),false);
        h.assertTrue(!YamanakaClanJutsuManager.letIn(ino,listener),"Closing it to one Yamanaka wins over the choice for everyone");
        h.succeed();
    }

    private static Zombie zombie(GameTestHelper h, double x, double z) {
        Zombie zombie=EntityType.ZOMBIE.create(h.getLevel());
        zombie.moveTo(h.absoluteVec(new Vec3(x,0,z)));
        zombie.setPersistenceRequired();
        h.getLevel().addFreshEntity(zombie);
        return zombie;
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=140,batch="yamanaka_clan_shintenshinTakesMovesAndReleasesABody")
    public static void shintenshinTakesMovesAndReleasesABody(GameTestHelper h) {
        // a FakePlayer never ticks, so its spawn invulnerability never ends: record the hurt it is dealt instead
        float[] reflected=new float[1];
        var ino=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"InoBody")) {
            @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source,float amount) { reflected[0]+=amount; return true; }
        };
        ino.moveTo(h.absoluteVec(new Vec3(1,0,1)));
        Zombie body=zombie(h,6,1);
        ino.lookAt(EntityAnchorArgument.Anchor.EYES,body.getEyePosition());
        h.assertTrue(YamanakaClanJutsuManager.cast(ino,JutsuType.YAMANAKA_SHINTENSHIN),"The spirit leaves the body");
        h.assertTrue(YamanakaClanJutsuManager.isBodyLeft(ino),"The body is left behind, empty");
        h.onEachTick(()->YamanakaClanJutsuManager.tickPlayer(ino));
        double[] start=new double[1];
        h.runAtTickTime(30,()->{
            h.assertTrue(body.isNoAi(),"The spirit reached the zombie 5 blocks away and took it over; caster "+ino.position()
                    +" look "+ino.getLookAngle()+" zombie "+body.position()+" alive "+body.isAlive()+" bodyLeft "+YamanakaClanJutsuManager.isBodyLeft(ino)
                    +" spirits "+h.getLevel().getEntitiesOfClass(YamanakaSpiritEntity.class,ino.getBoundingBox().inflate(60)).stream().map(e->e.position().toString()).toList());
            start[0]=body.getX();
            YamanakaClanJutsuManager.input(ino,new ServerboundPossessInputPacket(1,0,false,false,false,-90.0F,0,false,false));
        });
        h.runAtTickTime(60,()->{
            h.assertTrue(body.getX()-start[0]>1.0D,"Walking forward (yaw -90, east) moves the held zombie east: moved "+(body.getX()-start[0]));
            body.hurt(body.damageSources().generic(),4.0F);
            h.assertTrue(Math.abs(reflected[0]-4.0F)<0.01F,"A hurt to the held body reaches the real one: "+reflected[0]);
            h.assertTrue(YamanakaClanJutsuManager.recast(ino,JutsuType.YAMANAKA_SHINTENSHIN),"Casting again lets go");
            h.assertTrue(!body.isNoAi()&&!YamanakaClanJutsuManager.isBodyLeft(ino),"The zombie gets its own will back and the caster their body");
            YamanakaClanJutsuManager.clearPlayer(ino);
            h.succeed();
        });
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=140,batch="yamanaka_clan_shinranshinTurnsAMobOnItsOwnAndAwayFromTheCaster")
    public static void shinranshinTurnsAMobOnItsOwnAndAwayFromTheCaster(GameTestHelper h) {
        // the jutsu finds its target by UUID: a zombie in a chunk not loaded for entities would be "gone". In the game the
        // caster keeps them loaded; here the chunks are forced first (it takes a tick)
        net.minecraft.world.level.ChunkPos home=new net.minecraft.world.level.ChunkPos(h.absolutePos(new net.minecraft.core.BlockPos(5,1,1)));
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)h.getLevel().setChunkForced(home.x+dx,home.z+dz,true);
        // everything is scheduled now (a test's schedule cannot grow while it runs): set up at tick 3, look at tick 43
        java.util.concurrent.atomic.AtomicReference<FakePlayer> caster=new java.util.concurrent.atomic.AtomicReference<>();
        Zombie[] zombies=new Zombie[2];
        h.onEachTick(()->{ if(caster.get()!=null) YamanakaClanJutsuManager.tickPlayer(caster.get()); });
        h.runAtTickTime(3,()->{
            var ino=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"InoMind"));
            ino.moveTo(h.absoluteVec(new Vec3(1,0,1)));
            zombies[0]=zombie(h,5,1);
            zombies[1]=zombie(h,9,1);
            EntityChakra.drain(zombies[0],95); // 5 Chakra left: the caster easily has five times that
            ino.lookAt(EntityAnchorArgument.Anchor.EYES,zombies[0].getEyePosition());
            h.assertTrue(YamanakaClanJutsuManager.cast(ino,JutsuType.YAMANAKA_SHINRANSHIN),"The spirit flies out");
            h.assertTrue(!YamanakaClanJutsuManager.isBodyLeft(ino),"Mind Disturbance leaves the caster free to move");
            caster.set(ino);
        });
        h.runAtTickTime(43,()->{
            FakePlayer ino=caster.get();
            Zombie victim=zombies[0], friend=zombies[1];
            h.assertTrue(victim.getTarget()==friend,"The confused zombie turns on its own kind: target "+victim.getTarget());
            victim.setTarget(ino);
            h.assertTrue(victim.getTarget()==friend,"It cannot turn back on the caster");
            h.assertTrue(YamanakaClanJutsuManager.recast(ino,JutsuType.YAMANAKA_SHINRANSHIN),"Casting again ends it");
            h.assertTrue(YamanakaClanJutsuManager.recast(ino,JutsuType.YAMANAKA_SHINRANSHIN),"Then it is on cooldown: the cast is refused for free");
            YamanakaClanJutsuManager.clearPlayer(ino);
            caster.set(null);
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)h.getLevel().setChunkForced(home.x+dx,home.z+dz,false);
            h.succeed();
        });
    }

    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="yamanaka_clan_shintenshinTradesWholeBodiesAndBack")
    public static void shintenshinTradesWholeBodiesAndBack(GameTestHelper h) {
        var ino=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"InoSwap"));
        var hinata=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"HinataSwap"));
        ino.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));
        hinata.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,5));
        PlayerShinobiData.addClan(ino,ShinobiClan.YAMANAKA);
        PlayerShinobiData.addClan(hinata,ShinobiClan.HYUGA);
        ino.experienceLevel=3;
        hinata.experienceLevel=30;
        YamanakaBodySwap.start(ino,hinata);
        h.assertTrue(ino.getInventory().getItem(0).is(net.minecraft.world.item.Items.APPLE)&&hinata.getInventory().getItem(0).is(net.minecraft.world.item.Items.DIAMOND),
                "The bodies trade their inventories");
        h.assertTrue(PlayerShinobiData.hasClan(ino,ShinobiClan.HYUGA)&&!PlayerShinobiData.hasClan(ino,ShinobiClan.YAMANAKA)&&ino.experienceLevel==30,
                "The caster now has the held body's clan and experience");
        h.assertTrue(YamanakaBodySwap.isCaster(ino)&&YamanakaClanJutsuManager.isControlled(hinata)&&!YamanakaClanJutsuManager.blocksAction(ino),
                "The caster plays freely; the held player cannot act");
        ino.getInventory().getItem(0).shrink(2);
        YamanakaBodySwap.end(hinata);
        h.assertTrue(ino.getInventory().getItem(0).is(net.minecraft.world.item.Items.DIAMOND)&&PlayerShinobiData.hasClan(ino,ShinobiClan.YAMANAKA)&&ino.experienceLevel==3,
                "Letting go gives the caster their own body back");
        h.assertTrue(hinata.getInventory().getItem(0).getCount()==3&&PlayerShinobiData.hasClan(hinata,ShinobiClan.HYUGA)&&hinata.experienceLevel==30,
                "The held body comes back as the caster left it (two apples used)");
        h.assertTrue(!YamanakaBodySwap.isSwapped(ino)&&!YamanakaBodySwap.isSwapped(hinata)&&!YamanakaClanJutsuManager.isControlled(hinata)
                &&!ino.getPersistentData().contains("NarutoShinobiNationsYamanakaBodyBackup"),"Nothing of the trade is left behind");
        h.succeed();
    }
}
