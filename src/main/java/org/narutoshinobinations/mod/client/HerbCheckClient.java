package org.narutoshinobinations.mod.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.HerbCheck;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Self-test mode "herbcheck": the steps of HerbCheck in order, with pictures where there is something to see. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HerbCheckClient {
    private static int polls;

    private HerbCheckClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("herbcheck", HerbCheckClient::step);
        DevSelfTestClient.ADDON_MODES.put("serum", HerbCheckClient::serumStep);
        DevSelfTestClient.ADDON_MODES.put("sage", HerbCheckClient::sageStep);
        DevSelfTestClient.ADDON_MODES.put("realm", HerbCheckClient::realmStep);
        DevSelfTestClient.ADDON_MODES.put("toad", HerbCheckClient::toadStep);
        DevSelfTestClient.ADDON_MODES.put("snake", HerbCheckClient::snakeStep);
        DevSelfTestClient.ADDON_MODES.put("slug", HerbCheckClient::slugStep);
        DevSelfTestClient.ADDON_MODES.put("s6", HerbCheckClient::s6Step);
        DevSelfTestClient.ADDON_MODES.put("s7", HerbCheckClient::s7Step);
    }

    /** Mode "s7" (third line "fresh"): the Senjutsu leftovers and the untried parts, in the game. Pictures lag one step. */
    private static int s7Step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.shoulders(server), 160, 1001); }
            case 1001 -> {
                StringBuilder seats = new StringBuilder();
                boolean ok = mc.player != null && mc.player.getPassengers().size() == 2;
                if (mc.player != null) for (var e : mc.player.getPassengers()) {
                    double dy = e.getY() - mc.player.getY(), side = Math.hypot(e.getX() - mc.player.getX(), e.getZ() - mc.player.getZ());
                    ok &= dy > 1.2 && dy < 1.6 && side > 0.45 && side < 0.6;
                    seats.append(String.format(java.util.Locale.ROOT, " %s dy %.2f side %.2f", e.getType().toShortString(), dy, side));
                }
                org.narutoshinobinations.mod.DevSelfTest.say("check " + (ok ? "PASS" : "FAIL") + " s7_client_shoulder_seats:" + seats);
                DevSelfTestClient.shot("s7_shoulders_front"); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.shouldersSeat(server), 30, 1002); }
            case 1002 -> { DevSelfTestClient.shot("s7_shoulders_back"); mc.options.setCameraType(CameraType.FIRST_PERSON); DevSelfTestClient.waitTicks(20); return 1003; }
            case 1003 -> { DevSelfTestClient.shot("s7_shoulders_first_person"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.sixPaths(server), 40, 1004); }
            case 1004 -> { DevSelfTestClient.shot("s7_six_paths_face"); mc.options.setCameraType(CameraType.FIRST_PERSON); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.ogama(server), 120, 1005); }
            case 1005 -> { return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.ogamaCheck(server), 60, 1006); }
            case 1006 -> { DevSelfTestClient.shot("s7_ogama"); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.buntaStart(server), 80, 1007); }
            case 1007 -> { DevSelfTestClient.shot("s7_gamabunta"); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.buntaHits(server), 20, 1008); }
            case 1008 -> { return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.aoda(server), 60, 1009); }
            case 1009 -> { DevSelfTestClient.shot("s7_aoda"); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.ryuchi(server), 160, 1010); }
            case 1010 -> {
                var music = mc.getSituationalMusic();
                String id = music == null ? "none" : music.getEvent().unwrapKey().map(k -> k.location().toString()).orElse("?");
                org.narutoshinobinations.mod.DevSelfTest.say("check " + (id.endsWith("music.sage_snake") ? "PASS" : "FAIL") + " s7_ryuchi_biome_music: " + id);
                DevSelfTestClient.shot("s7_ryuchi_guards");
                return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.ryuchiBite(server), 100, 1011);
            }
            case 1011 -> { return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.ryuchiCalm(server), 80, 1012); }
            case 1012 -> { DevSelfTestClient.shot("s7_lab"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.lab(server), 60, 1013); }
            case 1013 -> { mc.setScreen(null); DevSelfTestClient.shot("s7_curse_level1"); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.curse2(server), 40, 1014); }
            case 1014 -> { mc.setScreen(null); DevSelfTestClient.shot("s7_curse_level2"); mc.options.setCameraType(CameraType.FIRST_PERSON); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.curseEndAndRefusal(server), 20, 1015); }
            case 1015 -> { return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.spar(server), 100, 1016); }
            case 1016 -> { mc.setScreen(null); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); DevSelfTestClient.shot("s7_spar"); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.sparHits(server), 40, 1017); }
            case 1017 -> { mc.options.setCameraType(CameraType.FIRST_PERSON); return run(server, () -> org.narutoshinobinations.mod.SageLeftoversCheck.pill(server), 20, 140); }
            default -> { return 140; }
        }
    }

    /** Mode "s6" (third line "fresh"): the sage marks seen from the front, the shoulder sages, a shadow clone gathering. */
    private static int s6Step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { return run(server, () -> org.narutoshinobinations.mod.SageExtrasCheck.setup(server), 160, 1001); }
            case 1001 -> {
                boolean seen = mc.player != null && org.narutoshinobinations.mod.SageExtras.LOOKS.containsKey(mc.player.getUUID());
                org.narutoshinobinations.mod.DevSelfTest.say("check " + (seen ? "PASS" : "FAIL") + " s6_marks_known_to_client: "
                        + (seen ? java.util.Arrays.toString(org.narutoshinobinations.mod.SageExtras.LOOKS.get(mc.player.getUUID())) : "none"));
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                DevSelfTestClient.waitTicks(20);
                return 1002;
            }
            case 1002 -> { DevSelfTestClient.shot("s6_face_marks"); return run(server, () -> org.narutoshinobinations.mod.SageExtrasCheck.shoulders(server), 40, 1003); }
            case 1003 -> { DevSelfTestClient.shot("s6_shoulder_sages"); return run(server, () -> org.narutoshinobinations.mod.SageExtrasCheck.shouldersGather(server), 100, 1004); }
            case 1004 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                return run(server, () -> org.narutoshinobinations.mod.SageExtrasCheck.dispel(server), 20, 140);
            }
            default -> { return 140; }
        }
    }

    /** Mode "slug" (third line "fresh"): Tsunade's invitation to Katsuyu's Thousand Pieces. Pictures lag one step. */
    private static int slugStep(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { return run(server, () -> org.narutoshinobinations.mod.SlugPathCheck.meetTsunade(server), 60, 1001); }
            case 1001 -> { DevSelfTestClient.shot("slug_tsunade"); return run(server, () -> org.narutoshinobinations.mod.SlugPathCheck.accept(server), 260, 1002); }
            case 1002 -> {
                DevSelfTestClient.shot("slug_katsuyu");
                if (mc.screen != null) mc.setScreen(null);
                return run(server, () -> org.narutoshinobinations.mod.SlugPathCheck.heal(server), 40, 1003);
            }
            case 1003 -> {
                if (mc.screen != null) mc.setScreen(null);
                return run(server, () -> org.narutoshinobinations.mod.SlugPathCheck.split(server), 40, 1004);
            }
            case 1004 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); DevSelfTestClient.waitTicks(20); return 1005; }
            case 1005 -> {
                DevSelfTestClient.shot("slug_katsuyu_on_shoulder");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                return run(server, () -> org.narutoshinobinations.mod.SlugPathCheck.blow(server), 20, 1006);
            }
            case 1006 -> { DevSelfTestClient.shot("slug_panel"); DevSelfTestClient.waitTicks(10); return 140; }
            default -> { return 140; }
        }
    }

    /** Mode "snake" (third line "fresh"): Orochimaru's offer to the end of the Snake Path. Pictures lag one step. */
    private static int snakeStep(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { return run(server, () -> org.narutoshinobinations.mod.SnakePathCheck.meetOrochimaru(server), 60, 1001); }
            case 1001 -> { DevSelfTestClient.shot("snake_orochimaru"); return run(server, () -> org.narutoshinobinations.mod.SnakePathCheck.accept(server), 260, 1002); }
            case 1002 -> {
                DevSelfTestClient.shot("snake_white_snake");
                if (mc.screen != null) mc.setScreen(null);
                return run(server, () -> org.narutoshinobinations.mod.SnakePathCheck.blind(server), 40, 1003);
            }
            case 1003, 1005, 1007, 1009, 1011 -> { return run(server, () -> org.narutoshinobinations.mod.SnakePathCheck.strike(server), 6, stage + 1); }
            case 1004, 1006, 1008, 1010, 1012 -> {
                if (stage == 1004) DevSelfTestClient.shot("snake_blind_flash");
                return run(server, () -> org.narutoshinobinations.mod.SnakePathCheck.face(server), 40, stage + 1);
            }
            case 1013 -> { return run(server, () -> org.narutoshinobinations.mod.SnakePathCheck.approved(server), 10, 1014); }
            case 1014 -> {
                if (mc.screen != null) mc.setScreen(null);
                return run(server, () -> org.narutoshinobinations.mod.SnakePathCheck.hold(server), 3, 1015);
            }
            case 1015 -> { return run(server, () -> org.narutoshinobinations.mod.SnakePathCheck.hold(server), 3, 1016); }
            case 1016 -> { DevSelfTestClient.shot("snake_earth_rip_held"); return run(server, () -> org.narutoshinobinations.mod.SnakePathCheck.fling(server), 25, 1017); }
            case 1017 -> { DevSelfTestClient.shot("snake_earth_rip_flung"); return run(server, () -> org.narutoshinobinations.mod.SnakePathCheck.price(server), 40, 1018); }
            case 1018 -> { DevSelfTestClient.shot("snake_price"); if (mc.screen != null) mc.setScreen(null); DevSelfTestClient.waitTicks(10); return 140; }
            default -> { return 140; }
        }
    }

    /** Mode "toad" (third line "fresh"): the Toad Path from Jiraiya to Gamakichi. Pictures lag one step. */
    private static int toadStep(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { return run(server, () -> org.narutoshinobinations.mod.ToadPathCheck.meetJiraiya(server), 60, 1001); }
            case 1001 -> { DevSelfTestClient.shot("toad_jiraiya"); return run(server, () -> org.narutoshinobinations.mod.ToadPathCheck.accept(server), 60, 1002); }
            case 1002 -> {
                DevSelfTestClient.shot("toad_fukasaku_comes");
                if (mc.screen != null) mc.setScreen(null);
                return run(server, () -> org.narutoshinobinations.mod.ToadPathCheck.toMyoboku(server), 220, 1003);
            }
            case 1003 -> {
                DevSelfTestClient.shot("toad_gathering_in_oil");
                if (mc.screen != null) mc.setScreen(null);
                return run(server, () -> org.narutoshinobinations.mod.ToadPathCheck.felt(server), 20, 1004);
            }
            case 1004, 1005, 1006 -> { return run(server, () -> org.narutoshinobinations.mod.ToadPathCheck.touch(server), 15, stage + 1); }
            case 1007 -> { return run(server, () -> org.narutoshinobinations.mod.ToadPathCheck.approved(server), 60, 1008); }
            case 1008 -> {
                if (mc.screen != null) mc.setScreen(null);
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                DevSelfTestClient.waitTicks(20);
                return 1009;
            }
            case 1009 -> {
                DevSelfTestClient.shot("toad_sage_and_gamakichi");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                return run(server, () -> org.narutoshinobinations.mod.ToadPathCheck.feed(server), 20, 140);
            }
            default -> { return 140; }
        }
    }

    /** Mode "realm": the Sage Realm's three lands and their shrines, a picture of each, then home through the Return Seal. */
    private static int realmStep(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { return run(server, () -> org.narutoshinobinations.mod.SageRealmCheck.enter(server, "toad"), 300, 1001); }
            case 1001 -> { DevSelfTestClient.shot("realm_toad"); return run(server, () -> org.narutoshinobinations.mod.SageRealmCheck.look(server, 1), 60, 1002); }
            case 1002 -> { DevSelfTestClient.shot("realm_toad_view"); return run(server, () -> org.narutoshinobinations.mod.SageRealmCheck.enter(server, "snake"), 300, 1003); }
            case 1003 -> { DevSelfTestClient.shot("realm_snake"); return run(server, () -> org.narutoshinobinations.mod.SageRealmCheck.look(server, 1), 60, 1004); }
            case 1004 -> { DevSelfTestClient.shot("realm_snake_view"); return run(server, () -> org.narutoshinobinations.mod.SageRealmCheck.enter(server, "slug"), 300, 1005); }
            case 1005 -> { DevSelfTestClient.shot("realm_slug"); return run(server, () -> org.narutoshinobinations.mod.SageRealmCheck.look(server, 1), 60, 1006); }
            case 1006 -> { DevSelfTestClient.shot("realm_slug_view"); return run(server, () -> org.narutoshinobinations.mod.SageRealmCheck.seal(server), 60, 1007); }
            case 1007 -> { return run(server, () -> org.narutoshinobinations.mod.SageRealmCheck.home(server), 20, 140); }
            default -> { return 140; }
        }
    }

    /** Mode "sage": Senjutsu S1. Pictures lag one step, so each is taken a step after its action. */
    private static int sageStep(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { return run(server, () -> org.narutoshinobinations.mod.SageCheck.setup(server), 100, 1001); }
            case 1001 -> { DevSelfTestClient.shot("sage_gathering_bar"); return run(server, () -> org.narutoshinobinations.mod.SageCheck.gathered(server), 10, 1002); }
            case 1002 -> { return run(server, () -> org.narutoshinobinations.mod.SageCheck.open(server), 50, 1003); }
            case 1003 -> { DevSelfTestClient.shot("sage_open_senses_behind_wall"); return run(server, () -> org.narutoshinobinations.mod.SageCheck.sensor(server), 4, 1006); }
            case 1006 -> { DevSelfTestClient.shot("sage_sensor_flash"); return run(server, () -> org.narutoshinobinations.mod.SageCheck.orochimaru(server), 200, 1004); }
            case 1004 -> { DevSelfTestClient.shot("sage_orochimaru_beside_student"); return run(server, () -> org.narutoshinobinations.mod.SageCheck.orochimaruSpared(server), 200, 1005); }
            case 1005 -> { return run(server, () -> org.narutoshinobinations.mod.SageCheck.orochimaruAttacks(server), 20, 140); }
            default -> { return 140; }
        }
    }

    /** Mode "serum" (third line "fresh" for a new character): Sharingan, Wood Release and Rinnegan serums, and their eyes. */
    private static int serumStep(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { return run(server, () -> HerbCheck.serumFresh(server), 40, 1001); }
            case 1001 -> { return run(server, () -> HerbCheck.serumSharingan(server), 30, 1002); }
            case 1002 -> { if (mc.screen != null) mc.setScreen(null); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); DevSelfTestClient.waitTicks(20); return 1003; }
            case 1003 -> { DevSelfTestClient.shot("serum_sharingan_eye"); return run(server, () -> HerbCheck.serumMokuton(server), 30, 1004); }
            case 1004 -> { return run(server, () -> HerbCheck.serumRinnegan(server), 40, 1005); }
            case 1005 -> { DevSelfTestClient.shot("serum_rinnegan_eye"); mc.options.setCameraType(CameraType.FIRST_PERSON); return run(server, HerbCheck::serumSummary, 20, 140); }
            default -> { return 140; }
        }
    }

    private static int run(MinecraftServer server, Runnable action, int wait, int next) {
        server.execute(action);
        DevSelfTestClient.waitTicks(wait);
        return next;
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { return run(server, () -> HerbCheck.setup(server), 80, 1001); }
            case 1001 -> { return run(server, () -> HerbCheck.pills(server), 40, 1002); }
            case 1002 -> { return run(server, () -> HerbCheck.crash(server), 10, 1003); }
            case 1003 -> { return run(server, () -> HerbCheck.blocks(server), 30, 1004); }
            case 1004 -> { DevSelfTestClient.shot("herbcheck_tables_cabinet_rack"); return run(server, () -> HerbCheck.thawed(server), 5, 1005); }
            case 1005 -> { return run(server, () -> HerbCheck.throwPills(server), 4, 1006); }
            case 1006 -> { return run(server, () -> HerbCheck.throwSuppressor(server), 36, 1007); }
            case 1007 -> { DevSelfTestClient.shot("herbcheck_thrown_smoke"); return run(server, () -> HerbCheck.thrownLanded(server), 10, 1008); }
            case 1008 -> { return run(server, () -> HerbCheck.gardenStart(server), 100, 1009); }
            case 1009 -> { return run(server, () -> HerbCheck.gardenEnd(server), 10, 1010); }
            case 1010 -> { return run(server, () -> HerbCheck.enemies(server), 20, 1011); }
            case 1011 -> { DevSelfTestClient.shot("herbcheck_enemy_drops"); return run(server, () -> HerbCheck.urgentStart(server), 30, 1012); }
            case 1012 -> { return run(server, () -> HerbCheck.urgentEnd(server), 5, 1013); }
            case 1013 -> { return run(server, () -> HerbCheck.war(server), 10, 1014); }
            case 1014 -> { return run(server, () -> HerbCheck.lifeTree(server), 10, 1015); }
            case 1015 -> { return run(server, () -> HerbCheck.mutationsStart(server), 45, 1016); }
            case 1016 -> { return run(server, () -> HerbCheck.mutationsCheck(server), 20, 1017); }
            case 1017 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); DevSelfTestClient.waitTicks(20); return 1018; }
            case 1018 -> { DevSelfTestClient.shot("herbcheck_mutations_skin"); mc.options.setCameraType(CameraType.FIRST_PERSON); return run(server, () -> HerbCheck.mutationsEnd(server), 10, 1019); }
            case 1019 -> { return run(server, () -> HerbCheck.serum(server), 10, 1020); }
            case 1020 -> { return run(server, () -> HerbCheck.flowTable(server), 30, 1021); }
            case 1021 -> {   // a player's three strokes on the wheel
                if (mc.screen instanceof AlchemyScreen screen) screen.selfTestPress();
                polls = 0;
                DevSelfTestClient.waitTicks(1);
                return 1022;
            }
            case 1022 -> {
                polls++;
                if (polls == 6) DevSelfTestClient.shot("herbcheck_stirring");
                boolean done = !(mc.screen instanceof AlchemyScreen screen) || screen.selfTestAutoStrike();
                DevSelfTestClient.waitTicks(done ? 20 : 0);
                return done || polls > 400 ? 1023 : 1022;
            }
            case 1023 -> { DevSelfTestClient.shot("herbcheck_stirring_done"); return run(server, () -> HerbCheck.flowResult(server), 10, 1024); }
            case 1024 -> { server.execute(HerbCheck::summary); DevSelfTestClient.waitTicks(10); return 140; }
            default -> { return 140; }
        }
    }
}
