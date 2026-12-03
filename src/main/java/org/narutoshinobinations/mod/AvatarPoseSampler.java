package org.narutoshinobinations.mod;

import com.google.gson.*;
import java.util.*;

/** Shared Bedrock keyframe interpolation for client bones and authoritative fist sweeps. */
public final class AvatarPoseSampler {
    private AvatarPoseSampler(){}
    public static double[] sample(JsonElement rotation,double seconds){
        if(rotation==null)return new double[]{0,0,0};
        if(rotation.isJsonArray())return vector(rotation);
        var entries=new ArrayList<>(rotation.getAsJsonObject().entrySet());entries.sort(Comparator.comparingDouble(e->Double.parseDouble(e.getKey())));
        var first=entries.get(0);if(seconds<=Double.parseDouble(first.getKey()))return vector(first.getValue());
        for(int i=1;i<entries.size();i++){
            var previous=entries.get(i-1);var next=entries.get(i);double stop=Double.parseDouble(next.getKey());
            if(seconds<=stop){double start=Double.parseDouble(previous.getKey()),t=(seconds-start)/(stop-start);double[] a=vector(previous.getValue()),b=vector(next.getValue());
                return new double[]{a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t,a[2]+(b[2]-a[2])*t};}
        }return vector(entries.get(entries.size()-1).getValue());
    }
    public static double[] vector(JsonElement e){var a=e.getAsJsonArray();return new double[]{a.get(0).getAsDouble(),a.get(1).getAsDouble(),a.get(2).getAsDouble()};}
}
