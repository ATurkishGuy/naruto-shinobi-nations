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
import org.narutoshinobinations.mod.KarmaCheck;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.OtsutsukiLineage;

/** Self-test mode "karma": the seal, every line's marks and horn from front and back, one's own arm, the drinking palm, the awakening. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class KarmaSelfTestClient {
    private static int line;

    private KarmaSelfTestClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("karma", KarmaSelfTestClient::step);
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        Consumer<Runnable> on = r -> server.execute(() -> {
            try {
                r.run();
            } catch (Throwable t) {
                DevSelfTest.say("BROKEN " + t + " at " + t.getStackTrace()[0]);
            }
        });
        int wait = 12, next = stage + 1;
        switch (stage) {
            case 1000 -> { mc.player.getInventory().selected = 8; mc.options.fov().set(70); mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); on.accept(() -> KarmaCheck.born(server)); wait = 60; }
            case 1001 -> { DevSelfTestClient.shot("k_seal_hand"); on.accept(() -> KarmaCheck.seal(server)); }
            case 1002 -> { DevSelfTestClient.shot("k_open_hand"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }
            case 1003 -> { DevSelfTestClient.shot("k_arm"); on.accept(() -> KarmaCheck.wear(server, OtsutsukiLineage.MOMOSHIKI, 30)); }
            case 1004 -> { DevSelfTestClient.shot("k_chest"); mc.options.fov().set(40); }
            case 1005 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); OtsutsukiLineage l = OtsutsukiLineage.values()[line]; on.accept(() -> KarmaCheck.wear(server, l, 60)); }
            case 1006 -> { DevSelfTestClient.shot("k_" + OtsutsukiLineage.values()[line].key() + "_front"); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); wait = 6; }
            case 1007 -> { DevSelfTestClient.shot("k_" + OtsutsukiLineage.values()[line].key() + "_back"); if (++line < OtsutsukiLineage.values().length) next = 1005; wait = 4; }
            case 1008 -> { mc.options.fov().set(70); mc.options.setCameraType(CameraType.FIRST_PERSON); on.accept(() -> KarmaCheck.fireball(server)); wait = 30; }
            case 1009 -> { DevSelfTestClient.shot("k_drank"); on.accept(() -> KarmaCheck.drank(server)); wait = 45; }
            case 1010 -> { DevSelfTestClient.shot("k_awake"); on.accept(() -> KarmaCheck.awake(server)); wait = 210; }
            case 1011 -> { DevSelfTestClient.shot("k_slept"); on.accept(() -> KarmaCheck.slept(server)); }
            default -> { return 140; }
        }
        DevSelfTestClient.waitTicks(wait);
        return next;
    }
}
