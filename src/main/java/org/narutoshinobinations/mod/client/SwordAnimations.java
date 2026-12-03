package org.narutoshinobinations.mod.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * The Seven Swords' body animations, read from animations/player/seven_swords.animation.json (GeckoLib / Bedrock
 * format, made by assets-source/swords/sword_anims.py and openable in Blockbench). Only what that file uses is
 * read: rotation and position channels, linear or catmullrom keys. Values stay in Blockbench units (degrees,
 * pixels); {@link SwordClient} turns them into the player model's pose.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SwordAnimations extends SimplePreparableReloadListener<Map<String, SwordAnimations.Clip>> {
    static final String[] BONES = {"root", "waist", "head", "right_arm", "left_arm", "right_leg", "left_leg", "right_item", "left_item"};
    private static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,
            "animations/player/seven_swords.animation.json");
    private static volatile Map<String, Clip> clips = Map.of();

    /** One bone's keys: times (seconds), values, and whether each key eases (catmullrom) or runs straight. */
    record Channel(float[] times, float[][] values, boolean[] smooth) {
        float[] sample(float time) {
            int n = times.length;
            if (n == 1 || time <= times[0]) return values[0];
            if (time >= times[n - 1]) return values[n - 1];
            int i = 0;
            while (time > times[i + 1]) i++;
            float u = (time - times[i]) / (times[i + 1] - times[i]);
            float[] p1 = values[i], p2 = values[i + 1], out = new float[3];
            if (!smooth[i] && !smooth[i + 1]) {
                for (int k = 0; k < 3; k++) out[k] = p1[k] + (p2[k] - p1[k]) * u;
                return out;
            }
            float[] p0 = values[Math.max(0, i - 1)], p3 = values[Math.min(n - 1, i + 2)];
            for (int k = 0; k < 3; k++) {   // Catmull-Rom, as Blockbench plays it
                out[k] = 0.5F * (2 * p1[k] + (-p0[k] + p2[k]) * u + (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * u * u
                        + (-p0[k] + 3 * p1[k] - 3 * p2[k] + p3[k]) * u * u * u);
            }
            return out;
        }
    }

    /** A clip: its length in seconds and a channel per bone (index into {@link #BONES}; null = not animated). */
    record Clip(float length, Channel[] bones) {
        /** The pose at a time: per bone {x, y, z}, zero where the clip says nothing. */
        float[][] sample(float time) {
            float[][] pose = new float[BONES.length][];
            for (int b = 0; b < BONES.length; b++) pose[b] = bones[b] == null ? new float[3] : bones[b].sample(time);
            return pose;
        }
    }

    static Clip clip(String name) {
        return clips.get("animation.seven_swords." + name);
    }

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SwordAnimations());
    }

    @Override
    protected Map<String, Clip> prepare(ResourceManager manager, ProfilerFiller profiler) {
        try (var reader = manager.getResourceOrThrow(FILE).openAsReader()) {
            JsonObject animations = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations");
            Map<String, Clip> loaded = new HashMap<>();
            for (var entry : animations.entrySet()) {
                JsonObject anim = entry.getValue().getAsJsonObject();
                JsonObject bones = anim.getAsJsonObject("bones");
                Channel[] channels = new Channel[BONES.length];
                for (int b = 0; b < BONES.length; b++) {
                    if (!bones.has(BONES[b])) continue;
                    JsonObject bone = bones.getAsJsonObject(BONES[b]);
                    JsonElement data = bone.has("rotation") ? bone.get("rotation") : bone.get("position");
                    if (data != null) channels[b] = channel(data);
                }
                loaded.put(entry.getKey(), new Clip(anim.get("animation_length").getAsFloat(), channels));
            }
            return Map.copyOf(loaded);
        } catch (Exception ex) {
            LogUtils.getLogger().error("Seven Swords animations could not be loaded; keeping the previous ones", ex);
            return clips;
        }
    }

    private static Channel channel(JsonElement data) {
        if (data.isJsonArray()) return new Channel(new float[] {0}, new float[][] {vector(data)}, new boolean[] {false});
        List<Map.Entry<String, JsonElement>> keys = new ArrayList<>(data.getAsJsonObject().entrySet());
        keys.sort((a, b) -> Float.compare(Float.parseFloat(a.getKey()), Float.parseFloat(b.getKey())));
        float[] times = new float[keys.size()];
        float[][] values = new float[keys.size()][];
        boolean[] smooth = new boolean[keys.size()];
        for (int i = 0; i < keys.size(); i++) {
            times[i] = Float.parseFloat(keys.get(i).getKey());
            JsonElement key = keys.get(i).getValue();
            if (key.isJsonObject()) {
                JsonObject k = key.getAsJsonObject();
                values[i] = vector(k.has("post") ? k.get("post") : k.get("pre"));
                smooth[i] = k.has("lerp_mode") && "catmullrom".equals(k.get("lerp_mode").getAsString());
            } else {
                values[i] = vector(key);
            }
        }
        return new Channel(times, values, smooth);
    }

    private static float[] vector(JsonElement element) {
        var array = element.getAsJsonArray();
        if (array.size() != 3) throw new IllegalArgumentException("Expected a three-vector");
        return new float[] {array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
    }

    @Override
    protected void apply(Map<String, Clip> loaded, ResourceManager manager, ProfilerFiller profiler) {
        clips = loaded;
    }
}
