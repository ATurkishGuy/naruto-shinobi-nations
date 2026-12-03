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

    public static void answer(MinecraftServer server, String scene, String choice) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        StoryManager.answer(player, scene, choice);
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
        StoryManager.answer(player, scene, choice);
        say(player, "answered " + scene + ":" + choice);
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
        var foes = StoryManager.tagged(player, tag, 256);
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
            if (!sc.choices().isEmpty()) {   // a choice is made only as asked: the test never picks one by accident
                if (sc.choices().stream().noneMatch(c -> c.id().equals(prefer))) break;
                choice = prefer;
            }
            StoryManager.answer(player, scene, choice);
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
