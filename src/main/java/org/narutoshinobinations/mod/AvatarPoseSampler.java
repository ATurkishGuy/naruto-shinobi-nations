package org.narutoshinobinations.mod;

import com.google.gson.*;
import java.util.*;

/** Shared Bedrock keyframe interpolation for client bones and authoritative fist sweeps. */
public final class AvatarPoseSampler {
    private AvatarPoseSampler(){}
    /** Parsed once: {seconds, x, y, z} in order of time. */
    private static final Map<JsonElement,double[][]> KEYS=new com.google.common.collect.MapMaker().weakKeys().makeMap();
    public static double[] sample(JsonElement rotation,double seconds){
        if(rotation==null)return new double[]{0,0,0};
        if(rotation.isJsonArray())return vector(rotation);
        double[][] keys=KEYS.computeIfAbsent(rotation,r->r.getAsJsonObject().entrySet().stream().map(e->{
            double[] v=vector(e.getValue());return new double[]{Double.parseDouble(e.getKey()),v[0],v[1],v[2]};
        }).sorted(Comparator.comparingDouble(k->k[0])).toArray(double[][]::new));
        int n=0;while(n<keys.length&&keys[n][0]<seconds)n++;
        double[] a=keys[Math.max(0,n-1)],b=keys[Math.min(n,keys.length-1)];double t=a==b?0:(seconds-a[0])/(b[0]-a[0]);
        return new double[]{a[1]+(b[1]-a[1])*t,a[2]+(b[2]-a[2])*t,a[3]+(b[3]-a[3])*t};
    }
    public static double[] vector(JsonElement e){var a=e.getAsJsonArray();return new double[]{a.get(0).getAsDouble(),a.get(1).getAsDouble(),a.get(2).getAsDouble()};}
}
