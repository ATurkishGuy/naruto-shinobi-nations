package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.HerbMp;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.SageExtras;
import org.narutoshinobinations.mod.SageMp;

/** Self-test mode "sagemp" on the host client: waits for the second player, then SageMp's steps, seen from here. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SageMpClient {
    private static int waited;

    private SageMpClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("sagemp", SageMpClient::step);
    }

    private static void seen(Minecraft mc, MinecraftServer server, String name, int path, int stage) {
        int[] look = SageExtras.LOOKS.get(HerbMp.guestId(server));
        boolean ok = look != null && look[0] == path && look[1] == stage;
        DevSelfTest.say("check " + (ok ? "PASS" : "FAIL") + " " + name + ": " + (look == null ? "nothing synced" : java.util.Arrays.toString(look)));
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { server.execute(() -> HerbMp.openLan(server)); waited = 0; DevSelfTestClient.waitTicks(20); return 1001; }
            case 1001 -> {   // up to six minutes for the second client to join
                waited++;
                if (HerbMp.joined(server)) {
                    DevSelfTest.say("sagemp: the second player joined after " + waited + " s");
                    DevSelfTestClient.waitTicks(100);
                    return 1002;
                }
                DevSelfTestClient.waitTicks(20);
                if (waited > 360) {
                    DevSelfTest.say("sagemp: FAIL nobody joined");
                    return 140;
                }
                return 1001;
            }
            case 1002 -> { server.execute(() -> SageMp.setup(server)); DevSelfTestClient.waitTicks(80); return 1003; }
            case 1003 -> { server.execute(() -> SageMp.openMode(server)); DevSelfTestClient.waitTicks(40); return 1004; }
            case 1004 -> {
                seen(mc, server, "mp_host_sees_guest_sage_marks", 1, 2);
                DevSelfTestClient.shot("sagemp_guest_sage_marks");
                server.execute(() -> SageMp.away(server));
                DevSelfTestClient.waitTicks(80);
                return 1005;
            }
            case 1005 -> { server.execute(() -> SageMp.back(server)); DevSelfTestClient.waitTicks(80); return 1006; }
            case 1006 -> {
                seen(mc, server, "mp_marks_seen_again_after_coming_back", 1, 2);
                server.execute(() -> SageMp.curse(server));
                DevSelfTestClient.waitTicks(40);
                return 1007;
            }
            case 1007 -> {
                seen(mc, server, "mp_host_sees_guest_curse_mark", 9, 1);
                DevSelfTestClient.shot("sagemp_guest_curse_mark");
                server.execute(() -> SageMp.katsuyu(server));
                DevSelfTestClient.waitTicks(80);
                return 1008;
            }
            case 1008 -> { DevSelfTestClient.shot("sagemp_katsuyu_on_the_ally"); server.execute(() -> SageMp.katsuyuWork(server)); DevSelfTestClient.waitTicks(40); return 1009; }
            case 1009 -> { server.execute(() -> SageMp.palm(server)); DevSelfTestClient.waitTicks(60); return 1010; }
            case 1010 -> { server.execute(() -> SageMp.palmClosed(server)); DevSelfTestClient.waitTicks(60); return 1011; }
            case 1011 -> { server.execute(() -> SageMp.palmEnd(server)); DevSelfTestClient.waitTicks(20); return 140; }
            default -> { return 140; }
        }
    }
}
