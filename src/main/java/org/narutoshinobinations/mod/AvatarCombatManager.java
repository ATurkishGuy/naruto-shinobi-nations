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
        Vec3 previousFist;
        double diveStartY;
        /** A click made during a blow asks for the next one; cut: the mountain cut. */
        boolean queued,cut,left;
        float weight=1;
        State(ServerPlayer player){this.player=player;}
    }
    private AvatarCombatManager(){}
    public static boolean scriptedDamage(ServerPlayer p){return DAMAGE.contains(p.getUUID());}
    public static boolean eligible(ServerPlayer p){return p.isAlive()&&(WoodHumanManager.active(p)!=null||SusanooManager.stage(p)>0);}
    public static boolean acceptInput(ServerPlayer p,AvatarInput input){
        if(!input.valid()||!eligible(p)||p.isSpectator())return false;
        State s=STATES.computeIfAbsent(p.getUUID(),id->new State(p));
        if(input.sequence()<=s.sequence)return false;
        s.queued|=input.attackHeld()&&!s.input.attackHeld();s.cut|=input.cut();s.left|=input.dragonPressed();
        s.sequence=input.sequence();s.received=p.level().getGameTime();
        s.input=new AvatarInput(Mth.clamp(input.strafe(),-1,1),Mth.clamp(input.forward(),-1,1),
                Mth.wrapDegrees(input.yaw()),Mth.clamp(input.pitch(),-90,90),input.jump(),input.attackHeld(),input.shiftHeld(),input.dragonPressed()&&WoodHumanManager.active(p)==null,input.sequence());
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
            boolean blade=AvatarKinematics.hasBlade(stage,isWood);
            if(s.cut&&stage==6&&s.action.free(now)&&onlyIfPaid(p,SusanooCut.COST)){
                s.action.set(AvatarAction.Kind.CUT,now);s.queued=false;s.serial++;s.hit.clear();
            }
            s.cut=false;
            if(blade)leftHand(s,((SusanooEntity)actor).variant(),stage,now);s.left=false;
            boolean dive=s.input.shiftHeld()&&(isWood||AvatarCombatRules.canDive(stage))&&!onGround(p,actor);
            if(blade&&!dive&&(s.queued||s.input.attackHeld())&&s.action.startSlash(now)){
                s.queued=false;s.serial++;s.hit.clear();s.weight=AvatarCombatRules.slashWeight(s.action.slash());
            }else if(s.action.idle()&&s.input.attackHeld()&&(isWood||AvatarCombatRules.canPunch(stage))){
                s.queued=false;s.weight=1;
                if(dive){
                    s.action.set(AvatarAction.Kind.DIVE_PREPARE,now);s.diveStartY=(isWood?actor:p).getY();
                }else if(!isWood&&stage<3)s.action.startFist(now);
                else s.action.startPunch(now);
                s.serial++;s.hit.clear();s.previousFist=null;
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
            if(s.action.slash()>0)slash(s,(SusanooEntity)actor,stage,s.action.elapsed(now));
            if(s.action.kind()==AvatarAction.Kind.CUT&&s.action.elapsed(now)==AvatarCombatRules.CUT_RELEASE)SusanooCut.launch(p,((SusanooEntity)actor).variant(),s.serial);
            if(s.action.kind()==AvatarAction.Kind.BOW&&s.action.elapsed(now)==AvatarCombatRules.BOW_RELEASE)SusanooShot.launch(p,(SusanooEntity)actor,true,s.serial);
            if(s.action.kind()==AvatarAction.Kind.THROW&&s.action.elapsed(now)==AvatarCombatRules.THROW_RELEASE)SusanooShot.launch(p,(SusanooEntity)actor,false,s.serial);
            if(s.action.punching()){
                long elapsed=s.action.elapsed(now);
                Vec3 fist=fist(actor,p,stage,isWood,s.action.kind(),elapsed);
                // The fist/blade travels until it meets a target or the ground, then stops there.
                boolean early=!contact&&!s.action.contacted()&&elapsed>=AvatarCombatRules.STRIKE_START&&elapsed<AvatarCombatRules.CONTACT_TICK;
                if(elapsed==AvatarCombatRules.STRIKE_START-1)AvatarSounds.swing(level,fist,false,isWood);
                if(contact||early){
                    Vec3 expectedPrevious=fist(actor,p,stage,isWood,s.action.kind(),Math.max(0,s.action.elapsed(now)-1));
                    Vec3 previous=s.previousFist==null?expectedPrevious:s.previousFist;
                    // A teleport/high-speed discontinuity is not a swept punch through the intervening world.
                    double maxSweep=Math.max(4,actor.getBbHeight()*.5+2);
                    // Compare against last frame's authored pose in the current actor frame.
                    // Fast authored arm extension is legitimate; unexplained actor displacement is not.
                    if(previous.distanceToSqr(expectedPrevious)<=maxSweep*maxSweep){
                        BlockHitResult block=level.clip(new ClipContext(previous,fist,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,actor));
                        Vec3 groundAt=block.getType()==HitResult.Type.BLOCK?block.getLocation():null;
                        Vec3 contactPoint=groundAt!=null?groundAt:fist;
                        boolean hit=punch(s,actor,previous,contactPoint,stage,isWood,1);
                        if(contact)hit|=aimHit(s,actor,stage,isWood,null);
                        if(groundAt!=null)AvatarImpactQueue.enqueue(level,p,groundAt,2,s.serial);
                        if(hit||groundAt!=null){
                            s.action.impact(now);
                            if(hit)AvatarSounds.hit(level,contactPoint,false,isWood);
                            else AvatarSounds.ground(level,groundAt,isWood);
                        }
                    }
                }
                s.previousFist=fist;
            }
            sync(actor,s.action);
        }
        SusanooCut.tick(level);SusanooShot.tick(level);
    }
    private static boolean onlyIfPaid(ServerPlayer p,int cost){
        if(PlayerSkillData.consumeChakra(p,ShinobiArmorSet.susanooCost(p,cost)))return true;
        p.displayClientMessage(ModText.text("message.not_enough_chakra"),true);return false;
    }
    /** Right button, stage 3 on: Sasuke's and Indra's bow, Obito's shuriken; Itachi's mirror stays up as long as it is held. */
    static void leftHand(State s,String user,int stage,long now){
        String item=SusanooLook.weapon(user,stage,true);var kind=s.action.kind();
        if(item.equals("mirror")){
            boolean up=kind==AvatarAction.Kind.MIRROR;
            if(up&&(!s.input.dragonPressed()||s.action.elapsed(now)%20==19&&!onlyIfPaid(s.player,YataMirror.PER_SECOND)))s.action.clear();
            else if(!up&&s.input.dragonPressed()&&!s.input.attackHeld()&&s.action.free(now)&&onlyIfPaid(s.player,YataMirror.PER_SECOND))s.action.set(AvatarAction.Kind.MIRROR,now);
            if(s.action.kind()==AvatarAction.Kind.MIRROR)YataMirror.tick(s.player);
            return;
        }
        boolean bow=item.equals("bow");
        if(!bow&&!item.equals("shuriken")||!s.left&&!s.input.dragonPressed()||!s.action.free(now))return;
        if(!onlyIfPaid(s.player,!bow?SusanooShot.SHURIKEN_COST:user.equals("indra")&&stage==6?OtsutsukiTechniques.Art.INDRA_ARROW.chakra:SusanooShot.ARROW_COST))return;
        s.action.set(bow?AvatarAction.Kind.BOW:AvatarAction.Kind.THROW,now);s.queued=false;s.serial++;s.hit.clear();
        if(bow)AvatarSounds.draw(s.player.serverLevel(),s.player.position().add(0,4,0));
    }
    static boolean mirrorUp(ServerPlayer p){State s=STATES.get(p.getUUID());return s!=null&&s.action.kind()==AvatarAction.Kind.MIRROR;}
    /** One tick of a sword blow: the blades themselves, followed in small steps, cut what they pass through; how wide and how far goes by the blow's shape. */
    static void slash(State s,SusanooEntity actor,int stage,long elapsed){
        ServerPlayer p=s.player;ServerLevel level=p.serverLevel();int blow=s.action.slash();String clip="slash_"+blow;
        var grip=SusanooLook.of(actor.variant()).grip();var shape=grip.shape(blow);boolean first=!grip.cuts(blow,false);
        if(elapsed==AvatarCombatRules.slashFrom(blow)-1)AvatarSounds.swing(level,AvatarKinematics.blade(actor,p,first,clip,elapsed)[1],true,false);
        if(elapsed<AvatarCombatRules.slashFrom(blow)||elapsed>AvatarCombatRules.slashTo(blow))return;
        boolean before=!s.hit.isEmpty();Vec3 ground=null;
        for(int hand=0;hand<2;hand++)if(grip.cuts(blow,hand==1))for(int i=1;i<=8;i++){
            Vec3[] edge=AvatarKinematics.blade(actor,p,hand==1,clip,elapsed-1+i/8d);
            punch(s,actor,edge[0],edge[0].lerp(edge[1],shape.further),stage,false,shape.wide);
            if(ground==null){
                BlockHitResult block=level.clip(new ClipContext(edge[0],edge[1],ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,actor));
                if(block.getType()==HitResult.Type.BLOCK)ground=block.getLocation();
            }
        }
        if(elapsed==AvatarCombatRules.slashFrom(blow)+2){aimHit(s,actor,stage,false,shape);if(shape.fan>0)fan(s,actor,stage,shape);}
        if(!before&&!s.hit.isEmpty())AvatarSounds.hit(level,p.position().add(p.getLookAngle().scale(4)),true,false);
        if(ground!=null)AvatarImpactQueue.enqueue(level,p,ground,stage==6?5:2,s.serial);
    }
    private static double reach(SusanooEntity actor,int stage){return AvatarRigMetrics.reach(stage,SusanooLook.weapon(actor.variant(),stage,false),actor.getBbHeight());}
    /** A sweep takes everyone in the fan before him, along the slope he looks down. */
    private static void fan(State s,SusanooEntity actor,int stage,SusanooLook.Shape shape){
        ServerPlayer p=s.player;Vec3 from=aimOrigin(actor,p,stage,false),look=p.getViewVector(1);double reach=reach(actor,stage)*shape.further,slope=look.y/Math.max(.2,look.horizontalDistance());
        for(LivingEntity target:enemies(p,new AABB(from,from).inflate(reach,from.y-actor.getY()+reach,reach))){
            AABB body=body(target);double x=body.getCenter().x-from.x,z=body.getCenter().z-from.z,far=Math.sqrt(x*x+z*z),level=from.y+slope*far,thick=Math.max(2,actor.getBbHeight()*.12);
            if(far>reach||level+thick<body.minY||level-thick>body.maxY)continue;
            if(Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-x,z))-p.getYRot()))<=shape.fan)hit(s,target,damage(p,stage,false)*s.weight,new Vec3(x,0,z),false);
        }
    }
    private static boolean onGround(ServerPlayer p,Entity actor){return actor instanceof WoodHumanEntity?actor.onGround():p.onGround();}
    static Vec3 punchOrigin(Entity actor,ServerPlayer p,boolean wood){
        return actor.position().add(0,AvatarRigMetrics.get(wood?6:SusanooManager.stage(p),wood).shoulderHeight(),0);
    }
    private static Vec3 fist(Entity actor,ServerPlayer p,int stage,boolean wood,AvatarAction.Kind kind,long elapsed){
        boolean right=kind==AvatarAction.Kind.RIGHT_PUNCH||kind==AvatarAction.Kind.OVERHEAD||kind==AvatarAction.Kind.HOOK&&stage==1;
        return AvatarKinematics.fist(actor,p,stage,wood,right,AvatarAction.clip(kind.ordinal()),elapsed);
    }
    /** @return whether any enemy was struck by the swept segment */
    private static boolean punch(State s,Entity actor,Vec3 from,Vec3 to,int stage,boolean wood,double width){
        double wide=Math.max(1.5,wood?0:actor.getBbHeight()*.05)*width;boolean any=false;
        for(LivingEntity target:enemies(s.player,new AABB(from,to).inflate(wide))){
            AABB expanded=body(target).inflate(wide);
            if(target!=actor&&(expanded.contains(from)||expanded.contains(to)||expanded.clip(from,to).isPresent())){hit(s,target,damage(s.player,stage,wood)*s.weight,to.subtract(from),false);any=true;}
        }
        return any;
    }
    /** Whoever a blow there may hurt; one inside a Susanoo is met at the giant's body, not only at his own feet. */
    static List<LivingEntity> enemies(ServerPlayer p,AABB box){
        var found=p.serverLevel().getEntitiesOfClass(LivingEntity.class,box,t->enemy(p,t));
        for(ServerPlayer other:p.serverLevel().players())
            if(SusanooManager.entity(other)!=null&&!found.contains(other)&&body(other).intersects(box)&&enemy(p,other))found.add(other);
        return found;
    }
    static AABB body(LivingEntity t){
        Entity giant=t instanceof ServerPlayer p?SusanooManager.entity(p):null;return giant==null?t.getBoundingBox():giant.getBoundingBox();
    }
    /** Hits what the owner's crosshair points at, so a punch that visually lands in front of the camera connects. */
    private static boolean aimHit(State s,Entity actor,int stage,boolean wood,SusanooLook.Shape shape){
        ServerPlayer p=s.player;ServerLevel level=p.serverLevel();
        Vec3 from=aimOrigin(actor,p,stage,wood),look=p.getViewVector(1);
        double eye=Math.max(0,from.y-actor.getY()),horizontal=shape==null?Math.max(AvatarCombatRules.reach(stage,wood),actor.getBbHeight()*.9):reach((SusanooEntity)actor,stage)*shape.further;
        Vec3 to=from.add(look.scale(Math.sqrt(eye*eye+horizontal*horizontal)));
        BlockHitResult block=level.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        if(block.getType()==HitResult.Type.BLOCK)to=block.getLocation();
        EntityHitResult target=net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(level,p,from,to,
                new AABB(from,to).inflate(2),t->t instanceof LivingEntity living&&t!=actor&&enemy(p,living),1);
        if(target==null)return false;
        hit(s,(LivingEntity)target.getEntity(),damage(p,stage,wood)*s.weight,look,false);return true;
    }
    /** Server mirror of AvatarViewState's first-person eye; stages 2-4 keep the player's own eye. */
    static Vec3 aimOrigin(Entity actor,ServerPlayer p,int stage,boolean wood){
        if(!wood&&stage<5)return p.getEyePosition().add(0,SusanooEntity.playerVisualOffset(stage),0);
        Entity frame=wood?actor:p;double h=actor.getBbHeight(),forward=h*(wood?.075:SusanooEntity.EYE_AHEAD),yaw=Math.toRadians(p.getYRot());
        return new Vec3(frame.getX()-Math.sin(yaw)*forward,frame.getY()+h*(wood?.84:SusanooEntity.EYE),frame.getZ()+Math.cos(yaw)*forward);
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
        if(s.hit.add(target.getUUID()))strike(s.player,target,damage,away,dive);
    }
    static void strike(ServerPlayer p,LivingEntity target,float damage,Vec3 away,boolean dive){
        DAMAGE.add(p.getUUID());boolean applied;
        try{applied=target.hurt(p.damageSources().playerAttack(p),damage);}finally{DAMAGE.remove(p.getUUID());}
        if(applied){Vec3 direction=new Vec3(away.x,0,away.z).normalize();target.knockback(dive?1.2:.8,-direction.x,-direction.z);
            target.setDeltaMovement(target.getDeltaMovement().add(0,dive?.5:.2,0));target.hurtMarked=true;
            if(SusanooManager.burning(p))AmaterasuManager.ignite(target,p.getUUID());}
    }
    public static boolean enemy(ServerPlayer p,LivingEntity t){
        return t!=p&&t.isAlive()&&!t.isSpectator()&&!p.isAlliedTo(t)&&!t.isAlliedTo(p)   // a pet knows its master, he does not know it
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
    public static void stop(){STATES.clear();DAMAGE.clear();SusanooCut.stop();SusanooShot.stop();AvatarImpactQueue.stop();}
}
