package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.*;
import java.lang.reflect.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;

/** Real Forge world checks, invoked only by the GameTest runner. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class JuubiOrbGameTests {
    private static Object call(String name,Object... args) throws Exception {
        for(Method m:JuubiOrbManager.class.getDeclaredMethods()) if(m.getName().equals(name)) {
            m.setAccessible(true); return m.invoke(null,args);
        }
        throw new NoSuchMethodException(name);
    }
    @SuppressWarnings("unchecked") private static Map<UUID,Object> sessions() throws Exception {
        Field f=JuubiOrbManager.class.getDeclaredField("SESSIONS"); f.setAccessible(true);
        return (Map<UUID,Object>)f.get(null);
    }
    private static JuubiOrbEntity[] orbs(Object session) throws Exception {
        Field f=session.getClass().getDeclaredField("orbs"); f.setAccessible(true);
        return (JuubiOrbEntity[])f.get(session);
    }
    private static void action(FakePlayer p,int action,int index) {
        JuubiOrbManager.action(p,new ServerboundJuubiOrbPacket(action,index,0,0,false,false));
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40)
    public static void lifecycleRangeAndEquipment(GameTestHelper h) throws Exception {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"OrbTest"));
        p.setPos(h.absoluteVec(new Vec3(1,2,1)));
        PlayerBijuuData.seal(p,BijuuType.JUUBI,UUID.randomUUID());
        PlayerBijuuData.setActiveStage(p,5);
        p.getPersistentData().putBoolean("NarutoShinobiNationsBijuuFormControlled",true);
        call("create",p); Object s=sessions().get(p.getUUID()); var o=orbs(s);
        try {
            h.assertTrue(o.length==6,"Six numbered orbs");
            p.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,3));
            action(p,0,0); h.assertTrue(o[0].state()==JuubiOrbEntity.HAND,"Select rod");
            h.assertTrue(p.getMainHandItem().is(ModItems.JUUBI_ORB_ROD.get()),"Selecting orb equips a real hotbar rod");
            p.getInventory().selected=1;
            call("tickSession",p,s);
            p.getInventory().getItem(0).inventoryTick(p.level(),p,0,false);
            call("sync",p,s);
            h.assertTrue(o[0].state()==JuubiOrbEntity.HAND,"Changing slots must not recall the orb");
            h.assertTrue(p.getInventory().getItem(0).is(ModItems.JUUBI_ORB_ROD.get()),"Rod remains in original slot when unselected");
            action(p,4,0);
            h.assertTrue(o[0].state()==JuubiOrbEntity.HAND,"Other selected items cannot throw the stored rod");
            p.getInventory().selected=0;
            action(p,3,0); h.assertTrue(o[0].state()==JuubiOrbEntity.SHIELD,"Shield toggle");
            action(p,0,1); h.assertTrue(o[0].state()==0 && o[1].state()==3,"One held rod only");
            action(p,0,1);
            h.assertTrue(p.getInventory().getItem(0).is(net.minecraft.world.item.Items.DIAMOND)
                    && p.getInventory().getItem(0).getCount()==3,"Explicit recall restores displaced stack exactly once");
            action(p,1,0);
            h.assertTrue(Arrays.stream(o).allMatch(x->x.state()==1),"Six defense orbs");
            action(p,1,0); action(p,2,0);
            h.assertTrue(o[0].state()==2 && p.getAbilities().flying,"Platform enables flight");
            action(p,2,0); h.assertTrue(!p.getAbilities().flying,"Platform restores flight");
            o[0].state(JuubiOrbEntity.GROUND); o[0].setPos(p.position().add(70.1,0,0));
            action(p,0,0); h.assertTrue(o[0].state()==7,"70.1 blocks cannot recall");
            call("tickSession",p,s); h.assertTrue(o[0].wasOutside,"Out-of-range remembered");
            o[0].setPos(p.position().add(70,0,0)); call("tickSession",p,s);
            h.assertTrue(o[0].state()==0,"70 inclusive automatically recalls");
            var pig=EntityType.PIG.create(h.getLevel());
            pig.setPos(p.position().add(2,0,0)); h.getLevel().addFreshEntity(pig);
            pig.setHealth(10); o[0].state(JuubiOrbEntity.STUCK);o[0].target(pig.getId());o[0].actualHit=4;
            o[0].setPos(pig.position()); action(p,0,0);
            h.assertTrue(Math.abs(pig.getHealth()-8)<.001,"Recall costs half initial damage");
            pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);pig.setHealth(500);
            pig.setPos(p.getEyePosition().add(p.getLookAngle().scale(2)).add(0,-.4,0));
            action(p,0,0);
            float meleeBefore=pig.getHealth();action(p,5,0);
            h.assertTrue(pig.getHealth()<meleeBefore,"Left-click rod action deals melee damage");
            pig.invulnerableTime=0;
            action(p,4,0);
            h.assertTrue(!(p.getMainHandItem().getItem() instanceof JuubiOrbItem),"Throwing removes the inventory rod");
            h.assertTrue(p.getMainHandItem().is(net.minecraft.world.item.Items.DIAMOND)
                    && p.getMainHandItem().getCount()==3,"Throw restores displaced stack without loss");
            call("tickSession",p,s);
            h.assertTrue(o[0].state()==JuubiOrbEntity.STUCK,"Fast rod cannot tunnel past a target");
            h.assertTrue(o[0].actualHit>0,"Initial actual hit is recorded");
            float before=pig.getHealth(),initial=o[0].actualHit;
            pig.setAbsorptionAmount(8);
            float hurtThreshold=((org.narutoshinobinations.mod.mixin.JuubiOrbLivingAccess)pig).juubiOrbLastHurt();
            action(p,0,0);
            h.assertTrue(Math.abs(pig.getHealth()-(before-initial/2))<.001,"Immediate extraction bypasses hurt immunity");
            h.assertTrue(pig.getAbsorptionAmount()==8,"Extraction must not also spend absorption hearts");
            h.assertTrue(((org.narutoshinobinations.mod.mixin.JuubiOrbLivingAccess)pig).juubiOrbLastHurt()==hurtThreshold,"Extraction preserves original hurt-immunity threshold");
            pig.discard();
        } finally {
            for(var orb:o) orb.discard(); sessions().remove(p.getUUID()); call("rebuildDebuffs");
        }
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40)
    public static void stackedDebuffsAndCleanup(GameTestHelper h) throws Exception {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"OrbDebuffTest"));
        p.setPos(h.absoluteVec(new Vec3(1,2,1))); call("create",p);
        Object s=sessions().get(p.getUUID());var o=orbs(s);
        var pig=EntityType.PIG.create(h.getLevel());pig.setPos(p.position());h.getLevel().addFreshEntity(pig);
        double base=pig.getAttributeValue(Attributes.MOVEMENT_SPEED);
        try {
            for(int n=1;n<=6;n++) {
                o[n-1].state(JuubiOrbEntity.STUCK);o[n-1].target(pig.getId());call("rebuildDebuffs");
                h.assertTrue(JuubiOrbManager.rods(pig)==n,"Correct rod count "+n);
                h.assertTrue(Math.abs(pig.getAttributeValue(Attributes.MOVEMENT_SPEED)-base*JuubiOrbRules.remainingFactor(n))<.00001,"Speed reduction "+n);
            }
            sessions().remove(p.getUUID());call("rebuildDebuffs");
            h.assertTrue(JuubiOrbManager.rods(pig)==0,"Cleanup removes debuffs");
            h.assertTrue(Math.abs(pig.getAttributeValue(Attributes.MOVEMENT_SPEED)-base)<.00001,"Cleanup restores speed");
        } finally {
            sessions().remove(p.getUUID());for(var orb:o)orb.discard();call("rebuildDebuffs");pig.discard();
        }
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40)
    public static void chakraCapacityAndHoldLatch(GameTestHelper h) throws Exception {
        var owner=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"OrbCapacityOwner"));
        var victim=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"OrbVictim"));
        owner.setPos(h.absoluteVec(new Vec3(1,2,1)));victim.setPos(owner.position());
        h.getLevel().addNewPlayer(victim);call("create",owner);
        Object s=sessions().get(owner.getUUID());var o=orbs(s);
        int base=PlayerSkillData.getMaxChakra(victim),stored=PlayerSkillData.getChakra(victim);
        try {
            for(int n=1;n<=6;n++) {
                o[n-1].state(JuubiOrbEntity.STUCK);o[n-1].target(victim.getId());call("rebuildDebuffs");
                h.assertTrue(PlayerSkillData.getMaxChakra(victim)==(int)Math.floor(base*JuubiOrbRules.remainingFactor(n)),"Capacity reduction "+n);
                h.assertTrue(PlayerSkillData.getChakra(victim)<=PlayerSkillData.getMaxChakra(victim),"Only unlocked chakra is usable "+n);
            }
            JuubiOrbManager.action(victim,new ServerboundJuubiOrbPacket(7,0,0,0,true,false));
            Field holds=JuubiOrbManager.class.getDeclaredField("HOLDS");holds.setAccessible(true);
            var map=(Map<?,?>)holds.get(null);Object hold=map.get(victim.getUUID());
            Field used=hold.getClass().getDeclaredField("used");used.setAccessible(true);used.setBoolean(hold,true);
            for(var orb:o) {orb.state(JuubiOrbEntity.BACK);orb.target(-1);}call("rebuildDebuffs");
            JuubiOrbManager.action(victim,new ServerboundJuubiOrbPacket(7,0,0,0,true,false));
            h.assertTrue(map.get(victim.getUUID())==hold && used.getBoolean(hold),"Keepalive cannot reset a used press");
            h.assertTrue(PlayerSkillData.getMaxChakra(victim)==base && PlayerSkillData.getChakra(victim)==stored,"Locked surplus reopens intact");
            JuubiOrbManager.action(victim,new ServerboundJuubiOrbPacket(7,0,0,0,false,false));
            h.assertTrue(!map.containsKey(victim.getUUID()),"Release resets extraction latch");
        } finally {
            sessions().remove(owner.getUUID());for(var orb:o)orb.discard();call("rebuildDebuffs");victim.discard();
        }
        h.succeed();
    }
}
