package org.narutoshinobinations.mod.client;

import java.util.*;
import com.google.gson.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.narutoshinobinations.mod.AvatarVisual;
import software.bernie.geckolib.model.GeoModel;

/** Sample exported keyframes against the synchronized server clock, including late trackers. */
public final class AvatarAnimationState {
    private static final Map<ResourceLocation,JsonObject> CACHE=new HashMap<>();
    private AvatarAnimationState(){}
    public static void clear(){CACHE.clear();}
    public static <T extends Entity & AvatarVisual> void align(T entity,GeoModel<T> model,float partial){
        int action=entity.avatarAction();if(action<=0||action>5)return;
        String name=switch(action){case 1->"left_punch";case 2->"right_punch";case 3->"dive_prepare";case 4->"dive";default->"recover";};
        ResourceLocation location=model.getAnimationResource(entity);
        JsonObject root=CACHE.computeIfAbsent(location,id->{
            try(var reader=Minecraft.getInstance().getResourceManager().openAsReader(id)){return JsonParser.parseReader(reader).getAsJsonObject();}
            catch(Exception e){throw new IllegalStateException("Missing avatar animation "+id,e);}
        });
        JsonObject clip=root.getAsJsonObject("animations").getAsJsonObject("animation.avatar."+name);
        double now=entity.level().getGameTime()+partial,seconds=Math.max(0,now-entity.avatarActionStart())/20d;
        // A connected strike freezes on the contact pose, then blends back to the clip's guard pose (t=0).
        long impact=entity.avatarImpactAt();double retract=0;
        if((action==1||action==2)&&impact>=0&&now>=impact){
            seconds=Math.max(0,impact-entity.avatarActionStart())/20d;
            double t=(now-impact-org.narutoshinobinations.mod.AvatarCombatRules.IMPACT_HOLD)/org.narutoshinobinations.mod.AvatarCombatRules.IMPACT_RETRACT;
            t=Math.max(0,Math.min(1,t));retract=t*t*(3-2*t);
        }
        for(var entry:clip.getAsJsonObject("bones").entrySet()){
            var bone=model.getAnimationProcessor().getBone(entry.getKey());var rotation=entry.getValue().getAsJsonObject().get("rotation");if(bone==null||rotation==null)continue;
            double[] r=org.narutoshinobinations.mod.AvatarPoseSampler.sample(rotation,seconds);
            if(retract>0){double[] g=org.narutoshinobinations.mod.AvatarPoseSampler.sample(rotation,0);for(int i=0;i<3;i++)r[i]+=(g[i]-r[i])*retract;}
            if((action==1||action==2)&&entry.getKey().equals(action==1?"arm_left":"arm_right")){
                Entity owner=entity instanceof org.narutoshinobinations.mod.SusanooEntity s?s.owner():entity instanceof org.narutoshinobinations.mod.WoodHumanEntity w?w.owner():null;
                if(owner!=null)r[0]+=owner.getXRot();
            }
            bone.setRotX((float)Math.toRadians(-r[0]));bone.setRotY((float)Math.toRadians(-r[1]));bone.setRotZ((float)Math.toRadians(r[2]));
        }
    }
    private static double[] sample(JsonElement rotation,double seconds){
        if(rotation.isJsonArray())return vector(rotation);
        var entries=new ArrayList<>(rotation.getAsJsonObject().entrySet());entries.sort(Comparator.comparingDouble(e->Double.parseDouble(e.getKey())));
        var first=entries.get(0);if(seconds<=Double.parseDouble(first.getKey()))return vector(first.getValue());
        for(int i=1;i<entries.size();i++){
            var prev=entries.get(i-1);var next=entries.get(i);double stop=Double.parseDouble(next.getKey());
            if(seconds<=stop){double start=Double.parseDouble(prev.getKey()),t=(seconds-start)/(stop-start);double[] a=vector(prev.getValue()),b=vector(next.getValue());
                return new double[]{a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t,a[2]+(b[2]-a[2])*t};}
        }return vector(entries.get(entries.size()-1).getValue());
    }
    private static double[] vector(JsonElement e){var a=e.getAsJsonArray();return new double[]{a.get(0).getAsDouble(),a.get(1).getAsDouble(),a.get(2).getAsDouble()};}
}
