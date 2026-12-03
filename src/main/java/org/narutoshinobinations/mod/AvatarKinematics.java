package org.narutoshinobinations.mod;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Vector3d;

/** Matches GeckoLib's mirrored-X coordinates and Z/Y/X bone rotation order. */
public final class AvatarKinematics {
    private record Rig(Map<String,JsonObject> bones,JsonObject clips){}
    private static final Map<String,Rig> CACHE=new HashMap<>();
    private AvatarKinematics(){}
    private static JsonObject read(String file){
        try(var stream=AvatarKinematics.class.getResourceAsStream("/assets/naruto_shinobi_nations/"+file)){
            if(stream==null)throw new IllegalStateException("Missing avatar pose resource "+file);
            try(var reader=new InputStreamReader(stream,StandardCharsets.UTF_8)){return JsonParser.parseReader(reader).getAsJsonObject();}
        }catch(IOException e){throw new IllegalStateException(file,e);}
    }
    private static Rig rig(String name){return CACHE.computeIfAbsent(name,n->{
        var map=new HashMap<String,JsonObject>();var geo=read("geo/avatars/"+n+".geo.json");
        for(var element:geo.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")){
            var bone=element.getAsJsonObject();map.put(bone.get("name").getAsString(),bone);
        }
        return new Rig(map,read("animations/avatars/"+n+".animation.json").getAsJsonObject("animations"));
    });}
    public static Vec3 fist(Entity actor,ServerPlayer player,int stage,boolean wood,boolean right,double elapsedTicks){
        Rig rig=rig(wood?"wood_human":"susanoo_"+stage);String side=right?"right":"left";
        return world(actor,player,rig,"hand_"+side,center(rig.bones.get("hand_"+side).getAsJsonArray("cubes").get(0).getAsJsonObject()),elapsedTicks,side);
    }
    public static boolean hasBlade(int stage,boolean wood){return !wood&&stage>=2&&stage<=6&&rig("susanoo_"+stage).bones.containsKey("sword_left");}
    /** The katana point: the sword cube farthest from its grip pivot, posed like the fist. */
    public static Vec3 bladeTip(Entity actor,ServerPlayer player,int stage,boolean right,double elapsedTicks){
        Rig rig=rig("susanoo_"+stage);String side=right?"right":"left";var sword=rig.bones.get("sword_"+side);
        double[] pivot=AvatarPoseSampler.vector(sword.get("pivot"));Vector3d grip=new Vector3d(-pivot[0],pivot[1],pivot[2]),tip=grip;
        for(var element:sword.getAsJsonArray("cubes")){Vector3d c=center(element.getAsJsonObject());if(c.distanceSquared(grip)>tip.distanceSquared(grip))tip=c;}
        return world(actor,player,rig,"sword_"+side,tip,elapsedTicks,side);
    }
    private static Vector3d center(JsonObject cube){
        double[] origin=AvatarPoseSampler.vector(cube.get("origin")),size=AvatarPoseSampler.vector(cube.get("size"));
        return new Vector3d(-(origin[0]+size[0]/2),origin[1]+size[1]/2,origin[2]+size[2]/2);
    }
    private static Vec3 world(Entity actor,ServerPlayer player,Rig rig,String bone,Vector3d local,double elapsedTicks,String side){
        var clip=rig.clips.getAsJsonObject("animation.avatar."+side+"_punch").getAsJsonObject("bones");
        Vector3d point=new Vector3d(local);
        matrix(rig,bone,clip,elapsedTicks/20,player.getXRot(),side).transformPosition(point);
        point.mul(actor.getBbHeight()/128d).rotateY(Math.toRadians(180-player.getYRot()));
        return actor.position().add(point.x,point.y,point.z);
    }
    private static Matrix4d matrix(Rig rig,String name,JsonObject clip,double seconds,float pitch,String side){
        var bone=rig.bones.get(name);Matrix4d parent=bone.has("parent")?matrix(rig,bone.get("parent").getAsString(),clip,seconds,pitch,side):new Matrix4d();
        double[] pivot=AvatarPoseSampler.vector(bone.get("pivot"));
        JsonObject channels=clip.getAsJsonObject(name);
        double[] r=AvatarPoseSampler.sample(channels!=null?channels.get("rotation"):bone.get("rotation"),seconds);
        if(name.equals("arm_"+side))r[0]+=pitch;
        double x=-pivot[0],y=pivot[1],z=pivot[2];
        return parent.translate(x,y,z).rotateZ(Math.toRadians(r[2])).rotateY(Math.toRadians(-r[1])).rotateX(Math.toRadians(-r[0])).translate(-x,-y,-z);
    }
}
