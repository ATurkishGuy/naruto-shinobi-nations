package org.narutoshinobinations.story;

import org.narutoshinobinations.mod.*;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** HIKAYE_UNUTULAN_SHINOBI.md: the scenes hang together, answers move the story, the balance stays in its bounds. */
@GameTestHolder(StoryMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StoryGameTests {
    private StoryGameTests() {
    }

    private static FakePlayer player(GameTestHelper h, String name) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        return player;
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void leafGraveyardKeepsTheShrineFootprint(GameTestHelper h) {
        BlockPos grave = h.absolutePos(new BlockPos(2, 2, 2));
        h.setBlock(new BlockPos(2, 2, 2), Blocks.MOSSY_STONE_BRICKS);
        h.setBlock(new BlockPos(3, 1, 2), Blocks.MOSSY_COBBLESTONE);
        h.assertTrue(StoryPlaces.graveyardGround(h.getLevel(), grave, grave.getX(), grave.getZ()) == null,
                "The nameless grave's column is reserved");
        BlockPos foot = h.absolutePos(new BlockPos(3, 1, 2));
        h.assertTrue(StoryPlaces.graveyardGround(h.getLevel(), grave, foot.getX(), foot.getZ()) == null,
                "The stones at the grave's foot are reserved");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void everySceneLeadsSomewhereReal(GameTestHelper h) {
        h.assertTrue(StoryScenes.SCENES.size() >= 110, "The scenes were read: " + StoryScenes.SCENES.size());
        for (StoryScenes.Scene scene : StoryScenes.SCENES.values()) {
            h.assertTrue(!scene.lines().isEmpty(), scene.id() + " has lines");
            h.assertTrue(scene.next().isEmpty() || StoryScenes.get(scene.next()) != null, scene.id() + " -> " + scene.next());
            for (StoryScenes.Choice c : scene.choices()) {
                h.assertTrue(c.next().isEmpty() || StoryScenes.get(c.next()) != null, scene.id() + ":" + c.id() + " -> " + c.next());
            }
            if (scene.timer() > 0) h.assertTrue(scene.choice(scene.defaultChoice()) != null, scene.id() + " has a real default choice");
        }
        for (String v : StoryManager.VILLAGES) {
            h.assertTrue(StoryScenes.get("kage_" + v) != null && StoryScenes.get("frag_" + v) != null && StoryScenes.get("frag_end_" + v) != null,
                    "The Kage, the fragment and its end for " + v);
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void answersMoveTheStoryOnlyFromThePendingScene(GameTestHelper h) {
        FakePlayer player = player(h, "Unutulan");
        StoryManager.run(player, "free");
        h.assertTrue(StoryManager.mode(player) == StoryManager.FREE, "Free play chosen");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.data(player).putString("Scene", "ch0_hana");
        StoryManager.answer(player, "ch0_wake", "");
        h.assertTrue(StoryManager.data(player).getString("Scene").equals("ch0_hana"), "An answer to another scene is ignored");
        StoryManager.answer(player, "ch0_hana", "own");
        h.assertTrue(StoryManager.data(player).getString("Name").equals("Unutulan") && StoryManager.data(player).getString("Scene").equals("ch0_hana2"),
                "Gave the own name; Hana's second scene waits");
        StoryManager.answer(player, "ch0_hana2", "");
        h.assertTrue(StoryManager.stage(player).equals("ch0_exit") && StoryManager.data(player).getString("Scene").isEmpty(), "On to leaving the cave");
        StoryManager.data(player).putString("Scene", "ch0_raijin_down");
        StoryManager.answer(player, "ch0_raijin_down", "spare");
        h.assertTrue(StoryManager.flag(player, "raijin_spared") && StoryManager.data(player).getInt("Light") == 1, "Sparing Raijin: a flag and a point of light");
        StoryManager.answer(player, "ch0_spared", "");
        StoryManager.answer(player, "ch0_camp", "go");
        StoryManager.answer(player, "ch0_end", "");
        h.assertTrue(StoryManager.stage(player).equals("ch1_road") && StoryManager.holdsStartItems(player), "Chapter 1; the start scrolls still wait");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void threeFragmentsCrackTheSeal(GameTestHelper h) {
        FakePlayer player = player(h, "Parcalar");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.run(player, "stage:ch2");
        for (String v : new String[]{"leaf", "sand"}) {
            StoryManager.data(player).putString("Here", v);
            StoryManager.data(player).putString("Scene", "frag_" + v);
            StoryManager.answer(player, "frag_" + v, "light");
            StoryManager.answer(player, "frag_end_" + v, "");
        }
        h.assertTrue(StoryManager.fragments(player) == 2 && StoryManager.stage(player).equals("ch2") && StoryManager.data(player).getInt("Light") == 2,
                "Two pieces: two lights, still chapter 2");
        h.assertTrue(player.getInventory().countItem(net.minecraft.world.item.Items.WRITTEN_BOOK) == 2, "A note in the player's hand for each");
        StoryManager.data(player).putString("Here", "mist");
        StoryManager.data(player).putString("Scene", "frag_mist");
        StoryManager.answer(player, "frag_mist", "shadow");
        StoryManager.answer(player, "frag_end_mist", "");
        h.assertTrue(StoryManager.data(player).getString("Scene").equals("ch2_crack"), "The third piece makes the seal bleed");
        StoryManager.answer(player, "ch2_crack", "");
        h.assertTrue(StoryManager.stage(player).equals("ch3") && StoryManager.data(player).getString(StoryQuest.GOAL).startsWith("reach|camp|"),
                "Chapter 3 begins: the Whisper sends the player to the shelter");
        // the hooded watchers this test raised would stand in other tests' way: gone
        h.getLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(64),
                n -> "watcher".equals(n.getPersistentData().getString("NsnStoryNpc"))).forEach(net.minecraft.world.entity.Entity::discard);
        h.succeed();
    }

    /** The quest engine: a witness's errand (gather, then a scene), a branch on an old answer, the next night. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void goalsLeadToTheirScenes(GameTestHelper h) {
        FakePlayer player = player(h, "Gorev");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.data(player).putString("Scene", "wit_stone");
        StoryManager.answer(player, "wit_stone", "build");
        h.assertTrue(StoryManager.flag(player, "wit_met_stone") && StoryManager.data(player).getString(StoryQuest.GOAL).startsWith("collect|"),
                "Genta's errand: gather stones");
        StoryQuest.tick(player);
        h.assertTrue(StoryManager.data(player).getString("Scene").isEmpty(), "Nothing happens with empty hands");
        player.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_BRICKS, 24));
        player.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_LOG, 8));
        StoryQuest.tick(player);
        h.assertTrue(StoryManager.data(player).getString("Scene").equals("wit_stone_build")
                && player.getInventory().countItem(net.minecraft.world.item.Items.STONE_BRICKS) == 0, "The stones are handed over and the bridge scene comes");
        StoryManager.run(player, "flag:raijin_killed");
        StoryManager.data(player).putString("Scene", "");
        StoryManager.run(player, "branch:flag:raijin_spared|ch0_spared|ch0_killed");
        h.assertTrue(StoryManager.data(player).getString("Scene").equals("ch0_killed"), "Raijin was not spared: the other road");
        h.assertTrue(StoryManager.allowed(player, "chose:none=none") == false && StoryManager.allowed(player, "flag:raijin_killed"), "Conditions read the story");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void theBalanceStaysWithinBounds(GameTestHelper h) {
        FakePlayer player = player(h, "Balance");
        double first = StoryPower.scale(player, 0), last = StoryPower.scale(player, 5);
        h.assertTrue(first >= 0.7 && first <= 1.5 && last >= 0.7 && last <= 1.5, "Scales " + first + " and " + last + " stay in 0.7..1.5");
        h.assertTrue(first >= last, "A later chapter expects more of the same player");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void thePanelShowsTheChapterAndFollowsTheSwitch(GameTestHelper h) {
        h.assertTrue(StoryPanel.chapter("ch3") == 3 && StoryPanel.chapter("ch4_done") == 4 && StoryPanel.chapter("") == -1,
                "Chapters read from the stage");
        FakePlayer player = player(h, "Panel");
        h.assertFalse(StoryPanel.packet(player).story(), "Before the story: nothing to show but the armband hint");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.data(player).putString("Stage", "ch4_done");
        StoryPanel.PanelPacket p = StoryPanel.packet(player);
        h.assertTrue(p.story() && p.chapter() == 4 && p.chapterDone() && p.track() && !p.objective().isEmpty(), "Chapter 4 done, following on");
        h.assertTrue(p.objective().get(0).equals("story.panel.voice.4_done"), "The inner voice leads the page");
        StoryPanel.act(player, "track");
        h.assertFalse(StoryPanel.packet(player).track(), "The switch turns the seal's warmth off");
        StoryPanel.act(player, "track");
        h.assertFalse(StoryPanel.packet(player).track(), "A second request in the same tick is ignored");
        StoryManager.data(player).putLong("PanelAt", -100);
        StoryPanel.act(player, "no_such_action");
        h.assertFalse(StoryPanel.packet(player).track(), "An unknown action changes nothing");
        h.succeed();
    }

    /** Chapter 3 flows into the interlude and on to 4; it counts as chapter 3; what was done there is remembered; an old save is not sent back. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void theInterludeStandsBetweenThreeAndFour(GameTestHelper h) {
        FakePlayer player = player(h, "Fener");
        net.minecraft.nbt.CompoundTag data = StoryManager.data(player);
        data.putInt("Mode", StoryManager.STORY);
        data.putString("Stage", "ch3");
        data.putString("Scene", "ch3_end");
        StoryManager.answer(player, "ch3_end", "");
        h.assertTrue(data.getString("Scene").equals("ch3b_begin"), "Chapter 3's end leads into the interlude");
        StoryManager.run(player, "stage:" + StoryPanel.INTERLUDE);
        StoryPanel.PanelPacket p = StoryPanel.packet(player);
        h.assertTrue(p.chapter() == 3 && p.interlude() == 1 && !p.chapterDone() && p.objective().get(0).equals("story.panel.voice.3b"), "Still chapter 3, its own page");
        StoryManager.run(player, "if:flag:lullaby>flag:wrong");
        StoryManager.run(player, "if:noflag:lullaby&noflag:vigil_hum>flag:right");
        h.assertTrue(StoryManager.flag(player, "right") && !StoryManager.flag(player, "wrong"), "\"if\" runs its action only when the condition holds");
        data.putString("Scene", "ch3b_quarrel");
        StoryManager.answer(player, "ch3b_quarrel", "hum");
        h.assertTrue(data.getString("Scene").equals("ch3b_quarrel"), "Who never finished the tune cannot hum it");
        data.putString("Scene", "ch3b_end");
        StoryManager.answer(player, "ch3b_end", "");
        h.assertTrue(data.getString("Scene").equals("ch4_begin"), "The interlude leads on to chapter 4");
        FakePlayer old = player(h, "EskiKayit");   // past chapter 3 before the interlude existed
        StoryManager.data(old).putInt("Mode", StoryManager.STORY);
        StoryManager.data(old).putString("Stage", "ch4");
        StoryManager.data(old).putString("Scene", "ch4_emi");
        StoryManager.answer(old, "ch4_emi", "field");
        h.assertTrue(StoryManager.data(old).getString("Scene").equals("ch4_emi_end") && StoryPanel.packet(old).interlude() == 0, "An old save goes on as it always did");
        for (String[] want : new String[][]{{"emi_promise", "ch4_emi_found"}, {"emi_pocket", "ch4_emi_pocket"}}) {
            FakePlayer now = player(h, "Emi_" + want[0]);
            StoryManager.data(now).putInt("Mode", StoryManager.STORY);
            StoryManager.run(now, "flag:" + want[0]);
            StoryManager.data(now).putString("Scene", "ch4_emi");
            StoryManager.answer(now, "ch4_emi", "field");
            h.assertTrue(StoryManager.data(now).getString("Scene").equals(want[1]), "Emi remembers: " + want[0]);
        }
        h.succeed();
    }

    /** The user's rule (23 Dec): the player must never get stuck. A duel's foe who is gone comes back; no goal waits for a stopped clock. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void noDuelOrHourCanHoldTheStory(GameTestHelper h) {
        FakePlayer player = player(h, "Takilmaz");
        net.minecraft.nbt.CompoundTag data = StoryManager.data(player);
        data.putInt("Mode", StoryManager.STORY);
        StoryQuest.run(player, "wave", "hothead|CLOUD_CHUNIN|1|3|floor:ch3b_draw_down|who.hothead");
        h.assertTrue(data.getString(StoryQuest.GOAL).startsWith("duel|hothead|") && StoryQuest.target(player) != null, "A duel is a goal, with a place to go back to");
        StoryManager.tagged(player, "hothead", 64).forEach(net.minecraft.world.entity.Entity::discard);
        player.tickCount = 100;
        StoryQuest.tick(player);
        var back = StoryManager.tagged(player, "hothead", 64);
        h.assertTrue(back.size() == 1 && data.getString(StoryQuest.GOAL).startsWith("duel|"), "The lost foe is back: " + back.size());
        StoryQuest.tick(player);
        h.assertTrue(StoryManager.tagged(player, "hothead", 64).size() == 1, "And only one of him");
        back.get(0).hurt(player.damageSources().playerAttack(player), 10000.0F);
        h.assertTrue(back.get(0).isAlive(), "No blow can kill a duel's foe (he kneels at his floor once his player is on the server)");
        back.forEach(net.minecraft.world.entity.Entity::discard);
        var slain = StoryManager.World.get(player.getServer()).slain;
        String shiro = org.narutoshinobinations.mod.NarutoNpcVariant.DAIGO_ARASHIBA.key();
        boolean dead = !slain.add(shiro);
        StoryQuest.run(player, "wave", "shiro|DAIGO_ARASHIBA|1|3|floor:ch3_shiro_down|who.shiro");
        StoryQuest.tick(player);
        if (!dead) slain.remove(shiro);
        h.assertTrue(data.getString("Scene").equals("ch3_shiro_down"), "A foe who can never come again is passed over");
        data.putString("Scene", "");
        data.putString("Stage", "ch3");
        data.putString("Objective", "fight");
        StoryQuest.tick(player);
        h.assertTrue(data.getString("Scene").equals("ch3_shiro"), "An old save whose duel lost its foe hears the call again");
        data.putString("Stage", "ch6_red_campaign");
        data.putString(StoryQuest.GOAL, "");
        data.putString(StoryWar.RAID, "sand");
        h.assertTrue(StoryManager.target(player) != null, "A raid walked away from can be found again");
        h.assertTrue(StoryManager.objectiveLines(player).equals(java.util.List.of("story.objective.elsewhere")), "From another world: the way back to the Shinobi World, not a distance");
        data.remove(StoryWar.RAID);
        h.assertTrue(StoryManager.target(player) == null, "Between raids the war waits for the player's choice");
        var clock = player.level().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT);
        boolean was = clock.get();
        clock.set(false, player.getServer());
        data.putString("Scene", "");
        StoryQuest.run(player, "goal", "nextnight|ch5_night");
        StoryQuest.tick(player);
        boolean errand = StoryRomance.stepDone(player, "pupil", new net.minecraft.nbt.CompoundTag(), StorySide.get("pupil").steps().get(0), null)
                && StoryRomance.stepDone(player, "pupil", new net.minecraft.nbt.CompoundTag(), StorySide.get("pupil").steps().get(3), null);
        clock.set(was, player.getServer());
        h.assertTrue(errand, "Nor does an errand wait for its hour");
        h.assertTrue(data.getString("Scene").equals("ch5_night"), "With the clock stopped the night comes at once");
        h.succeed();
    }

    /** A light's memory once over never catches the player again (death used to wake them in it for good); chapter 4's past takes back who left it by another door. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void noMemoryKeepsThePlayer(GameTestHelper h) {
        FakePlayer player = player(h, "Hatira");
        net.minecraft.nbt.CompoundTag data = StoryManager.data(player);
        data.putInt("Mode", StoryManager.STORY);
        data.putString("ReturnDim", player.level().dimension().location().toString());
        data.putLong("ReturnPos", player.blockPosition().asLong());
        data.putBoolean("MemVisit", true);
        data.putString("YankiAt", "y_mem_leaf");
        h.assertTrue(StoryQuest.memoryRescue(data, true).isEmpty(), "A memory being lived is left alone");
        StoryQuest.run(player, "memory_back", "");
        h.assertTrue(!data.contains("YankiAt") && !data.getBoolean("MemVisit"), "Back in the world, nothing of the memory holds on");
        data.putString("YankiAt", "y_mem_leaf");   // as an old save has it
        h.assertTrue(StoryQuest.memoryRescue(data, true).equals("home"), "Caught in there: sent home");
        StoryManager.respawn(new net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent(player, false));
        h.assertTrue(!data.contains("YankiAt") && data.getInt("Face") != 2, "Death wakes the player in the world");
        data.putString("YankiAt", "y_hill");
        h.assertTrue(StoryQuest.memoryRescue(data, false).equals("inside") && StoryQuest.memoryRescue(data, true).isEmpty(), "Chapter 4's past, left another way: back in");
        h.succeed();
    }

    /** A memory readied in the background stands complete, and no single step holds the server for long. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 1200, batch = "story")
    public static void yankiIsReadiedInTheBackground(GameTestHelper h) {
        var server = h.getLevel().getServer();
        StoryManager.World w = StoryManager.World.get(server);
        w.places.remove("yanki3_3");
        w.levelled.remove(3);
        long[] worst = {0};
        h.onEachTick(() -> {
            if (w.places.contains("yanki3_3")) return;
            long t = System.nanoTime();
            StoryPlaces.warm(server);
            worst[0] = Math.max(worst[0], System.nanoTime() - t);
        });
        h.succeedWhen(() -> {
            h.assertTrue(w.places.contains("yanki3_3"), "The memory is built");
            var l = server.getLevel(StoryPlaces.YANKI);
            h.assertTrue(l.getBlockState(new net.minecraft.core.BlockPos(610, StoryPlaces.ground(l, 600) - 1, 10)).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK), "Its clearing is level");
            h.assertTrue(worst[0] < 1_000_000_000L, "Longest step: " + worst[0] / 1_000_000 + " ms");
        });
    }

    /** Coming home from Yankı takes the past's strength, not the player's own potions. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void yankiLeavesOwnPotions(GameTestHelper h) {
        FakePlayer player = player(h, "Iksir");
        var speed = net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED;
        var shield = net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE;
        var boost = net.minecraft.world.effect.MobEffects.DAMAGE_BOOST;
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(speed, 9000, 1));   // stronger than the past's
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(shield, 9000, 0));   // weaker: hidden meanwhile
        StoryQuest.power(player);
        h.assertTrue(player.getEffect(shield).getAmplifier() == 1 && player.hasEffect(boost), "The past's strength");
        StoryQuest.weaken(player);
        h.assertTrue(player.getEffect(speed) != null && player.getEffect(speed).getAmplifier() == 1, "The stronger potion stays");
        h.assertTrue(player.getEffect(shield) != null && player.getEffect(shield).getAmplifier() == 0, "The weaker one comes back");
        h.assertTrue(!player.hasEffect(boost), "The past's strength is gone");
        h.succeed();
    }

    /** The summit's fight and a council request keep the goal slot; a summit an old save lost can be called again. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void noTaskCanLoseTheSummit(GameTestHelper h) {
        FakePlayer player = player(h, "Zirve");
        net.minecraft.nbt.CompoundTag data = StoryManager.data(player);
        data.putInt("Mode", StoryManager.STORY);
        data.putString("Stage", "ch6_white");
        data.putString(StoryPanel.PATH, "white");
        h.assertTrue(StoryUnion.open(player), "The White Road's page is open");
        String fight = "clear|summit_foe|summit_end", task = StoryUnion.TASKS.get(0);
        data.putString(StoryQuest.GOAL, fight);
        StoryUnion.start(player, task);
        h.assertTrue(data.getString(StoryQuest.GOAL).equals(fight) && data.getString(StoryUnion.ACTIVE).isEmpty() && data.getString("Scene").isEmpty(), "No task during the summit's fight");
        data.putString(StoryQuest.GOAL, "collect|minecraft:bread*1|ureq_leaf_give_done");
        data.putString(StoryUnion.REQ, "leaf_give|active");
        StoryUnion.start(player, task);
        h.assertTrue(data.getString(StoryUnion.ACTIVE).isEmpty() && data.getString("Scene").isEmpty(), "Nor over a council request");
        data.remove(StoryUnion.REQ);
        data.remove(StoryQuest.GOAL);
        for (String v : StoryUnion.VILLAGES) StoryUnion.addTrust(player, v, 100);
        net.minecraft.nbt.CompoundTag decided = new net.minecraft.nbt.CompoundTag();
        for (String c : StoryUnion.CARDS) decided.putString(c, "o1");
        data.put(StoryUnion.DECISIONS, decided);
        StoryManager.run(player, "flag:summit_started");
        data.putString(StoryQuest.GOAL, fight);
        StoryUnion.summit(player);
        h.assertTrue(data.getString("Scene").isEmpty(), "Not twice at once");
        data.remove(StoryQuest.GOAL);
        StoryUnion.summit(player);
        h.assertTrue(data.getString("Scene").equals("summit_begin"), "The lost summit begins again");
        StoryUnion.start(player, task);
        h.assertTrue(data.getString(StoryUnion.ACTIVE).isEmpty(), "And no task between its scenes");
        h.succeed();
    }

    /** The armband and the map: lost in a death, in hand again on waking, never two. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void lostKeepsakesComeBackOnRespawn(GameTestHelper h) {
        FakePlayer player = player(h, "Emanet");
        net.minecraft.nbt.CompoundTag data = StoryManager.data(player);
        data.putInt("Mode", StoryManager.STORY);
        data.putBoolean("ArmbandGiven", true);
        for (String stage : new String[]{"ch0_exit", "ch1_road", "ch3b"}) {
            data.putString("Stage", stage);
            StoryManager.respawn(new net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent(player, false));
            h.assertTrue(player.getInventory().countItem(StoryMod.SEALED_ARMBAND.get()) == 1
                    && player.getInventory().countItem(StoryMod.STORY_MAP.get()) == (stage.equals("ch0_exit") ? 0 : 1), "In hand at " + stage);
        }
        h.succeed();
    }

    /** Hana gone before the first talk is put back, once; a waiting scene that this version no longer has is let go at login. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void lostHanaAndLostSceneDoNotHoldTheStory(GameTestHelper h) {
        FakePlayer player = player(h, "Kayip");
        StoryManager.spawnHana(player);
        StoryManager.spawnHana(player);
        h.assertTrue(StoryManager.tagged(player, "hana", 48).size() == 1, "Never two of her");
        StoryManager.tagged(player, "hana", 48).forEach(net.minecraft.world.entity.Entity::discard);
        StoryManager.spawnHana(player);
        h.assertTrue(StoryManager.tagged(player, "hana", 48).size() == 1, "Gone, and back");
        StoryManager.tagged(player, "hana", 48).forEach(net.minecraft.world.entity.Entity::discard);
        net.minecraft.nbt.CompoundTag data = StoryManager.data(player);
        data.putInt("Mode", StoryManager.STORY);
        data.putString("Stage", "ch3");
        for (String scene : new String[]{"a_scene_of_an_older_version", "ch3b_quarrel"}) {
            data.putString("Scene", scene);
            StoryManager.login(new net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
            h.assertTrue(data.getString("Scene").equals(scene.startsWith("ch3b") ? scene : ""), "After login: " + scene);
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void listeningToTheVoiceEndsTheStory(GameTestHelper h) {
        FakePlayer player = player(h, "Sessizlik");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.data(player).putString("Stage", "ch5");
        StoryManager.data(player).putString("Scene", "ch5_voice");
        StoryManager.answer(player, "ch5_voice", "listen");
        h.assertTrue(StoryManager.data(player).getString("Scene").equals("ch5_sure"), "Asked once more before anything happens");
        StoryManager.answer(player, "ch5_sure", "yes");
        h.assertTrue(StoryManager.data(player).getString("Ended").equals("silence") && player.isSpectator()
                && StoryPanel.packet(player).chapterDone(), "Over the moment it is chosen (Esc cannot undo it): a spectator, the panel says so");
        h.assertTrue(StoryManager.data(player).getString("Scene").equals("end_silence"), "Raijin lived: the ending where he waited at the door");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void refusingLeadsToTheGraveAndTheRoad(GameTestHelper h) {
        FakePlayer player = player(h, "AkYol");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.data(player).putString("Stage", "ch5");
        StoryManager.data(player).putString("Scene", "ch5_voice");
        StoryManager.answer(player, "ch5_voice", "no");
        StoryManager.answer(player, "ch5_no", "");
        h.assertTrue(StoryManager.data(player).getString(StoryQuest.GOAL).startsWith("reach|field_grave|"), "At dawn: to the mass grave");
        StoryManager.data(player).putString("Scene", "ch5_grave");
        StoryManager.answer(player, "ch5_grave", "white");
        StoryManager.answer(player, "ch5_white", "");
        h.assertTrue(StoryManager.data(player).getString("Scene").equals("ch5_white_end"), "Without Hana the road begins alone");
        StoryManager.answer(player, "ch5_white_end", "");
        h.assertTrue(StoryManager.stage(player).equals("ch5_white") && StoryManager.data(player).getString(StoryPanel.PATH).equals("white")
                && !StoryManager.World.get(player.getServer()).permadeath, "The White Road: the killed still come back (the summit's five Kage)");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void theRedRoadsRecruitsJoinOrRefuse(GameTestHelper h) {
        FakePlayer player = player(h, "Teskilat");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.data(player).putString("Stage", "ch5_red");
        StoryManager.data(player).putString(StoryPanel.PATH, "red");
        h.assertTrue(StoryRecruits.rows(player).size() == 1 + StoryRecruits.GROUPS.size() + StoryRecruits.ORGS.size() + StoryRecruits.ALL.size()
                && StoryRecruits.ALL.size() == 40 && StoryRecruits.rows(player).contains("rec|madara|locked|madara|192|others")
                && StoryRecruits.rows(player).contains("rec|hidan|orglocked|hidan|96|akatsuki"),
                "Forty to seek and three organisations, in four pages; Madara waits for six; the Akatsuki first as a whole");
        StoryRecruits.set(player, "org_akatsuki", "refused");
        StoryRecruits.name(player, "  Kızıl<Şafak>!!  ");
        h.assertTrue(StoryManager.data(player).getString(StoryRecruits.ORG).equals("KızılŞafak"), "The name is kept plain");
        StoryManager.data(player).putString(StoryRecruits.ACTIVE, "kisame");
        StoryManager.data(player).putString("Scene", "rec_kisame_ask");
        StoryManager.answer(player, "rec_kisame_ask", "r1");
        h.assertTrue(StoryRecruits.state(player, "kisame").equals("joined") && StoryManager.data(player).getString(StoryRecruits.ACTIVE).isEmpty(),
                "A right answer: Kisame joins, the trail is free again");
        StoryManager.data(player).putString("Scene", "rec_hidan_ask");
        StoryManager.answer(player, "rec_hidan_ask", "w");
        h.assertTrue(StoryRecruits.state(player, "hidan").equals("refused"), "The wrong answer: Hidan refuses, for good");
        h.assertTrue(StoryScenes.get("rec_hidan_ask").choices().size() == 3, "Three answers, two of them right");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void theWhiteRoadsTrustCardsAndUnion(GameTestHelper h) {
        FakePlayer player = player(h, "AkYolBirlik");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.data(player).putString("Stage", "ch5_white");
        StoryManager.data(player).putString(StoryPanel.PATH, "white");
        h.assertTrue(StoryUnion.trust(player, "leaf") == 10 && !StoryUnion.unlocked(player, "border"), "Trust starts at 10; no card before a task");
        StoryUnion.addTrust(player, "leaf", 500);
        h.assertTrue(StoryUnion.trust(player, "leaf") == 100, "Trust stays within 0-100");
        StoryManager.data(player).putString(StoryUnion.ACTIVE, "sand_well");
        StoryManager.data(player).putString("Scene", "ut_sand_well_ask");
        StoryManager.answer(player, "ut_sand_well_ask", "o1");
        h.assertTrue(StoryUnion.taskState(player, "sand_well").equals("done") && StoryUnion.trust(player, "sand") > 10
                && StoryUnion.unlocked(player, "border"), "A task done: its village trusts more, the first card opens");
        StoryManager.data(player).putString("Scene", "uc_border");
        StoryManager.answer(player, "uc_border", "o1");
        h.assertTrue(StoryManager.stage(player).equals("ch6_white"), "The first decision opens chapter 6");
        h.assertFalse(StoryUnion.summitReady(player), "No summit before every village trusts and every card is decided");
        var diplomacy = org.narutoshinobinations.mod.VillageDiplomacyData.get(h.getLevel());
        ShinobiVillage[] all = ShinobiVillage.values();
        var before = new org.narutoshinobinations.mod.VillageRelation[all.length][all.length];
        for (int i = 0; i < all.length; i++) for (int j = 0; j < all.length; j++) before[i][j] = diplomacy.relation(all[i], all[j]);
        try {
            StoryUnion.form(player);
            h.assertTrue(org.narutoshinobinations.mod.VillageUnion.leads(player)
                    && diplomacy.relation(ShinobiVillage.LEAF, ShinobiVillage.STONE) == org.narutoshinobinations.mod.VillageRelation.ALLIANCE,
                    "The Union: the player leads it, the villages are allied");
        } finally {   // leave the test world's diplomacy as it was
            for (int i = 0; i < all.length; i++) for (int j = i + 1; j < all.length; j++) diplomacy.setRelation(all[i], all[j], before[i][j]);
        }
        h.succeed();
    }
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void theMemoryGiftOverflowsIntoNinjutsu(GameTestHelper h) {
        FakePlayer player = player(h, "Hafiza");
        int taiMax = PlayerSkillData.maximum(player, SkillType.TAIJUTSU), medMax = PlayerSkillData.maximum(player, SkillType.MEDICAL_JUTSU);
        PlayerSkillData.setLevel(player, SkillType.TAIJUTSU, taiMax);
        PlayerSkillData.setLevel(player, SkillType.MEDICAL_JUTSU, medMax - 200);
        int nin = PlayerSkillData.get(player, SkillType.NINJUTSU);
        StoryRewards.memory(player);
        h.assertTrue(PlayerSkillData.get(player, SkillType.TAIJUTSU) == taiMax && PlayerSkillData.get(player, SkillType.MEDICAL_JUTSU) == medMax,
                "Taijutsu was full, medical had room for 200");
        h.assertTrue(PlayerSkillData.get(player, SkillType.NINJUTSU) == nin + 1000 + 800 + 300, "The rest went to ninjutsu: 1000 + 800 + 300");
        StoryRewards.memory(player);
        h.assertTrue(PlayerSkillData.get(player, SkillType.NINJUTSU) == nin + 2100, "Paid once only");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void eachChapterLeftBehindPaysOnce(GameTestHelper h) {
        FakePlayer player = player(h, "Odul");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.data(player).putString("Stage", "ch0_fight");
        int sp = PlayerSkillData.getAvailablePoints(player), jp = PlayerShinobiData.getJutsuPoints(player);
        StoryManager.run(player, "stage:ch1_road");
        h.assertTrue(PlayerSkillData.getAvailablePoints(player) == sp + StoryRewards.SKILL[0] && PlayerShinobiData.getJutsuPoints(player) == jp + StoryRewards.JUTSU[0],
                "Chapter 0 done: its points");
        StoryManager.run(player, "stage:ch1_travel");
        StoryManager.run(player, "stage:ch3");
        h.assertTrue(PlayerSkillData.getAvailablePoints(player) == sp + StoryRewards.SKILL[0] + StoryRewards.SKILL[1] + StoryRewards.SKILL[2],
                "A step within a chapter pays nothing; two chapters left behind pay both");
        StoryManager.data(player).putString("Stage", "ch0_fight");
        StoryManager.run(player, "stage:ch1_road");
        h.assertTrue(PlayerSkillData.getAvailablePoints(player) == sp + StoryRewards.SKILL[0] + StoryRewards.SKILL[1] + StoryRewards.SKILL[2],
                "A chapter played again pays nothing twice");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void theCouncilAsksOnceADayAndPays(GameTestHelper h) {
        FakePlayer player = player(h, "Meclis");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        h.assertTrue(StoryUnion.request(player).isEmpty(), "No Union, no council");
        PlayerNinjaProgressData.setUnion(player, "Birlik");
        String r = StoryUnion.request(player);
        h.assertTrue(r.endsWith("|new") && StoryUnion.rows(player).stream().anyMatch(x -> x.startsWith("req|" + r)), "Today's request, on the council page");
        StoryUnion.takeRequest(player);
        String id = r.substring(0, r.indexOf('|'));
        h.assertTrue(StoryManager.data(player).getString("Scene").equals("ureq_" + id + "_start") && StoryUnion.request(player).endsWith("|active"),
                "Taken up: the council's letter");
        StoryManager.data(player).remove("Scene");
        StoryQuest.run(player, "ureq_done", "");
        h.assertTrue(player.getInventory().countItem(ModItems.RYO.get()) == StoryUnion.REQ_RYO && StoryUnion.request(player).isEmpty(),
                "Answered: the ryo, and nothing more today");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 40, batch = "story")
    public static void noBlowsWhileASceneIsRead(GameTestHelper h) {
        FakePlayer player = player(h, "Ateskes");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        var zombie = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, 4, 2, 4);
        float full = zombie.getHealth();
        StoryManager.data(player).putString("Scene", "ch5_voice");
        zombie.hurt(player.damageSources().playerAttack(player), 4.0F);
        h.assertTrue(zombie.getHealth() == full, "Reading: the reader strikes no one");
        StoryManager.data(player).remove("Scene");
        zombie.invulnerableTime = 0;
        zombie.hurt(player.damageSources().playerAttack(player), 4.0F);
        h.assertTrue(zombie.getHealth() < full, "The scene read: the fight goes on");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void theyComeInTheRoomNotOnTheRoof(GameTestHelper h) {
        for (int x = 0; x <= 8; x++) for (int z = 0; z <= 8; z++) {
            h.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.STONE);
            for (int y = 2; y <= 4; y++) h.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.AIR);
            h.setBlock(new BlockPos(x, 5, z), net.minecraft.world.level.block.Blocks.STONE);
        }
        FakePlayer player = player(h, "Cati");
        player.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 2, 4.5)));
        BlockPos at = StoryPlaces.before(player);
        h.assertTrue(at.getY() == player.blockPosition().getY() && !at.equals(player.blockPosition()), "On the player's own floor: " + at);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void aWaitCountsOnlyAtItsPlace(GameTestHelper h) {
        FakePlayer player = player(h, "Bekle");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.data(player).putString(StoryQuest.GOAL, "wait|40|nowhere_done|vil_sand_1|16");
        StoryQuest.tick(player);
        h.assertTrue(StoryManager.data(player).getInt("GoalStep") == 0, "Away from the well: the time stands still");
        StoryManager.data(player).putString(StoryQuest.GOAL, "wait|40|nowhere_done");
        StoryQuest.tick(player);
        h.assertTrue(StoryManager.data(player).getInt("GoalStep") == 10, "A wait with no place counts anywhere (as before)");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void aDayGoalWaitsForMorning(GameTestHelper h) {
        FakePlayer player = player(h, "Sabah");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        String goal = "day|ch0_spared|here|24";
        long previousTime = h.getLevel().getDayTime();
        try {
            h.getLevel().setDayTime(6000L);
            StoryQuest.run(player, "goal", goal);
            StoryQuest.tick(player);
            h.assertTrue(StoryManager.data(player).getString(StoryQuest.GOAL).equals(goal)
                    && StoryManager.data(player).getString("Scene").isEmpty(), "The day goal needs a night first");

            h.getLevel().setDayTime(15000L);
            StoryQuest.run(player, "goal", goal);
            StoryQuest.tick(player);
            h.assertTrue(StoryManager.data(player).getString(StoryQuest.GOAL).equals(goal)
                    && StoryManager.data(player).getString("Scene").isEmpty(), "The day goal is still open at night");

            h.getLevel().setDayTime(24000L);
            StoryQuest.tick(player);
            h.assertTrue(StoryManager.data(player).getString(StoryQuest.GOAL).isEmpty()
                    && StoryManager.data(player).getString("Scene").equals("ch0_spared"), "Morning completes the day goal");
        } finally {
            h.getLevel().setDayTime(previousTime);
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void thePupilWaitsForACalmMoment(GameTestHelper h) {
        FakePlayer player = player(h, "Sakin");
        StoryManager.data(player).putString(StoryQuest.GOAL, "reach|field|18|ch3_field");
        h.assertTrue(!StorySide.calm(player), "On the way to the Red Plain: not now");
        StoryManager.data(player).putString(StoryQuest.GOAL, "nextnight|ch5_night");
        h.assertTrue(StorySide.calm(player), "Waiting for the night: time for him");
        StoryManager.data(player).remove(StoryQuest.GOAL);
        h.assertTrue(StorySide.calm(player), "No task: time for him");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void whoRefusedCanBeBoughtWithRyo(GameTestHelper h) {
        FakePlayer player = player(h, "Ryo");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.data(player).putString("Stage", "ch5_red");
        StoryManager.data(player).putString(StoryPanel.PATH, "red");
        h.assertFalse(StoryRecruits.canBuyOrg(player, "akatsuki"), "No one refused yet: the Akatsuki cannot be bought");
        StoryRecruits.set(player, "hidan", "refused");
        StoryRecruits.buy(player, "hidan");
        h.assertTrue(StoryRecruits.state(player, "hidan").equals("refused"), "No ryo, no Hidan");
        player.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.RYO.get(), 64));
        player.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.RYO.get(), 64));
        StoryRecruits.buy(player, "hidan");
        h.assertTrue(StoryRecruits.state(player, "hidan").equals("joined") && StoryRecruits.ryo(player) == 128 - StoryRecruits.price("hidan"),
                "Bought: Hidan joins, his price is paid");
        StoryRecruits.set(player, "deidara", "refused");
        h.assertTrue(StoryRecruits.canBuyOrg(player, "akatsuki") && !StoryRecruits.canBuyOrg(player, "others"), "One refused: the whole Akatsuki is for sale");
        StoryRecruits.buyOrg(player, "akatsuki");
        h.assertTrue(StoryRecruits.state(player, "deidara").equals("refused"), "Not enough ryo for the whole organisation");
        for (int i = 0; i < 8; i++) player.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.RYO.get(), 64));
        int before = StoryRecruits.ryo(player);
        StoryRecruits.buyOrg(player, "akatsuki");
        boolean all = StoryRecruits.GROUPS.get("akatsuki").stream().allMatch(id -> StoryRecruits.state(player, id).equals("joined"));
        h.assertTrue(all && StoryRecruits.ryo(player) == before - StoryRecruits.ORG_RYO && !StoryRecruits.canBuyOrg(player, "akatsuki"),
                "512 ryo: every one of the Akatsuki stands with the player");
        h.succeed();
    }
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void anOrganisationIsAskedAsAWholeFirst(GameTestHelper h) {
        FakePlayer player = player(h, "Teskilat2");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        StoryManager.data(player).putString("Stage", "ch5_red");
        StoryManager.data(player).putString(StoryPanel.PATH, "red");
        h.assertTrue(StoryRecruits.orgFirst(player, "orochimaru") && !StoryRecruits.orgFirst(player, "madara"), "Sound's members wait for the Sound; Madara does not");
        StoryManager.data(player).putString(StoryRecruits.ACTIVE, "org_sound");
        StoryManager.data(player).putString("Scene", "rec_org_sound_ask");
        StoryManager.answer(player, "rec_org_sound_ask", "r1");
        h.assertTrue(StoryRecruits.GROUPS.get("sound").stream().allMatch(id -> StoryRecruits.state(player, id).equals("joined")),
                "The Sound won over as a whole: every member joins");
        StoryManager.data(player).putString("Scene", "rec_org_swordsmen_ask");
        StoryManager.answer(player, "rec_org_swordsmen_ask", "w");
        h.assertTrue(StoryRecruits.state(player, "org_swordsmen").equals("refused") && !StoryRecruits.orgFirst(player, "raiga")
                && StoryRecruits.canBuyOrg(player, "swordsmen"), "The Swordsmen refused: their roads open one by one, and the whole is for sale");
        h.succeed();
    }

    /** ROMANCE_PLAN.md: news of a flirt walks only between heroines who know each other; Konan and Karin hear nothing unseen. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void rumoursStayInsideTheirCircles(GameTestHelper h) {
        h.assertTrue(StoryRomance.tie("sakura", "konan") < 0 && StoryRomance.tie("hinata", "karin") < 0, "The Leaf does not talk to Akatsuki or Karin");
        h.assertTrue(StoryRomance.tie("sakura", "hinata") == 6000L && StoryRomance.tie("tsunade", "mei") == 12000L, "The Leaf's streets, the Kage summits");
        FakePlayer player = player(h, "Gonul");
        StoryManager.data(player).putInt("Mode", StoryManager.STORY);
        for (String id : new String[] {"sakura", "ino", "hinata", "konan"}) StoryRomance.tag(player, id).putInt("S", StoryRomance.MET);
        StoryRomance.tag(player, "sakura").putInt("S", StoryRomance.DATING);
        StoryRomance.tag(player, "sakura").putInt("P", 70);
        h.assertTrue(StoryRomance.cond(player, "ino:taken") && !StoryRomance.cond(player, "ino:free"), "Ino's flirt choice says he is taken");
        StoryRomance.cheat(player, "konan", "sakura");   // nobody near: nobody saw
        h.assertTrue(!StoryRomance.tag(player, "sakura").getBoolean("Crisis"), "Unseen, Sakura does not know");
        StoryRomance.learn(player, "konan", 1);   // Konan knows she was flirted with...
        CompoundTagView pending = new CompoundTagView(StoryManager.data(player).getCompound(StoryRomance.ROOT).getCompound("Pending"));
        h.assertTrue(pending.none("|sakura") && pending.none("|hinata"), "...and tells no one in the Leaf");
        StoryRomance.cheat(player, "ino", "sakura");
        StoryRomance.learn(player, "hinata", 2);   // Hinata saw it
        pending = new CompoundTagView(StoryManager.data(player).getCompound(StoryRomance.ROOT).getCompound("Pending"));
        h.assertTrue(!pending.none("2|sakura") && pending.none("2|konan"), "Hinata's word reaches Sakura, not Konan");
        StoryRomance.learn(player, "sakura", 2);
        h.assertTrue(StoryRomance.tag(player, "sakura").getBoolean("Crisis") && StoryRomance.points(player, "sakura") == 45
                && !StoryRomance.cond(player, "sakura:calm"), "Sakura is hurt (-25), no proposal now");
        StoryRomance.learn(player, "sakura", 2);
        h.assertTrue(StoryRomance.tag(player, "sakura").getInt("Breaches") == 1, "The same news hurts once");
        StoryRomance.run(player, "rom:sorry|sakura".substring(4));
        h.assertTrue(StoryRomance.stage(player, "sakura") == StoryRomance.DATING && StoryRomance.tag(player, "sakura").contains("RepairDay"),
                "A first apology above 40: forgiven, to be shown tomorrow");
        h.succeed();
    }

    /** Her own three quests (user, 3 Dec 2026): every step a known kind, every journey to a land the world has. */
    @GameTest(templateNamespace = "forge", template = "empty")
    public static void herQuestsAreHerOwn(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        java.util.function.Function<net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> b = biomes::getHolderOrThrow;
        h.assertTrue(StoryRomance.land(b.apply(net.minecraft.world.level.biome.Biomes.DESERT), "desert"), "a desert is Temari's land");
        h.assertTrue(!StoryRomance.land(b.apply(net.minecraft.world.level.biome.Biomes.DESERT), "sea"), "a desert is no sea");
        h.assertTrue(StoryRomance.land(b.apply(net.minecraft.world.level.biome.Biomes.BEACH), "sea"), "a beach is Mei's sea");
        h.assertTrue(StoryRomance.land(b.apply(net.minecraft.world.level.biome.Biomes.CHERRY_GROVE), "bloom"), "a cherry grove blooms");
        h.assertTrue(StoryRomance.land(b.apply(net.minecraft.world.level.biome.Biomes.SNOWY_PLAINS), "snow"), "snowy plains are Samui's");
        h.assertTrue(StoryRomance.land(b.apply(net.minecraft.world.level.biome.Biomes.SWAMP), "swamp"), "a swamp is Karin's");
        h.assertTrue(StoryRomance.land(b.apply(net.minecraft.world.level.biome.Biomes.JAGGED_PEAKS), "mountain"), "peaks are Tenten's mountains");
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (StoryRomance.Heroine her : StoryRomance.ALL) {
            h.assertTrue(her.steps().size() == 3, her.id() + " has three quests");
            seen.add(her.steps().toString());
            for (StoryRomance.Step st : her.steps()) {
                h.assertTrue(switch (st.kind()) {
                    case "fetch" -> net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new net.minecraft.resources.ResourceLocation(st.arg())) && st.n() > 0;
                    case "fight" -> st.n() > 0;
                    case "time" -> java.util.List.of("night", "dawn", "rain").contains(st.arg());
                    case "trip" -> java.util.List.of("bloom", "desert", "sea", "mountain", "swamp", "snow").contains(st.arg());
                    default -> false;
                }, her.id() + ": a bad step " + st);
            }
        }
        h.assertTrue(seen.size() == StoryRomance.ALL.size(), "no two heroines share the same quests");
        h.succeed();
    }

    /** The villages' errands, the pupil, her dates and peace gifts: every step and item real (SIDE_STORIES_PLAN.md). */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20)
    public static void sideStoriesAreSound(GameTestHelper h) {
        java.util.Set<Object> givers = new java.util.HashSet<>();
        for (StorySide.Chain c : StorySide.ALL) {
            h.assertTrue(givers.add(String.valueOf(c.giver())), c.id() + ": a giver of its own");
            h.assertTrue(c.steps().size() >= 3, c.id() + " has at least three steps");
            for (StoryRomance.Step st : c.steps()) {
                h.assertTrue(switch (st.kind()) {
                    case "fetch" -> net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new net.minecraft.resources.ResourceLocation(st.arg())) && st.n() > 0;
                    case "fight" -> st.n() > 0;
                    case "time" -> java.util.List.of("night", "dawn", "rain").contains(st.arg());
                    case "trip" -> java.util.List.of("bloom", "desert", "sea", "mountain", "swamp", "snow").contains(st.arg());
                    case "find" -> !st.arg().isEmpty();
                    default -> false;
                }, c.id() + ": a bad step " + st);
            }
        }
        for (StoryRomance.Heroine her : StoryRomance.ALL) {
            h.assertTrue(StoryRomance.DATES.get(her.id()) != null && StoryRomance.DATES.get(her.id()).size() == 2, her.id() + " has two dates");
            for (StoryRomance.Step st : StoryRomance.DATES.get(her.id())) h.assertTrue(st.kind().equals("time") || st.kind().equals("trip"), her.id() + ": a date is a time or a trip");
            h.assertTrue(net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new net.minecraft.resources.ResourceLocation(StoryRomance.MAKEUP.get(her.id()))), her.id() + ": her peace gift exists");
        }
        h.succeed();
    }

    /** After the cave: she may be killed only alone with him, outside a village and with no one within 32 blocks. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story_alone")   // its own batch: other tests' shinobi would be witnesses
    public static void aKillNeedsNoWitness(GameTestHelper h) {
        FakePlayer player = player(h, "Yalniz");
        h.getLevel().addFreshEntity(player);
        h.assertTrue(!StoryRomance.cond(player, "sakura:alone"), "She is not here: nothing to choose");
        NarutoNpcEntity her = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        her.setVariant(NarutoNpcVariant.SAKURA);
        her.moveTo(h.absoluteVec(new Vec3(4.5, 2, 2.5)));
        h.getLevel().addFreshEntity(her);
        boolean alone = org.narutoshinobinations.mod.VillageBoundaryManager.villageAt(h.getLevel(), her.blockPosition()) != null
                || StoryRomance.cond(player, "sakura:alone");   // (a test spot inside a village zone cannot be alone)
        NarutoNpcEntity witness = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        witness.setVariant(NarutoNpcVariant.HINATA);
        witness.moveTo(h.absoluteVec(new Vec3(6.5, 2, 6.5)));
        h.getLevel().addFreshEntity(witness);
        boolean seen = !StoryRomance.cond(player, "sakura:alone");
        player.discard();
        her.discard();
        witness.discard();
        h.assertTrue(alone, "Just the two of them: the choice is there");
        h.assertTrue(seen, "Another shinobi nearby: no one dies in front of a witness");
        h.succeed();
    }

    /** A tale taken on runs beside the main story in its own slot, and the journal's pick decides what is followed (StoryTrack). */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void aTaleRunsBesideTheMainQuest(GameTestHelper h) {
        FakePlayer player = player(h, "Izci");
        var data = StoryManager.data(player);
        data.putInt("Mode", StoryManager.STORY);
        data.putString("Stage", "ch2");
        data.putString("Objective", "wit_build");
        data.putString(StoryQuest.GOAL, "collect|minecraft:stone_bricks*24|wit_stone_build");
        h.assertTrue(StoryTrack.key(player).equals("main"), "The story is followed at first");
        StoryQuest.acting = "tale_soup_intro";
        StoryManager.run(player, "tale:start");
        StoryManager.run(player, "tale:log|honest");
        StoryManager.run(player, "goal:collect|minecraft:potato*3,minecraft:brown_mushroom*2|tale_soup_gift");
        StoryManager.run(player, "objective:tale_soup_gather");
        StoryQuest.acting = "";
        h.assertTrue(data.getString(StoryQuest.GOAL).contains("stone_bricks") && data.getString("Objective").equals("wit_build"), "The main goal stays as it was");
        h.assertTrue(StoryTale.state(player, "soup") == StoryTale.OPEN && StoryTrack.key(player).equals("tale_soup"), "The new quest is open and followed");
        h.assertTrue(StoryTrack.packet(player).counts().contains("item|minecraft:potato|0|3"), "Its progress is counted: " + StoryTrack.packet(player));
        StoryTrack.pick(player, "tale_mothers");
        h.assertTrue(StoryTrack.key(player).equals("tale_soup"), "A quest that is not open cannot be followed");
        StoryTrack.pick(player, "main");
        h.assertTrue(StoryTrack.key(player).equals("main") && StoryTrack.packet(player).counts().contains("item|minecraft:stone_bricks|0|24"), "Back to the story");
        StoryTrack.pick(player, "");
        h.assertTrue(StoryTrack.key(player).isEmpty() && StoryTrack.packet(player).key().isEmpty(), "Nothing followed");
        StoryTrack.pick(player, "tale_soup");
        player.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTATO, 3));
        player.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BROWN_MUSHROOM, 2));
        StoryQuest.tick(player);
        h.assertTrue(data.getString("Scene").equals("tale_soup_gift") && StoryTale.tag(player, "soup").getString(StoryQuest.GOAL).isEmpty(), "The gathered goods end the tale's goal");
        h.assertTrue(data.getString(StoryQuest.GOAL).contains("stone_bricks"), "The main goal is still open");
        StoryQuest.acting = "tale_soup_one";
        StoryManager.run(player, "tale:done");
        StoryQuest.acting = "";
        h.assertTrue(StoryTale.state(player, "soup") == StoryTale.DONE && StoryTrack.key(player).equals("main"), "Done: the way leads to the story again");
        data.putString(StoryQuest.GOAL, "nextnight|ch5_night");
        h.assertTrue(StoryTrack.waits(player, "main").equals("night"), "A goal that needs the night can be waited for");
        h.succeed();
    }

    /** Every tale: a real giver, and no road through its scenes that stops before its end. */
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "story")
    public static void everyTaleReachesItsEnd(GameTestHelper h) {
        for (StoryTale.Tale t : StoryTale.ALL) {
            NarutoNpcVariant.valueOf(t.variant());
            java.util.Deque<String> open = new java.util.ArrayDeque<>(java.util.List.of("tale_" + t.id() + "_intro"));
            java.util.Set<String> seen = new java.util.HashSet<>(open);
            boolean ends = false;
            while (!open.isEmpty()) {
                StoryScenes.Scene s = StoryScenes.get(open.pop());
                h.assertTrue(s != null, t.id() + ": a scene is missing");
                boolean done = s.after().contains("tale:done");
                ends |= done;
                java.util.List<java.util.List<String>> roads = new java.util.ArrayList<>();
                if (s.choices().isEmpty()) roads.add(leads(s.next(), s.after()));
                for (StoryScenes.Choice c : s.choices()) if (!(s.id().endsWith("_intro") && c.id().equals("no"))) roads.add(leads(c.next(), c.actions()));
                boolean epilogue = s.id().endsWith("_last") || s.id().endsWith("_none");
                for (var to : roads) {
                    h.assertTrue(done || epilogue || !to.isEmpty(), s.id() + " leads nowhere");
                    for (String next : to) if (seen.add(next)) open.add(next);
                }
            }
            h.assertTrue(ends, t.id() + " can be finished");
        }
        h.succeed();
    }

    private static java.util.List<String> leads(String next, java.util.List<String> actions) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (next != null && !next.isEmpty()) out.add(next);
        for (String a : actions) {
            String[] p = a.substring(a.indexOf(':') + 1).split("\\|");
            if (a.startsWith("play:")) out.add(p[0]);
            if (a.startsWith("branch:")) out.addAll(java.util.List.of(p[1], p[2]));
            if (a.startsWith("goal:")) for (String part : p) if (part.startsWith("tale_")) out.add(part);
        }
        return out;
    }

    private record CompoundTagView(net.minecraft.nbt.CompoundTag tag) {
        boolean none(String part) {
            return tag.getAllKeys().stream().noneMatch(k -> k.contains(part));
        }
    }
}
