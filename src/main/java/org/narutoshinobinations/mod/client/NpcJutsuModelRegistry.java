package org.narutoshinobinations.mod.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Loads the generated, technique-specific volumetric model descriptors.
 *
 * <p>The former NPC jutsu renderer selected one of ten hard-coded cube families.
 * That made hundreds of named techniques share the same silhouette.  Descriptors
 * under {@code assets/naruto_shinobi_nations/npc_jutsu_models/} now carry the
 * actual parts, pivots and animation channels used at runtime.  They are normal
 * resources, so resource packs and F3+T can replace/reload them without Java
 * class generation.</p>
 */
public final class NpcJutsuModelRegistry implements ResourceManagerReloadListener {
    private static final Gson GSON = new Gson();
    private static volatile Map<ResourceLocation, Model> models = Map.of();
    private static volatile Map<ResourceLocation, Animation> animations = Map.of();

    public enum Motion {
        STATIC,
        SPIN_X,
        SPIN_Y,
        SPIN_Z,
        SWAY_X,
        SWAY_Y,
        SWAY_Z,
        BOB_X,
        BOB_Y,
        BOB_Z,
        PULSE,
        GROW,
        EXTEND_X,
        EXTEND_Y,
        EXTEND_Z,
        ORBIT_Y,
        FLICKER
    }

    /**
     * Rendering primitive for a generated part.  The first version of the
     * runtime catalog drew every part as a cuboid, which made orbs, chakra
     * cores, needles and impact shards read as the same blocky silhouette.
     */
    public enum Primitive {
        CUBE,
        ORB,
        SPIKE,
        CYLINDER
    }

    /** The three readable beats used by every generated combat effect. */
    public enum Presentation {
        CHARGE,
        CAST,
        IMPACT
    }

    public enum Easing {
        LINEAR,
        EASE_IN,
        EASE_OUT,
        EASE_IN_OUT,
        BACK_OUT
    }

    public record Part(String name,
                       float x, float y, float z,
                       float width, float height, float depth,
                       float pivotX, float pivotY, float pivotZ,
                       float rotationX, float rotationY, float rotationZ,
                       int tile, Primitive primitive, Motion motion, float speed, float amplitude, float phase,
                       boolean emissiveOnly,
                       float birth, float death, float fadeIn, float fadeOut) { }

    public record Model(float scale, float offsetX, float offsetY, float offsetZ,
                        float rotationX, float rotationY, float rotationZ,
                        List<Part> parts) { }

    public record Keyframe(float time,
                           float translateX, float translateY, float translateZ,
                           float rotationX, float rotationY, float rotationZ,
                           float scaleX, float scaleY, float scaleZ,
                           float alpha) { }

    public record Clip(float duration, boolean loop, Easing easing, List<Keyframe> keyframes) { }

    public record Material(boolean translucent, float normalAlpha, float emissiveAlpha,
                           float emissiveScale, float lightMix) { }

    public record Trail(int copies, float spacing) { }

    public record Animation(Material material, Trail trail, Map<Presentation, Clip> clips) {
        public Clip clip(Presentation presentation) {
            return clips.get(presentation);
        }
    }

    public static Model get(ResourceLocation location) {
        return models.get(location);
    }

    record CombatModel(List<Part> parts, org.joml.Vector3f min, org.joml.Vector3f max) {}
    private static final Map<Model, Map<org.narutoshinobinations.mod.NpcCombatMove.Shape, CombatModel>> COMBAT_MODELS =
            new java.util.WeakHashMap<>();

    static CombatModel combatModel(ResourceLocation location, org.narutoshinobinations.mod.NpcCombatMove.Shape shape) {
        Model model = get(location);
        if (model == null) return null;
        return COMBAT_MODELS.computeIfAbsent(model, ignored -> new HashMap<>())
                .computeIfAbsent(shape, key -> fitCombatModel(model, key));
    }

