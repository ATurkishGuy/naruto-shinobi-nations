package org.narutoshinobinations.mod;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Vector3d;

/** Matches GeckoLib's mirrored-X coordinates and Z/Y/X bone rotation order. */
public final class AvatarKinematics {
    private record Rig(Map<String,JsonObject> bones,JsonObject clips){}
    /** The render thread draws the blade's trail from it while the server strikes with it. */
    private static final Map<String,Rig> CACHE=new java.util.concurrent.ConcurrentHashMap<>();
    private AvatarKinematics(){}
    private static JsonObject read(String file){
        try(var stream=AvatarKinematics.class.getResourceAsStream("/assets/naruto_shinobi_nations/"+file)){
            if(stream==null)throw new IllegalStateException("Missing avatar pose resource "+file);
            try(var reader=new InputStreamReader(stream,StandardCharsets.UTF_8)){return JsonParser.parseReader(reader).getAsJsonObject();}
        }catch(IOException e){throw new IllegalStateException(file,e);}
    }
    private static Rig rig(String name){return rig(name,"");}
    /** clips: SusanooLook.Grip.suffix, the way he fights. */
    private static Rig rig(String n,String clips){return CACHE.computeIfAbsent(n+clips,key->{
        var map=new HashMap<String,JsonObject>();var geo=read("geo/avatars/"+n+".geo.json");
        for(var element:geo.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")){
            var bone=element.getAsJsonObject();map.put(bone.get("name").getAsString(),bone);
        }
        return new Rig(map,read("animations/avatars/"+key+".animation.json").getAsJsonObject("animations"));
    });}
    public static Vec3 fist(Entity actor,ServerPlayer player,int stage,boolean wood,boolean right,String clip,double elapsedTicks){
        Rig rig=rig(wood?"wood_human":"susanoo_"+stage);String side=right?"right":"left";
        return world(actor,player,rig,"hand_"+side,center(rig.bones.get("hand_"+side).getAsJsonArray("cubes").get(0).getAsJsonObject()),elapsedTicks,clip,wood?"arm_"+side:"aim");
    }
    public static boolean hasBlade(int stage,boolean wood){return !wood&&stage>=3&&stage<=6;}
    /** The blade in that hand, grip and point, elapsedTicks into a clip ("slash_1", "cut"). */
    public static Vec3[] blade(SusanooEntity actor,LivingEntity owner,boolean left,String clip,double elapsedTicks){
        int stage=actor.stage();String weapon=SusanooLook.weapon(actor.variant(),stage,left);
        Rig rig=rig("susanoo_"+stage,SusanooLook.of(actor.variant()).grip().suffix);Vec3[] ends=new Vec3[2];
        for(int i=0;i<2;i++){double[] v=AvatarRigMetrics.blade(stage,weapon,left,i==1);ends[i]=world(actor,owner,rig,left?"sword_left":"sword_right",new Vector3d(v[0],v[1],v[2]),elapsedTicks,clip,"aim");}
        return ends;
    }
    /** The drawn string: its upper and lower end on the bow, and the hand that holds it. */
    public static Vec3[] string(SusanooEntity actor,LivingEntity owner,double elapsedTicks){
        Rig rig=rig("susanoo_"+actor.stage());var cubes=rig.bones.get("w_bow_left_string").getAsJsonArray("cubes");Vec3[] all=new Vec3[3];
        for(int i=0;i<2;i++){var cube=cubes.get(i).getAsJsonObject();Vector3d v=center(cube);double half=AvatarPoseSampler.vector(cube.get("size"))[1]/2;
            all[i]=world(actor,owner,rig,"sword_left",v.add(0,i==0?half:-half,0),elapsedTicks,"bow","aim");}
        double[] hand=AvatarPoseSampler.vector(rig.bones.get("sword_right").get("pivot"));
        all[2]=world(actor,owner,rig,"sword_right",new Vector3d(-hand[0],hand[1],hand[2]),elapsedTicks,"bow","aim");return all;
    }
    /** How much of the look a Susanoo bends at the waist for: it neither folds in two nor falls over backwards. */
    public static float bend(float pitch){return net.minecraft.util.Mth.clamp(pitch,-55,68);}
    private static Vector3d center(JsonObject cube){
        double[] origin=AvatarPoseSampler.vector(cube.get("origin")),size=AvatarPoseSampler.vector(cube.get("size"));
        return new Vector3d(-(origin[0]+size[0]/2),origin[1]+size[1]/2,origin[2]+size[2]/2);
    }
    private static Vec3 world(Entity actor,LivingEntity player,Rig rig,String bone,Vector3d local,double elapsedTicks,String name,String aim){
        var clip=rig.clips.getAsJsonObject("animation.avatar."+name).getAsJsonObject("bones");
        Vector3d point=new Vector3d(local);
        matrix(rig,bone,clip,elapsedTicks/20,aim.equals("aim")?bend(player.getXRot()):player.getXRot(),aim).transformPosition(point);
        point.mul(actor.getBbHeight()/128d).rotateY(Math.toRadians(180-player.getYRot()));
        return actor.position().add(point.x,point.y,point.z);
    }
    private static Matrix4d matrix(Rig rig,String name,JsonObject clip,double seconds,float pitch,String aim){
        var bone=rig.bones.get(name);Matrix4d parent=bone.has("parent")?matrix(rig,bone.get("parent").getAsString(),clip,seconds,pitch,aim):new Matrix4d();
        double[] pivot=AvatarPoseSampler.vector(bone.get("pivot"));
        JsonObject channels=clip.getAsJsonObject(name);
        double[] r=AvatarPoseSampler.sample(channels!=null?channels.get("rotation"):bone.get("rotation"),seconds);
        if(name.equals(aim))r[0]+=pitch;
        double x=-pivot[0],y=pivot[1],z=pivot[2];
        return parent.translate(x,y,z).rotateZ(Math.toRadians(r[2])).rotateY(Math.toRadians(-r[1])).rotateX(Math.toRadians(-r[0])).translate(-x,-y,-z);
    }
}
