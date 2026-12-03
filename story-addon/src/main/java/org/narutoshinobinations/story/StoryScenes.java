package org.narutoshinobinations.story;

import org.narutoshinobinations.mod.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The story's scenes (HIKAYE_UNUTULAN_SHINOBI.md), read once from data/naruto_shinobi_nations_story/story/scenes.json,
 * which assets-source/story/story.py writes. Text is lang keys; this only holds who speaks, the choices and what
 * each does.
 */
public final class StoryScenes {
    public record Line(String who, String key, boolean cut) {
    }

    public record Choice(String id, String key, String next, List<String> actions, boolean remember, String cond) {
    }

    public record Scene(String id, List<Line> lines, List<Choice> choices, String next, List<String> onShow, List<String> after,
                        String mode, String music, int timer, String defaultChoice) {
        public Choice choice(String id) {
            for (Choice c : choices) if (c.id.equals(id)) return c;
            return null;
        }
    }

    public static final Map<String, Scene> SCENES = load();

    private StoryScenes() {
    }

    public static Scene get(String id) {
        return SCENES.get(id);
    }

    private static Map<String, Scene> load() {
        Map<String, Scene> out = new LinkedHashMap<>();
        try (Reader reader = new InputStreamReader(StoryScenes.class.getResourceAsStream("/data/naruto_shinobi_nations_story/story/scenes.json"),
                StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                JsonObject s = e.getValue().getAsJsonObject();
                List<Line> lines = new ArrayList<>();
                for (JsonElement l : s.getAsJsonArray("lines")) {
                    JsonObject o = l.getAsJsonObject();
                    lines.add(new Line(o.get("who").getAsString(), o.get("key").getAsString(), o.get("cut").getAsBoolean()));
                }
                List<Choice> choices = new ArrayList<>();
                for (JsonElement c : s.getAsJsonArray("choices")) {
                    JsonObject o = c.getAsJsonObject();
                    choices.add(new Choice(o.get("id").getAsString(), o.get("key").getAsString(), o.get("next").getAsString(),
                            strings(o.getAsJsonArray("do")), o.get("remember").getAsBoolean(), o.get("cond").getAsString()));
                }
                out.put(e.getKey(), new Scene(e.getKey(), List.copyOf(lines), List.copyOf(choices), s.get("next").getAsString(),
                        strings(s.getAsJsonArray("do")), strings(s.getAsJsonArray("after")), s.get("mode").getAsString(),
                        s.get("music").getAsString(), s.get("timer").getAsInt(), s.get("default").getAsString()));
            }
        } catch (Exception e) {
            StoryMod.LOGGER.error("The story's scenes could not be read", e);
        }
        return Collections.unmodifiableMap(out);
    }

    private static List<String> strings(JsonArray array) {
        List<String> out = new ArrayList<>();
        for (JsonElement e : array) out.add(e.getAsString());
        return List.copyOf(out);
    }
}
