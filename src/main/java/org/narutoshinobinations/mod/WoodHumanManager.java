package org.narutoshinobinations.mod;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.network.chat.Component;

public final class WoodHumanManager {
    private static final Map<UUID,WoodHumanEntity> ACTIVE=new HashMap<>();
    private WoodHumanManager(){}
    public static WoodHumanEntity active(ServerPlayer p){
        WoodHumanEntity e=ACTIVE.get(p.getUUID());
        if(e!=null&&(e.isRemoved()||e.level()!=p.level())){ACTIVE.remove(p.getUUID());if(!e.isRemoved())e.deactivate();return null;}
        return e;
    }
    public static boolean cast(ServerPlayer p){
        if(active(p)!=null){deactivate(p);return true;}
        if(!JutsuType.WOOD_HUMAN.hasRequirements(p,true,false))return false;
        if(SusanooManager.isActive(p)||PlayerBijuuData.activeStage(p)>0||p.isPassenger()){
            p.displayClientMessage(Component.translatable("message.avatar.other_form"),true);return false;
        }
        if(!PlayerSkillData.consumeChakra(p,4200)){p.displayClientMessage(ModText.text("message.not_enough_chakra"),true);return false;}
        WoodHumanEntity e=ModEntities.WOOD_HUMAN.get().create(p.serverLevel());
        if(e==null){PlayerSkillData.restoreChakra(p,4200);return false;}
        e.setOwner(p);e.moveTo(p.getX(),p.getY(),p.getZ(),p.getYRot(),0);
        if(!p.serverLevel().noCollision(e,e.getBoundingBox())||!p.serverLevel().addFreshEntity(e)){
            e.discard();PlayerSkillData.restoreChakra(p,4200);p.displayClientMessage(Component.translatable("message.avatar.no_space"),true);return false;
        }
        ACTIVE.put(p.getUUID(),e);
        if(!p.startRiding(e,true)){e.deactivate();PlayerSkillData.restoreChakra(p,4200);return false;}
        p.displayClientMessage(Component.translatable("message.wood_human.controls"),false);return true;
    }
    public static void deactivate(ServerPlayer p){WoodHumanEntity e=active(p);if(e!=null)e.deactivate();forget(p.getUUID());}
    static void forget(UUID id){ACTIVE.remove(id);WoodHumanDragonEntity.releaseOwner(id);}
    public static void toggleDragon(ServerPlayer p){
        WoodHumanEntity wood=active(p);if(wood==null)return;
        if(WoodHumanDragonEntity.recallOwner(p.getUUID()))return;
        Vec3 from=p.getEyePosition(),to=from.add(p.getLookAngle().scale(64));
        double blockDistance=p.serverLevel().clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getLocation().distanceToSqr(from);
        Entity chosen=null;double nearest=blockDistance;
        for(Entity e:p.serverLevel().getEntities(p,new AABB(from,to).inflate(2),e->e instanceof LivingEntity||e instanceof SusanooEntity)){
            LivingEntity target=e instanceof SusanooEntity s&&s.owner() instanceof LivingEntity o?o:e instanceof LivingEntity l?l:null;
            if(target==null||!WoodHumanDragonEntity.canGrapple(p,target))continue;
            Optional<Vec3> hit=e.getBoundingBox().inflate(.5).clip(from,to);
            if(hit.isPresent()&&hit.get().distanceToSqr(from)<nearest){chosen=target;nearest=hit.get().distanceToSqr(from);}
        }
        if(chosen instanceof LivingEntity target)WoodHumanDragonEntity.launch(p,wood,target);
        else p.displayClientMessage(Component.translatable("message.wood_human.invalid_target"),true);
    }
    public static void stop(){for(var e:new ArrayList<>(ACTIVE.values()))e.deactivate();ACTIVE.clear();WoodHumanDragonEntity.stop();}
}
