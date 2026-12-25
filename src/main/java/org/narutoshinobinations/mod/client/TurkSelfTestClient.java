package org.narutoshinobinations.mod.client;

import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.JutsuType;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.TurkCheck;

/** Self-test mode "turk": the arrow, the crescent, the bead, Tulpar on the ground and in the air, Ergenekon, the nine standards, Asena. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TurkSelfTestClient {
    private TurkSelfTestClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("turk", TurkSelfTestClient::step);
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        Consumer<Runnable> on = r -> server.execute(() -> {
            try {
                r.run();
            } catch (Throwable t) {
                DevSelfTest.say("BROKEN " + t + " at " + t.getStackTrace()[0]);
            }
        });
        int wait = 12;
        switch (stage) {
            case 1000 -> { mc.player.getInventory().selected = 8; mc.options.fov().set(70); mc.options.hideGui = false; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); on.accept(() -> TurkCheck.born(server)); wait = 80; }
            case 1001 -> { on.accept(() -> TurkCheck.foe(server, 16)); wait = 20; }
            case 1002 -> { on.accept(() -> TurkCheck.cast(server, JutsuType.TURK_STEPPE_WIND_FANG)); wait = 2; }
            case 1003 -> { DevSelfTestClient.shot("t_arrow"); wait = 15; }
            case 1004 -> { on.accept(() -> { TurkCheck.struck(server, "arrow"); TurkCheck.cast(server, JutsuType.TURK_SPIRIT_WOLVES_HUNTING_PACK); }); wait = 9; }
            case 1005 -> { DevSelfTestClient.shot("t_crescent_run"); wait = 14; }
            case 1006 -> { DevSelfTestClient.shot("t_crescent_close"); wait = 80; }
            case 1007 -> { on.accept(() -> { TurkCheck.count(server, "turk_kurt", 0); TurkCheck.cast(server, JutsuType.TURK_NAZAR_SEAL); }); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); wait = 15; }
            case 1008 -> { DevSelfTestClient.shot("t_bead"); on.accept(() -> TurkCheck.blow(server)); wait = 5; }
            case 1009 -> { DevSelfTestClient.shot("t_bead_cracked"); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); on.accept(() -> TurkCheck.cast(server, JutsuType.TURK_TULPAR_STEP)); wait = 25; }
            case 1010 -> { DevSelfTestClient.shot("t_tulpar_idle"); on.accept(() -> TurkCheck.riding(server, "idle")); mc.options.keyUp.setDown(true); wait = 8; }
            case 1011 -> { DevSelfTestClient.shot("t_tulpar_run"); on.accept(() -> { TurkCheck.riding(server, "run"); TurkCheck.look(server, -35); }); wait = 14; }
            case 1012 -> { DevSelfTestClient.shot("t_tulpar_fly"); on.accept(() -> TurkCheck.riding(server, "fly")); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); wait = 8; }
            case 1013 -> { DevSelfTestClient.shot("t_tulpar_front"); mc.options.keyUp.setDown(false); mc.options.setCameraType(CameraType.FIRST_PERSON); wait = 6; }
            case 1014 -> { DevSelfTestClient.shot("t_tulpar_eyes"); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); on.accept(() -> TurkCheck.home(server)); wait = 80; }
            case 1015 -> { on.accept(() -> { TurkCheck.born(server); TurkCheck.foe(server, 4); }); wait = 40; }
            case 1016 -> { on.accept(() -> TurkCheck.cast(server, JutsuType.TURK_ERGENEKON_IRONBREAKING_CHARGE)); wait = 40; }
            case 1017 -> { DevSelfTestClient.shot("t_mountain"); on.accept(() -> TurkCheck.count(server, "turk_demir_dag", 1)); mc.options.setCameraType(CameraType.FIRST_PERSON); wait = 4; }
            case 1018 -> { DevSelfTestClient.shot("t_mountain_inside"); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); on.accept(() -> TurkCheck.cast(server, JutsuType.TURK_ERGENEKON_IRONBREAKING_CHARGE)); wait = 18; }
            case 1019 -> { DevSelfTestClient.shot("t_melting"); wait = 24; }
            case 1020 -> { DevSelfTestClient.shot("t_burst"); wait = 8; }
            case 1021 -> { DevSelfTestClient.shot("t_wolf_out"); on.accept(() -> TurkCheck.struck(server, "ergenekon")); wait = 80; }
            case 1022 -> { on.accept(() -> TurkCheck.cast(server, JutsuType.TURK_HEAVEN_THUNDER_STANDARD)); wait = 15; }
            case 1023 -> { DevSelfTestClient.shot("t_tug_one"); on.accept(() -> TurkCheck.slay(server)); wait = 40; }
            case 1024 -> { DevSelfTestClient.shot("t_tug_nine"); on.accept(() -> { TurkCheck.home(server); TurkCheck.cast(server, JutsuType.TURK_ASENA_CELESTIAL_WOLF); }); wait = 50; }
            case 1025 -> { DevSelfTestClient.shot("t_asena"); on.accept(() -> TurkCheck.asena(server)); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); wait = 5; }
            case 1026 -> { DevSelfTestClient.shot("t_asena_bite"); wait = 20; }
            default -> { return 140; }
        }
        DevSelfTestClient.waitTicks(wait);
        return stage + 1;
    }
}
