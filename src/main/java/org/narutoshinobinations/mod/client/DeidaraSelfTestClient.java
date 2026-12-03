package org.narutoshinobinations.mod.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DeidaraSelfTest;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Self-test mode "deidara" (second line of run/nsn_selftest.txt): the steps of DeidaraSelfTest, with pictures. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DeidaraSelfTestClient {
    private static int round;
    private static Vec3 crater;

    private DeidaraSelfTestClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("deidara", DeidaraSelfTestClient::step);
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { server.execute(() -> DeidaraSelfTest.setup(server)); DevSelfTestClient.waitTicks(120); return 1001; }
            case 1001 -> { server.execute(() -> DeidaraSelfTest.ride(server)); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); DevSelfTestClient.waitTicks(40); return 1002; }
            case 1002 -> { DevSelfTestClient.shot("deidara_ride"); server.execute(() -> DeidaraSelfTest.seven(server)); DevSelfTestClient.waitTicks(30); return 1003; }
            case 1003 -> { DevSelfTestClient.shot("deidara_seven"); server.execute(() -> DeidaraSelfTest.flight(server)); round = 0; DevSelfTestClient.waitTicks(10); return 1004; }
            case 1004 -> {   // ten seconds of flight with him standing on its back: the client every tick for 3 s, the server every second
                final int r = round / 20;
                if (round % 20 == 0) server.execute(() -> DeidaraSelfTest.report(server, "flight " + r + " s"));
                if (mc.player != null && mc.player.getVehicle() == null && (round < 60 || round % 20 == 0)) {
                    var near = mc.level.getEntitiesOfClass(org.narutoshinobinations.mod.ClayMountEntity.class, mc.player.getBoundingBox().inflate(20));
                    if (!near.isEmpty()) {
                        var d = near.get(0);
                        org.narutoshinobinations.mod.DevSelfTest.say("deidara: client tick " + round + ": above back "
                                + String.format("%.2f", mc.player.getY() - d.getBoundingBox().maxY) + ", off middle "
                                + String.format("%.2f %.2f", mc.player.getX() - d.getX(), mc.player.getZ() - d.getZ()) + ", dragon moved "
                                + String.format("%.2f %.2f %.2f", d.getX() - d.xo, d.getY() - d.yo, d.getZ() - d.zo) + ", player moved "
                                + String.format("%.2f %.2f %.2f", mc.player.getX() - mc.player.xo, mc.player.getY() - mc.player.yo, mc.player.getZ() - mc.player.zo)
                                + ", on ground " + mc.player.onGround());
                    }
                }
                if (round == 60) DevSelfTestClient.shot("deidara_stand_a");
                if (round == 180) DevSelfTestClient.shot("deidara_stand_b");
                round++;
                return round > 200 ? 1005 : 1004;
            }
            case 1005 -> { server.execute(() -> DeidaraSelfTest.rain(server)); DevSelfTestClient.waitTicks(40); return 1006; }
            case 1006 -> { server.execute(() -> DeidaraSelfTest.dropBombs(server)); DevSelfTestClient.waitTicks(8); return 1007; }
            case 1007 -> { DevSelfTestClient.shot("deidara_rain"); server.execute(() -> DeidaraSelfTest.bombs(server)); DevSelfTestClient.waitTicks(60); return 1008; }
            case 1008 -> { server.execute(() -> crater = DeidaraSelfTest.katsu(server)); DevSelfTestClient.waitTicks(30); return 1009; }
            case 1009 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> DeidaraSelfTest.view(server, crater.subtract(0, 7, 0), 26, 24));
                DevSelfTestClient.waitTicks(60);
                return 1010;
            }
            case 1010 -> { DevSelfTestClient.shot("deidara_katsu_crater"); server.execute(() -> DeidaraSelfTest.c4(server)); DevSelfTestClient.waitTicks(8); return 1011; }
            case 1011 -> { DevSelfTestClient.shot("deidara_c4_start"); DevSelfTestClient.waitTicks(26); return 1012; }
            case 1012 -> { DevSelfTestClient.shot("deidara_c4_swell"); DevSelfTestClient.waitTicks(50); return 1013; }
            case 1013 -> {
                server.execute(() -> {
                    DeidaraSelfTest.after(server, "C4", 0, 40);
                    DeidaraSelfTest.view(server, DeidaraSelfTest.c4Spot(), 26, 26);
                });
                DevSelfTestClient.waitTicks(40);
                return 1014;
            }
            case 1014 -> { DevSelfTestClient.shot("deidara_c4_crater"); server.execute(() -> DeidaraSelfTest.c3(server)); DevSelfTestClient.waitTicks(80); return 1015; }
            case 1015 -> { DevSelfTestClient.shot("deidara_c3_crater"); server.execute(() -> DeidaraSelfTest.after(server, "C3", 60, 0)); DevSelfTestClient.waitTicks(10); return 140; }
            default -> { return 140; }
        }
    }
}
