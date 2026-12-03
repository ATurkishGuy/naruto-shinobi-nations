package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.AlchemyMutations;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.HerbMp;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Self-test mode "herbmp" on the first (host) client: waits for the second player, then HerbMp's steps, seen from here. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HerbMpClient {
    private static int waited;

    private HerbMpClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("herbmp", HerbMpClient::step);
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { server.execute(() -> HerbMp.openLan(server)); waited = 0; DevSelfTestClient.waitTicks(20); return 1001; }
            case 1001 -> {   // up to six minutes for the second client to join
                waited++;
                if (HerbMp.joined(server)) {
                    DevSelfTest.say("herbmp: the second player joined after " + waited + " s");
                    DevSelfTestClient.waitTicks(100);
                    return 1002;
                }
                DevSelfTestClient.waitTicks(20);
                if (waited > 360) {
                    DevSelfTest.say("herbmp: FAIL nobody joined");
                    return 140;
                }
                return 1001;
            }
            case 1002 -> { server.execute(() -> HerbMp.setup(server)); DevSelfTestClient.waitTicks(80); return 1003; }
            case 1003 -> {
                int[] seen = mc.level == null ? null : AlchemyMutations.CLIENT.get(HerbMp.guestId(server));
                DevSelfTest.say("check " + (seen != null && seen[0] == 3 ? "PASS" : "FAIL") + " mp_host_sees_guest_mutations: "
                        + (seen == null ? "nothing synced" : java.util.Arrays.toString(seen)));
                DevSelfTestClient.shot("herbmp_guest_mutated");
                server.execute(() -> HerbMp.robe(server));
                DevSelfTestClient.waitTicks(30);
                return 1004;
            }
            case 1004 -> { DevSelfTestClient.shot("herbmp_guest_robe"); server.execute(() -> HerbMp.salve(server)); DevSelfTestClient.waitTicks(20); return 1005; }
            case 1005 -> { server.execute(() -> HerbMp.urgent(server)); DevSelfTestClient.waitTicks(30); return 1006; }
            case 1006 -> { DevSelfTestClient.shot("herbmp_urgent_chat"); server.execute(() -> HerbMp.smoke(server)); DevSelfTestClient.waitTicks(20); return 1007; }
            case 1007 -> { DevSelfTestClient.shot("herbmp_smoke_hides_guest"); server.execute(() -> HerbMp.summary(server)); DevSelfTestClient.waitTicks(20); return 140; }
            default -> { return 140; }
        }
    }
}
