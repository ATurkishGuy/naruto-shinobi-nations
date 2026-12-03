package org.narutoshinobinations.mod;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class WoodHumanEntity extends Entity implements AvatarVisual {
    private static final EntityDataAccessor<Optional<UUID>> OWNER=SynchedEntityData.defineId(WoodHumanEntity.class,EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(WoodHumanEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> ACTION_START=SynchedEntityData.defineId(WoodHumanEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> IMPACT_AT=SynchedEntityData.defineId(WoodHumanEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> DRAGON_OUT=SynchedEntityData.defineId(WoodHumanEntity.class,EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private AvatarInput input;
    private ServerPlayer serverOwner;
    private int lastControl=-100;
    private boolean leaving;
    public WoodHumanEntity(EntityType<? extends WoodHumanEntity> type,Level level){super(type,level);setMaxUpStep(1);}
    public void setOwner(ServerPlayer p){serverOwner=p;entityData.set(OWNER,Optional.of(p.getUUID()));}
    public Entity owner(){return !level().isClientSide&&serverOwner!=null?serverOwner:entityData.get(OWNER).map(level()::getPlayerByUUID).orElse(null);}
    public boolean isOwnedBy(Entity e){return e!=null&&entityData.get(OWNER).filter(e.getUUID()::equals).isPresent();}
    public void controls(AvatarInput input){this.input=input;lastControl=tickCount;setYRot(input.yaw());}
    @Override protected void defineSynchedData(){entityData.define(OWNER,Optional.empty());entityData.define(ACTION,0);entityData.define(ACTION_START,0L);entityData.define(IMPACT_AT,-1L);entityData.define(DRAGON_OUT,false);}
    @Override public void tick(){
        super.tick();
        if(level().isClientSide)return;
        if(!(owner() instanceof ServerPlayer p)||!p.isAlive()||p.isRemoved()||p.isSpectator()||p.level()!=level()||PlayerBijuuData.activeStage(p)>0||SusanooManager.isActive(p)||!JutsuType.WOOD_HUMAN.hasRequirements(p,false,false)){
            deactivate();return;
        }
        if(p.getVehicle()!=this||tickCount%4==0&&!PlayerSkillData.consumeChakra(p,50)){deactivate();return;}
        // Transformation Speed/Jump training drive the giant itself (the rider's own attributes do nothing here).
        int speedLevel=PlayerSkillData.get(p,SkillType.TRANSFORMATION_SPEED),jumpLevel=PlayerSkillData.get(p,SkillType.TRANSFORMATION_JUMP);
        setMaxUpStep(1+TransformationMovementManager.automaticStepBlocks(speedLevel));
        float forward=0,strafe=0;
        if(input!=null&&tickCount-lastControl<=12){forward=input.forward();strafe=input.strafe();}
        double yaw=Math.toRadians(getYRot());
        Vec3 horizontal=new Vec3(-Math.sin(yaw)*forward+Math.cos(yaw)*strafe,0,Math.cos(yaw)*forward+Math.sin(yaw)*strafe);
        if(horizontal.lengthSqr()>1)horizontal=horizontal.normalize();
        double vertical=getDeltaMovement().y;
        if(onGround()){
            vertical=input!=null&&input.jump()&&tickCount-lastControl<=12?Math.min(4,TransformationMovementManager.jumpMultiplier(jumpLevel,1)):0;
            if(vertical>0&&!AvatarCombatManager.descending(p))AnimeJump.woodTakeoff(p,this);
        }else vertical=Math.max(-4,vertical-.08);
        Vec3 movement=horizontal.scale(.45*TransformationMovementManager.speedMultiplier(speedLevel,1)).add(0,vertical,0);
        if(AvatarCombatManager.descending(p))movement=new Vec3(0,Math.min(-2,vertical),0);
        int steps=Math.max(1,(int)Math.ceil(movement.length()/.5));Vec3 step=movement.scale(1d/steps);
        setDeltaMovement(movement);
        for(int i=0;i<steps;i++){
            Vec3 next=position().add(step);
            if(!level().hasChunkAt(blockPosition().offset((int)Math.floor(next.x-getX()),0,(int)Math.floor(next.z-getZ()))))break;
            move(MoverType.SELF,step);
        }
        if(verticalCollision)setDeltaMovement(getDeltaMovement().multiply(1,0,1));
        p.fallDistance=0;p.setDeltaMovement(Vec3.ZERO);
    }
    public boolean dragonOut(){return entityData.get(DRAGON_OUT);}
    public void setDragonOut(boolean out){entityData.set(DRAGON_OUT,out);}
    /** Where the shoulder dragon (model point 30,96,4) sits, in world space. */
    public Vec3 shoulderPosition(float partial){
        Vec3 local=new Vec3(-30,96,4).scale(29d/128);
        return getPosition(partial).add(local.yRot((float)Math.toRadians(180-getViewYRot(partial))));
    }
    public Vec3 seatPosition(){double yaw=Math.toRadians(getYRot());double forward=29d*21/128;return position().add(-Math.sin(yaw)*forward,29d*103.3/128,Math.cos(yaw)*forward);}
    @Override protected void positionRider(Entity passenger,MoveFunction move){if(hasPassenger(passenger)){Vec3 seat=seatPosition();move.accept(passenger,seat.x,seat.y,seat.z);passenger.fallDistance=0;}}
    @Override protected boolean canAddPassenger(Entity p){return getPassengers().isEmpty()&&isOwnedBy(p);}
    @Override public boolean shouldRiderSit(){return false;}
    @Override public boolean isPickable(){return true;}
    @Override public boolean hurt(DamageSource source,float amount){
        if(level().isClientSide||!Float.isFinite(amount)||amount<=0||!(owner() instanceof ServerPlayer p))return false;
        if(source.getEntity()==p||source.getDirectEntity()==p)return false;
        if(source.getEntity() instanceof LivingEntity attacker&&!AvatarCombatManager.enemy(p,attacker))return false;
        PlayerSkillData.drainChakra(p,(int)Math.min(Integer.MAX_VALUE,Math.ceil((double)amount*100)));
        if(PlayerSkillData.getChakra(p)==0)deactivate();return true;
    }
    public void deactivate(){
        if(leaving)return;leaving=true;
        Entity owner=owner();boolean wasRiding=owner!=null&&owner.getVehicle()==this;ejectPassengers();
        if(owner instanceof ServerPlayer p){
            WoodHumanManager.forget(p.getUUID());AvatarCombatManager.clear(p.getUUID());
            if(wasRiding&&p.isAlive()&&p.level()==level()){
                var safe=level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,blockPosition());
                p.teleportTo(getX(),Math.max(level().getMinBuildHeight()+1,safe.getY()+1),getZ());p.fallDistance=0;
            }
        }
        discard();
    }
    @Override public boolean shouldBeSaved(){return false;}
    @Override public void remove(RemovalReason reason){if(!level().isClientSide&&!leaving){deactivate();return;}super.remove(reason);}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
    public void setAvatarAction(int action,long start,long impactAt){entityData.set(ACTION,action);entityData.set(ACTION_START,start);entityData.set(IMPACT_AT,impactAt);}
    @Override public long avatarImpactAt(){return entityData.get(IMPACT_AT);}
    @Override public int avatarAction(){return entityData.get(ACTION);}
    @Override public long avatarActionStart(){return entityData.get(ACTION_START);}
    @Override public boolean avatarFlying(){return false;}
    // Position delta, not velocity: remote clients do not receive this entity's velocity reliably.
    @Override public boolean avatarMoving(){double dx=getX()-xo,dz=getZ()-zo;return dx*dx+dz*dz>.0004;}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){AvatarAnimations.register(this,controllers);}
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
