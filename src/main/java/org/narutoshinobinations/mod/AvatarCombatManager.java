package org.narutoshinobinations.mod;

import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.sounds.*;

/** All reach, timing and ownership are authoritative; packets carry only intentions. */
public final class AvatarCombatManager {
    private static final Map<UUID,State> STATES=new HashMap<>();
    private static final Set<UUID> DAMAGE=new HashSet<>();
    static final class State {
        final ServerPlayer player;
        final AvatarAction action=new AvatarAction();
        final Set<UUID> hit=new HashSet<>();
        AvatarInput input=new AvatarInput(0,0,0,0,false,false,false,false,0);
        int sequence=-1;
        long received,serial;
        Vec3 previousFist,previousTip;
        double diveStartY;
        State(ServerPlayer player){this.player=player;}
    }
    private AvatarCombatManager(){}
    public static boolean scriptedDamage(ServerPlayer p){return DAMAGE.contains(p.getUUID());}
    public static boolean eligible(ServerPlayer p){return p.isAlive()&&(WoodHumanManager.active(p)!=null||SusanooManager.stage(p)>0);}
    public static boolean acceptInput(ServerPlayer p,AvatarInput input){
        if(!input.valid()||!eligible(p)||p.isSpectator())return false;
        State s=STATES.computeIfAbsent(p.getUUID(),id->new State(p));
        if(input.sequence()<=s.sequence)return false;
        s.sequence=input.sequence();s.received=p.level().getGameTime();
        s.input=new AvatarInput(Mth.clamp(input.strafe(),-1,1),Mth.clamp(input.forward(),-1,1),
                Mth.wrapDegrees(input.yaw()),Mth.clamp(input.pitch(),-90,90),input.jump(),input.attackHeld(),input.shiftHeld(),false,input.sequence());
        WoodHumanEntity wood=WoodHumanManager.active(p);
        if(wood!=null){wood.controls(s.input);if(input.dragonPressed())WoodHumanManager.toggleDragon(p);}
        return true;
    }
    public static void tick(ServerLevel level){
        for(State s:new ArrayList<>(STATES.values())){
            ServerPlayer p=s.player;
            if(p.level()!=level)continue;
            if(!eligible(p)||p.isRemoved()){clear(p.getUUID());continue;}
            if(level.getGameTime()-s.received>AvatarCombatRules.INPUT_TIMEOUT){
                s.action.clear();s.input=new AvatarInput(0,0,p.getYRot(),p.getXRot(),false,false,false,false,s.sequence);
                Entity stale=WoodHumanManager.active(p);if(stale==null)stale=SusanooManager.entity(p);
                if(stale!=null)sync(stale,s.action);AvatarImpactQueue.clear(p.getUUID());continue;
            }
            long now=level.getGameTime();WoodHumanEntity wood=WoodHumanManager.active(p);
            Entity actor=wood!=null?wood:SusanooManager.entity(p);
            if(actor==null){clear(p.getUUID());continue;}
            int stage=SusanooManager.stage(p);boolean isWood=wood!=null;
            if(!isWood&&!AvatarCombatRules.canPunch(stage)){s.action.clear();sync(actor,s.action);continue;}
            if(!isWood&&!AvatarCombatRules.canDive(stage)&&(s.action.kind()==AvatarAction.Kind.DIVING||s.action.kind()==AvatarAction.Kind.DIVE_PREPARE))s.action.clear();
            if(s.action.idle()&&s.input.attackHeld()&&(isWood||AvatarCombatRules.canPunch(stage))){
                if(s.input.shiftHeld()&&(isWood||AvatarCombatRules.canDive(stage))&&!onGround(p,actor)){
                    s.action.set(AvatarAction.Kind.DIVE_PREPARE,now);s.diveStartY=(isWood?actor:p).getY();
                }else s.action.startPunch(now);
                s.serial++;s.hit.clear();s.previousFist=null;s.previousTip=null;
            }
            AvatarAction.Kind kind=s.action.kind();
            if(kind==AvatarAction.Kind.DIVE_PREPARE&&s.action.elapsed(now)>=8){
                s.action.set(AvatarAction.Kind.DIVING,now);
                if(!isWood){p.getAbilities().flying=false;p.onUpdateAbilities();}
            }
            if(s.action.kind()==AvatarAction.Kind.DIVING){
                Entity mover=isWood?actor:p;
                if(!isWood&&p.getAbilities().flying){p.getAbilities().flying=false;p.onUpdateAbilities();}
                if(mover.getY()<level.getMinBuildHeight()+1){s.action.set(AvatarAction.Kind.RECOVER,now);}
                else {
                    double speed=Math.min(4,2+s.action.elapsed(now)*.12);
                    Vec3 from=mover.position().add(0,.15,0),to=mover.position().add(0,-speed-.3,0);
                    BlockHitResult ground=level.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mover));
                    if(mover.onGround()||ground.getType()==HitResult.Type.BLOCK){
                        Vec3 center=ground.getType()==HitResult.Type.BLOCK?ground.getLocation():mover.position();
                        mover.setDeltaMovement(Vec3.ZERO);mover.fallDistance=0;
                        impact(s,actor,center,AvatarCombatRules.diveSteps(Math.max(s.diveStartY,mover.getY())-center.y),stage,isWood);s.action.set(AvatarAction.Kind.RECOVER,now);
                    }else {mover.setDeltaMovement(0,-speed,0);mover.hasImpulse=true;mover.hurtMarked=true;}
                }
            }
            boolean contact=s.action.advance(now);
            if(s.action.kind()==AvatarAction.Kind.LEFT_PUNCH||s.action.kind()==AvatarAction.Kind.RIGHT_PUNCH){
                long elapsed=s.action.elapsed(now);
                Vec3 fist=fist(actor,p,stage,isWood,s.action.kind()==AvatarAction.Kind.RIGHT_PUNCH,elapsed);
                // The fist/blade travels until it meets a target or the ground, then stops there.
                boolean early=!contact&&!s.action.contacted()&&elapsed>=AvatarCombatRules.STRIKE_START&&elapsed<AvatarCombatRules.CONTACT_TICK;
                if(elapsed==AvatarCombatRules.STRIKE_START-1)AvatarSounds.swing(level,fist,AvatarKinematics.hasBlade(stage,isWood),isWood);
                if(contact||early){
                    Vec3 expectedPrevious=fist(actor,p,stage,isWood,s.action.kind()==AvatarAction.Kind.RIGHT_PUNCH,Math.max(0,s.action.elapsed(now)-1));
                    Vec3 previous=s.previousFist==null?expectedPrevious:s.previousFist;
                    // A teleport/high-speed discontinuity is not a swept punch through the intervening world.
                    double maxSweep=Math.max(4,actor.getBbHeight()*.5+2);
                    // Compare against last frame's authored pose in the current actor frame.
                    // Fast authored arm extension is legitimate; unexplained actor displacement is not.
                    if(previous.distanceToSqr(expectedPrevious)<=maxSweep*maxSweep){
                        BlockHitResult block=level.clip(new ClipContext(previous,fist,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,actor));
                        Vec3 groundAt=block.getType()==HitResult.Type.BLOCK?block.getLocation():null;
                        Vec3 contactPoint=groundAt!=null?groundAt:fist;
                        boolean hit=punch(s,actor,previous,contactPoint,stage,isWood);
                        if(AvatarKinematics.hasBlade(stage,isWood)){
                            // The blade's arc from grip to point strikes too; its tip meeting the ground stops the cut.
                            boolean right=s.action.kind()==AvatarAction.Kind.RIGHT_PUNCH;
                            Vec3 tip=AvatarKinematics.bladeTip(actor,p,stage,right,elapsed);
                            Vec3 lastTip=s.previousTip==null?AvatarKinematics.bladeTip(actor,p,stage,right,Math.max(0,elapsed-1)):s.previousTip;
                            BlockHitResult edge=level.clip(new ClipContext(lastTip,tip,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,actor));
                            Vec3 tipContact=edge.getType()==HitResult.Type.BLOCK?edge.getLocation():tip;
                            hit|=punch(s,actor,lastTip,tipContact,stage,isWood)|punch(s,actor,contactPoint,tipContact,stage,isWood);
                            if(groundAt==null&&edge.getType()==HitResult.Type.BLOCK){groundAt=tipContact;contactPoint=tipContact;}
                        }
                        if(contact)hit|=aimHit(s,actor,stage,isWood);
                        if(groundAt!=null)AvatarImpactQueue.enqueue(level,p,groundAt,2,s.serial);
                        if(hit||groundAt!=null){
                            s.action.impact(now);
                            if(hit)AvatarSounds.hit(level,contactPoint,AvatarKinematics.hasBlade(stage,isWood),isWood);
                            else AvatarSounds.ground(level,groundAt,isWood);
                        }
                    }
                }
                s.previousFist=fist;
                if(AvatarKinematics.hasBlade(stage,isWood))s.previousTip=AvatarKinematics.bladeTip(actor,p,stage,s.action.kind()==AvatarAction.Kind.RIGHT_PUNCH,elapsed);
            }
            sync(actor,s.action);
        }
    }
    private static boolean onGround(ServerPlayer p,Entity actor){return actor instanceof WoodHumanEntity?actor.onGround():p.onGround();}
    static Vec3 punchOrigin(Entity actor,ServerPlayer p,boolean wood){
        return actor.position().add(0,AvatarRigMetrics.get(wood?6:SusanooManager.stage(p),wood).shoulderHeight(),0);
    }
    private static Vec3 fist(Entity actor,ServerPlayer p,int stage,boolean wood,boolean right,long elapsed){
        return AvatarKinematics.fist(actor,p,stage,wood,right,elapsed);
    }
    /** @return whether any enemy was struck by the swept segment */
    private static boolean punch(State s,Entity actor,Vec3 from,Vec3 to,int stage,boolean wood){
        AABB bounds=new AABB(from,to).inflate(1.5);boolean any=false;
        for(LivingEntity target:s.player.serverLevel().getEntitiesOfClass(LivingEntity.class,bounds,t->t!=actor&&enemy(s.player,t))){
            AABB expanded=target.getBoundingBox().inflate(1.5);
            if(expanded.contains(from)||expanded.contains(to)||expanded.clip(from,to).isPresent()){hit(s,target,damage(s.player,stage,wood),to.subtract(from),false);any=true;}
        }
        return any;
    }
    /** Hits what the owner's crosshair points at, so a punch that visually lands in front of the camera connects. */
    private static boolean aimHit(State s,Entity actor,int stage,boolean wood){
        ServerPlayer p=s.player;ServerLevel level=p.serverLevel();
        Vec3 from=aimOrigin(actor,p,stage,wood),look=p.getViewVector(1);
        double eye=Math.max(0,from.y-actor.getY()),horizontal=Math.max(AvatarCombatRules.reach(stage,wood),actor.getBbHeight()*.9);
        Vec3 to=from.add(look.scale(Math.sqrt(eye*eye+horizontal*horizontal)));
        BlockHitResult block=level.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        if(block.getType()==HitResult.Type.BLOCK)to=block.getLocation();
        EntityHitResult target=net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(level,p,from,to,
                new AABB(from,to).inflate(2),t->t instanceof LivingEntity living&&t!=actor&&enemy(p,living),1);
        if(target==null)return false;
        hit(s,(LivingEntity)target.getEntity(),damage(p,stage,wood),look,false);return true;
    }
    /** Server mirror of AvatarViewState's first-person eye; stages 2-4 keep the player's own eye. */
    static Vec3 aimOrigin(Entity actor,ServerPlayer p,int stage,boolean wood){
        if(!wood&&stage<5)return p.getEyePosition().add(0,SusanooEntity.playerVisualOffset(stage),0);
        Entity frame=wood?actor:p;double h=actor.getBbHeight(),forward=h*(wood?.075:.1),yaw=Math.toRadians(p.getYRot());
        return new Vec3(frame.getX()-Math.sin(yaw)*forward,frame.getY()+h*(wood?.84:1.1),frame.getZ()+Math.cos(yaw)*forward);
    }
    /** Dive landing; {@code steps} = 10-block height steps fallen (0..20) grow damage, reach and crater. */
    private static void impact(State s,Entity actor,Vec3 center,int steps,int stage,boolean wood){
        double radius=(wood||stage==6?20:10)*AvatarCombatRules.DIVE_AREA_SCALE*AvatarCombatRules.diveRadiusScale(steps);
        float damage=damage(s.player,stage,wood)*2*AvatarCombatRules.diveDamageScale(steps);
        for(LivingEntity target:s.player.serverLevel().getEntitiesOfClass(LivingEntity.class,new AABB(center,center).inflate(radius),t->t!=actor&&enemy(s.player,t))){
            double distance=target.position().distanceTo(center);
            if(distance<=radius)hit(s,target,damage*(float)(1-.5*distance/radius),target.position().subtract(center),true);
        }
        AvatarImpactQueue.crater(s.player.serverLevel(),s.player,center,AvatarCombatRules.diveBlockRadius(steps),s.serial);
        AvatarSounds.dive(s.player.serverLevel(),center,steps,wood);
    }
    static float damage(ServerPlayer p,int stage,boolean wood){return AvatarCombatRules.punchDamage(normalHit(p),stage,wood);}
    /** What a plain left click deals right now, with the same buffs the hurt event adds to it. */
    static float normalHit(ServerPlayer p){
        float hit=(float)p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)+PlayerSkillData.taijutsuDamageBonus(p);
        if(p.getMainHandItem().isEmpty())hit*=LegacySkillJutsuManager.gateDamageMultiplier(p);
        return hit*LegacySkillJutsuManager.outgoingDamageMultiplier(p);
    }
    private static void hit(State s,LivingEntity target,float damage,Vec3 away,boolean dive){
        if(!s.hit.add(target.getUUID()))return;
        DAMAGE.add(s.player.getUUID());boolean applied;
        try{applied=target.hurt(s.player.damageSources().playerAttack(s.player),damage);}finally{DAMAGE.remove(s.player.getUUID());}
        if(applied){Vec3 direction=new Vec3(away.x,0,away.z).normalize();target.knockback(dive?1.2:.8,-direction.x,-direction.z);
            target.setDeltaMovement(target.getDeltaMovement().add(0,dive?.5:.2,0));target.hurtMarked=true;}
    }
    public static boolean enemy(ServerPlayer p,LivingEntity t){
        return t!=p&&t.isAlive()&&!t.isSpectator()&&!p.isAlliedTo(t)
                &&!(t instanceof net.minecraft.world.entity.player.Player other&&!p.canHarmPlayer(other))
                &&!VillageAffiliation.areProtectedAllies(p.serverLevel(),p,t);
    }
    private static void sync(Entity actor,AvatarAction action){
        if(actor instanceof SusanooEntity e)e.setAvatarAction(action.kind().ordinal(),action.startedAt(),action.impactAt());
        if(actor instanceof WoodHumanEntity e)e.setAvatarAction(action.kind().ordinal(),action.startedAt(),action.impactAt());
    }
    public static boolean diving(ServerPlayer p){State s=STATES.get(p.getUUID());return s!=null&&(s.action.kind()==AvatarAction.Kind.DIVING||s.action.kind()==AvatarAction.Kind.DIVE_PREPARE);}
    public static boolean descending(ServerPlayer p){State s=STATES.get(p.getUUID());return s!=null&&s.action.kind()==AvatarAction.Kind.DIVING;}
    public static void clear(UUID owner){
        State s=STATES.remove(owner);if(s!=null){
            Entity actor=WoodHumanManager.active(s.player);if(actor==null)actor=SusanooManager.entity(s.player);
            if(actor!=null)sync(actor,new AvatarAction());
        }AvatarImpactQueue.clear(owner);
    }
    public static void stop(){STATES.clear();DAMAGE.clear();AvatarImpactQueue.stop();}
}
