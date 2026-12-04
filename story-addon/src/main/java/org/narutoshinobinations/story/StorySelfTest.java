package org.narutoshinobinations.story;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.narutoshinobinations.mod.*;

/**
 * The story in a real world (self-test, second line "story"): from the armband's question to the end of chapter 2,
 * with pictures. The teleports are the test's shortcuts; a player walks. Server half here, steps in {@link StorySelfTestClient}.
 */
public final class StorySelfTest {
    private static volatile String playthroughFingerprint = "";
    private static volatile boolean playthroughTraceChanged;
    private static volatile boolean playthroughEnded;
    private static volatile boolean playthroughMode;
    private static volatile String playthroughNpcFingerprint = "";
    private static long playthroughLastProgressTime = Long.MIN_VALUE;
    private static final java.util.Map<String, String> PLAYTEST_TR = loadPlaytestTurkish();
    private StorySelfTest() {
    }

    // ---------------------------------------------------------------- the story in a real world (second line "story")

    /** A fresh story for the player in the copy, survival (a creative player is no one's target), and the armband's question. */
    public static void ask(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        player.getPersistentData().remove("NsnStory");
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        StoryManager.armband(player);
        DevSelfTest.say("story: asked, mode " + StoryManager.mode(player));
    }

    /** The test may boost its fighter, while every story enemy is still defeated through real damage. */
    public static void preparePlaythrough(MinecraftServer server) {
        ServerPlayer player = p(server);
        playthroughMode = true;
        playthroughFingerprint = "";
        playthroughTraceChanged = false;
        playthroughEnded = false;
        playthroughNpcFingerprint = "";
        playthroughLastProgressTime = Long.MIN_VALUE;
        int duration = 20 * 60 * 30;
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, duration, 4, false, false));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, duration, 3, false, false));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, duration, 0, false, false));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, duration, 4, false, false));
        player.setHealth(player.getMaxHealth());
        DevSelfTest.say("PLAYTHROUGH combat prep: resistance, regeneration, fire resistance, strength; hp=" + player.getHealth());
    }

    public static void answer(MinecraftServer server, String scene, String choice) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        String currentId = StoryManager.data(player).getString("Scene");
        if (playthroughMode && !currentId.isEmpty()) {
            StoryScenes.Scene current = StoryScenes.get(currentId);
            if (current != null && !current.choices().isEmpty()) {
                String picked = playthroughChoice(current);
                DevSelfTest.say("PLAYTHROUGH choice taken=" + currentId + ":" + picked + " (first sensible offered)");
                scene = currentId;
                choice = picked;
            }
        }
        if (playthroughMode) tracePlaythrough(server);
        StoryManager.answer(player, scene, choice);
        if (playthroughMode) tracePlaythrough(server);
        DevSelfTest.say("  answered " + scene + ":" + choice + " -> stage " + StoryManager.stage(player) + ", pending '"
                + StoryManager.data(player).getString("Scene") + "', at " + player.blockPosition().toShortString() + " in " + player.level().dimension().location());
    }

    public static void cave(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        StoryManager.World w = StoryManager.World.get(server);
        DevSelfTest.say("  cave " + w.cave + ", crossroads " + w.crossroads + ", hostile spawns now "
                + ShinobiWorldSettingsData.get(server.overworld()).shinobiWorldHostileShinobiSpawns() + ", paused by story " + w.spawnsPaused);
        if (w.cave != null) player.teleportTo(player.serverLevel(), w.cave.getX() + 0.5, w.cave.getY(), w.cave.getZ() - 2.5, 0F, 5F);
    }

    /** Talks to Hana the way a right-click does. */
    public static void hana(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        NarutoNpcEntity hana = player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(32),
                n -> "hana".equals(n.getPersistentData().getString("NsnStoryNpc"))).stream().findFirst().orElse(null);
        DevSelfTest.say("  hana " + (hana == null ? "FAIL missing" : "at " + hana.blockPosition().toShortString()));
        if (hana != null) StoryManager.play(player, "ch0_hana");
    }

    public static void leaveCave(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        BlockPos cave = StoryManager.World.get(server).cave;
        BlockPos out = StoryManager.World.surface(player.serverLevel(), cave.getX(), cave.getZ() + 14);
        player.teleportTo(player.serverLevel(), out.getX() + 0.5, out.getY(), out.getZ() + 0.5, 0F, 5F);
        DevSelfTest.say("  walked out to " + out.toShortString());
    }

    /** The fight: Raijin is hit until he falls to his knees; the timed scene comes up. */
    public static void fight(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        NarutoNpcEntity raijin = player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(64),
                n -> "raijin".equals(n.getPersistentData().getString("NsnStoryNpc"))).stream().findFirst().orElse(null);
        if (raijin == null) {
            DevSelfTest.say("  FAIL raijin missing");
            return;
        }
        DevSelfTest.say("  raijin hp " + (int) raijin.getHealth() + "/" + (int) raijin.getMaxHealth() + " (scale " + String.format("%.2f", StoryPower.scale(player, 0))
                + "), target " + (raijin.getTarget() == null ? "none" : raijin.getTarget().getName().getString()));
        float before = player.getHealth();
        for (int i = 0; i < 6; i++) player.hurt(player.damageSources().mobAttack(raijin), 5.0F);
        DevSelfTest.say("  player took six 5-damage hits: hp " + (int) before + " -> " + (int) player.getHealth() + " (capped, Hana steps in under 3 hearts)");
        for (int i = 0; i < 20 && !raijin.getPersistentData().getBoolean("NsnStoryDown"); i++) {
            raijin.invulnerableTime = 0;
            raijin.hurt(player.damageSources().playerAttack(player), 8.0F);
        }
        DevSelfTest.say("  raijin down " + raijin.getPersistentData().getBoolean("NsnStoryDown") + " hp " + (int) raijin.getHealth() + ", alive " + raijin.isAlive()
                + ", stage " + StoryManager.stage(player) + ", pending " + StoryManager.data(player).getString("Scene"));
    }

    public static void road(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        BlockPos road = StoryManager.World.get(server).crossroads;
        player.teleportTo(player.serverLevel(), road.getX() + 2.5, road.getY(), road.getZ() + 2.5, 135F, 10F);
        DevSelfTest.say("  at the crossroads " + road.toShortString());
    }

    public static void village(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        BlockPos center = ShinobiMapZones.Zone.KONOHA.horizontalCenter();
        BlockPos gate = StoryManager.World.surface(player.serverLevel(), center.getX(), center.getZ());
        player.teleportTo(player.serverLevel(), gate.getX() + 0.5, gate.getY(), gate.getZ() + 0.5, 0F, 5F);
        DevSelfTest.say("  at the Leaf " + gate.toShortString());
    }

    /** Opens Hana's map the way using the item does. */
    public static void map(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        if (!player.getInventory().contains(new ItemStack(StoryMod.STORY_MAP.get()))) DevSelfTest.say("  FAIL no map in the inventory");
        new ItemStack(StoryMod.STORY_MAP.get()).use(player.level(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        DevSelfTest.say("  map marks " + StoryManager.marks(player));
    }

    /** The test's shortcut (a player walks there): beside a village's fragment shrine, facing it. */
    public static void fragment(MinecraftServer server, String village) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        BlockPos frag = StoryManager.World.get(server).fragments.get(village);
        if (frag == null) {
            DevSelfTest.say("  FAIL no fragment shrine for " + village);
            return;
        }
        if (!village.equals("leaf")) {   // the test's shortcut past the other witnesses (the Leaf's is shown)
            StoryManager.run(player, "flag:wit_met_" + village);
            StoryManager.run(player, "flag:wit_done_" + village);
        }
        player.teleportTo(player.serverLevel(), frag.getX() + 0.5, frag.getY(), frag.getZ() + 3.5, 180F, 10F);
        DevSelfTest.say("  at the " + village + " fragment " + frag.toShortString());
    }

    /** The Leaf's witness was met (and photographed): his errand is taken as done, the memory opens. */
    public static void witnessDone(MinecraftServer server, String village) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        say(player, "witness " + village);
        StoryManager.answer(player, "wit_" + village, "guard");
        StoryManager.run(player, "flag:wit_done_" + village);
        StoryManager.run(player, "nogoal");
        StoryManager.play(player, "frag_" + village);
    }

    // ---------------------------------------------------------------- chapters 3 and 4 (HIKAYE_TAM_METIN.md)

    static void say(ServerPlayer player, String what) {
        var d = StoryManager.data(player);
        DevSelfTest.say("  " + what + " -> stage " + d.getString("Stage") + ", scene '" + d.getString("Scene") + "', goal '" + d.getString(StoryQuest.GOAL)
                + "', at " + player.blockPosition().toShortString() + " in " + player.level().dimension().location().getPath()
                + ", light " + d.getInt("Light") + "/shadow " + d.getInt("Shadow"));
    }

    static ServerPlayer p(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    public static void answerAny(MinecraftServer server, String choice) {
        ServerPlayer player = p(server);
        String scene = StoryManager.data(player).getString("Scene");
        StoryScenes.Scene current = scene.isEmpty() ? null : StoryScenes.get(scene);
        if (choice.isEmpty() && current != null && !current.choices().isEmpty()) {
            choice = current.choices().get(0).id();
            DevSelfTest.say("PLAYTHROUGH choice taken=" + scene + ":" + choice + " (first offered)");
        }
        answer(server, scene, choice);
    }

    /** Trace the player-facing state once per scene/objective/location change for the continuous playthrough. */
    public static void tracePlaythrough(MinecraftServer server) {
        ServerPlayer player = p(server);
        var data = StoryManager.data(player);
        playthroughEnded = !data.getString("Ended").isEmpty();
        String sceneId = data.getString("Scene");
        String goal = data.getString(StoryQuest.GOAL);
        var target = StoryQuest.target(player);
        String targetKey = target == null ? "-" : target.toShortString();
        var npcs = player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(48));
        var counts = new java.util.TreeMap<String, Integer>();
        for (var npc : npcs) {
            String tag = npc.getPersistentData().getString("NsnStoryNpc");
            if (!tag.isEmpty()) counts.merge(tag, 1, Integer::sum);
        }
        String npcSummary = counts.toString();
        String fingerprint = StoryManager.stage(player) + "|" + sceneId + "|" + goal + "|" + targetKey + "|" + player.level().dimension().location() + "|" + npcSummary;
        long dayTime = player.serverLevel().getDayTime();
        if (fingerprint.equals(playthroughFingerprint)) {
            if (playthroughLastProgressTime != Long.MIN_VALUE && dayTime - playthroughLastProgressTime >= 3600) {
                StoryScenes.Scene stuckScene = sceneId.isEmpty() ? null : StoryScenes.get(sceneId);
                String stuckChoices = stuckScene == null ? "[]" : stuckScene.choices().stream().map(c -> c.id() + "=" + playtestTurkish("text.naruto_shinobi_nations." + c.key()))
                        .collect(java.util.stream.Collectors.joining(";", "[", "]"));
                DevSelfTest.say("STUCK after 3 in-game minutes; full_state=day=" + (dayTime / 24000 + 1) + " time=" + (dayTime % 24000)
                        + " ended=" + data.getString("Ended") + " stage=" + StoryManager.stage(player) + " chapter=" + StoryPanel.chapter(StoryManager.stage(player))
                        + " scene=" + sceneId + " choices=" + stuckChoices + " goal=" + goal + " target=" + targetKey + " pos=" + player.blockPosition().toShortString()
                        + " dimension=" + player.level().dimension().location() + " village="
                        + org.narutoshinobinations.mod.VillageBoundaryManager.villageAt(player.serverLevel(), player.blockPosition()) + " biome="
                        + player.serverLevel().getBiome(player.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("?")
                        + " story_npcs_near=" + npcSummary);
                playthroughLastProgressTime = dayTime;
                advancePlaythrough(server);
            }
            return;
        }
        playthroughFingerprint = fingerprint;
        String newNpcTags = playthroughNpcFingerprint.isEmpty() ? npcSummary : counts.keySet().stream()
                .filter(tag -> !playthroughNpcFingerprint.contains(tag)).collect(java.util.stream.Collectors.joining(","));
        boolean npcChange = !npcSummary.equals(playthroughNpcFingerprint);
        playthroughNpcFingerprint = npcSummary;
        playthroughTraceChanged = true;
        playthroughLastProgressTime = dayTime;
        StringBuilder out = new StringBuilder("PLAYTRACE day=").append(dayTime / 24000 + 1).append(" time=").append(dayTime % 24000)
                .append(" ended=").append(data.getString("Ended").isEmpty() ? "false" : data.getString("Ended"))
                .append(" stage=").append(StoryManager.stage(player)).append(" chapter=").append(StoryPanel.chapter(StoryManager.stage(player)))
                .append(" scene=").append(sceneId.isEmpty() ? "-" : sceneId).append(" village=")
                .append(org.narutoshinobinations.mod.VillageBoundaryManager.villageAt(player.serverLevel(), player.blockPosition()))
                .append(" biome=").append(player.serverLevel().getBiome(player.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("?"))
                .append(" pos=").append(player.blockPosition().toShortString()).append(" goal=").append(goal.isEmpty() ? "-" : goal)
                .append(" objective_distance=").append(target == null ? "n/a" : String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(player.distanceToSqr(target.getX()+.5, target.getY()+.5, target.getZ()+.5))));
        if (npcChange) out.append(" ambient_events=").append(newNpcTags.isEmpty() ? "story_npc_roster_changed" : "new_story_npc:" + newNpcTags);
        if (sceneId.startsWith("side_") || sceneId.contains("romance") || sceneId.contains("ambush")) out.append(" ambient_scene_event=").append(sceneId);
        StoryScenes.Scene scene = sceneId.isEmpty() ? null : StoryScenes.get(sceneId);
        if (scene != null) {
            for (StoryScenes.Line line : scene.lines()) {
                String who = playtestTurkish("text.naruto_shinobi_nations.story.who." + line.who());
                String text = playtestTurkish("text.naruto_shinobi_nations." + line.key()).replace("%1$s", player.getName().getString()).replace("%s", player.getName().getString());
                out.append(" | ").append(line.who()).append(" [").append(who).append("]: ").append(text);
            }
            out.append(" | choices=");
            for (StoryScenes.Choice choice : scene.choices()) {
                out.append(choice.id()).append("=").append(playtestTurkish("text.naruto_shinobi_nations." + choice.key())
                        .replace("%1$s", player.getName().getString()).replace("%s", player.getName().getString())).append(';');
            }
        }
        out.append(" | story_npcs_near=");
        for (var npc : npcs) {
            String tag = npc.getPersistentData().getString("NsnStoryNpc");
            if (!tag.isEmpty()) out.append(tag).append('@').append((int) npc.distanceTo(player)).append("m(owner=")
                    .append(player.getUUID().toString().equals(npc.getPersistentData().getString(StoryManager.FOR)) ? "self" : "other").append(");");
        }
        DevSelfTest.say(out.toString());
    }

    public static boolean consumePlaythroughTraceChanged() {
        boolean changed = playthroughTraceChanged;
        playthroughTraceChanged = false;
        return changed;
    }

    private static java.util.Map<String, String> loadPlaytestTurkish() {
        try (var in = StorySelfTest.class.getResourceAsStream("/assets/naruto_shinobi_nations_story/lang/tr_tr.json")) {
            if (in == null) return java.util.Map.of();
            var root = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var result = new java.util.HashMap<String, String>();
            for (var entry : root.entrySet()) if (entry.getValue().isJsonPrimitive()) result.put(entry.getKey(), entry.getValue().getAsString());
            return java.util.Map.copyOf(result);
        } catch (Exception ignored) {
            return java.util.Map.of();
        }
    }

    private static String playtestTurkish(String key) {
        String translated = PLAYTEST_TR.get(key);
        return translated == null ? net.minecraft.network.chat.Component.translatable(key).getString() : translated;
    }

    /** Continue the same character after chapter 4; this is test setup, not a story reset. */
    public static void continuePlaythrough(MinecraftServer server) {
        ServerPlayer player = p(server);
        StoryManager.data(player).putString("Stage", "ch4_done");
        StoryManager.play(player, "ch5_night");
        say(player, "continuous chapter 5 start");
    }

    public static boolean advancePlaythrough(MinecraftServer server) {
        ServerPlayer player = p(server);
        if (!StoryManager.data(player).getString("Ended").isEmpty()) return true;
        if ("white".equals(StoryManager.data(player).getString(StoryPanel.PATH))) {
            playthroughWhiteRoadStep(server);
            tracePlaythrough(server);
            return !StoryManager.data(player).getString("Ended").isEmpty();
        }
        String scene = StoryManager.data(player).getString("Scene");
        StoryScenes.Scene current = scene.isEmpty() ? null : StoryScenes.get(scene);
        if (current != null) {
            String choice = playthroughChoice(current);
            DevSelfTest.say("PLAYTHROUGH choice taken=" + scene + ":" + choice + " (first offered)");
            tracePlaythrough(server);
            StoryManager.answer(player, scene, choice);
            tracePlaythrough(server);
        } else if (!playthroughAutoStep(server)) {
            server.overworld().setDayTime(server.overworld().getDayTime() + 1000);
        }
        tracePlaythrough(server);
        return !StoryManager.data(player).getString("Ended").isEmpty();
    }

    private static String playthroughChoice(StoryScenes.Scene scene) {
        String sensible = switch (scene.id()) {
            case "ch5_voice" -> "no";
            case "ch5_sure" -> "live";
            case "ch5_grave" -> "white";
            default -> "";
        };
        return scene.choices().stream().anyMatch(c -> c.id().equals(sensible)) ? sensible
                : scene.choices().isEmpty() ? "" : scene.choices().get(0).id();
    }

    public static boolean isPlaythroughEnded(MinecraftServer server) {
        return !StoryManager.data(p(server)).getString("Ended").isEmpty();
    }

    /** One human-sized playthrough action: finish the visible scene, or follow its current objective. */
    public static boolean playthroughAutoStep(MinecraftServer server) {
        ServerPlayer player = p(server);
        var data = StoryManager.data(player);
        String sceneId = data.getString("Scene");
        StoryScenes.Scene scene = sceneId.isEmpty() ? null : StoryScenes.get(sceneId);
        if (scene != null) {
            String choice = playthroughChoice(scene);
            DevSelfTest.say("PLAYTHROUGH choice taken=" + sceneId + ":" + choice + " (first sensible)");
            tracePlaythrough(server);
            StoryManager.answer(player, sceneId, choice);
            tracePlaythrough(server);
            return true;
        }
        String goal = data.getString(StoryQuest.GOAL);
        if (goal.isEmpty()) return false;
        String[] a = goal.split("\\|", -1);
        switch (a[0]) {
            case "reach" -> StoryPlaces.teleport(player, a[1]);
            case "touch", "touchall", "escort" -> {
                var escorts = a[0].equals("escort") ? StoryManager.tagged(player, a[1], 2048) : java.util.List.<NarutoNpcEntity>of();
                BlockPos target = StoryQuest.target(player);
                if (target != null) {
                    player.teleportTo(player.serverLevel(), target.getX() + 0.5, target.getY(), target.getZ() + 0.5, player.getYRot(), player.getXRot());
                    if (a[0].startsWith("touch")) StoryQuest.touch(player, target);
                    else for (var escort : escorts) {
                        escort.teleportTo(player.getX() + 1.5, player.getY(), player.getZ() + 1.5);
                    }
                }
            }
            case "collect" -> {
                for (String part : a[1].split(",")) {
                    String[] item = part.split("\\*");
                    var stack = new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(item[0])), Integer.parseInt(item[1]));
                    if (!stack.isEmpty() && !player.getInventory().add(stack)) player.drop(stack, false);
                }
                StoryQuest.tick(player);
            }
            case "clear" -> strike(server, a[1]);
            case "night" -> {
                if (a.length > 2 && !a[2].isEmpty()) StoryPlaces.teleport(player, a[2]);
                player.serverLevel().setDayTime(player.serverLevel().getDayTime() + (15000 - Math.floorMod(player.serverLevel().getDayTime(), 24000) + 24000) % 24000);
                StoryQuest.tick(player);
            }
            case "sneak" -> {
                crouch(server, true);
                StoryPlaces.teleport(player, a[1]);
            }
            case "wait" -> {
                if (a.length > 3 && !a[3].isEmpty()) StoryPlaces.teleport(player, a[3]);
                long ticks = Long.parseLong(a[1]);
                player.serverLevel().setDayTime(player.serverLevel().getDayTime() + ticks);
                data.putInt("GoalStep", Math.max(data.getInt("GoalStep"), Integer.parseInt(a[1]) - 10));
                StoryQuest.tick(player);
            }
            default -> { return false; }
        }
        DevSelfTest.say("PLAYTHROUGH objective action " + goal + " at " + player.blockPosition().toShortString());
        return true;
    }

    /** Complete the White Road through its actual tasks, decisions, and summit. */
    public static boolean isPlaythroughWhiteRoad(MinecraftServer server) {
        ServerPlayer player = p(server);
        String stage = StoryManager.stage(player);
        return !StoryManager.data(player).getString("Ended").isEmpty()
                || ("white".equals(StoryManager.data(player).getString(StoryPanel.PATH)) && (stage.startsWith("ch5") || stage.startsWith("ch6")));
    }

    public static boolean playthroughWhiteRoadStep(MinecraftServer server) {
        ServerPlayer player = p(server);
        if (!"white".equals(StoryManager.data(player).getString(StoryPanel.PATH))) return false;
        if (!StoryManager.data(player).getString("Ended").isEmpty()) return true;
        String stage = StoryManager.stage(player);
        if (playthroughAutoStep(server)) return true;
        if (!stage.startsWith("ch5_white") && !stage.startsWith("ch6_white")) return true;
        for (String task : StoryUnion.TASKS) {
            if (!StoryUnion.taskState(player, task).equals("done")) {
                StoryUnion.start(player, task);
                DevSelfTest.say("PLAYTHROUGH White Road task start=" + task);
                return true;
            }
        }
        for (String card : StoryUnion.CARDS) {
            if (StoryUnion.decision(player, card).isEmpty()) {
                StoryUnion.decide(player, card);
                DevSelfTest.say("PLAYTHROUGH White Road card start=" + card);
                return true;
            }
        }
        for (String village : StoryUnion.VILLAGES) {
            if (StoryUnion.trust(player, village) < StoryUnion.NEEDED) {
                StoryUnion.help(player, village);
                DevSelfTest.say("PLAYTHROUGH White Road trust help=" + village + " trust=" + StoryUnion.trust(player, village));
                return true;
            }
        }
        if (StoryUnion.summitReady(player) && !StoryManager.flag(player, "summit_started")) {
            StoryUnion.summit(player);
            DevSelfTest.say("PLAYTHROUGH White Road summit started");
            return true;
        }
        return false;
    }

    /** Day, then night, in the shinobi world (its clock is the overworld's). */
    public static void time(MinecraftServer server, long time) {
        server.overworld().setDayTime(time);
        say(p(server), "time " + time);
    }

    /** The test crouches the way a sneaking player does. */
    public static void crouch(MinecraftServer server, boolean on) {
        p(server).setShiftKeyDown(on);
        p(server).setPose(on ? net.minecraft.world.entity.Pose.CROUCHING : net.minecraft.world.entity.Pose.STANDING);
    }

    public static void go(MinecraftServer server, String place) {
        StoryPlaces.teleport(p(server), place);
        say(p(server), "went to " + place + " " + StoryPlaces.pos(p(server), place));
    }

    public static void touch(MinecraftServer server, String place) {
        ServerPlayer player = p(server);
        boolean done = StoryQuest.touch(player, StoryPlaces.pos(player, place));
        say(player, "touched " + place + (done ? "" : " (FAIL nothing happened)"));
    }

    /** A duel won by the test: hits hard enough to bring a strong one to their kneeling floor. */
    public static void duel(MinecraftServer server, String tag) {
        ServerPlayer player = p(server);
        for (var foe : StoryManager.tagged(player, tag, 256)) {
            for (int i = 0; i < 60 && foe.isAlive() && !foe.isInvulnerable(); i++) {
                foe.invulnerableTime = 0;
                foe.hurt(player.damageSources().playerAttack(player), 60.0F);
            }
            DevSelfTest.say("    " + tag + " hp " + (int) foe.getHealth() + "/" + (int) foe.getMaxHealth() + ", kneeling " + foe.isInvulnerable());
        }
        say(player, "duel with " + tag);
    }

    /** The test's hands: every foe with this tag is struck down (or to its kneeling floor). */
    public static void strike(MinecraftServer server, String tag) {
        ServerPlayer player = p(server);
        var foes = new java.util.ArrayList<>(StoryManager.tagged(player, tag, 256));
        if (foes.isEmpty()) {
            var orphaned = player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(256),
                    npc -> tag.equals(npc.getPersistentData().getString(StoryManager.NPC)));
            if (!orphaned.isEmpty()) {
                DevSelfTest.say("PLAYTHROUGH unstick: " + orphaned.size() + " visible " + tag + " NPCs lacked this player's story owner; binding for fight objective");
                for (var npc : orphaned) {
                    npc.getPersistentData().putString(StoryManager.FOR, player.getUUID().toString());
                    foes.add(npc);
                }
            }
        }
        for (var foe : foes) {
            float before = foe.getHealth();
            int landed = 0;
            for (int i = 0; i < 40 && foe.isAlive() && !foe.isInvulnerable(); i++) {
                foe.invulnerableTime = 0;
                if (foe.hurt(player.damageSources().playerAttack(player), 12.0F)) landed++;
            }
            DevSelfTest.say("    " + tag + " hp " + (int) before + "/" + (int) foe.getMaxHealth() + " -> " + (int) foe.getHealth() + ", " + landed
                    + " hits landed, alive " + foe.isAlive() + ", allied " + foe.isAlliedTo(player) + ", floor " + foe.getPersistentData().contains("NsnStoryFloor"));
        }
        say(player, "struck " + foes.size() + " " + tag);
    }

    /** The test's shortcut for another village's Kage scene: the Kage met, the piece marked. */
    public static void meet(MinecraftServer server, String village) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        StoryManager.data(player).putString("Here", village);
        StoryManager.run(player, "met_kage");
        DevSelfTest.say("  met the " + village + " Kage, fragment at " + StoryManager.World.get(server).fragments.get(village));
    }

    public static void end(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        DevSelfTest.say("  end: fragments " + StoryManager.fragments(player) + ", light " + StoryManager.data(player).getInt("Light") + ", shadow "
                + StoryManager.data(player).getInt("Shadow") + ", notes " + player.getInventory().countItem(net.minecraft.world.item.Items.WRITTEN_BOOK)
                + ", stage " + StoryManager.stage(player) + ", origin scroll " + player.getInventory().contains(new ItemStack(ModItems.SHINOBI_ORIGIN_SCROLL.get()))
                + ", village " + PlayerNinjaProgressData.village(player) + ", choices " + StoryManager.data(player).getList("Choices", 8));
    }

    // ---------------------------------------------------------------- chapters 5 and 6 (second line "story5"; HIKAYE_BOLUM5_6_PLAN.md)

    /** A fresh story (its places made by the armband's answer), then straight to the night after chapter 4. */
    public static void ch5(MinecraftServer server) {
        ServerPlayer player = p(server);
        player.getPersistentData().remove("NsnStory");
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 20 * 60 * 30, 4, false, false));
        StoryManager.armband(player);
        StoryManager.answer(player, "start_ask", "story");
        var d = StoryManager.data(player);
        d.remove("Scene");
        d.remove(StoryQuest.GOAL);
        d.putString("Stage", "ch4_done");
        StoryManager.play(player, "ch5_night");
        say(player, "chapter 5 begins");
    }

    /** Mode "romance" (3 Dec): chapter 5 after the voice was refused, the grave as the goal, 90 blocks from it. */
    public static void romance(MinecraftServer server) {
        ch5(server);
        ServerPlayer player = p(server);
        var d = StoryManager.data(player);
        d.remove("Scene");
        StoryManager.run(player, "stage:ch5");
        StoryManager.run(player, "flag:voice_refused");
        StoryManager.run(player, "objective:ch5_grave");
        StoryQuest.run(player, "goal", "reach|field_grave|8|ch5_grave");
        StoryPlaces.teleport(player, "field");
        var level = player.serverLevel();
        int x = player.getBlockX() + 90, z = player.getBlockZ() + 20;
        level.getChunk(x >> 4, z >> 4);   // loaded first, or the height map says the bottom of the world
        player.teleportTo(level, x + 0.5, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z), z + 0.5, 0, 0);
        time(server, 6000);
        say(player, "romance: ch5, goal " + StoryQuest.target(player));
    }

    /** Mode "places": stands off a story place, looking at it. */
    public static void view(MinecraftServer server, String place, int dx, int dy, int dz) {
        ServerPlayer player = p(server);
        StoryManager.data(player).remove("Scene");
        StoryPlaces.teleport(player, place);
        BlockPos at = StoryPlaces.pos(player, place);
        player.getAbilities().mayfly = player.getAbilities().flying = true;
        player.onUpdateAbilities();
        float yaw = (float) Math.toDegrees(Math.atan2(dx, -dz));
        player.teleportTo(player.serverLevel(), at.getX() + dx + 0.5, at.getY() + dy, at.getZ() + dz + 0.5, yaw, (float) Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        say(player, "view " + place + " " + at);
    }

    /** A scene's own npc action, from wherever the player is (the one waiting may be a village away). */
    public static void npc(MinecraftServer server, String arg) {
        StoryQuest.run(p(server), "npc", arg);
    }

    public static void count(MinecraftServer server, String tag) {
        say(p(server), "npc " + tag + " near: " + StoryManager.tagged(p(server), tag, 64).stream().map(n -> n.blockPosition().toShortString()).toList());
    }

    /** Every village's task spots, with the roof or ground height over the point they were looked for from. */
    public static void streets(MinecraftServer server) {
        for (ShinobiVillage v : ShinobiVillage.values()) for (int n = 1; n <= 3; n++) {
            BlockPos at = StoryPlaces.pos(p(server), "vil_" + v.key() + "_" + n);
            if (at != null) say(p(server), "street vil_" + v.key() + "_" + n + " " + at.toShortString() + ", village centre height "
                    + StoryManager.World.surface(StoryPlaces.level(p(server), "home"), StoryManager.zone(v).horizontalCenter().getX(), StoryManager.zone(v).horizontalCenter().getZ()).getY());
        }
    }

    /** At home with this goal ("" none): does the pupil come? */
    public static void pupil(MinecraftServer server, String goal) {
        ServerPlayer player = p(server);
        PlayerNinjaProgressData.setVillage(player, ShinobiVillage.LEAF);
        StoryManager.data(player).remove("Scene");
        if (goal.isEmpty()) StoryManager.data(player).remove(StoryQuest.GOAL);
        else StoryManager.data(player).putString(StoryQuest.GOAL, goal);
        StoryPlaces.teleport(player, "home");
    }

    public static void scene(MinecraftServer server, String what) {
        say(p(server), what + ": scene '" + StoryManager.data(p(server)).getString("Scene") + "', pupil born " + StorySide.tag(p(server), "pupil").getBoolean("Born"));
    }

    /** Sakura, his girlfriend, three steps before him. */
    public static void sakura(MinecraftServer server) {
        ServerPlayer player = p(server);
        StoryRomance.tag(player, "sakura").putInt("S", StoryRomance.DATING);
        StoryRomance.tag(player, "sakura").putInt("P", 80);
        var at = player.position().add(player.getLookAngle().multiply(3, 0, 3));
        NarutoNpcEntity her = NarutoNpcPopulationManager.bringUnique(player.serverLevel(), NarutoNpcVariant.SAKURA,
                BlockPos.containing(at.x, player.getY(), at.z));   // the world's one Sakura, never a second copy
        if (her != null) {
            her.setYRot(player.getYRot() + 180);
            her.setNoAi(true);
        }
        say(player, "sakura here, alone " + StoryRomance.alone(player, StoryRomance.get("sakura")));
    }

    public static void talkSakura(MinecraftServer server) {
        ServerPlayer player = p(server);
        NarutoNpcEntity her = StoryRomance.near(player, StoryRomance.get("sakura"), 16);
        if (her != null) StoryRomance.talk(player, StoryRomance.get("sakura"), her);
        say(player, "talked to sakura: scene " + StoryManager.data(player).getString("Scene"));
    }

    /** Mode "rquests" (3 Dec): her own quests. A heroine met, her n-th quest about to open, near him and free to move. */
    public static void rquest(MinecraftServer server, String id, NarutoNpcVariant variant, int q, int points) {
        ServerPlayer player = p(server);
        var t = StoryRomance.tag(player, id);
        t.putInt("S", StoryRomance.MET);
        t.putInt("P", points);
        t.putInt("Q", q);
        t.putBoolean("After", true);   // the talk after the cave is not under test here
        var at = player.position().add(player.getLookAngle().multiply(3, 0, 3));
        NarutoNpcEntity her = NarutoNpcPopulationManager.bringUnique(player.serverLevel(), variant, BlockPos.containing(at.x, player.getY(), at.z));
        if (her != null) her.setYRot(player.getYRot() + 180);
        say(player, id + " here: " + (her != null) + ", Q " + q + ", P " + points);
    }

    public static void talk(MinecraftServer server, String id) {
        ServerPlayer player = p(server);
        NarutoNpcEntity her = StoryRomance.near(player, StoryRomance.get(id), 96);
        if (her != null && her.distanceTo(player) > 4) {   // she wandered off while the test waited: he walks over to her
            say(player, id + " had wandered " + (int) her.distanceTo(player) + " blocks");
            player.teleportTo(player.serverLevel(), her.getX() + 2, her.getY(), her.getZ(), player.getYRot(), 0);
        }
        StoryManager.data(player).remove("Scene");
        if (her != null) StoryRomance.talk(player, StoryRomance.get(id), her);
        say(player, "talked to " + id + " (" + (her != null) + "): scene '" + StoryManager.data(player).getString("Scene") + "', Q " + StoryRomance.tag(player, id).getInt("Q")
                + ", follows " + StoryRomance.tag(player, id).getBoolean("F") + ", biome " + player.serverLevel().getBiome(player.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("?"));
    }

    public static void offer(MinecraftServer server, String id) {
        ServerPlayer player = p(server);
        StoryManager.data(player).remove("Scene");
        StoryRomance.run(player, "quest|" + id);
        say(player, id + " offered: scene '" + StoryManager.data(player).getString("Scene") + "', Q " + StoryRomance.tag(player, id).getInt("Q") + ", follows " + StoryRomance.tag(player, id).getBoolean("F"));
    }

    /** Walks him to the nearest land of a kind (her journey's end) and logs whether she kept up. */
    public static void travel(MinecraftServer server, String id, String land) {
        ServerPlayer player = p(server);
        var level = player.serverLevel();
        var gen = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        BlockPos top = null;   // rings outward at the height of the land, each hit checked on the surface where she would stand
        for (int r = 48; r <= 4000 && top == null; r += 48)
            for (int k = 0; k < r / 6 && top == null; k++) {
                double a = Math.PI * 2 * k / (r / 6);
                int x = player.getBlockX() + (int) (Math.cos(a) * r), z = player.getBlockZ() + (int) (Math.sin(a) * r);
                if (!StoryRomance.land(gen.getNoiseBiome(x >> 2, 18, z >> 2, sampler), land)) continue;
                level.getChunk(x >> 4, z >> 4);
                BlockPos at = new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z), z);
                if (StoryRomance.land(level.getBiome(at), land)) top = at;
            }
        if (top == null) {
            say(player, "no " + land + " on the surface within 4000 blocks");
            return;
        }
        NarutoNpcEntity her = StoryRomance.near(player, StoryRomance.get(id), 64);
        player.teleportTo(level, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 0, 0);
        if (her != null) her.teleportTo(top.getX() + 2.5, top.getY(), top.getZ() + 0.5);   // as if she had walked it beside him
        say(player, "travelled to " + land + " at " + top.getX() + ", " + top.getZ() + " with her: " + (her != null));
    }

    /** Where she is now: a follower teleports after him when he goes far. */
    public static void where(MinecraftServer server, String id) {
        ServerPlayer player = p(server);
        NarutoNpcEntity her = StoryRomance.near(player, StoryRomance.get(id), 64);
        say(player, id + (her == null ? " not within 64 blocks" : " is " + (int) her.distanceTo(player) + " blocks away"));
    }

    public static void rain(MinecraftServer server, boolean on) {
        ServerPlayer player = p(server);
        server.overworld().setWeatherParameters(on ? 0 : 6000, on ? 6000 : 0, on, false);   // other worlds share the overworld's weather
        say(player, "rain " + player.serverLevel().isRaining());
    }

    /** Answers the waiting scenes in turn (the preferred choice where offered, else the first) until none waits or one stays. */
    public static void through(MinecraftServer server, String prefer) {
        ServerPlayer player = p(server);
        for (int i = 0; i < 10; i++) {
            String scene = StoryManager.data(player).getString("Scene");
            StoryScenes.Scene sc = scene.isEmpty() ? null : StoryScenes.get(scene);
            if (sc == null) break;
            String choice = "";
            if (!sc.choices().isEmpty()) {
                choice = sc.choices().stream().anyMatch(c -> c.id().equals(prefer)) ? prefer : sc.choices().get(0).id();
                DevSelfTest.say("PLAYTHROUGH choice taken=" + scene + ":" + choice + (prefer.isEmpty() ? " (first offered)" : " (preferred)"));
            }
            answer(server, scene, choice);
            say(player, "through " + scene + ":" + choice);
            if (scene.equals(StoryManager.data(player).getString("Scene"))) break;
        }
    }

    /** The village under test (the "ruin" modes): leaf, sand or stone. */
    public static ShinobiVillage ruinVillage = ShinobiVillage.LEAF;

    /** The village seen from the ground (up=false) or from high above its heart, looking down (a spectator: no fall). */
    public static void leafView(MinecraftServer server, boolean up) {
        ServerPlayer player = p(server);
        var level = server.getLevel(ShinobiDimensions.SHINOBI_WORLD);
        server.overworld().setDayTime(6000);
        BlockPos c = VillageDevastation.zone(ruinVillage).horizontalCenter();
        BlockPos ground = StoryManager.World.surface(level, c.getX() + 20, c.getZ() + 30);
        player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        if (up) player.teleportTo(level, c.getX() + 0.5, ground.getY() + 70, c.getZ() + 60.5, 180F, 50F);
        else player.teleportTo(level, ground.getX() + 0.5, ground.getY() + 2, ground.getZ() + 0.5, 180F, 10F);
        DevSelfTest.say("  " + ruinVillage + " view " + (up ? "from above" : "on the ground") + " at " + player.blockPosition().toShortString());
    }

    public static void ruinLeaf(MinecraftServer server) {
        VillageRuinData.get(server).ruin(ruinVillage);
        DevSelfTest.say("  " + ruinVillage + " is ruined");
    }

    public static void ruinCount(MinecraftServer server) {
        ServerPlayer player = p(server);
        var level = player.serverLevel();
        var ruins = VillageRuinData.get(server);
        int wrecked = 0, all = 0;
        var z = VillageDevastation.zone(ruinVillage);
        for (int cx = z.minX() >> 4; cx <= z.maxX() >> 4; cx++) for (int cz = z.minZ() >> 4; cz <= z.maxZ() >> 4; cz++) {
            all++;
            if (ruins.isDevastated(ruinVillage, cx, cz)) wrecked++;
        }
        int fire = 0, war = 0;
        BlockPos c = player.blockPosition();
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-64, -80, -64), c.offset(64, 10, 64))) {
            var st = level.getBlockState(b);
            if (st.is(net.minecraft.world.level.block.Blocks.FIRE)) fire++;
            if (st.is(ModBlocks.WAR_FIRE.get())) war++;
        }
        DevSelfTest.say("  " + ruinVillage + " chunks wrecked " + wrecked + "/" + all + ", fire " + fire + ", war fire " + war + " round the watcher");
    }

    /** Into the hidden room itself (the place's teleport lifts the player out of anything solid: onto the roof). */
    public static void room(MinecraftServer server) {
        ServerPlayer player = p(server);
        BlockPos at = StoryPlaces.pos(player, "cave_room");
        var level = player.serverLevel();
        DevSelfTest.say("  room " + at.toShortString() + ": feet " + level.getBlockState(at).getBlock() + ", head " + level.getBlockState(at.above()).getBlock()
                + ", below " + level.getBlockState(at.below()).getBlock());
        player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180F, 5F);
        say(player, "in the room");
    }

    public static void play(MinecraftServer server, String scene) {
        StoryManager.play(p(server), scene);
        say(p(server), "played " + scene);
    }

    public static void panel(MinecraftServer server) {
        StoryPanel.send(p(server));
        DevSelfTest.say("  panel: " + StoryPanel.packet(p(server)));
    }

    public static void task(MinecraftServer server, String id) {
        StoryUnion.start(p(server), id);
        say(p(server), "task " + id + " -> " + StoryUnion.taskState(p(server), id));
    }

    public static void card(MinecraftServer server, String id) {
        StoryUnion.decide(p(server), id);
        say(p(server), "card " + id);
    }

    /** The test's shortcut to the summit: every village trusts, every card is decided. */
    public static void summit(MinecraftServer server) {
        ServerPlayer player = p(server);
        for (String v : StoryUnion.VILLAGES) StoryUnion.addTrust(player, v, 100);
        for (String c : StoryUnion.CARDS) if (StoryUnion.decision(player, c).isEmpty()) StoryUnion.card(player, c, "o1");
        StoryManager.data(player).remove("Scene");
        DevSelfTest.say("  summit ready " + StoryUnion.summitReady(player));
        StoryUnion.summit(player);
        say(player, "summit called, kage near " + StoryManager.tagged(player, "summit_kage", 128).size());
    }

    public static void union(MinecraftServer server) {
        ServerPlayer player = p(server);
        war(server);
        DevSelfTest.say("  union leads " + org.narutoshinobinations.mod.VillageUnion.leads(player) + ", name '" + PlayerNinjaProgressData.union(player)
                + "', ended '" + StoryManager.data(player).getString("Ended") + "'");
    }

    /** The civilians round a village's first spot. */
    public static void civilians(MinecraftServer server, String village) {
        ServerPlayer player = p(server);
        StoryPlaces.teleport(player, "vil_" + village + "_1");
        var all = player.serverLevel().getEntitiesOfClass(ShinobiCivilianEntity.class, player.getBoundingBox().inflate(160.0D));
        DevSelfTest.say("  civilians near the " + village + ": " + all.size() + " (alive " + all.stream().filter(c -> c.isAlive()).count() + ")");
    }

    /** Back to the grave with the White Road undone (no Union), for the Red Road. */
    public static void red(MinecraftServer server) {
        ServerPlayer player = p(server);
        PlayerNinjaProgressData.setUnion(player, "");
        var d = StoryManager.data(player);
        for (String k : java.util.List.copyOf(d.getAllKeys())) if (!k.equals("Mode")) d.remove(k);
        d.putString("Stage", "ch5");
        StoryManager.play(player, "ch5_grave");
        say(player, "the grave again, for the Red Road");
    }

    public static void recruit(MinecraftServer server, String id) {
        ServerPlayer player = p(server);
        StoryRecruits.start(player, id);
        say(player, "recruit " + id + " -> " + StoryRecruits.state(player, id));
    }

    /** The test walks to where the recruit was last seen. */
    public static void toRecruit(MinecraftServer server) {
        ServerPlayer player = p(server);
        var d = StoryManager.data(player);
        if (!d.contains(StoryRecruits.AT)) {
            DevSelfTest.say("  FAIL no whereabouts");
            return;
        }
        BlockPos at = BlockPos.of(d.getLong(StoryRecruits.AT));
        var level = server.getLevel(ShinobiDimensions.SHINOBI_WORLD);
        BlockPos top = StoryManager.World.surface(level, at.getX(), at.getZ() + 4);
        player.teleportTo(level, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 180F, 5F);
        say(player, "walked to the recruit's trail " + at.toShortString());
    }

    /** The others join as the test's shortcut (the answers are covered by the GameTests). */
    public static void joinMany(MinecraftServer server, String... ids) {
        for (String id : ids) StoryRecruits.set(p(server), id, "joined");
        DevSelfTest.say("  joined " + StoryRecruits.count(p(server), "joined") + ", refused " + StoryRecruits.count(p(server), "refused"));
    }

    public static void declare(MinecraftServer server) {
        StoryWar.declare(p(server));
        say(p(server), "declare");
    }

    public static void raid(MinecraftServer server, String key) {
        StoryWar.askRaid(p(server), key);
        say(p(server), "raid asked " + key);
    }

    public static void war(MinecraftServer server) {
        ServerPlayer player = p(server);
        var d = StoryManager.data(player);
        DevSelfTest.say("  war '" + d.getString(StoryWar.WAR) + "' round " + d.getInt(StoryWar.ROUND) + " raid '" + d.getString(StoryWar.RAID)
                + "' t " + d.getInt(StoryWar.RAID_T) + ", alive foes " + StoryManager.tagged(player, StoryWar.FOE, 512).stream().filter(e -> e.isAlive()).count()
                + " cmd " + StoryManager.tagged(player, StoryWar.CMD, 512).stream().filter(e -> e.isAlive()).count()
                + " defenders " + StoryManager.tagged(player, StoryWar.RAID_FOE, 512).stream().filter(e -> e.isAlive()).count()
                + ", ruined " + VillageRuinData.get(server).ruined() + ", declared " + PlayerNinjaProgressData.declaredWar(player)
                + ", hp " + (int) player.getHealth() + ", civilians near " + player.serverLevel().getEntitiesOfClass(ShinobiCivilianEntity.class,
                player.getBoundingBox().inflate(96.0D), c -> c.isAlive()).size() + ", SP " + PlayerSkillData.getAvailablePoints(player) + " JP " + PlayerShinobiData.getJutsuPoints(player)
                + ", nin " + PlayerSkillData.get(player, SkillType.NINJUTSU) + " med " + PlayerSkillData.get(player, SkillType.MEDICAL_JUTSU) + " tai " + PlayerSkillData.get(player, SkillType.TAIJUTSU));
    }

    /** Fire blocks round the player (the raid burns). */
    public static void fires(MinecraftServer server) {
        ServerPlayer player = p(server);
        var level = player.serverLevel();
        int fire = 0;
        BlockPos c = player.blockPosition();
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-48, -12, -48), c.offset(48, 24, 48))) {
            if (level.getBlockState(b).is(net.minecraft.world.level.block.Blocks.FIRE)) fire++;
        }
        DevSelfTest.say("  fire blocks within 48: " + fire);
    }
}