    private static CombatModel fitCombatModel(Model model, org.narutoshinobinations.mod.NpcCombatMove.Shape shape) {
        List<Part> parts = model.parts().stream().filter(part -> switch (shape) {
            case BLADE -> part.name().contains("impact_trail") || part.name().contains("contact_core");
            case DISC -> part.name().contains("_domain_") || part.name().contains("_eruption_");
            default -> true;
        }).toList();
        if (parts.isEmpty()) return null;
        org.joml.Vector3f min = new org.joml.Vector3f(Float.POSITIVE_INFINITY);
        org.joml.Vector3f max = new org.joml.Vector3f(Float.NEGATIVE_INFINITY);
        for (Part part : parts) {
            org.joml.Matrix4f pose = combatPartMatrix(part);
            float width = part.width(), height = part.height(), depth = part.depth();
            float x = part.x(), y = part.y(), z = part.z();
            if (part.primitive() == Primitive.ORB) {
                float size = Math.max(0.04F, Math.max(width, Math.max(height, depth)));
                x += (width - size) / 2;
                y += (height - size) / 2;
                z += (depth - size) / 2;
                width = height = depth = size;
            }
            for (int corner = 0; corner < 8; corner++) {
                org.joml.Vector3f vertex = pose.transformPosition(new org.joml.Vector3f(
                        x + ((corner & 1) == 0 ? 0 : width), y + ((corner & 2) == 0 ? 0 : height),
                        z + ((corner & 4) == 0 ? 0 : depth)));
                min.min(vertex);
                max.max(vertex);
            }
        }
        return new CombatModel(parts, min, max);
    }

    static org.joml.Matrix4f combatPartMatrix(Part part) {
        return new org.joml.Matrix4f().translate(part.pivotX(), part.pivotY(), part.pivotZ())
                .rotateXYZ(part.rotationX() * Mth.DEG_TO_RAD, part.rotationY() * Mth.DEG_TO_RAD, part.rotationZ() * Mth.DEG_TO_RAD)
                .translate(-part.pivotX(), -part.pivotY(), -part.pivotZ());
    }

    public static int modelCount() {
        return models.size();
    }

    public static Animation animationForModel(ResourceLocation modelLocation) {
        String path = modelLocation.getPath();
        String prefix = "npc_jutsu_models/";
        if (!path.startsWith(prefix)) return null;
        ResourceLocation animationLocation = ResourceLocation.fromNamespaceAndPath(
                modelLocation.getNamespace(), "npc_jutsu_animations/" + path.substring(prefix.length()));
        return animations.get(animationLocation);
    }

    public static int animationCount() {
        return animations.size();
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        Map<ResourceLocation, Model> loaded = new HashMap<>();
        resourceManager.listResources("npc_jutsu_models", path -> path.getPath().endsWith(".json"))
                .forEach((location, resource) -> {
                    try (Reader reader = resource.openAsReader()) {
                        JsonObject root = GSON.fromJson(reader, JsonObject.class);
                        Model model = parseModel(root);
                        if (!model.parts().isEmpty()) {
                            loaded.put(location, model);
                        }
                    } catch (Exception exception) {
                        NarutoShinobiNationsMod.LOGGER.error("Could not load NPC jutsu model {}", location, exception);
                    }
                });
        Map<ResourceLocation, Animation> loadedAnimations = new HashMap<>();
        resourceManager.listResources("npc_jutsu_animations", path -> path.getPath().endsWith(".json"))
                .forEach((location, resource) -> {
                    try (Reader reader = resource.openAsReader()) {
                        JsonObject root = GSON.fromJson(reader, JsonObject.class);
                        Animation animation = parseAnimation(root);
                        if (!animation.clips().isEmpty()) {
                            loadedAnimations.put(location, animation);
                        }
                    } catch (Exception exception) {
                        NarutoShinobiNationsMod.LOGGER.error("Could not load NPC jutsu animation {}", location, exception);
                    }
                });
        models = Collections.unmodifiableMap(loaded);
        animations = Collections.unmodifiableMap(loadedAnimations);
        NarutoShinobiNationsMod.LOGGER.info(
                "Loaded {} technique-specific NPC jutsu models and {} runtime animations",
                loaded.size(), loadedAnimations.size());
    }

