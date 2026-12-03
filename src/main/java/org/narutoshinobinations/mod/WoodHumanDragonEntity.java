package org.narutoshinobinations.mod;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;

/** An attackable head with a procedural coiling body; not an invulnerable debuff timer. */
public final class WoodHumanDragonEntity extends Entity implements software.bernie.geckolib.animatable.GeoEntity {
    private static final EntityDataAccessor<Integer> TARGET_ID=SynchedEntityData.defineId(WoodHumanDragonEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER_ID=SynchedEntityData.defineId(WoodHumanDragonEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VISUAL_ID=SynchedEntityData.defineId(WoodHumanDragonEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BOUND=SynchedEntityData.defineId(WoodHumanDragonEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RETURNING=SynchedEntityData.defineId(WoodHumanDragonEntity.class,EntityDataSerializers.BOOLEAN);
    /** Wood Human to target distance at which the stretched body snaps and the head flies home. */
    static final double LEASH=48;
    /** Bound targets keep 30 percent of their speed and jump. */
    static final double SLOW_FRACTION=.7;
    private static final Map<UUID,WoodHumanDragonEntity> OWNED=new HashMap<>(),GRABBED=new HashMap<>();
    private static final Map<UUID,Long> GRACE=new HashMap<>();
    private static final UUID SLOW=UUID.fromString("a530fa93-e43a-43a7-90c1-abd0df4f63c7");
    private UUID ownerUuid,targetUuid;
    private ServerPlayer serverOwner;
    private LivingEntity serverTarget;
    private String capturedForm;
    private long boundAt;
    private int returnTicks;
    private float headHealth=100;
    private boolean wasFlying,released;
    private final software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache cache=software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    public WoodHumanDragonEntity(EntityType<? extends WoodHumanDragonEntity> type,Level level){super(type,level);setNoGravity(true);}
    /** Any enemy creature in the same level; the coil is sized from its hitbox. */
    public static boolean canGrapple(ServerPlayer p,LivingEntity target){
        return AvatarCombatManager.enemy(p,target)&&p.level()==target.level();
    }
    public static void launch(ServerPlayer p,WoodHumanEntity wood,LivingEntity target){
        long now=p.level().getGameTime();
        if(GRABBED.containsKey(target.getUUID())||GRACE.getOrDefault(target.getUUID(),0L)>now)return;
        WoodHumanDragonEntity e=ModEntities.WOOD_HUMAN_DRAGON.get().create(p.serverLevel());if(e==null)return;
        GRACE.entrySet().removeIf(entry->entry.getValue()<=now);
        e.serverOwner=p;e.serverTarget=target;e.capturedForm=form(target);e.ownerUuid=p.getUUID();e.targetUuid=target.getUUID();e.entityData.set(TARGET_ID,target.getId());e.entityData.set(OWNER_ID,wood.getId());
        Entity visual=target instanceof ServerPlayer player&&SusanooManager.entity(player)!=null?SusanooManager.entity(player):target;
        e.entityData.set(VISUAL_ID,visual.getId());
        e.setPos(wood.position().add(0,20,0));
        if(p.serverLevel().addFreshEntity(e)){OWNED.put(p.getUUID(),e);GRABBED.put(target.getUUID(),e);wood.setDragonOut(true);}
    }
    public Entity target(){return !level().isClientSide&&serverTarget!=null?serverTarget:level().getEntity(entityData.get(TARGET_ID));}
    private static String form(LivingEntity target){
        if(target instanceof ServerPlayer p)return PlayerBijuuData.type(p)+":"+PlayerBijuuData.activeStage(p)+":"+SusanooManager.stage(p);
        if(target instanceof BijuuEntity b)return b.bijuuType()+":"+b.formStage();
        return "none";
    }
    public Entity visualTarget(){Entity visual=level().getEntity(entityData.get(VISUAL_ID));return visual==null?target():visual;}
    public Entity wood(){return level().getEntity(entityData.get(OWNER_ID));}
    public boolean bound(){return entityData.get(BOUND);}
    public boolean returning(){return entityData.get(RETURNING);}
    @Override protected void defineSynchedData(){entityData.define(TARGET_ID,-1);entityData.define(OWNER_ID,-1);entityData.define(VISUAL_ID,-1);entityData.define(BOUND,false);entityData.define(RETURNING,false);}
    @Override public void tick(){
        super.tick();if(!(level() instanceof ServerLevel level))return;
        ServerPlayer p=serverOwner;
        WoodHumanEntity woodHuman=p==null?null:WoodHumanManager.active(p);
        if(p==null||p.isRemoved()||!p.isAlive()||woodHuman==null){release();return;}
        if(returning()){
            // The body never detaches: the head reels back along it into the shoulder.
            Vec3 delta=woodHuman.shoulderPosition(1).subtract(position());
            if(delta.length()<2.5||++returnTicks>100){release();return;}
            setPos(position().add(delta.normalize().scale(Math.min(3,delta.length()))));setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
            return;
        }
        Entity raw=target();
        if(!(raw instanceof LivingEntity target)||target.isRemoved()||!Objects.equals(capturedForm,form(target))||!canGrapple(p,target)
                ||woodHuman.position().distanceToSqr(target.position())>LEASH*LEASH||!bound()&&tickCount>150){retract();return;}
        Entity visual=visualTarget();
        if(!bound()){
            Vec3 center=visual.getBoundingBox().getCenter(),delta=center.subtract(position());
            Vec3 next=position().add(delta.normalize().scale(Math.min(2,delta.length())));
            BlockHitResult block=level.clip(new ClipContext(position(),next,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this));
            if(block.getType()==HitResult.Type.BLOCK){retract();return;}
            setPos(next);setYRot((float)(Math.toDegrees(Math.atan2(-delta.x,delta.z))));
            if(visual.getBoundingBox().inflate(2).contains(next)){entityData.set(BOUND,true);boundAt=level.getGameTime();
                if(target instanceof ServerPlayer player)wasFlying=player.getAbilities().flying;
                var speed=target.getAttribute(Attributes.MOVEMENT_SPEED);if(speed!=null){speed.removeModifier(SLOW);speed.addTransientModifier(new AttributeModifier(SLOW,"Wood dragon restraint",-SLOW_FRACTION,AttributeModifier.Operation.MULTIPLY_TOTAL));}
            }
        }else{
            // The head is intentionally outside the body, so another player can break it.
            setPos(target.getX()+visual.getBbWidth()*.6+1,target.getY()+visual.getBbHeight()*.75,target.getZ());
            if(target instanceof ServerPlayer player){
                if(player.getAbilities().flying){player.getAbilities().flying=false;player.onUpdateAbilities();}
                // 2 percent of the victim's maximum per second flows to the owner, who may overfill.
                if((level.getGameTime()-boundAt)%20==0)PlayerSkillData.absorbChakra(p,PlayerSkillData.drainChakra(player,(int)Math.ceil(PlayerSkillData.getMaxChakra(player)*.02d)));
            }else if((level.getGameTime()-boundAt)%20==0){PlayerSkillData.absorbChakra(p,EntityChakra.drain(target,(int)Math.ceil(EntityChakra.max(target)*.02d)));target.hurt(p.damageSources().indirectMagic(this,p),20);}
        }
    }
    public void reduceJump(LivingEntity target){if(bound()&&target.getDeltaMovement().y>0)target.setDeltaMovement(target.getDeltaMovement().multiply(1,1-SLOW_FRACTION,1));}
    public static void onJump(LivingEntity target){var e=GRABBED.get(target.getUUID());if(e!=null)e.reduceJump(target);}
    /** Lets go of the target and reels the head back; the entity is removed once it reaches the shoulder. */
    public void retract(){
        if(released||returning())return;
        freeTarget();entityData.set(RETURNING,true);
    }
    private void freeTarget(){
        Entity raw=target();if(raw instanceof LivingEntity target){
            var speed=target.getAttribute(Attributes.MOVEMENT_SPEED);if(speed!=null)speed.removeModifier(SLOW);
            if(target instanceof ServerPlayer player&&wasFlying&&player.getAbilities().mayfly){player.getAbilities().flying=true;player.onUpdateAbilities();}
            GRACE.put(target.getUUID(),level().getGameTime()+100);
        }
        entityData.set(BOUND,false);
        if(targetUuid!=null)GRABBED.remove(targetUuid,this);
    }
    public void release(){
        if(released)return;
        if(!returning())freeTarget();
        released=true;
        if(wood() instanceof WoodHumanEntity woodHuman)woodHuman.setDragonOut(false);
        if(ownerUuid!=null)OWNED.remove(ownerUuid,this);if(targetUuid!=null)GRABBED.remove(targetUuid,this);discard();
    }
    /** Right-click recall: the head lets go and flies home along the body. */
    public static boolean recallOwner(UUID owner){var e=OWNED.get(owner);if(e==null)return false;e.retract();return true;}
    public static boolean releaseOwner(UUID owner){var e=OWNED.get(owner);if(e==null)return false;e.release();return true;}
    public static void releasePlayer(UUID id){releaseOwner(id);var e=GRABBED.get(id);if(e!=null)e.release();}
    public static void stop(){for(var e:new ArrayList<>(OWNED.values()))e.release();OWNED.clear();GRABBED.clear();GRACE.clear();}
    @Override public void remove(RemovalReason reason){if(!level().isClientSide&&!released){release();return;}super.remove(reason);}
    @Override public boolean hurt(DamageSource source,float amount){
        if(level().isClientSide||!Float.isFinite(amount)||amount<=0||source.getEntity()!=null&&source.getEntity()==wood())return false;
        headHealth-=amount;if(headHealth<=0)release();return true;
    }
    @Override public boolean isPickable(){return true;}
    @Override public boolean shouldBeSaved(){return false;}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
    @Override public void registerControllers(software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new software.bernie.geckolib.core.animation.AnimationController<>(this,"jaw",0,state->state.setAndContinue(software.bernie.geckolib.core.animation.RawAnimation.begin().thenLoop("animation.avatar.idle"))));
    }
    @Override public software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
