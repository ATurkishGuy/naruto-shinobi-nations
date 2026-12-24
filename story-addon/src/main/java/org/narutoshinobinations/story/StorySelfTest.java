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
        strong(player);
        player.setHealth(player.getMaxHealth());
        DevSelfTest.say("PLAYTHROUGH combat prep: resistance, regeneration, fire resistance, strength; hp=" + player.getHealth());
    }

    /** The bot's shield, given again whenever a death or a drink took it (it tests the story, not the fights' difficulty). */
    private static void strong(ServerPlayer player) {
        var shield = player.getEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);
        if (shield != null && shield.getAmplifier() >= 4) return;
        int duration = 20 * 60 * 180;   // the whole run, now that nothing is skipped
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, duration, 4, false, false));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, duration, 3, false, false));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, duration, 0, false, false));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, duration, 4, false, false));
    }

    public static void answer(MinecraftServer server, String scene, String choice) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        String currentId = StoryManager.data(player).getString("Scene");
        if (playthroughMode && !currentId.isEmpty()) {
            StoryScenes.Scene current = StoryScenes.get(currentId);
            if (current != null && !current.choices().isEmpty()) {
                String picked = playthroughChoice(player, current);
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
        String stage = StoryManager.stage(player);
        // no shortcut any more (17 Dec 2026): a story that did not reach chapter 4's end on its own goes on through the
        // same goal-following loop, so a stuck spot shows as STUCK instead of being skipped
        DevSelfTest.say("PLAYTHROUGH chapters 0-4 steps over at stage=" + stage + " scene=" + StoryManager.data(player).getString("Scene")
                + " goal=" + StoryManager.data(player).getString(StoryQuest.GOAL)
                + (stage.equals("ch4_done") || StoryPanel.chapter(stage) >= 5 ? " (chapter 4 ended on its own)" : " (still under way: the loop goes on)"));
    }

    /** The nameless grave in a pause of the story: three poppies picked, then at the grave, as a player would walk there. */
    static void toruWalk(ServerPlayer player) {
        BlockPos grave = StorySide.target(player, "toru");
        if (grave == null) return;
        ItemStack poppies = new ItemStack(net.minecraft.world.item.Items.POPPY, StorySide.FLOWERS);
        if (!player.getInventory().add(poppies)) player.drop(poppies, false);
        net.minecraft.server.level.ServerLevel world = player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        BlockPos at = StoryManager.World.surface(world, grave.getX(), grave.getZ() + 3);
        player.teleportTo(world, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180F, 20F);
        StorySide.tick(player);
        DevSelfTest.say("PLAYTHROUGH side toru: at the grave " + grave.toShortString() + ", scene=" + StoryManager.data(player).getString("Scene")
                + ", still open=" + StorySide.toruOpen(player));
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
            String choice = playthroughChoice(player, current);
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

    /** The sensible pick where the road splits, else the first choice the player is actually shown (its condition holds). */
    private static String playthroughChoice(ServerPlayer player, StoryScenes.Scene scene) {
        String sensible = switch (scene.id()) {
            case "start_ask" -> "story";
            case "war_declare", "war_declare2" -> "yes";
            case "ch5_voice" -> "no";
            case "ch5_sure" -> "live";
            case "ch5_grave" -> redRoad ? "red" : "white";
            case "ch3b_m2" -> "comb";   // the first offered is another's: the bot would be refused for ever
            case "ch3b_m3" -> "shells";
            case "ch3b_kenji" -> redRoad ? "sneak" : "talk";
            case "ch3b_quarrel" -> redRoad ? "draw" : "hum";
            case "ch3b_shiro" -> redRoad ? "shame" : "find";
            case "ch3b_43" -> redRoad ? "own" : "thief";
            case "ch3b_raijin" -> redRoad ? "marks" : "blade";
            default -> "";
        };
        var shown = scene.choices().stream().filter(c -> StoryManager.allowed(player, c.cond())).toList();
        if (shown.stream().anyMatch(c -> c.id().equals(sensible))) return sensible;
        if (shown.isEmpty()) return "";
        if (otherAnswers) for (int i = shown.size() - 1; i >= 0; i--) {   // the last one offered, a new one each time a scene comes back
            if (PICKED.add(scene.id() + ":" + shown.get(i).id())) return shown.get(i).id();
        }
        return shown.get(0).id();
    }

    /** Modes "playthrough_other" and "playthrough_red_other": the answers the usual run never gives. */
    public static volatile boolean otherAnswers;
    private static final java.util.Set<String> PICKED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static boolean isPlaythroughEnded(MinecraftServer server) {
        return !StoryManager.data(p(server)).getString("Ended").isEmpty();
    }

    /** One human-sized playthrough action: finish the visible scene, or follow its current objective. */
    public static boolean playthroughAutoStep(MinecraftServer server) {
        ServerPlayer player = p(server);
        strong(player);
        var data = StoryManager.data(player);
        String sceneId = data.getString("Scene");
        StoryScenes.Scene scene = sceneId.isEmpty() ? null : StoryScenes.get(sceneId);
        if (scene != null) {
            String choice = playthroughChoice(player, scene);
            DevSelfTest.say("PLAYTHROUGH choice taken=" + sceneId + ":" + choice + " (first sensible)");
            tracePlaythrough(server);
            StoryManager.answer(player, sceneId, choice);
            tracePlaythrough(server);
            return true;
        }
        String goal = data.getString(StoryQuest.GOAL);
        if (StorySide.toruOpen(player) && (goal.isEmpty() || goal.startsWith("nextnight|"))) {   // a pause: the side story's walk
            toruWalk(player);
            return true;
        }
        if (goal.isEmpty() && "red".equals(data.getString(StoryPanel.PATH)) && !StoryManager.stage(player).equals("ch5")) return redStep(server, player);
        return goal.isEmpty() ? walkOn(player) : act(server, data);
    }

    /** Whether the bot takes the Red Road at the grave (and the harder answers in the interlude). */
    public static boolean redRoad;

    /** The Red Road without recruits: war declared, each round struck down, then village after village. */
    private static boolean redStep(MinecraftServer server, ServerPlayer player) {
        var data = StoryManager.data(player);
        switch (StoryWar.state(player)) {
            case "" -> StoryWar.declare(player);
            case "battle" -> {
                strike(server, StoryWar.FOE);
                strike(server, StoryWar.CMD);
            }
            case "campaign" -> {
                if (!data.getString(StoryWar.RAID).isEmpty()) strike(server, StoryWar.RAID_FOE);
                else for (String v : StoryManager.VILLAGES) {
                    if (VillageRuinData.get(server).isRuined(ShinobiVillage.fromKey(v))) continue;
                    StoryWar.askRaid(player, v);
                    break;
                }
            }
            default -> { return false; }
        }
        DevSelfTest.say("PLAYTHROUGH red road: war " + StoryWar.state(player) + ", round " + data.getInt(StoryWar.ROUND) + ", raid '" + data.getString(StoryWar.RAID) + "', ruined " + VillageRuinData.get(server).ruined());
        return true;
    }

    private static void check(String what, boolean ok) {
        DevSelfTest.say("STUCK " + (ok ? "PASS " : "FAIL ") + what);
    }

    /** Mode "unstuck": real deaths and real worlds, one step at a time (the client respawns between them). False when over. */
    public static boolean stuck(MinecraftServer server, int step) {
        ServerPlayer player = p(server);
        var d = StoryManager.data(player);
        switch (step) {
            case 0 -> {
                ch5(server);
                d = StoryManager.data(player);
                d.remove("Scene");
                d.putString("Stage", "ch2");
                StoryPlaces.teleport(player, "field");
                StoryQuest.run(player, "memory", "leaf");
                d.putString("Scene", "frag_leaf");   // read in there: with no scene open the memory is over
            }
            case 1 -> {
                check("in a light's memory", StoryPlaces.isYanki(player.level()));
                d.remove("Scene");
                StoryQuest.run(player, "memory_back", "");
                check("home from it", !StoryPlaces.isYanki(player.level()));
                player.kill();
            }
            case 2 -> {
                check("death after a light's memory wakes in the world", player.isAlive() && !StoryPlaces.isYanki(player.level()));
                d.putString("YankiAt", "y_mem_leaf");   // an old save, caught inside
                StoryPlaces.teleport(player, "y_mem_leaf");
            }
            case 3 -> {
                check("an old save caught in there is sent home", !StoryPlaces.isYanki(player.level()) && !d.contains("YankiAt"));
                d.putString("Stage", "ch4");
                StoryQuest.run(player, "yanki", "on");
                StoryPlaces.teleport(player, "y_hill");
                StoryQuest.run(player, "goal", "reach|y_road|5|y1_gate");
            }
            case 4 -> {
                check("in chapter 4's past", StoryPlaces.isYanki(player.level()));
                BlockPos cave = StoryManager.World.get(server).cave;   // out by another door
                player.teleportTo(server.getLevel(ShinobiDimensions.SHINOBI_WORLD), cave.getX(), cave.getY(), cave.getZ(), 0, 0);
            }
            case 5 -> {
                check("left another way, taken back in", StoryPlaces.isYanki(player.level()) && StoryQuest.target(player) != null);
                player.kill();
            }
            case 6 -> {
                check("death in the past wakes in the past", player.isAlive() && StoryPlaces.isYanki(player.level()));
                StoryQuest.run(player, "nogoal", "");
                StoryQuest.run(player, "yanki", "off");
                check("out of the past", !StoryPlaces.isYanki(player.level()));
                d.putString("Stage", "ch0_hana");
                BlockPos cave = StoryManager.World.get(server).cave;
                player.teleportTo(server.getLevel(ShinobiDimensions.SHINOBI_WORLD), cave.getX(), cave.getY(), cave.getZ(), 0, 0);
                StoryManager.tagged(player, "hana", 160).forEach(net.minecraft.world.entity.Entity::discard);
            }
            case 7 -> {
                check("Hana gone from the cave comes back, once: " + StoryManager.tagged(player, "hana", 48).size(), StoryManager.tagged(player, "hana", 48).size() == 1);
                d.putString("Stage", StoryPanel.INTERLUDE);
                StoryPlaces.teleport(player, "vigil");
                StoryManager.play(player, "ch3b_quarrel");
                player.kill();   // dead with a question open
            }
            case 8 -> {
                check("a question open at death still waits", player.isAlive() && d.getString("Scene").equals("ch3b_quarrel"));
                if (!player.level().dimension().equals(ShinobiDimensions.SHINOBI_WORLD)) DevSelfTest.say("  (woke in " + player.level().dimension().location() + ")");
                StoryPlaces.teleport(player, "vigil");
                StoryManager.answer(player, "ch3b_quarrel", "draw");
                StoryManager.answer(player, "ch3b_draw", "");
                check("the duel is a goal", d.getString(StoryQuest.GOAL).startsWith("duel|hothead"));
                player.kill();
            }
            case 9 -> {
                StoryPlaces.teleport(player, "cave_room");
                check("death in the duel: the marker leads back", StoryQuest.target(player) != null);
                StoryPlaces.teleport(player, "vigil");
            }
            case 10 -> {
                check("the foe is there: " + StoryManager.tagged(player, "hothead", 160).size(), !StoryManager.tagged(player, "hothead", 160).isEmpty());
                StoryManager.tagged(player, "hothead", 160).forEach(net.minecraft.world.entity.Entity::discard);
            }
            case 11 -> {
                check("the foe removed comes again", StoryManager.tagged(player, "hothead", 160).size() == 1);
                duel(server, "hothead");
                check("he kneels, the story goes on: " + d.getString("Scene"), d.getString("Scene").equals("ch3b_draw_down") && d.getString(StoryQuest.GOAL).isEmpty());
                StoryManager.answer(player, "ch3b_draw_down", "");
            }
            default -> { return false; }
        }
        return true;
    }

    /** Modes "lanterns" and "lanterns_red": everything up to chapter 3's end already lived; from the interlude on, the bot plays to an ending. */
    public static void lanterns(MinecraftServer server) {
        ch5(server);
        ServerPlayer player = p(server);
        var d = StoryManager.data(player);
        d.remove("Scene");
        d.putString("Stage", "ch3");
        for (String flag : new String[]{"kenta_saved", "lullaby", "raijin_blade", "raijin_spared", "saw_marks", "cart_fixed", redRoad ? "ch3_hope" : "ch3_truth",
                "wit_done_leaf", "wit_done_sand", "wit_done_mist", "wit_done_cloud", "wit_done_stone"}) StoryManager.run(player, "flag:" + flag);
        if (!redRoad) StoryManager.run(player, "flag:dug_grave");
        time(server, 6000);
        StoryPlaces.teleport(player, "camp_tent");
        StoryManager.play(player, "ch3_end");
        say(player, "the interlude begins");
    }

    /** Does what an open goal asks: the main story's, or a tale's (its own slot). */
    private static boolean act(MinecraftServer server, net.minecraft.nbt.CompoundTag data) {
        ServerPlayer player = p(server);
        String goal = data.getString(StoryQuest.GOAL);
        String[] a = goal.split("\\|", -1);
        switch (a[0]) {
            case "reach" -> StoryPlaces.teleport(player, a[1]);
            case "lead" -> StoryPlaces.teleport(player, a[2]);
            case "touch", "touchall", "escort" -> {
                var escorts = a[0].equals("escort") ? StoryManager.tagged(player, a[1], 2048) : java.util.List.<NarutoNpcEntity>of();
                BlockPos target = StoryQuest.target(player, data);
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
            case "duel" -> duel(server, a[1]);
            case "nextnight" -> {   // a player sleeps the day away: past noon, then into the night
                var clock = player.getServer().overworld();
                long day = clock.getDayTime() - Math.floorMod(clock.getDayTime(), 24000L);
                if (Math.floorMod(clock.getDayTime(), 24000L) >= 12000L) clock.setDayTime(day + 24000L + 6000L);
                StoryQuest.tick(player);   // daylight seen
                clock.setDayTime(clock.getDayTime() - Math.floorMod(clock.getDayTime(), 24000L) + 15000L);
                StoryQuest.tick(player);
            }
            case "night" -> {
                if (a.length > 2 && !a[2].isEmpty()) StoryPlaces.teleport(player, a[2]);
                player.getServer().overworld().setDayTime(player.getServer().overworld().getDayTime() + (15000 - Math.floorMod(player.getServer().overworld().getDayTime(), 24000) + 24000) % 24000);
                StoryQuest.tick(player);
            }
            case "day" -> {
                StoryPlaces.teleport(player, a[2]);
                long time = player.getServer().overworld().getDayTime();
                player.getServer().overworld().setDayTime(time - Math.floorMod(time, 24000L) + 24000L);
                StoryQuest.tick(player);
            }
            case "sneak" -> {
                crouch(server, true);
                StoryPlaces.teleport(player, a[1]);
            }
            case "wait" -> {
                if (a.length > 3 && !a[3].isEmpty()) StoryPlaces.teleport(player, a[3]);
                long ticks = Long.parseLong(a[1]);
                player.getServer().overworld().setDayTime(player.getServer().overworld().getDayTime() + ticks);
                data.putInt("GoalStep", Math.max(data.getInt("GoalStep"), Integer.parseInt(a[1]) - 10));
                StoryQuest.tick(player);
            }
            default -> { return false; }
        }
        DevSelfTest.say("PLAYTHROUGH objective action " + goal + " at " + player.blockPosition().toShortString());
        return true;
    }

    /**
     * No goal and no scene: what a player does next, by the stage (17 Dec 2026: the playthrough no longer runs the
     * scripted shortcuts of chapters 0-2). Chapter 0's talk, way out and fight; afterwards the objective's own mark
     * (the crossroads, the village, the nearest light or Kage), walked to. False: nothing to walk to, time passes.
     */
    static boolean walkOn(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        String stage = StoryManager.stage(player);
        switch (stage) {
            case "ch0_hana" -> hana(server);
            case "ch0_exit" -> leaveCave(server);
            case "ch0_fight" -> fight(server);
            default -> {
                // a duel with no goal line (wave kind floor:/spar): the foe stands before the player, who fights him
                var foe = player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(48),
                        n -> n.getPersistentData().contains(StoryQuest.FLOOR) && !n.isInvulnerable()
                                && player.getUUID().toString().equals(n.getPersistentData().getString(StoryManager.FOR))).stream().findFirst();
                if (foe.isPresent()) {
                    duel(server, foe.get().getPersistentData().getString(StoryManager.NPC));
                    DevSelfTest.say("PLAYTHROUGH walk on at stage " + stage + ": fought " + foe.get().getPersistentData().getString(StoryManager.NPC));
                    return true;
                }
                BlockPos target = ShinobiDimensions.isShinobiWorld(player.level()) ? StoryManager.target(player) : null;
                if (target == null) return false;
                BlockPos at = StoryManager.World.surface(player.serverLevel(), target.getX(), target.getZ() + 2);
                if (player.blockPosition().closerThan(at, 1.5D)) return false;   // already there: let the story's own tick act
                player.teleportTo(player.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180F, 10F);
            }
        }
        DevSelfTest.say("PLAYTHROUGH walk on at stage " + stage + " -> " + player.blockPosition().toShortString());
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
        strong(player);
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

    // ---------------------------------------------------------------- mode "journal" (22 Dec 2026)

    /** Chapter 5 begun, everything the four tales ask for already lived, one errand and one heart open. */
    public static void journal(MinecraftServer server) {
        ServerPlayer player = p(server);
        for (String flag : new String[]{"flag:wit_done_cloud", "flag:akari_revealed"}) StoryManager.run(player, flag);
        net.minecraft.nbt.ListTag choices = StoryManager.data(player).getList("Choices", net.minecraft.nbt.Tag.TAG_STRING);
        choices.add(net.minecraft.nbt.StringTag.valueOf("ch3_emi:find"));
        StoryManager.data(player).put("Choices", choices);
        StorySide.tag(player, "leaf").putInt("Q", 1);
        sakura(server);
        StoryManager.World.get(server).fragment(StoryPlaces.level(player, "home"), "cloud");
        StoryTrack.pick(player, "main");
        for (StoryTale.Tale t : StoryTale.ALL) StoryTale.tag(player, t.id()).putInt("Q", StoryTale.RUMOUR);
    }

    /** At a tale's giver, the first words open. */
    public static void taleIntro(MinecraftServer server, String id) {
        ServerPlayer player = p(server);
        if (id.isEmpty()) {   // for the journal's picture: one finished, one failed
            StoryTale.tag(player, "clerk").putInt("Q", StoryTale.DONE);
            StoryTale.tag(player, "clerk").putString("Log", "wrote,true");
            StoryTale.tag(player, "deserter").putInt("Q", StoryTale.FAILED);
            return;
        }
        StoryManager.data(player).remove("Scene");
        StoryManager.data(player).remove(StoryQuest.GOAL);
        StoryPlaces.teleport(player, StoryTale.get(id).place());
        StoryTale.tag(player, id).putBoolean("Met", false);
        taleOver = false;
        say(player, "tale " + id + " at " + player.blockPosition().toShortString());
    }

    public static volatile boolean taleOver;

    /** One step of a tale: the open scene answered (with the first of these answers it offers), else its goal done. True while it runs. */
    public static boolean taleStep(MinecraftServer server, String id, String... prefer) {
        ServerPlayer player = p(server);
        String scene = StoryManager.data(player).getString("Scene");
        if (!scene.isEmpty()) {
            var shown = StoryScenes.get(scene).choices().stream().filter(c -> StoryManager.allowed(player, c.cond())).map(StoryScenes.Choice::id).toList();
            String pick = java.util.Arrays.stream(prefer).filter(shown::contains).findFirst().orElse(shown.isEmpty() ? "" : shown.get(0));
            say(player, "tale " + id + " scene " + scene + " -> " + pick);
            StoryManager.answer(player, scene, pick);
            return true;
        }
        var tag = StoryTale.tag(player, id);
        say(player, "tale " + id + " state " + tag.getInt("Q") + " goal '" + tag.getString(StoryQuest.GOAL) + "' track " + StoryTrack.packet(player));
        taleOver = tag.getInt("Q") != StoryTale.OPEN;
        if (taleOver) return false;
        act(server, tag);
        return true;
    }

    /** Looks from where he stands toward the followed goal. */
    public static void faceGoal(MinecraftServer server) {
        ServerPlayer player = p(server);
        BlockPos at = StoryTrack.packet(player).at();
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new net.minecraft.world.phys.Vec3(at.getX() + 0.5, player.getEyeY() + 1, at.getZ() + 0.5));
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        say(player, "tracks " + StoryTrack.packet(player));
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

    /** Mode "grave": chapter 2 with the Hokage met, standing at the Leaf's grave by day (Sōsuke's errand comes by itself). */
    public static void graveSetup(MinecraftServer server) {
        ServerPlayer player = p(server);
        answer(server, "ch0_wake", "");   // the opening scene closed first, or answering it later rewinds the stage
        StoryManager.data(player).putString("Scene", "");
        StoryManager.run(player, "stage:ch2");
        server.overworld().setDayTime(1000);
        meet(server, "leaf");
        BlockPos frag = StoryManager.World.get(server).fragments.get("leaf");
        if (frag == null) { DevSelfTest.say("  FAIL no leaf fragment"); return; }
        player.teleportTo(player.serverLevel(), frag.getX() + 0.5, frag.getY(), frag.getZ() + 3.5, 180F, 10F);
        say(player, "grave setup");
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

    /** Mode "memories": a light's memory opens (teleport to Yankı, who stands there). */
    public static void memory(MinecraftServer server, String v) {
        ServerPlayer player = p(server);
        StoryManager.data(player).remove("Scene");
        StoryManager.play(player, "frag_" + v);
        say(player, "memory " + v + " open, people there " + StoryManager.tagged(player, "mem", 32).size());
    }

    /** Mode "memories": the memory answered; the player must be back where they left, the memory's people gone. */
    public static void memoryEnd(MinecraftServer server, String v) {
        ServerPlayer player = p(server);
        StoryManager.answer(player, "frag_" + v, "light");
        StoryManager.answer(player, "frag_end_" + v, "");
        StoryManager.data(player).remove("Scene");
        say(player, "memory " + v + " over, MemVisit " + StoryManager.data(player).getBoolean("MemVisit"));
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

    public static void run(MinecraftServer server, String action) {
        StoryManager.run(p(server), action);
    }

    /** The tester floats at an offset from the summit's seat and looks at the middle of the table. */
    public static void lookAtSummit(MinecraftServer server, double[] off) {
        ServerPlayer player = p(server);
        net.minecraft.world.phys.Vec3 seat = StoryPlaces.pos(player, "summit").getCenter();
        player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        player.teleportTo(player.serverLevel(), seat.x + off[0], seat.y + off[1], seat.z + off[2], 0, 0);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, seat.add(6, 0, 0));
        say(player, "summit from " + java.util.Arrays.toString(off) + ", kage near " + StoryManager.tagged(player, "summit_kage", 64).size());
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

    // ---------------------------------------------------------------- the nameless grave (second line "toru")

    /** After the letter (revealed false: chapter 4's end, the Whisper still hidden) or on the White Road (true: Akari open). */
    public static void toruSetup(MinecraftServer server, boolean revealed) {
        ServerPlayer player = p(server);
        var data = StoryManager.data(player);
        if (!revealed) answer(server, "ch0_wake", "");   // the opening scene closed first
        data.putString("Scene", "");
        data.getCompound(StorySide.ROOT).remove("toru");
        server.overworld().setDayTime(1000);
        if (revealed) {
            StoryManager.run(player, "flag:voice_refused");
            StoryManager.run(player, "stage:ch5_white");
            data.putString(StoryPanel.PATH, "white");
            data.remove(StoryQuest.GOAL);
        } else StoryManager.run(player, "stage:ch4_done");
        StorySide.tick(player);
        say(player, "toru setup (revealed " + revealed + "), target " + StorySide.target(player, "toru") + ", open " + StorySide.toruOpen(player));
    }

    /** At the grave, with or without the three flowers. */
    public static void toruAt(MinecraftServer server, boolean flowers) {
        ServerPlayer player = p(server);
        player.getInventory().clearOrCountMatchingItems(s -> s.is(net.minecraft.tags.ItemTags.SMALL_FLOWERS), -1, player.inventoryMenu.getCraftSlots());
        if (flowers) player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.CORNFLOWER, StorySide.FLOWERS));
        BlockPos grave = StorySide.target(player, "toru");
        if (grave == null) { DevSelfTest.say("  FAIL no grave target"); return; }
        net.minecraft.server.level.ServerLevel world = player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        BlockPos at = StoryManager.World.surface(world, grave.getX(), grave.getZ() + 3);
        player.teleportTo(world, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180F, 25F);
        StorySide.tick(player);
        say(player, "toru at grave " + grave.toShortString() + " flowers " + flowers + ", open " + StorySide.toruOpen(player));
    }

    /** What stands at the grave now: the pots, the boards and what they say. */
    public static void toruBlocks(MinecraftServer server) {
        ServerPlayer player = p(server);
        var t = StorySide.tag(player, "toru");
        if (!t.contains("GX")) { DevSelfTest.say("  FAIL no grave"); return; }
        net.minecraft.server.level.ServerLevel world = player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        BlockPos grave = new BlockPos(t.getInt("GX"), t.getInt("GY"), t.getInt("GZ"));
        StringBuilder out = new StringBuilder("  toru blocks:");
        for (BlockPos b : BlockPos.betweenClosed(grave.offset(-4, -1, -4), grave.offset(4, 2, 4))) {
            var state = world.getBlockState(b);
            if (state.getBlock() instanceof net.minecraft.world.level.block.FlowerPotBlock && !state.is(net.minecraft.world.level.block.Blocks.FLOWER_POT)
                    || state.getBlock() instanceof net.minecraft.world.level.block.SignBlock) {
                out.append(" ").append(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock()).getPath()).append("@")
                        .append(b.getX() - grave.getX()).append(",").append(b.getY() - grave.getY()).append(",").append(b.getZ() - grave.getZ());
                if (world.getBlockEntity(b) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign)
                    out.append("='").append(sign.getFrontText().getMessage(1, false).getString()).append("'");
            }
        }
        DevSelfTest.say(out.append(" | carved ").append(t.getBoolean("Carved")).append(", akari ").append(t.getBoolean("Akari"))
                .append(", done ").append(!StorySide.toruOpen(player) && t.getInt("Q") == 2).append(", paid ").append(t.getBoolean("Paid")).toString());
        player.teleportTo(world, grave.getX() + 0.5, grave.getY() + 1, grave.getZ() + 5.5, 180F, 20F);   // a look from the path
    }
}
