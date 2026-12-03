package org.narutoshinobinations.mod;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;

/** A pending preparation owns a jutsu, never a mutable selected hotbar index. */
public final class HandSealManager {
    public record Pending(JutsuType jutsu,List<HandSealStep> steps,long startTick,long finishTick,
                          ResourceKey<Level> dimension, boolean control, boolean shift,
                          PlayerMovementInputData.MovementInput movement, boolean held) {
        Pending released(){return new Pending(jutsu,steps,startTick,finishTick,dimension,control,shift,movement,false);}
    }
    private static final Map<UUID,Pending> PENDING=new HashMap<>();
    private static final Set<UUID> EXECUTING=new HashSet<>();
    private static final Map<UUID,String> MOVEMENT_STATE=new HashMap<>();
    private HandSealManager(){}
    public static Pending pending(ServerPlayer p){return PENDING.get(p.getUUID());}
    /** Null means continue the original cast; otherwise the input was consumed. */
    public static Boolean intercept(ServerPlayer p,JutsuType j,boolean control,boolean shift){
        if(EXECUTING.contains(p.getUUID()))return null;
        var pending=pending(p);
        if(pending!=null){
            clear(p);
            if(pending.jutsu()==j){message(p,"canceled");return true;}
            // a different jutsu replaces the half-made seals, so switching slots mid-seal works
        }
        // Bomb Rain uses the duration of the right-click itself to choose between kneading and dropping.
        if(j==JutsuType.DEIDARA_BOMB_RAIN)return null;
        var rule=HandSealSettings.get(p.serverLevel()).rule(p.getUUID(),j);
        if(!rule.enabled()||rule.steps().isEmpty()||rule.ticks()==0)return null;
        if(!p.isAlive()||!j.hasRequirements(p,true,true)||!j.hasRequiredActiveEye(p,true))return false;
        if(KamuiJutsuManager.isIntangible(p)&&j!=JutsuType.UCHIHA_KAMUI_INTANGIBILITY)return false;
        long now=p.level().getGameTime();
        PENDING.put(p.getUUID(),new Pending(j,rule.steps(),now,now+rule.ticks(),p.level().dimension(),control,shift,PlayerMovementInputData.get(p),true));
        sync(p);return true;
    }
    public static boolean blockBarPress(ServerPlayer p,String key){
        if(EXECUTING.contains(p.getUUID())||pending(p)==null)return false;
        if(key.isEmpty()||PlayerJutsuData.isBijuuStageAction(key))return false;
        if(pending(p).jutsu().key().equals(key)){clear(p);message(p,"canceled");return true;}
        clear(p);return false; // another slot's jutsu: drop these seals and let that cast go through
    }
    public static boolean release(ServerPlayer p){
        var pending=pending(p);if(pending==null)return false;
        PENDING.put(p.getUUID(),pending.released());return true;
    }
    public static void tick(ServerPlayer p){
        var pending=pending(p);
        if(pending!=null){
            if(!p.isAlive()||p.isRemoved()||!pending.dimension().equals(p.level().dimension())){clear(p);return;}
            if(p.level().getGameTime()>=pending.finishTick()){
                PENDING.remove(p.getUUID());sync(p);
                if(HandSealCatalog.requiresHold(pending.jutsu())&&!pending.held()){message(p,"hold_released");return;}
                if(!pending.jutsu().hasRequirements(p,true,true)||!pending.jutsu().hasRequiredActiveEye(p,true))return;
                EXECUTING.add(p.getUUID());
                var input=pending.movement();PlayerMovementInputData.set(p,input.forward(),input.backward(),input.left(),input.right());
                try{PlayerJutsuData.castPrepared(p,pending.jutsu(),pending.control());}
                finally{EXECUTING.remove(p.getUUID());PlayerMovementInputData.clear(p);}
            }
        }
        if(p.tickCount%10==0){
            String state=PlayerSkillData.get(p,SkillType.SPEED)+":"+HandSealSettings.get(p.serverLevel()).narutoRun(p.getUUID());
            if(!state.equals(MOVEMENT_STATE.put(p.getUUID(),state)))sync(p);
        }
    }
    public static void clear(ServerPlayer p){if(PENDING.remove(p.getUUID())!=null)sync(p);}
    public static void logout(ServerPlayer p){clear(p);MOVEMENT_STATE.remove(p.getUUID());EXECUTING.remove(p.getUUID());}
    public static void serverStopped(){PENDING.clear();MOVEMENT_STATE.clear();EXECUTING.clear();}
    private static void message(ServerPlayer p,String key){p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.naruto_shinobi_nations.hand_seals."+key),true);}
    public static CompoundTag state(ServerPlayer p){
        var t=new CompoundTag();t.putUUID("owner",p.getUUID());t.putInt("speed",PlayerSkillData.get(p,SkillType.SPEED));
        t.putBoolean("narutoRun",HandSealSettings.get(p.serverLevel()).narutoRun(p.getUUID()));
        var pending=pending(p);if(pending!=null){
            t.putString("jutsu",pending.jutsu().key());t.putLong("startTick",pending.startTick());var steps=new ListTag();pending.steps().forEach(s->steps.add(s.save()));t.put("steps",steps);
        }
        return t;
    }
    public static void sync(ServerPlayer p){
        if(p instanceof net.minecraftforge.common.util.FakePlayer)return;
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->p),new ClientboundHandSealPacket(false,state(p)));
    }
    public static void syncTo(ServerPlayer viewer,ServerPlayer target){
        if(viewer instanceof net.minecraftforge.common.util.FakePlayer)return;
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(()->viewer),new ClientboundHandSealPacket(false,state(target)));
    }
}
