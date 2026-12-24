package org.narutoshinobinations.mod;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Generated attachment measurements; shared with the editable geometry, not client packets. */
public final class AvatarRigMetrics {
    public record Metrics(double shoulderHeight,double shoulderWidth,double armLength){}
    /** Where a Susanoo's blade leaves the grip and where it ends, in model units (right = -x in the .geo.json). */
    public static double[] blade(int stage,String weapon,boolean left,boolean point){
        var a=DATA.getAsJsonObject("susanoo_"+stage).getAsJsonObject("blades").getAsJsonObject(weapon).getAsJsonArray(point?"tip":"grip");
        return new double[]{a.get(0).getAsDouble()*(left?-1:1),a.get(1).getAsDouble(),a.get(2).getAsDouble()};
    }
    /** From the shoulder to the point of the outstretched weapon, in blocks. */
    public static double reach(int stage,String weapon,double height){return get(stage,false).armLength()-blade(stage,weapon,false,true)[2]*height/128;}
    private static final JsonObject DATA=load();
    private AvatarRigMetrics(){}
    private static JsonObject load(){
        try(var stream=AvatarRigMetrics.class.getResourceAsStream("/assets/naruto_shinobi_nations/avatar_data/metrics.json")){
            if(stream==null)throw new IllegalStateException("Avatar rig attachment data is missing");
            try(var reader=new InputStreamReader(stream,StandardCharsets.UTF_8)){return JsonParser.parseReader(reader).getAsJsonObject();}
        }catch(IOException e){throw new IllegalStateException("Invalid avatar attachment data",e);}
    }
    public static Metrics get(int stage,boolean wood){
        var object=DATA.getAsJsonObject(wood?"wood_human":"susanoo_"+stage);
        return new Metrics(object.get("shoulderHeight").getAsDouble(),object.get("shoulderWidth").getAsDouble(),object.get("armLength").getAsDouble());
    }
}
