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
        DevSelfTestClient.ADDON_MODES.put("playthrough", StorySelfTestClient::playthroughStep);
        DevSelfTestClient.ADDON_MODES.put("story5", StorySelfTestClient::step5);
        DevSelfTestClient.ADDON_MODES.put("ruin", StorySelfTestClient::ruinStep);
        DevSelfTestClient.ADDON_MODES.put("romance", StorySelfTestClient::romanceStep);
        DevSelfTestClient.ADDON_MODES.put("rquests", StorySelfTestClient::questStep);
        DevSelfTestClient.ADDON_MODES.put("places", StorySelfTestClient::placesStep);
        DevSelfTestClient.ADDON_MODES.put("ruin_sand", (st, mc, sv) -> {
            StorySelfTest.ruinVillage = org.narutoshinobinations.mod.ShinobiVillage.SAND;
            return ruinStep(st, mc, sv);
        });
        DevSelfTestClient.ADDON_MODES.put("ruin_stone", (st, mc, sv) -> {
            StorySelfTest.ruinVillage = org.narutoshinobinations.mod.ShinobiVillage.STONE;
            return ruinStep(st, mc, sv);
        });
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
        case 1003 -> { DevSelfTestClient.shot("rom_journal"); mc.setScreen(null); StoryPanelScreen.send("track|rom_sakura"); DevSelfTestClient.waitTicks(80); return 1004; }
        case 1004 -> { DevSelfTestClient.shot("rom_way_her"); StoryJournalScreen.request(); DevSelfTestClient.waitTicks(40); return 1005; }
        case 1005 -> { DevSelfTestClient.shot("rom_journal_her"); mc.setScreen(null); server.execute(() -> StorySelfTest.talkSakura(server)); DevSelfTestClient.waitTicks(80); return 1006; }
        case 1006 -> { DevSelfTestClient.click(4); DevSelfTestClient.waitTicks(40); return 1007; }
        case 1007 -> { DevSelfTestClient.shot("rom_after"); server.execute(() -> StorySelfTest.answer(server, "rom_sakura_after", "stay")); DevSelfTestClient.waitTicks(60); return 1008; }
        case 1008 -> { DevSelfTestClient.shot("rom_after_stay"); mc.setScreen(null); DevSelfTestClient.waitTicks(20); return 140; }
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

    private static int playthroughShots;
    private static int playthroughTraceTick;
    private static volatile boolean playthroughEnded;
    private static boolean playthroughActive;

    /** The full continuous story run: the existing chapters 0-4 sequence, then chapters 5-6 on the same character. */
    private static int playthroughStep(int stage, Minecraft mc, MinecraftServer server) {
        playthroughActive = true;
        if (stage == 1000) server.execute(() -> StorySelfTest.preparePlaythrough(server));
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