    private static Model parseModel(JsonObject root) {
        float scale = number(root, "scale", 1.0F);
        float[] offset = vector(root, "offset", 0.0F, 0.0F, 0.0F);
        float[] rotation = vector(root, "rotation", 0.0F, 0.0F, 0.0F);
        List<Part> parts = new ArrayList<>();
        JsonArray array = root.has("parts") && root.get("parts").isJsonArray()
                ? root.getAsJsonArray("parts") : new JsonArray();
        for (JsonElement element : array) {
            if (!element.isJsonObject()) continue;
            JsonObject part = element.getAsJsonObject();
            float[] from = vector(part, "from", 0.0F, 0.0F, 0.0F);
            float[] size = vector(part, "size", 0.1F, 0.1F, 0.1F);
            float[] pivot = vector(part, "pivot", from[0] + size[0] * 0.5F,
                    from[1] + size[1] * 0.5F, from[2] + size[2] * 0.5F);
            float[] partRotation = vector(part, "rotation", 0.0F, 0.0F, 0.0F);
            String motionName = string(part, "motion", "STATIC").toUpperCase(Locale.ROOT);
            Motion motion;
            try {
                motion = Motion.valueOf(motionName);
            } catch (IllegalArgumentException ignored) {
                motion = Motion.STATIC;
            }
            Primitive primitive;
            try {
                primitive = Primitive.valueOf(string(part, "primitive", inferPrimitive(string(part, "name", "")))
                        .toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                primitive = Primitive.CUBE;
            }
            parts.add(new Part(
                    string(part, "name", "part_" + parts.size()),
                    from[0], from[1], from[2],
                    Math.max(0.002F, size[0]), Math.max(0.002F, size[1]), Math.max(0.002F, size[2]),
                    pivot[0], pivot[1], pivot[2],
                    partRotation[0], partRotation[1], partRotation[2],
                    Math.floorMod(integer(part, "tile", 0), 16), primitive, motion,
                    number(part, "speed", 1.0F), number(part, "amplitude", 0.0F),
                    number(part, "phase", 0.0F), bool(part, "emissive_only", false),
                    Mth.clamp(number(part, "birth", 0.0F), 0.0F, 1.0F),
                    Mth.clamp(number(part, "death", 1.0F), 0.0F, 1.0F),
                    Math.max(0.0F, number(part, "fade_in", 0.08F)),
                    Math.max(0.0F, number(part, "fade_out", 0.12F))
            ));
        }
        return new Model(scale, offset[0], offset[1], offset[2],
                rotation[0], rotation[1], rotation[2], List.copyOf(parts));
    }

    private static String inferPrimitive(String name) {
        String normalized = name.toLowerCase(Locale.ROOT);
        if (normalized.contains("core") || normalized.contains("orb") || normalized.contains("sphere")
                || normalized.contains("eye") || normalized.contains("glow") || normalized.contains("signature")) {
            return "ORB";
        }
        if (normalized.contains("spike") || normalized.contains("point") || normalized.contains("horn")
                || normalized.contains("stone") || normalized.contains("eruption") || normalized.contains("shard")) {
            return "SPIKE";
        }
        if (normalized.contains("beam") || normalized.contains("shaft") || normalized.contains("needle")
                || normalized.contains("senbon") || normalized.contains("handle")) {
            return "CYLINDER";
        }
        return "CUBE";
    }

    private static Animation parseAnimation(JsonObject root) {
        JsonObject materialObject = object(root, "material");
        Material material = new Material(
                bool(materialObject, "translucent", true),
                Mth.clamp(number(materialObject, "normal_alpha", 0.96F), 0.0F, 1.0F),
                Mth.clamp(number(materialObject, "emissive_alpha", 0.72F), 0.0F, 1.0F),
                Math.max(1.0F, number(materialObject, "emissive_scale", 1.012F)),
                Mth.clamp(number(materialObject, "light_mix", 0.15F), 0.0F, 1.0F));
        JsonObject trailObject = object(root, "trail");
        Trail trail = new Trail(Mth.clamp(integer(trailObject, "copies", 0), 0, 4),
                Math.max(0.0F, number(trailObject, "spacing", 0.35F)));
        EnumMap<Presentation, Clip> clips = new EnumMap<>(Presentation.class);
        JsonObject clipObject = object(root, "clips");
        for (Presentation presentation : Presentation.values()) {
            String key = presentation.name().toLowerCase(Locale.ROOT);
            if (!clipObject.has(key) || !clipObject.get(key).isJsonObject()) continue;
            JsonObject source = clipObject.getAsJsonObject(key);
            Easing easing;
            try {
                easing = Easing.valueOf(string(source, "easing", "LINEAR").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                easing = Easing.LINEAR;
            }
            List<Keyframe> keyframes = new ArrayList<>();
            JsonArray frames = source.has("keyframes") && source.get("keyframes").isJsonArray()
                    ? source.getAsJsonArray("keyframes") : new JsonArray();
            for (JsonElement element : frames) {
                if (!element.isJsonObject()) continue;
                JsonObject frame = element.getAsJsonObject();
                float[] translation = vector(frame, "translation", 0.0F, 0.0F, 0.0F);
                float[] rotation = vector(frame, "rotation", 0.0F, 0.0F, 0.0F);
                float[] scale = vector(frame, "scale", 1.0F, 1.0F, 1.0F);
                keyframes.add(new Keyframe(
                        Mth.clamp(number(frame, "time", 0.0F), 0.0F, 1.0F),
                        translation[0], translation[1], translation[2],
                        rotation[0], rotation[1], rotation[2],
                        Math.max(0.001F, scale[0]), Math.max(0.001F, scale[1]), Math.max(0.001F, scale[2]),
                        Mth.clamp(number(frame, "alpha", 1.0F), 0.0F, 1.0F)));
            }
            keyframes.sort((left, right) -> Float.compare(left.time(), right.time()));
            if (!keyframes.isEmpty()) {
                clips.put(presentation, new Clip(
                        Math.max(1.0F, number(source, "duration", 12.0F)),
                        bool(source, "loop", false), easing, List.copyOf(keyframes)));
            }
        }
        return new Animation(material, trail, Collections.unmodifiableMap(clips));
    }

    private static JsonObject object(JsonObject object, String name) {
        return object != null && object.has(name) && object.get(name).isJsonObject()
                ? object.getAsJsonObject(name) : new JsonObject();
    }

    private static float[] vector(JsonObject object, String name, float x, float y, float z) {
        if (!object.has(name) || !object.get(name).isJsonArray()) return new float[]{x, y, z};
        JsonArray array = object.getAsJsonArray(name);
        return new float[]{component(array, 0, x), component(array, 1, y), component(array, 2, z)};
    }

    private static float component(JsonArray array, int index, float fallback) {
        if (index >= array.size()) return fallback;
        try {
            return array.get(index).getAsFloat();
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static float number(JsonObject object, String name, float fallback) {
        try {
            return object.has(name) ? object.get(name).getAsFloat() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static int integer(JsonObject object, String name, int fallback) {
        try {
            return object.has(name) ? object.get(name).getAsInt() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static boolean bool(JsonObject object, String name, boolean fallback) {
        try {
            return object.has(name) ? object.get(name).getAsBoolean() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static String string(JsonObject object, String name, String fallback) {
        try {
            return object.has(name) ? object.get(name).getAsString() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }
}
