package org.narutoshinobinations.story.client;

import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.client.DevSelfTestClient;
import org.narutoshinobinations.story.StoryMod;
import org.narutoshinobinations.story.StorySelfTest;

/** The story's self-test steps, run by the main mod's self-test when its flag file's second line is "story". */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class StorySelfTestClient {
    private StorySelfTestClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("story", StorySelfTestClient::step);
        DevSelfTestClient.ADDON_MODES.put("journal", StorySelfTestClient::journalStep);
        DevSelfTestClient.ADDON_MODES.put("tales", StorySelfTestClient::talesStep);
        DevSelfTestClient.ADDON_MODES.put("grave", StorySelfTestClient::graveStep);
        DevSelfTestClient.ADDON_MODES.put("toru", StorySelfTestClient::toruStep);
        DevSelfTestClient.ADDON_MODES.put("playthrough", (st, mc, sv) -> playthroughFrom0(st, mc, sv, false));
        DevSelfTestClient.ADDON_MODES.put("playthrough_red", (st, mc, sv) -> playthroughFrom0(st, mc, sv, true));
        for (boolean red : new boolean[]{false, true}) DevSelfTestClient.ADDON_MODES.put(red ? "playthrough_red_other" : "playthrough_other", (st, mc, sv) -> {
            StorySelfTest.otherAnswers = true;
            return playthroughFrom0(st, mc, sv, red);
        });
        DevSelfTestClient.ADDON_MODES.put("lanterns", (st, mc, sv) -> lanternsStep(st, mc, sv, false));
        DevSelfTestClient.ADDON_MODES.put("lanterns_red", (st, mc, sv) -> lanternsStep(st, mc, sv, true));
        DevSelfTestClient.ADDON_MODES.put("unstuck", StorySelfTestClient::unstuckStep);
        DevSelfTestClient.ADDON_MODES.put("vigil", StorySelfTestClient::vigilStep);
        DevSelfTestClient.ADDON_MODES.put("story5", StorySelfTestClient::step5);
        DevSelfTestClient.ADDON_MODES.put("summit", StorySelfTestClient::summitStep);
        DevSelfTestClient.ADDON_MODES.put("ruin", StorySelfTestClient::ruinStep);
        DevSelfTestClient.ADDON_MODES.put("romance", StorySelfTestClient::romanceStep);
        DevSelfTestClient.ADDON_MODES.put("rquests", StorySelfTestClient::questStep);
        DevSelfTestClient.ADDON_MODES.put("places", StorySelfTestClient::placesStep);
        DevSelfTestClient.ADDON_MODES.put("memories", StorySelfTestClient::memoriesStep);
        DevSelfTestClient.ADDON_MODES.put("ruin_sand", (st, mc, sv) -> {
            StorySelfTest.ruinVillage = org.narutoshinobinations.mod.ShinobiVillage.SAND;
            return ruinStep(st, mc, sv);
        });
        DevSelfTestClient.ADDON_MODES.put("ruin_stone", (st, mc, sv) -> {
            StorySelfTest.ruinVillage = org.narutoshinobinations.mod.ShinobiVillage.STONE;
            return ruinStep(st, mc, sv);
        });
    }

    private static void scale(Minecraft mc, int scale) {
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
    }

    private static int scaleWas;

    /** Mode "journal": the quest journal at GUI scales 2 and 4, a quest followed by a click, its mark ahead, behind and in the HUD. */
    private static int journalStep(int stage, Minecraft mc, MinecraftServer server) {
        java.util.function.Consumer<java.util.function.Consumer<MinecraftServer>> on = act -> server.execute(() -> act.accept(server));
        var journal = mc.screen instanceof StoryJournalScreen j ? j : null;
        switch (stage) {
        case 1000 -> { scaleWas = mc.options.guiScale().get(); mc.getWindow().setWindowed(1920, 1080); on.accept(StorySelfTest::romance); DevSelfTestClient.waitTicks(200); }
        case 1001 -> { mc.setScreen(null); scale(mc, 2); on.accept(StorySelfTest::journal); DevSelfTestClient.waitTicks(60); }
        case 1002 -> { mc.setScreen(null); on.accept(StorySelfTest::faceGoal); DevSelfTestClient.waitTicks(40); }
        case 1003 -> { DevSelfTestClient.shot("jr_1_hud_main"); DevSelfTestClient.waitTicks(10); }
        case 1004 -> { StoryJournalScreen.request(); DevSelfTestClient.waitTicks(40); }
        case 1005 -> { DevSelfTestClient.shot("jr_2_journal_s2"); DevSelfTestClient.waitTicks(10); }
        case 1006 -> { org.narutoshinobinations.mod.DevSelfTest.say("journal clicked: " + (journal != null && journal.clickQuest("tale_mothers"))); DevSelfTestClient.waitTicks(40); }
        case 1007 -> { DevSelfTestClient.shot("jr_3_journal_tale_s2"); DevSelfTestClient.waitTicks(10); }
        case 1008 -> { mc.setScreen(null); on.accept(StorySelfTest::faceGoal); DevSelfTestClient.waitTicks(40); }
        case 1009 -> { DevSelfTestClient.shot("jr_4_hud_tale"); DevSelfTestClient.waitTicks(10); }
        case 1010 -> { mc.player.setYRot(mc.player.getYRot() + 180); DevSelfTestClient.waitTicks(20); }
        case 1011 -> { DevSelfTestClient.shot("jr_5_mark_behind"); DevSelfTestClient.waitTicks(10); }
        case 1012 -> { scale(mc, 4); StoryJournalScreen.request(); DevSelfTestClient.waitTicks(40); }
        case 1013 -> { DevSelfTestClient.shot("jr_6_journal_s4"); DevSelfTestClient.waitTicks(10); }
        case 1014 -> { if (journal != null) journal.clickQuest("rom_sakura"); DevSelfTestClient.waitTicks(40); }
        case 1015 -> { DevSelfTestClient.shot("jr_7_journal_heart_s4"); DevSelfTestClient.waitTicks(10); }
        case 1016 -> { if (journal != null) journal.clickQuest("side_leaf"); DevSelfTestClient.waitTicks(40); }
        case 1017 -> { DevSelfTestClient.shot("jr_8_journal_side_s4"); DevSelfTestClient.waitTicks(10); }
        case 1018 -> { mc.setScreen(null); DevSelfTestClient.waitTicks(30); }
        case 1019 -> { DevSelfTestClient.shot("jr_9_hud_s4"); DevSelfTestClient.waitTicks(10); }
        case 1020 -> { scale(mc, 3); on.accept(sv -> StorySelfTest.view(sv, "stalls", 0, 2, 9)); DevSelfTestClient.waitTicks(100); }
        case 1021 -> { DevSelfTestClient.shot("jr_10_stalls"); on.accept(sv -> StorySelfTest.taleIntro(sv, "")); DevSelfTestClient.waitTicks(60); }
        case 1022 -> { StoryJournalScreen.request(); DevSelfTestClient.waitTicks(40); }
        case 1023 -> { if (journal != null) for (String row : new String[]{"failed", "done", ""}) journal.clickQuest(row); DevSelfTestClient.waitTicks(20); }
        case 1024 -> { DevSelfTestClient.shot("jr_11_journal_done"); DevSelfTestClient.waitTicks(10); }
        case 1025 -> { mc.setScreen(null); on.accept(sv -> StorySelfTest.play(sv, "ch2_fire")); DevSelfTestClient.waitTicks(80); }
        case 1026 -> { DevSelfTestClient.shot("jr_12_fire"); DevSelfTestClient.waitTicks(10); }
        default -> { scale(mc, scaleWas); return 140; }
        }
        return stage + 1;
    }

    private static final String[][] TALES = {   // the tale, the answers the bot prefers, the place to look at when it is over
            {"clerk", "fix", "write", "dead", "cloud_mio"}, {"mothers", "help", "confess", "truth", "field_boy"}, {"deserter", "go", "stay", "stay", "mine_den"}, {"soup", "spy", "pot", "pot", "stalls"}};
    private static int tale, moves;

    /** Mode "tales": the four side quests played from the first word to the last, a picture at every talk and at its place. */
    private static int talesStep(int stage, Minecraft mc, MinecraftServer server) {
        java.util.function.Consumer<java.util.function.Consumer<MinecraftServer>> on = act -> server.execute(() -> act.accept(server));
        switch (stage) {
        case 1000 -> { scaleWas = mc.options.guiScale().get(); mc.getWindow().setWindowed(1920, 1080); tale = 0; on.accept(StorySelfTest::romance); DevSelfTestClient.waitTicks(200); return 1001; }
        case 1001 -> { mc.setScreen(null); scale(mc, 3); on.accept(StorySelfTest::journal); DevSelfTestClient.waitTicks(60); return 1002; }
        case 1002 -> {
            if (tale >= TALES.length) { scale(mc, scaleWas); return 140; }
            moves = 0;
            mc.setScreen(null);
            on.accept(sv -> StorySelfTest.taleIntro(sv, TALES[tale][0]));
            DevSelfTestClient.waitTicks(120);
            return 1003;
        }
        case 1003 -> { DevSelfTestClient.shot("tale_" + TALES[tale][0] + "_" + moves); DevSelfTestClient.waitTicks(5); return 1004; }
        case 1004 -> {
            mc.setScreen(null);
            String[] t = TALES[tale];
            on.accept(sv -> StorySelfTest.taleStep(sv, t[0], t[1], t[2], t[3]));
            DevSelfTestClient.waitTicks(50);
            if (++moves < 26 && !StorySelfTest.taleOver) return 1003;
            boolean den = t[4].equals("mine_den");
            on.accept(sv -> { StorySelfTest.time(sv, 6000); StorySelfTest.view(sv, t[4], den ? 0 : 5, den ? 0 : 3, den ? 0 : 7); });
            DevSelfTestClient.waitTicks(120);
            return 1005;
        }
        case 1005 -> { DevSelfTestClient.shot("tale_" + TALES[tale][0] + "_place"); tale++; DevSelfTestClient.waitTicks(10); return 1002; }
        default -> { return 140; }
        }
    }

    /** Mode "memories": each of the five lights' memories in Yankı, with and without the talk on screen, then back. */
    private static int memoriesStep(int stage, Minecraft mc, MinecraftServer server) {
        String[] v = {"leaf", "sand", "mist", "cloud", "stone"};
        if (stage == 1000) {
            server.execute(() -> StorySelfTest.romance(server));
            DevSelfTestClient.waitTicks(200);
            return 1001;
        }
        int i = (stage - 1001) / 5, step = (stage - 1001) % 5;   // a picture lags one step: never in the step of the next action
        if (i >= v.length) return 140;
        String key = v[i];
        switch (step) {
            case 0 -> { mc.setScreen(null); server.execute(() -> StorySelfTest.memory(server, key)); DevSelfTestClient.waitTicks(240); }
            case 1 -> { DevSelfTestClient.shot("mem_" + key + "_talk"); DevSelfTestClient.waitTicks(20); }
            case 2 -> { mc.setScreen(null); DevSelfTestClient.waitTicks(40); }
            case 3 -> { DevSelfTestClient.shot("mem_" + key); DevSelfTestClient.waitTicks(20); }
            default -> { server.execute(() -> StorySelfTest.memoryEnd(server, key)); DevSelfTestClient.waitTicks(100); }
        }
        return stage + 1;
    }

    /** Mode "places": the mine camp, the Red Plain and the Sand's well as a player finds them; the pupil only at a calm moment. */
    private static int placesStep(int stage, Minecraft mc, MinecraftServer server) {
        mc.setScreen(null);
        switch (stage) {
            case 1000 -> { server.execute(() -> StorySelfTest.romance(server)); DevSelfTestClient.waitTicks(200); }
            case 1001 -> {
                server.execute(() -> {
                    StorySelfTest.npc(server, "emi|MEIHA_SUZUKAZE|camp_tent|who.emi|still|");
                    StorySelfTest.npc(server, "nanami|MOEGI_KAZAMATSURI|camp_child|who.nanami|still|");
                    StorySelfTest.npc(server, "ut_sand_well|SAND_CHUNIN|vil_sand_1|who.ut@sand_chunin@sand_well|still|");
                    StorySelfTest.view(server, "camp", 0, 5, 18);
                });
                DevSelfTestClient.waitTicks(200);
            }
            case 1002 -> { DevSelfTestClient.shot("places_camp"); server.execute(() -> { StorySelfTest.count(server, "emi"); StorySelfTest.view(server, "camp", 0, 0, 3); }); DevSelfTestClient.waitTicks(60); }
            case 1003 -> { DevSelfTestClient.shot("places_camp_near"); server.execute(() -> StorySelfTest.view(server, "field", 0, 6, 18)); DevSelfTestClient.waitTicks(200); }
            case 1004 -> { DevSelfTestClient.shot("places_field"); server.execute(() -> { StorySelfTest.view(server, "field", 0, 0, 5); StorySelfTest.play(server, "ch3_kenta"); }); DevSelfTestClient.waitTicks(60); }
            case 1005 -> { DevSelfTestClient.shot("places_kenta"); server.execute(() -> { StorySelfTest.count(server, "kenta"); StorySelfTest.answer(server, "ch3_kenta", ""); StorySelfTest.scene(server, "after the rescue"); StorySelfTest.view(server, "vil_sand_1", 10, 8, 10); }); DevSelfTestClient.waitTicks(300); }
            case 1006 -> { DevSelfTestClient.shot("places_well"); server.execute(() -> { StorySelfTest.count(server, "ut_sand_well"); StorySelfTest.view(server, "vil_mist_2", 0, 8, 10); }); DevSelfTestClient.waitTicks(200); }
            case 1007 -> { DevSelfTestClient.shot("places_mist"); server.execute(() -> { StorySelfTest.streets(server); StorySelfTest.pupil(server, "reach|field|18|ch3_field"); }); DevSelfTestClient.waitTicks(200); }
            case 1008 -> { server.execute(() -> { StorySelfTest.scene(server, "on a quest"); StorySelfTest.pupil(server, ""); }); DevSelfTestClient.waitTicks(100); }
            case 1009 -> { server.execute(() -> StorySelfTest.scene(server, "calm")); DevSelfTestClient.shot("places_pupil"); DevSelfTestClient.waitTicks(20); }
            default -> { return 140; }
        }
        return stage + 1;
    }

    /** Mode "rquests": Konan's rain meeting (not before the rain, then in it) and Sakura's journey to a land in bloom. */
    private static int questStep(int stage, Minecraft mc, MinecraftServer server) {
        var K = org.narutoshinobinations.mod.NarutoNpcVariant.KONAN;
        var S = org.narutoshinobinations.mod.NarutoNpcVariant.SAKURA;
        switch (stage) {
        case 1000 -> { server.execute(() -> { StorySelfTest.romance(server); StorySelfTest.rain(server, false); }); DevSelfTestClient.waitTicks(200); return 1001; }
        case 1001 -> { mc.setScreen(null); server.execute(() -> StorySelfTest.rquest(server, "konan", K, 0, 5)); DevSelfTestClient.waitTicks(80); return 1002; }
        case 1002 -> { server.execute(() -> StorySelfTest.offer(server, "konan")); DevSelfTestClient.waitTicks(60); return 1003; }
        case 1003 -> { DevSelfTestClient.shot("rq_konan_ask"); mc.setScreen(null); server.execute(() -> StorySelfTest.talk(server, "konan")); DevSelfTestClient.waitTicks(40); return 1004; }
        case 1004 -> { mc.setScreen(null); server.execute(() -> StorySelfTest.rain(server, true)); DevSelfTestClient.waitTicks(200); return 1041; }   // the rain takes a while to come on
        case 1041 -> { server.execute(() -> { StorySelfTest.rain(server, true); StorySelfTest.talk(server, "konan"); }); DevSelfTestClient.waitTicks(80); return 1005; }
        case 1005 -> { DevSelfTestClient.shot("rq_konan_rain"); mc.setScreen(null); server.execute(() -> StorySelfTest.rain(server, false)); StoryJournalScreen.request(); DevSelfTestClient.waitTicks(40); return 1006; }
        case 1006 -> { DevSelfTestClient.shot("rq_journal"); mc.setScreen(null); server.execute(() -> StorySelfTest.rquest(server, "sakura", S, 4, 25)); DevSelfTestClient.waitTicks(60); return 1007; }
        case 1007 -> { server.execute(() -> StorySelfTest.offer(server, "sakura")); DevSelfTestClient.waitTicks(60); return 1008; }
        case 1008 -> { DevSelfTestClient.shot("rq_sakura_ask"); mc.setScreen(null); server.execute(() -> StorySelfTest.talk(server, "sakura")); DevSelfTestClient.waitTicks(40); return 1009; }
        case 1009 -> { mc.setScreen(null); server.execute(() -> StorySelfTest.travel(server, "sakura", "bloom")); DevSelfTestClient.waitTicks(300); return 1010; }
        case 1010 -> { server.execute(() -> { StorySelfTest.where(server, "sakura"); StorySelfTest.talk(server, "sakura"); }); DevSelfTestClient.waitTicks(80); return 1011; }
        case 1011 -> { DevSelfTestClient.shot("rq_sakura_bloom"); mc.setScreen(null); DevSelfTestClient.waitTicks(20); return 140; }
        default -> { return 140; }
        }
    }

    /** Mode "romance": the way arrow, the journal, a heroine tracked, and the talk after the cave (stay). */
    private static int romanceStep(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
        case 1000 -> { server.execute(() -> StorySelfTest.romance(server)); DevSelfTestClient.waitTicks(200); return 1001; }
        case 1001 -> { mc.setScreen(null); server.execute(() -> StorySelfTest.sakura(server)); DevSelfTestClient.waitTicks(100); return 1002; }
        case 1002 -> { DevSelfTestClient.shot("rom_way"); StoryJournalScreen.request(); DevSelfTestClient.waitTicks(40); return 1003; }
        case 1003 -> { DevSelfTestClient.shot("rom_journal"); mc.setScreen(null); StoryPanelScreen.send("pick|rom_sakura"); DevSelfTestClient.waitTicks(80); return 1004; }
        case 1004 -> { DevSelfTestClient.shot("rom_way_her"); StoryJournalScreen.request(); DevSelfTestClient.waitTicks(40); return 1005; }
        case 1005 -> { DevSelfTestClient.shot("rom_journal_her"); mc.setScreen(null); server.execute(() -> StorySelfTest.talkSakura(server)); DevSelfTestClient.waitTicks(80); return 1006; }
        case 1006 -> { DevSelfTestClient.click(4); DevSelfTestClient.waitTicks(40); return 1007; }
        case 1007 -> { DevSelfTestClient.shot("rom_after"); server.execute(() -> StorySelfTest.answer(server, "rom_sakura_after", "stay")); DevSelfTestClient.waitTicks(60); return 1008; }
        case 1008 -> { DevSelfTestClient.shot("rom_after_stay"); mc.setScreen(null); DevSelfTestClient.waitTicks(20); return 140; }
        default -> { return 140; }
        }
    }

    /** Mode "grave": the story to the Leaf's grave, then Sōsuke's night watch played through (no witness shortcut): the robbers, the morning, the thanks, the piece. */
    private static int graveStep(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
        case 1000 -> { server.execute(() -> { StorySelfTest.ask(server); StorySelfTest.answer(server, "start_ask", "story"); }); DevSelfTestClient.waitTicks(100); return 1001; }
        case 1001 -> { mc.setScreen(null); server.execute(() -> StorySelfTest.graveSetup(server)); DevSelfTestClient.waitTicks(200); return 1200; }
        case 1200 -> { DevSelfTestClient.shot("grave_1_ask"); mc.setScreen(null); server.execute(() -> StorySelfTest.answer(server, "wit_leaf", "guard")); DevSelfTestClient.waitTicks(60); return 1201; }
        case 1201 -> { DevSelfTestClient.shot("grave_2_day"); server.execute(() -> StorySelfTest.time(server, 13500)); DevSelfTestClient.waitTicks(160); return 1202; }
        case 1202 -> { DevSelfTestClient.shot("grave_3_night"); mc.setScreen(null); server.execute(() -> StorySelfTest.answerAny(server, "")); DevSelfTestClient.waitTicks(100); return 1203; }
        case 1203 -> { DevSelfTestClient.shot("grave_4_robbers"); server.execute(() -> StorySelfTest.strike(server, "robber")); DevSelfTestClient.waitTicks(100); return 1204; }
        case 1204 -> { DevSelfTestClient.shot("grave_5_wait"); mc.setScreen(null); server.execute(() -> { StorySelfTest.answerAny(server, ""); StorySelfTest.time(server, 1000); }); DevSelfTestClient.waitTicks(160); return 1205; }
        case 1205 -> { DevSelfTestClient.shot("grave_6_morning"); mc.setScreen(null); server.execute(() -> StorySelfTest.answerAny(server, "")); DevSelfTestClient.waitTicks(160); return 1206; }
        case 1206 -> { DevSelfTestClient.shot("grave_7_after"); mc.setScreen(null); server.execute(() -> StorySelfTest.answerAny(server, "")); DevSelfTestClient.waitTicks(60); return 1207; }
        case 1207 -> { DevSelfTestClient.shot("grave_8_end"); DevSelfTestClient.waitTicks(20); return 140; }
        default -> { return 140; }
        }
    }

    /** Mode "toru": the nameless grave twice, once after the letter (the Whisper hidden), once on the White Road (Akari open). */
    private static int toruStep(int stage, Minecraft mc, MinecraftServer server) {
        java.util.function.Consumer<java.util.function.Consumer<MinecraftServer>> on = act -> server.execute(() -> act.accept(server));
        if (stage != 1000) mc.setScreen(null);
        switch (stage) {
        case 1000 -> { on.accept(sv -> { StorySelfTest.ask(sv); StorySelfTest.answer(sv, "start_ask", "story"); }); DevSelfTestClient.waitTicks(200); return 1001; }
        case 1001 -> { on.accept(sv -> StorySelfTest.toruSetup(sv, false)); DevSelfTestClient.waitTicks(60); return 1002; }
        case 1002 -> { DevSelfTestClient.shot("toru_1_intro"); on.accept(sv -> StorySelfTest.answerAny(sv, "")); DevSelfTestClient.waitTicks(40); return 1003; }
        case 1003 -> { DevSelfTestClient.shot("toru_2_whisper"); on.accept(sv -> StorySelfTest.answerAny(sv, "")); DevSelfTestClient.waitTicks(20); return 1004; }
        case 1004 -> { on.accept(sv -> StorySelfTest.toruAt(sv, false)); DevSelfTestClient.waitTicks(120); return 1005; }
        case 1005 -> { DevSelfTestClient.shot("toru_3_no_flowers"); on.accept(sv -> StorySelfTest.toruAt(sv, true)); DevSelfTestClient.waitTicks(60); return 1006; }
        case 1006 -> { DevSelfTestClient.shot("toru_4_grave"); on.accept(sv -> StorySelfTest.answerAny(sv, "carve")); DevSelfTestClient.waitTicks(40); return 1007; }
        case 1007 -> { DevSelfTestClient.shot("toru_5_carved"); on.accept(sv -> StorySelfTest.answerAny(sv, "")); DevSelfTestClient.waitTicks(40); return 1008; }
        case 1008 -> { on.accept(sv -> StorySelfTest.answerAny(sv, "stone")); DevSelfTestClient.waitTicks(40); return 1009; }
        case 1009 -> { DevSelfTestClient.shot("toru_6_akari_whisper"); on.accept(sv -> StorySelfTest.answerAny(sv, "")); DevSelfTestClient.waitTicks(40); return 1010; }
        case 1010 -> { on.accept(sv -> StorySelfTest.answerAny(sv, "")); DevSelfTestClient.waitTicks(40); return 1011; }
        case 1011 -> { DevSelfTestClient.shot("toru_7_end"); on.accept(sv -> { StorySelfTest.answerAny(sv, ""); StorySelfTest.toruBlocks(sv); }); DevSelfTestClient.waitTicks(80); return 1012; }
        case 1012 -> { DevSelfTestClient.shot("toru_8_the_grave"); on.accept(sv -> StorySelfTest.toruSetup(sv, true)); DevSelfTestClient.waitTicks(60); return 1013; }
        case 1013 -> { DevSelfTestClient.shot("toru_9_intro_again"); on.accept(sv -> StorySelfTest.answerAny(sv, "")); DevSelfTestClient.waitTicks(40); return 1014; }
        case 1014 -> { DevSelfTestClient.shot("toru_10_akari"); on.accept(sv -> StorySelfTest.answerAny(sv, "")); DevSelfTestClient.waitTicks(20); return 1015; }
        case 1015 -> { on.accept(sv -> StorySelfTest.toruAt(sv, true)); DevSelfTestClient.waitTicks(60); return 1016; }
        case 1016 -> { on.accept(sv -> StorySelfTest.answerAny(sv, "leave")); DevSelfTestClient.waitTicks(40); return 1017; }
        case 1017 -> { on.accept(sv -> StorySelfTest.answerAny(sv, "stone")); DevSelfTestClient.waitTicks(40); return 1018; }
        case 1018 -> { DevSelfTestClient.shot("toru_11_akari_open"); on.accept(sv -> StorySelfTest.answerAny(sv, "")); DevSelfTestClient.waitTicks(40); return 1019; }
        case 1019 -> { on.accept(sv -> StorySelfTest.answerAny(sv, "")); DevSelfTestClient.waitTicks(40); return 1020; }
        case 1020 -> { on.accept(sv -> { StorySelfTest.answerAny(sv, ""); StorySelfTest.toruBlocks(sv); StorySelfTest.scene(sv, "after both"); }); DevSelfTestClient.waitTicks(60); return 1021; }
        case 1021 -> { DevSelfTestClient.shot("toru_12_end"); DevSelfTestClient.waitTicks(20); return 140; }
        default -> { return 140; }
        }
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
        case 1000 -> { server.execute(() -> StorySelfTest.ask(server)); DevSelfTestClient.waitTicks(60); return 1001; }
        case 1001 -> { DevSelfTestClient.shot("story_ask"); server.execute(() -> StorySelfTest.answer(server, "start_ask", "story")); DevSelfTestClient.waitTicks(160); return 1002; }
        case 1002 -> { DevSelfTestClient.shot("story_wake"); DevSelfTestClient.click(5); DevSelfTestClient.waitTicks(90); return 1003; }
        case 1003 -> { DevSelfTestClient.shot("story_whisper"); DevSelfTestClient.click(6); DevSelfTestClient.waitTicks(30); return 1004; }
        case 1004 -> { DevSelfTestClient.shot("story_cut"); mc.setScreen(null); server.execute(() -> StorySelfTest.answer(server, "ch0_wake", "")); DevSelfTestClient.waitTicks(40); return 1005; }
        case 1005 -> {
            server.execute(() -> StorySelfTest.cave(server));
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);   // the seal on the arm, from the front
            DevSelfTestClient.waitTicks(40);
            return 1050;
        }
        case 1050 -> { DevSelfTestClient.shot("story_seal"); mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); DevSelfTestClient.waitTicks(20); return 1051; }
        case 1051 -> { DevSelfTestClient.shot("story_seal_back"); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); DevSelfTestClient.waitTicks(10); return 1006; }
        case 1006 -> { DevSelfTestClient.shot("story_cave"); server.execute(() -> StorySelfTest.hana(server)); DevSelfTestClient.waitTicks(140); return 1007; }
        case 1007 -> {
            DevSelfTestClient.shot("story_hana");
            server.execute(() -> {
                StorySelfTest.answer(server, "ch0_hana", "own");
                StorySelfTest.answer(server, "ch0_hana2", "");
            });
            mc.setScreen(null);
            DevSelfTestClient.waitTicks(30);
            return 1008;
        }
        case 1008 -> { server.execute(() -> StorySelfTest.leaveCave(server)); DevSelfTestClient.waitTicks(140); return 1009; }
        case 1009 -> { DevSelfTestClient.shot("story_ambush"); mc.setScreen(null); server.execute(() -> StorySelfTest.answer(server, "ch0_ambush", "")); DevSelfTestClient.waitTicks(60); return 1010; }
        case 1010 -> { DevSelfTestClient.shot("story_raijin"); server.execute(() -> StorySelfTest.fight(server)); DevSelfTestClient.waitTicks(30); return 1011; }
        case 1011 -> { DevSelfTestClient.click(10); DevSelfTestClient.waitTicks(50); return 1012; }
        case 1012 -> {
            DevSelfTestClient.shot("story_timed");
            mc.setScreen(null);
            server.execute(() -> {
                StorySelfTest.answer(server, "ch0_raijin_down", "spare");
                StorySelfTest.answer(server, "ch0_spared", "");
                StorySelfTest.answer(server, "ch0_end", "");
            });
            DevSelfTestClient.waitTicks(30);
            return 1013;
        }
        case 1013 -> { mc.setScreen(null); server.execute(() -> StorySelfTest.road(server)); DevSelfTestClient.waitTicks(60); return 1014; }
        case 1014 -> { DevSelfTestClient.click(10); DevSelfTestClient.waitTicks(30); return 1015; }
        case 1015 -> {
            DevSelfTestClient.shot("story_crossroads");
            mc.setScreen(null);
            server.execute(() -> {
                StorySelfTest.answer(server, "ch1_crossroads", "leaf");
                StorySelfTest.answer(server, "ch1_chosen", "");
            });
            DevSelfTestClient.waitTicks(30);
            return 1016;
        }
        case 1016 -> { mc.setScreen(null); server.execute(() -> StorySelfTest.village(server)); DevSelfTestClient.waitTicks(80); return 1017; }
        case 1017 -> { DevSelfTestClient.click(3); DevSelfTestClient.waitTicks(90); return 1052; }
        case 1052 -> { DevSelfTestClient.shot("story_kage"); DevSelfTestClient.click(12); DevSelfTestClient.waitTicks(30); return 1018; }
        case 1018 -> {
            DevSelfTestClient.shot("story_village");
            server.execute(() -> {
                StorySelfTest.answer(server, "kage_leaf", "join");
                StorySelfTest.answer(server, "kage_leaf", "member");
            });
            DevSelfTestClient.waitTicks(150);
            return 1019;
        }
        case 1019 -> {
            DevSelfTestClient.shot("story_dream");
            mc.setScreen(null);
            server.execute(() -> {
                StorySelfTest.answer(server, "ch1_dream", "");
                StorySelfTest.answer(server, "ch1_end", "");
                StorySelfTest.map(server);
            });
            DevSelfTestClient.waitTicks(40);
            return 1020;
        }
        // chapter 2: the map, three pieces, the crack
        case 1020 -> { DevSelfTestClient.shot("story_map"); mc.setScreen(null); server.execute(() -> StorySelfTest.fragment(server, "leaf")); DevSelfTestClient.waitTicks(80); return 1060; }
        case 1060 -> { DevSelfTestClient.click(4); DevSelfTestClient.waitTicks(20); return 1061; }
        case 1061 -> { DevSelfTestClient.shot("story_witness"); mc.setScreen(null); server.execute(() -> StorySelfTest.witnessDone(server, "leaf")); DevSelfTestClient.waitTicks(40); return 1021; }
        case 1021 -> { DevSelfTestClient.click(10); DevSelfTestClient.waitTicks(40); return 1022; }
        case 1022 -> {
            DevSelfTestClient.shot("story_fragment");
            mc.setScreen(null);
            server.execute(() -> {
                StorySelfTest.answer(server, "frag_leaf", "light");
                StorySelfTest.answer(server, "frag_end_leaf", "");
            });
            DevSelfTestClient.waitTicks(20);
            return 1023;
        }
        case 1023 -> { DevSelfTestClient.shot("story_watcher"); server.execute(() -> StorySelfTest.meet(server, "sand")); DevSelfTestClient.waitTicks(20); return 1024; }
        case 1024 -> { server.execute(() -> StorySelfTest.fragment(server, "sand")); DevSelfTestClient.waitTicks(60); return 1025; }
        case 1025 -> {
            mc.setScreen(null);
            server.execute(() -> {
                StorySelfTest.answer(server, "frag_sand", "shadow");
                StorySelfTest.answer(server, "frag_end_sand", "");
                StorySelfTest.meet(server, "mist");
            });
            DevSelfTestClient.waitTicks(20);
            return 1026;
        }
        case 1026 -> { server.execute(() -> StorySelfTest.fragment(server, "mist")); DevSelfTestClient.waitTicks(60); return 1027; }
        case 1027 -> {
            mc.setScreen(null);
            server.execute(() -> {
                StorySelfTest.answer(server, "frag_mist", "light");
                StorySelfTest.answer(server, "frag_end_mist", "");
            });
            DevSelfTestClient.waitTicks(40);
            return 1028;
        }
        case 1028 -> { DevSelfTestClient.click(10); DevSelfTestClient.waitTicks(30); return 1029; }
        case 1029 -> {
            DevSelfTestClient.shot("story_crack");
            mc.setScreen(null);
            server.execute(() -> {
                StorySelfTest.answer(server, "ch2_crack", "");
                StorySelfTest.end(server);
                StorySelfTest.map(server);
            });
            DevSelfTestClient.waitTicks(40);
            return 1030;
        }
        case 1030 -> { DevSelfTestClient.shot("story_map_after"); mc.setScreen(null); return 1100; }
            default -> {
                return stage >= 1100 ? part2(stage, mc, server) : 140;
            }
        }
    }

    private static int unstuckStep(int stage, Minecraft mc, MinecraftServer server) {
        int step = stage - 1000;
        if (step > 11) return 140;
        if (mc.player != null && mc.player.isDeadOrDying()) {   // the "respawn" button
            mc.player.respawn();
            mc.setScreen(null);
            stuckTick = server.getTickCount();
            DevSelfTestClient.waitTicks(60);
            return stage;
        }
        if (server.getTickCount() < stuckTick + 130) {   // server ticks: while a world loads, the client's clock runs on alone
            DevSelfTestClient.waitTicks(10);
            return stage;
        }
        stuckTick = Integer.MAX_VALUE - 1000;
        server.execute(() -> {
            StorySelfTest.stuck(server, step);
            stuckTick = server.getTickCount();
        });
        DevSelfTestClient.waitTicks(40);
        return stage + 1;
    }

    private static volatile int stuckTick;

    /** Modes "playthrough" and "playthrough_red": from the armband's question to the white or the red ending. */
    private static int playthroughFrom0(int stage, Minecraft mc, MinecraftServer server, boolean red) {
        if (stage == 1000) StorySelfTest.redRoad = red;
        return playthroughStep(stage, mc, server);
    }

    /** From chapter 3's end through the interlude to an ending (the white one, or the red one). */
    private static int lanternsStep(int stage, Minecraft mc, MinecraftServer server, boolean red) {
        if (stage != 1000) {
            int next = playthroughStep(stage, mc, server);
            if (next == 140) lens(mc, false);
            return next;
        }
        lens(mc, true);
        mc.getWindow().setWindowed(1920, 1080);
        StorySelfTest.redRoad = red;
        server.execute(() -> StorySelfTest.lanterns(server));
        DevSelfTestClient.waitTicks(200);
        return 1300;
    }

    private static int fovWas = -1;
    private static double fovEffectWas;

    /** A plain 70-degree view for the pictures; the player's own setting is put back at the end. */
    private static void lens(Minecraft mc, boolean on) {
        if (on) {
            fovWas = mc.options.fov().get();
            fovEffectWas = mc.options.fovEffectScale().get();
        } else if (fovWas < 0) return;
        mc.options.fov().set(on ? 70 : fovWas);
        mc.options.fovEffectScale().set(on ? 0.0D : fovEffectWas);
    }

    /** What the interlude looks like: the posts dark and lit, the peddler's tent, the watcher's camp, the panel and the journal during it and after. */
    private static int vigilStep(int stage, Minecraft mc, MinecraftServer server) {
        java.util.function.Consumer<java.util.function.Consumer<MinecraftServer>> on = act -> server.execute(() -> act.accept(server));
        String[] views = {"cave_camp|3|2|5", "vigil|0|3|9", "vigil_camp|4|3|8", "vigil|0|4|11", "vigil|10|8|-4", "vigil_far|0|3|-6"};
        if (stage == 1000) {
            scaleWas = mc.options.guiScale().get();
            lens(mc, true);
            mc.getWindow().setWindowed(1920, 1080);
            on.accept(StorySelfTest::lanterns);
            DevSelfTestClient.waitTicks(200);
        } else if (stage < 1000 + views.length * 2 + 1) {
            int i = (stage - 1001) / 2;
            String[] v = views[i].split("\\|");
            if (stage % 2 == 1) {
                mc.setScreen(null);
                scale(mc, 3);
                on.accept(sv -> {
                    if (i == 3) { StorySelfTest.run(sv, "lanterns:43"); StorySelfTest.time(sv, 16000); }
                    StorySelfTest.view(sv, v[0], Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3]));
                });
                DevSelfTestClient.waitTicks(100);
            } else {
                DevSelfTestClient.shot("vig_" + i);
                DevSelfTestClient.waitTicks(10);
            }
        } else {
            switch (stage - 1001 - views.length * 2) {
                case 0 -> { on.accept(sv -> { StorySelfTest.run(sv, "stage:ch3b"); StorySelfTest.run(sv, "objective:ch3b_light"); StorySelfTest.run(sv, "goal:touchall|vigil_l|3|ch3b_lit"); }); DevSelfTestClient.waitTicks(30); }
                case 1 -> { mc.setScreen(null); StoryPanelScreen.send("open"); DevSelfTestClient.waitTicks(40); }
                case 2, 5, 9 -> { DevSelfTestClient.shot("vig_ui_" + (stage - 1001 - views.length * 2)); DevSelfTestClient.waitTicks(10); }
                case 3 -> { mc.setScreen(null); DevSelfTestClient.waitTicks(10); }
                case 4 -> { StoryJournalScreen.request(); DevSelfTestClient.waitTicks(40); }
                case 6 -> { mc.setScreen(null); on.accept(sv -> { StorySelfTest.run(sv, "flag:lanterns_lit"); StorySelfTest.run(sv, "stage:ch4"); }); DevSelfTestClient.waitTicks(30); }
                case 7 -> { StoryJournalScreen.request(); DevSelfTestClient.waitTicks(40); }
                case 8 -> { if (mc.screen instanceof StoryJournalScreen j) { j.clickQuest("done"); j.clickQuest(""); } DevSelfTestClient.waitTicks(20); }
                default -> { scale(mc, scaleWas); lens(mc, false); return 140; }
            }
        }
        return stage + 1;
    }

    private static int playthroughShots;
    private static int playthroughTraceTick;
    private static volatile boolean playthroughEnded;
    private static boolean playthroughActive;

    /** The full continuous story run: the existing chapters 0-4 sequence, then chapters 5-6 on the same character. */
    private static int playthroughStep(int stage, Minecraft mc, MinecraftServer server) {
        playthroughActive = true;
        if (stage == 1000) server.execute(() -> StorySelfTest.preparePlaythrough(server));
        if (mc.player != null && mc.player.isDeadOrDying()) {   // the "respawn" button; the log says it happened
            org.narutoshinobinations.mod.DevSelfTest.say("PLAYTHROUGH the bot died and respawns");
            mc.player.respawn();
            mc.setScreen(null);
            DevSelfTestClient.waitTicks(60);
            return stage;
        }
        server.execute(() -> {
            StorySelfTest.tracePlaythrough(server);
            playthroughEnded = StorySelfTest.isPlaythroughEnded(server);
        });
        if (StorySelfTest.consumePlaythroughTraceChanged()) DevSelfTestClient.shot(String.format(java.util.Locale.ROOT, "play_%03d", playthroughShots++));
        if (playthroughEnded) {
            mc.setScreen(null);
            return 140;
        }
        if (stage == 1300) {
            if (playthroughEnded) return 140;
            server.execute(() -> {
                StorySelfTest.tracePlaythrough(server);
                if (!StorySelfTest.isPlaythroughEnded(server)) {
                    if (StorySelfTest.isPlaythroughWhiteRoad(server)) StorySelfTest.playthroughWhiteRoadStep(server);
                    else if (!StorySelfTest.playthroughAutoStep(server)) server.overworld().setDayTime(server.overworld().getDayTime() + 1000);
                }
                StorySelfTest.tracePlaythrough(server);
                playthroughEnded = StorySelfTest.isPlaythroughEnded(server);
            });
            DevSelfTestClient.waitTicks(80);
            if (StorySelfTest.consumePlaythroughTraceChanged()) DevSelfTestClient.shot(String.format(java.util.Locale.ROOT, "play_%03d", playthroughShots++));
            return 1300;
        }
        if (stage >= 1201) {
            mc.setScreen(null);
            server.execute(() -> {
                if (!StorySelfTest.isPlaythroughEnded(server)) {
                    if (StorySelfTest.isPlaythroughWhiteRoad(server)) StorySelfTest.playthroughWhiteRoadStep(server);
                    else if (!StorySelfTest.playthroughAutoStep(server)) server.overworld().setDayTime(server.overworld().getDayTime() + 1000);
                }
                StorySelfTest.tracePlaythrough(server);
                playthroughEnded = StorySelfTest.isPlaythroughEnded(server);
            });
            DevSelfTestClient.waitTicks(80);
            if (StorySelfTest.consumePlaythroughTraceChanged()) DevSelfTestClient.shot(String.format(java.util.Locale.ROOT, "play_%03d", playthroughShots++));
            return 1300;
        }
        if (stage == 1000) {   // the armband's question, then only what a player would do (no scripted shortcuts)
            server.execute(() -> { StorySelfTest.ask(server); StorySelfTest.answer(server, "start_ask", "story"); });
            DevSelfTestClient.waitTicks(160);
            return 1300;
        }
        int next = step(stage, mc, server);
        if (next == 140 && stage >= 1100) {
            mc.setScreen(null);
            server.execute(() -> StorySelfTest.continuePlaythrough(server));
            DevSelfTestClient.waitTicks(100);
            return 1201; // first capture of chapter 5; the existing first step resets the story and is intentionally skipped
        }
        return next;
    }

    /** One step of chapters 3-4: a picture (taken first, if named), what the server does, and how long to wait after. */
    private record Step(String shot, java.util.function.Consumer<MinecraftServer> act, int ticks) {
    }

    private static Step s(String shot, java.util.function.Consumer<MinecraftServer> act, int ticks) {
        return new Step(shot, act, ticks);
    }

    private static final Step[] PART2 = {
            // chapter 3: three nights, the camp, the hero's days, the watcher
            s(null, sv -> StorySelfTest.time(sv, 6000), 30),
            s(null, sv -> StorySelfTest.time(sv, 15000), 60),
            s("story_ch3_night1", sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.time(sv, 6000), 30),
            s(null, sv -> StorySelfTest.time(sv, 15000), 60),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 60),
            s("story_ch3_shadows", sv -> StorySelfTest.strike(sv, "shadow"), 40),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.time(sv, 6000), 30),
            s(null, sv -> StorySelfTest.time(sv, 15000), 60),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.go(sv, "chase"), 60),
            s("story_ch3_mask", sv -> StorySelfTest.answerAny(sv, ""), 30),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 30),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 30),
            s(null, sv -> StorySelfTest.go(sv, "camp"), 100),
            s("story_ch3_camp", sv -> StorySelfTest.answerAny(sv, ""), 40),
            s(null, sv -> {
                StorySelfTest.crouch(sv, true);
                StorySelfTest.go(sv, "camp_tent");
            }, 60),
            s("story_ch3_overhear", sv -> StorySelfTest.answerAny(sv, ""), 30),
            s(null, sv -> StorySelfTest.strike(sv, "shguard"), 30),
            s(null, sv -> {
                StorySelfTest.crouch(sv, false);
                StorySelfTest.answerAny(sv, "");
            }, 30),
            s(null, sv -> StorySelfTest.go(sv, "home"), 100),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 40),
            s("story_ch3_hero", sv -> StorySelfTest.answerAny(sv, ""), 40),
            s("story_ch3_hana", sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.time(sv, 6000), 30),
            s(null, sv -> StorySelfTest.time(sv, 15000), 60),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 40),
            s("story_ch3_watcher", sv -> StorySelfTest.strike(sv, "watcher_f"), 40),
            s("story_ch3_kneel", sv -> StorySelfTest.answerAny(sv, "go"), 30),
            s(null, sv -> StorySelfTest.go(sv, "field"), 100),
            s("story_ch3_field", sv -> StorySelfTest.answerAny(sv, ""), 40),
            s("story_ch3_field_fight", sv -> StorySelfTest.strike(sv, "looter"), 60),
            s("story_ch3_kenji", sv -> StorySelfTest.answerAny(sv, ""), 40),
            s(null, sv -> StorySelfTest.time(sv, 15000), 60),
            s("story_ch3_shiro", sv -> StorySelfTest.answerAny(sv, ""), 40),
            s("story_ch3_shiro_fight", sv -> StorySelfTest.strike(sv, "shiro"), 60),
            s(null, sv -> StorySelfTest.go(sv, "camp_tent"), 100),
            s("story_ch3_return", sv -> StorySelfTest.answerAny(sv, ""), 50),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 40),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 40),
            // chapter 4: the cave's room, the mirror, Yankı
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.go(sv, "cave_room"), 80),
            s("story_ch4_room", sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.touch(sv, "cave_mirror"), 30),
            s("story_ch4_mirror", sv -> StorySelfTest.answerAny(sv, ""), 140),
            s("story_y1_morning", sv -> StorySelfTest.answerAny(sv, ""), 60),
            s("story_y1_spar", sv -> StorySelfTest.strike(sv, "akari"), 40),
            s("story_y1_sayo", sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.go(sv, "y_road"), 60),
            s("story_y2_night", sv -> StorySelfTest.answerAny(sv, ""), 30),
            s(null, sv -> StorySelfTest.touch(sv, "y_clue1"), 5),
            s(null, sv -> StorySelfTest.touch(sv, "y_clue2"), 5),
            s(null, sv -> StorySelfTest.touch(sv, "y_clue3"), 30),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.go(sv, "y_shore"), 60),
            s("story_y2_shore", sv -> StorySelfTest.answerAny(sv, "jump"), 30),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 60),
            s("story_y3_office", sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.touch(sv, "y_vial"), 30),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 60),
            s("story_y4_camp", sv -> StorySelfTest.answerAny(sv, ""), 30),
            s("story_y4_toru", sv -> StorySelfTest.answerAny(sv, "where"), 30),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.go(sv, "y_valley"), 60),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 50),
            s("story_y5_ambush", sv -> StorySelfTest.strike(sv, "hunter"), 30),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 50),
            s(null, sv -> StorySelfTest.strike(sv, "hunter"), 30),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 50),
            s(null, sv -> StorySelfTest.strike(sv, "hunter"), 40),
            s("story_y5_toru", sv -> StorySelfTest.answerAny(sv, ""), 40),
            s("story_y5_grave", sv -> StorySelfTest.answerAny(sv, "promise"), 60),
            s("story_y6_begin", sv -> StorySelfTest.answerAny(sv, ""), 30),
            s("story_y6_maproom", sv -> {
                for (int i = 1; i <= 5; i++) StorySelfTest.touch(sv, "y_hawk" + i);
            }, 40),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 40),
            s(null, sv -> StorySelfTest.touch(sv, "y_roll"), 30),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 40),
            s(null, sv -> StorySelfTest.touch(sv, "y_pier"), 30),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 25),
            s("story_y6_temple", sv -> { }, 300),
            s("story_y6_summit", sv -> StorySelfTest.answerAny(sv, ""), 60),
            s("story_y6_lab", sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.touch(sv, "y_wall"), 30),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 60),
            s("story_y6_child", sv -> StorySelfTest.answerAny(sv, "carry"), 100),
            s("story_ch4_return", sv -> StorySelfTest.answerAny(sv, ""), 60),
            s("story_ch4_crack", sv -> StorySelfTest.answerAny(sv, ""), 40),
            s("story_ch4_hana", sv -> StorySelfTest.answerAny(sv, "all"), 30),
            s("story_ch4_stay", sv -> StorySelfTest.answerAny(sv, ""), 20),
            s(null, sv -> StorySelfTest.answerAny(sv, ""), 20),
    };

    private static int part2(int stage, Minecraft mc, MinecraftServer server) {
        int i = stage - 1100;
        if (i >= PART2.length) {
            mc.setScreen(null);
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            return 140;
        }
        Step step = PART2[i];
        if (step.shot() != null) DevSelfTestClient.shot(step.shot());
        if ("story_y1_morning".equals(step.shot())) mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);   // the old face
        if ("story_y1_sayo".equals(step.shot())) mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        mc.setScreen(null);
        server.execute(() -> {
            if (!playthroughActive || !StorySelfTest.playthroughAutoStep(server)) step.act().accept(server);
        });
        DevSelfTestClient.waitTicks(step.ticks());
        return stage + 1;
    }

    /** Mode "summit": the five Kage at their table, seen from the player's seat, from above and from the side. */
    private static int summitStep(int stage, Minecraft mc, MinecraftServer server) {
        String[] shots = {"summit_seat", "summit_above", "summit_side"};
        double[][] eye = {{0, 0, 0}, {-3, 7, -9}, {6, 2, 10}};
        if (stage == 1000) {
            server.execute(() -> { StorySelfTest.time(server, 6000); StorySelfTest.ask(server); StorySelfTest.answer(server, "start_ask", "story"); });
            DevSelfTestClient.waitTicks(100);
            return 1001;
        }
        if (stage == 1001) {
            lens(mc, true);
            server.execute(() -> StorySelfTest.play(server, "summit_begin"));
            DevSelfTestClient.waitTicks(300);
            return 1002;
        }
        int i = (stage - 1002) / 2;
        if (i >= shots.length) {
            lens(mc, false);
            return 140;
        }
        if ((stage & 1) == 0) {
            if (i > 0) {
                mc.options.hideGui = true;
                mc.setScreen(null);
                server.execute(() -> StorySelfTest.lookAtSummit(server, eye[i]));
                DevSelfTestClient.waitTicks(40);
            }
        } else {
            DevSelfTestClient.shot(shots[i]);
            DevSelfTestClient.waitTicks(10);
        }
        return stage + 1;
    }

    // ---------------------------------------------------------------- chapters 5 and 6 (second line "story5")

    /** A step of chapters 5-6: clicks on the open story screen first (lines advanced), a picture, the server's act, a wait; keep the screen open if asked. */
    private record Step5(int clicks, String shot, java.util.function.Consumer<MinecraftServer> act, int ticks, boolean keep, net.minecraft.client.CameraType cam) {
    }

    private static final java.util.function.Consumer<MinecraftServer> PANEL = sv -> { };   // marker: the client asks for the panel the way U does

    private static Step5 panel() {
        return new Step5(0, null, PANEL, 40, false, null);
    }

    private static Step5 f(String shot, java.util.function.Consumer<MinecraftServer> act, int ticks) {
        return new Step5(0, shot, act, ticks, false, null);
    }

    private static Step5 clicks(int n, int ticks) {
        return new Step5(n, null, sv -> { }, ticks, true, null);
    }

    private static Step5 look(String shot, int ticks) {   // a picture with the screen kept as it is
        return new Step5(0, shot, sv -> { }, ticks, true, null);
    }

    private static Step5 cam(net.minecraft.client.CameraType type, java.util.function.Consumer<MinecraftServer> act, int ticks) {
        return new Step5(0, null, act, ticks, false, type);
    }

    private static final Step5[] PART5 = {
            // chapter 5: the night, the cave, the breakdown, Akari
            f(null, StorySelfTest::ch5, 100),
            look("story5_night", 10),
            f(null, sv -> { StorySelfTest.through(sv, ""); StorySelfTest.room(sv); }, 120),
            look("story5_begin", 10),
            f(null, sv -> { StorySelfTest.through(sv, ""); StorySelfTest.touch(sv, "cave_break1"); }, 40),
            look("story5_smash1", 10),
            f(null, sv -> { StorySelfTest.through(sv, ""); StorySelfTest.touch(sv, "cave_break2"); }, 40),
            look("story5_smash2", 10),
            f(null, sv -> { StorySelfTest.through(sv, ""); StorySelfTest.touch(sv, "cave_break3"); }, 40),
            look("story5_smash3", 10),
            f(null, sv -> StorySelfTest.through(sv, ""), 60),
            look("story5_voice", 10),
            clicks(10, 30),
            look("story5_akari1", 10),
            clicks(5, 30),
            look("story5_akari2", 10),
            clicks(8, 30),
            look("story5_akari_choice", 10),
            f(null, sv -> StorySelfTest.answerAny(sv, "no"), 40),
            look("story5_no", 10),
            f(null, sv -> { StorySelfTest.through(sv, ""); StorySelfTest.go(sv, "field_grave"); }, 140),
            look("story5_grave", 10),
            // the White Road: the panel, a task, a card, the summit, the Union
            f(null, sv -> StorySelfTest.through(sv, "white"), 40),
            panel(),
            look("story5_panel_white", 10),
            f(null, sv -> StorySelfTest.task(sv, "sand_well"), 40),
            look("story5_task_start", 10),
            f(null, sv -> { StorySelfTest.through(sv, ""); StorySelfTest.go(sv, "vil_sand_1"); }, 160),
            look("story5_task_meet", 10),
            f(null, sv -> { StorySelfTest.through(sv, ""); StorySelfTest.play(sv, "ut_sand_well_done"); }, 40),
            f(null, sv -> StorySelfTest.through(sv, ""), 30),
            look("story5_task_ask", 10),
            f(null, sv -> { StorySelfTest.through(sv, "o1"); StorySelfTest.card(sv, "border"); }, 40),
            look("story5_card", 10),
            f(null, sv -> { StorySelfTest.through(sv, "o1"); StorySelfTest.summit(sv); }, 160),
            look("story5_summit", 10),
            f(null, sv -> StorySelfTest.through(sv, ""), 120),
            f("story5_summit_fight", sv -> { StorySelfTest.strike(sv, "summit_foe"); }, 80),
            look("story5_summit_end", 10),
            f(null, sv -> StorySelfTest.through(sv, ""), 40),
            look("story5_white_end", 10),
            f(null, sv -> { StorySelfTest.through(sv, ""); StorySelfTest.union(sv); }, 20),
            panel(),
            look("story5_council", 10),
            f(null, sv -> StorySelfTest.civilians(sv, "leaf"), 600),
            f("story5_civilians", sv -> StorySelfTest.civilians(sv, "leaf"), 10),
            // the Red Road: a recruit, the war, one village
            f(null, StorySelfTest::red, 40),
            f(null, sv -> StorySelfTest.through(sv, "red"), 40),
            panel(),
            look("story5_panel_red", 10),
            f(null, sv -> StorySelfTest.recruit(sv, "kisame"), 40),
            look("story5_rec_start", 10),
            f(null, sv -> { StorySelfTest.through(sv, ""); StorySelfTest.toRecruit(sv); }, 160),
            look("story5_rec_meet", 10),
            f(null, sv -> StorySelfTest.through(sv, ""), 60),
            f("story5_rec_duel", sv -> StorySelfTest.duel(sv, "rec_kisame"), 80),
            look("story5_rec_ask", 10),
            f(null, sv -> StorySelfTest.through(sv, "r1"), 40),
            look("story5_rec_after", 10),
            f(null, sv -> {
                StorySelfTest.through(sv, "r1");
                StorySelfTest.joinMany(sv, "itachi", "deidara", "sasori", "kakuzu", "konan");
                StorySelfTest.declare(sv);
            }, 40),
            look("story5_war_declare", 10),
            f(null, sv -> StorySelfTest.through(sv, "yes"), 160),
            f(null, sv -> StorySelfTest.through(sv, ""), 80),
            cam(net.minecraft.client.CameraType.THIRD_PERSON_BACK, StorySelfTest::war, 20),
            f("story5_war_round1", sv -> { StorySelfTest.strike(sv, "war_foe"); StorySelfTest.war(sv); }, 80),
            f(null, sv -> { StorySelfTest.through(sv, ""); }, 80),
            f("story5_war_round2", sv -> { StorySelfTest.strike(sv, "war_foe"); StorySelfTest.war(sv); }, 80),
            f(null, sv -> { StorySelfTest.through(sv, ""); }, 80),
            f("story5_war_round3", sv -> { StorySelfTest.duel(sv, "war_cmd"); StorySelfTest.war(sv); }, 80),
            look("story5_war_won", 10),
            f(null, sv -> { StorySelfTest.through(sv, ""); StorySelfTest.war(sv); StorySelfTest.raid(sv, "leaf"); }, 40),
            look("story5_raid_start", 10),
            f(null, sv -> StorySelfTest.through(sv, ""), 300),
            f("story5_raid_fire", sv -> { StorySelfTest.fires(sv); StorySelfTest.war(sv); }, 200),
            f("story5_raid_fire2", sv -> { StorySelfTest.fires(sv); StorySelfTest.duel(sv, "raid_foe"); StorySelfTest.war(sv); }, 100),
            look("story5_raid_fall", 10),
            f(null, sv -> StorySelfTest.through(sv, ""), 100),
            f("story5_ruin", sv -> { StorySelfTest.fires(sv); StorySelfTest.war(sv); }, 10),
    };

    private static final Step5[] RUIN = {
            f(null, sv -> StorySelfTest.leafView(sv, false), 200),
            f("ruin_before_ground", sv -> StorySelfTest.leafView(sv, true), 200),
            f("ruin_before_air", sv -> { StorySelfTest.leafView(sv, false); StorySelfTest.ruinLeaf(sv); }, 300),
            f("ruin_after_ground", sv -> { StorySelfTest.ruinCount(sv); StorySelfTest.leafView(sv, true); }, 200),
            f("ruin_after_air", sv -> { StorySelfTest.ruinCount(sv); StorySelfTest.leafView(sv, false); }, 1200),
            f("ruin_minute_ground", sv -> { StorySelfTest.ruinCount(sv); StorySelfTest.leafView(sv, true); }, 100),
            f("ruin_minute_air", StorySelfTest::ruinCount, 20),
    };

    private static int ruinStep(int stage, Minecraft mc, MinecraftServer server) {
        int i = stage - 1000;
        if (i < 0 || i >= RUIN.length) return 140;
        Step5 step = RUIN[i];
        if (step.shot() != null) DevSelfTestClient.shot(StorySelfTest.ruinVillage.key() + "_" + step.shot());
        mc.setScreen(null);
        server.execute(() -> {
            if (!playthroughActive || !StorySelfTest.playthroughAutoStep(server)) step.act().accept(server);
        });
        DevSelfTestClient.waitTicks(step.ticks());
        return stage + 1;
    }

    private static int step5(int stage, Minecraft mc, MinecraftServer server) {
        int i = stage - 1000;
        if (i < 0 || i >= PART5.length) {
            mc.setScreen(null);
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            return 140;
        }
        Step5 step = PART5[i];
        if (step.clicks() > 0) DevSelfTestClient.click(step.clicks());
        if (step.shot() != null) DevSelfTestClient.shot(step.shot());
        if (step.cam() != null) mc.options.setCameraType(step.cam());
        if (!step.keep()) mc.setScreen(null);
        if (step.act() == PANEL) {
            if (playthroughActive) server.execute(() -> {
                if (StorySelfTest.isPlaythroughWhiteRoad(server)) StorySelfTest.playthroughWhiteRoadStep(server);
                else StoryPanelScreen.send("open");
            });
            else StoryPanelScreen.send("open");
            DevSelfTestClient.waitTicks(step.ticks());
            return stage + 1;
        }
        server.execute(() -> {
            if (playthroughActive && StorySelfTest.isPlaythroughWhiteRoad(server)) StorySelfTest.playthroughWhiteRoadStep(server);
            else if (!playthroughActive || !StorySelfTest.playthroughAutoStep(server)) step.act().accept(server);
        });
        DevSelfTestClient.waitTicks(step.ticks());
        return stage + 1;
    }
}
