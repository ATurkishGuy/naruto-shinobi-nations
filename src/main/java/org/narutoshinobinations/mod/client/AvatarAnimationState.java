package org.narutoshinobinations.mod.client;

import java.util.*;
import com.google.gson.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.narutoshinobinations.mod.AvatarVisual;
import software.bernie.geckolib.model.GeoModel;

/** Sample exported keyframes against the synchronized server clock, including late trackers. */
public final class AvatarAnimationState {
    private static final Map<ResourceLocation,JsonObject> CACHE=new HashMap<>();
    private AvatarAnimationState(){}
    public static void clear(){CACHE.clear();}
    public static <T extends Entity & AvatarVisual> void align(T entity,GeoModel<T> model,float partial){
        int action=entity.avatarAction();boolean susanoo=entity instanceof org.narutoshinobinations.mod.SusanooEntity;double clock=entity.level().getGameTime()+partial;
        if(action>0)pose(entity,model,action,susanoo,clock);
        if(susanoo)ease((org.narutoshinobinations.mod.SusanooEntity)(Entity)entity,model,action==0?-1-((org.narutoshinobinations.mod.SusanooEntity)entity).stage():entity.avatarActionStart()*16+action,action>0,clock);
    }
    private static <T extends Entity & AvatarVisual> void pose(T entity,GeoModel<T> model,int action,boolean susanoo,double now){
        String name=org.narutoshinobinations.mod.AvatarAction.clip(action);
        ResourceLocation location=model.getAnimationResource(entity);
        JsonObject root=CACHE.computeIfAbsent(location,id->{
            try(var reader=Minecraft.getInstance().getResourceManager().openAsReader(id)){return JsonParser.parseReader(reader).getAsJsonObject();}
            catch(Exception e){throw new IllegalStateException("Missing avatar animation "+id,e);}
        });
        JsonObject clip=root.getAsJsonObject("animations").getAsJsonObject("animation.avatar."+name);
        double seconds=Math.max(0,now-entity.avatarActionStart())/20d;
        // A connected strike freezes on the contact pose, then blends back to the clip's guard pose (t=0).
        long impact=entity.avatarImpactAt();double retract=0;
        if((action==1||action==2||action>11)&&impact>=0&&now>=impact){
            seconds=Math.max(0,impact-entity.avatarActionStart())/20d;
            double t=(now-impact-org.narutoshinobinations.mod.AvatarCombatRules.IMPACT_HOLD)/org.narutoshinobinations.mod.AvatarCombatRules.IMPACT_RETRACT;
            t=Math.max(0,Math.min(1,t));retract=t*t*(3-2*t);
        }
        for(var entry:clip.getAsJsonObject("bones").entrySet()){
            var bone=model.getAnimationProcessor().getBone(entry.getKey());var rotation=entry.getValue().getAsJsonObject().get("rotation");if(bone==null||rotation==null)continue;
            double[] r=org.narutoshinobinations.mod.AvatarPoseSampler.sample(rotation,seconds);
            if(retract>0){double[] g=org.narutoshinobinations.mod.AvatarPoseSampler.sample(rotation,0);for(int i=0;i<3;i++)r[i]+=(g[i]-r[i])*retract;}
            if(susanoo){
                Entity owner=((org.narutoshinobinations.mod.SusanooEntity)(Entity)entity).owner();
                if(owner!=null&&entry.getKey().equals("aim")&&(action<3||action>5))r[0]+=org.narutoshinobinations.mod.AvatarKinematics.bend(owner.getXRot());
            }else if((action==1||action==2)&&entry.getKey().equals(action==1?"arm_left":"arm_right")){
                Entity owner=entity instanceof org.narutoshinobinations.mod.WoodHumanEntity w?w.owner():null;
                if(owner!=null)r[0]+=owner.getXRot();
            }
            bone.setRotX((float)Math.toRadians(-r[0]));bone.setRotY((float)Math.toRadians(-r[1]%360));bone.setRotZ((float)Math.toRadians(r[2]));
        }
    }
    /** A Susanoo's bones as last drawn, and those it is easing away from since its action changed. */
    private static final class Ease{final Map<String,Quaternionf> last=new HashMap<>();Map<String,Quaternionf> from=Map.of();long key=Long.MIN_VALUE;double at,over;}
    private static final Map<Entity,Ease> EASES=new WeakHashMap<>();
    /** Every blow starts where the body is, not where its clip would have it: no jump between blows, or back to standing. */
    private static void ease(org.narutoshinobinations.mod.SusanooEntity entity,GeoModel<?> model,long key,boolean acting,double now){
        Ease e=EASES.computeIfAbsent(entity,x->new Ease());
        if(e.key!=key){e.from=new HashMap<>(e.last);e.key=key;e.at=now;e.over=acting?Math.max(1,Math.min(3.4,entity.avatarActionStart()+3.4-now)):7;}
        float part=(float)Math.max(0,Math.min(1,(now-e.at)/e.over));
        for(var bone:model.getAnimationProcessor().getRegisteredBones()){
            Quaternionf q=new Quaternionf().rotationZYX(bone.getRotZ(),bone.getRotY(),bone.getRotX()),was=e.from.get(bone.getName());
            if(part<1&&was!=null){
                q=new Quaternionf(was).slerp(q,part*part*(3-2*part));Vector3f r=ShinobiJumpPose.eulerZYX(q,new Vector3f());
                bone.setRotX(r.x);bone.setRotY(r.y);bone.setRotZ(r.z);
            }
            e.last.put(bone.getName(),q);
        }
    }
}
