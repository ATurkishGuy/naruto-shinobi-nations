package org.narutoshinobinations.mod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Small, deliberately restricted adapter for our static GeckoLib pose clips.
 * Geometry and all joint targets come from resource-pack-reloadable authored assets.
 * Supports constant rotation channels only; unsupported channels fail the reload loudly.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HandSealAssets extends SimplePreparableReloadListener<HandSealAssets.Rig> {
    record Rotation(float x, float y, float z) {
        static final Rotation ZERO = new Rotation(0, 0, 0);
        Rotation blend(Rotation to, float t) {
            return new Rotation(x + (to.x - x) * t, y + (to.y - y) * t, z + (to.z - z) * t);
        }
    }
    record Rig(ModelPart root, Map<String, ModelPart> parts, Map<String, Map<String, Rotation>> poses) {}
    private static volatile Rig current;
    private static final String[] SEALS = {"rat", "ox", "tiger", "hare", "dragon", "snake", "horse", "ram",
            "monkey", "bird", "dog", "boar", "clone", "palms", "one_hand", "mind_transfer"};

    static Rig get() { return current; }

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new HandSealAssets());
    }

    private static JsonObject read(ResourceManager manager, String path) throws IOException {
        try (var reader = manager.getResourceOrThrow(ResourceLocation.fromNamespaceAndPath(
                NarutoShinobiNationsMod.MOD_ID, path)).openAsReader()) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static float[] vector(JsonArray array) {
        if (array == null || array.size() != 3) throw new IllegalArgumentException("Expected constant three-vector");
        float[] v = {array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
        for (float value : v) if (!Float.isFinite(value)) throw new IllegalArgumentException("Nonfinite vector");
        return v;
    }

    @Override
    protected Rig prepare(ResourceManager manager, ProfilerFiller profiler) {
        try {
            JsonObject geometry = read(manager, "geo/hand_seals.geo.json")
                    .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            Map<String, JsonObject> bones = new LinkedHashMap<>();
            for (var element : geometry.getAsJsonArray("bones")) {
                JsonObject bone = element.getAsJsonObject();
                if (bones.put(bone.get("name").getAsString(), bone) != null)
                    throw new IllegalArgumentException("Duplicate bone");
            }
            MeshDefinition mesh = new MeshDefinition();
            Map<String, PartDefinition> definitions = new HashMap<>();
            for (String name : bones.keySet()) bake(name, bones, definitions, mesh.getRoot(), new java.util.HashSet<>());
            JsonObject description = geometry.getAsJsonObject("description");
            ModelPart root = LayerDefinition.create(mesh, description.get("texture_width").getAsInt(),
                    description.get("texture_height").getAsInt()).bakeRoot();
            Map<String, ModelPart> parts = new HashMap<>();
            for (String name : bones.keySet()) locate(name, bones, parts, root);
            Map<String, Map<String, Rotation>> poses = new HashMap<>();
            JsonObject clips = read(manager, "animations/hand_seals.animation.json").getAsJsonObject("animations");
            for (String seal : SEALS) {
                JsonObject channels = clips.getAsJsonObject("animation.hand_seals." + seal).getAsJsonObject("bones");
                Map<String, Rotation> pose = new HashMap<>();
                for (var entry : channels.entrySet()) {
                    if (!bones.containsKey(entry.getKey())) throw new IllegalArgumentException("Unknown animated bone");
                    JsonObject channel = entry.getValue().getAsJsonObject();
                    if (channel.size() != 1 || !channel.has("rotation"))
                        throw new IllegalArgumentException("Only static rotation clips are supported");
                    float[] v = vector(channel.getAsJsonArray("rotation"));
                    float radians = (float) (Math.PI / 180);
                    pose.put(entry.getKey(), new Rotation(-v[0] * radians, -v[1] * radians, v[2] * radians));
                }
                for (String bone : bones.keySet()) if (!pose.containsKey(bone))
                    throw new IllegalArgumentException("Incomplete pose " + seal + ": " + bone);
                poses.put(seal, Map.copyOf(pose));
            }
            return new Rig(root, Map.copyOf(parts), Map.copyOf(poses));
        } catch (Exception ex) {
            LogUtils.getLogger().error("Hand seal assets could not be loaded; retaining previous rig", ex);
            return current;
        }
    }

    private static PartDefinition bake(String name, Map<String, JsonObject> bones,
            Map<String, PartDefinition> definitions, PartDefinition root, java.util.Set<String> visiting) {
        if (definitions.containsKey(name)) return definitions.get(name);
        if (!visiting.add(name)) throw new IllegalArgumentException("Bone cycle: " + name);
        JsonObject bone = bones.get(name);
        if (bone == null) throw new IllegalArgumentException("Missing bone " + name);
        String parent = bone.has("parent") ? bone.get("parent").getAsString() : null;
        PartDefinition parentPart = parent == null ? root : bake(parent, bones, definitions, root, visiting);
        float[] pivot = vector(bone.getAsJsonArray("pivot"));
        float[] parentPivot = parent == null ? new float[]{0, 24, 0} : vector(bones.get(parent).getAsJsonArray("pivot"));
        CubeListBuilder cubes = CubeListBuilder.create();
        if (bone.has("cubes")) for (var element : bone.getAsJsonArray("cubes")) {
            JsonObject cube = element.getAsJsonObject();
            float[] origin = vector(cube.getAsJsonArray("origin")), size = vector(cube.getAsJsonArray("size"));
            for (float extent : size) if (extent <= 0) throw new IllegalArgumentException("Degenerate cube");
            JsonArray uv = cube.getAsJsonArray("uv");
            cubes.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt()).addBox(
                    pivot[0] - origin[0] - size[0], pivot[1] - origin[1] - size[1], origin[2] - pivot[2],
                    size[0], size[1], size[2]);
        }
        PartDefinition part = parentPart.addOrReplaceChild(name, cubes, PartPose.offset(
                parentPivot[0] - pivot[0], parentPivot[1] - pivot[1], pivot[2] - parentPivot[2]));
        definitions.put(name, part);
        visiting.remove(name);
        return part;
    }

    private static ModelPart locate(String name, Map<String, JsonObject> bones, Map<String, ModelPart> parts, ModelPart root) {
        if (parts.containsKey(name)) return parts.get(name);
        JsonObject bone = bones.get(name);
        ModelPart parent = bone.has("parent") ? locate(bone.get("parent").getAsString(), bones, parts, root) : root;
        ModelPart part = parent.getChild(name);
        parts.put(name, part);
        return part;
    }

    @Override
    protected void apply(Rig rig, ResourceManager manager, ProfilerFiller profiler) { current = rig; }
}
