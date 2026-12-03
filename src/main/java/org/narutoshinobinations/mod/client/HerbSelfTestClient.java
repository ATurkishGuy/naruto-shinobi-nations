package org.narutoshinobinations.mod.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.HerbSelfTest;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Self-test mode "herbs" (second line of run/nsn_selftest.txt): the Herb Way's table, discovery card, notebook, flash. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HerbSelfTestClient {
    private HerbSelfTestClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("herbs", HerbSelfTestClient::step);
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { server.execute(() -> HerbSelfTest.setup(server)); DevSelfTestClient.waitTicks(60); return 1001; }
            case 1001 -> { server.execute(() -> HerbSelfTest.table(server, Items.BREAD, Items.WHEAT)); DevSelfTestClient.waitTicks(30); return 1002; }
            case 1002 -> { DevSelfTestClient.shot("herbs_wheel_unknown"); server.execute(() -> HerbSelfTest.mix(server)); DevSelfTestClient.waitTicks(6); return 1003; }
            case 1003 -> { DevSelfTestClient.shot("herbs_discovery_open"); DevSelfTestClient.waitTicks(20); return 1004; }
            case 1004 -> { DevSelfTestClient.shot("herbs_discovery_stamp"); DevSelfTestClient.waitTicks(70); return 1005; }
            case 1005 -> { server.execute(() -> HerbSelfTest.table(server, Items.BREAD, Items.WHEAT)); DevSelfTestClient.waitTicks(20); return 1006; }
            case 1006 -> { DevSelfTestClient.shot("herbs_wheel_soldier"); server.execute(() -> HerbSelfTest.table(server, Items.INK_SAC, Items.HONEY_BOTTLE)); DevSelfTestClient.waitTicks(20); return 1007; }
            case 1007 -> { DevSelfTestClient.shot("herbs_wheel_balance"); server.execute(() -> HerbSelfTest.table(server, Items.BREAD, Items.WHEAT, Items.COPPER_INGOT)); DevSelfTestClient.waitTicks(20); return 1008; }
            case 1008 -> { DevSelfTestClient.shot("herbs_wheel_clash"); server.execute(() -> HerbSelfTest.table(server, Items.BREAD)); DevSelfTestClient.waitTicks(20); return 1009; }
            case 1009 -> {
                DevSelfTestClient.shot("herbs_wheel_near");
                server.execute(() -> HerbSelfTest.close(server));
                DevSelfTestClient.waitTicks(20);
                return 1013;
            }
            case 1013 -> {
                AlchemyBookScreen book = new AlchemyBookScreen(new org.narutoshinobinations.mod.AlchemyItems.OpenBook(false,
                        List.of("title:3", "pill_soldier_pill", "pill_antidote", "trait:minecraft:bread", "trait:minecraft:wheat",
                                "trait:minecraft:ink_sac", "trait:minecraft:honey_bottle", "trait:minecraft:copper_ingot", "trait:blood"),
                        150, 0, 120, List.of()));
                mc.setScreen(book);
                book.showTab(3);
                DevSelfTestClient.waitTicks(20);
                return 1010;
            }
            case 1010 -> {
                DevSelfTestClient.shot("herbs_notebook_ingredients");
                if (mc.screen instanceof AlchemyBookScreen book) book.showTab(2);
                DevSelfTestClient.waitTicks(10);
                return 1011;
            }
            case 1011 -> {
                DevSelfTestClient.shot("herbs_notebook_recipes");
                mc.setScreen(null);
                PillFlash.flash(0xA0182A);
                DevSelfTestClient.waitTicks(4);
                return 1012;
            }
            case 1012 -> { DevSelfTestClient.shot("herbs_pill_flash"); server.execute(() -> HerbSelfTest.placeTable(server)); DevSelfTestClient.waitTicks(40); return 1014; }
            case 1014 -> { DevSelfTestClient.shot("herbs_table_idle"); server.execute(() -> HerbSelfTest.brewAtRealTable(server)); DevSelfTestClient.waitTicks(12); return 1015; }
            case 1015 -> { DevSelfTestClient.shot("herbs_table_brewing"); DevSelfTestClient.waitTicks(80); return 1016; }
            case 1016 -> { DevSelfTestClient.shot("herbs_table_after"); server.execute(() -> HerbSelfTest.garden(server, true)); DevSelfTestClient.waitTicks(40); return 1017; }
            case 1017 -> { DevSelfTestClient.shot("herbs_garden_night"); server.execute(() -> HerbSelfTest.garden(server, false)); DevSelfTestClient.waitTicks(40); return 1018; }
            case 1018 -> { DevSelfTestClient.shot("herbs_garden_day"); server.execute(() -> HerbSelfTest.identifyBottle(server)); DevSelfTestClient.waitTicks(20); return 1019; }
            case 1019 -> { DevSelfTestClient.shot("herbs_bottle_identified"); DevSelfTestClient.waitTicks(10); return 1030; }
            // the laboratory: the picture is taken a step after its server action (the server runs ahead of the screenshot)
            case 1030 -> { server.execute(() -> HerbSelfTest.lab(server)); DevSelfTestClient.waitTicks(60); return 1031; }
            case 1031 -> { DevSelfTestClient.shot("herbs_lab"); DevSelfTestClient.waitTicks(10); return 1032; }
            case 1032 -> { server.execute(() -> HerbSelfTest.openRealTable(server)); DevSelfTestClient.waitTicks(30); return 1033; }
            case 1033 -> { DevSelfTestClient.shot("herbs_lab_gui"); DevSelfTestClient.waitTicks(10); return 1034; }
            case 1034 -> { server.execute(() -> HerbSelfTest.legends(server)); DevSelfTestClient.waitTicks(40); return 1035; }
            case 1035 -> { DevSelfTestClient.shot("herbs_board_tree"); mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); DevSelfTestClient.waitTicks(20); return 1036; }
            case 1036 -> { DevSelfTestClient.shot("herbs_mutations_robe"); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); DevSelfTestClient.waitTicks(10); return 1037; }
            case 1037 -> { server.execute(() -> HerbSelfTest.smoke(server)); DevSelfTestClient.waitTicks(30); return 1038; }
            case 1038 -> {
                DevSelfTestClient.shot("herbs_smoke");
                AlchemyBookScreen book = new AlchemyBookScreen(new org.narutoshinobinations.mod.AlchemyItems.OpenBook(false,
                        List.of("title:4", "mut:stone_skin:2:0", "mut:crimson_veins:3:1", "mut:snake_eye:1:0"), 150, 40, 300, List.of()));
                mc.setScreen(book);
                book.showTab(7);
                DevSelfTestClient.waitTicks(20);
                return 1039;
            }
            case 1039 -> { DevSelfTestClient.shot("herbs_notebook_body"); mc.setScreen(null); DevSelfTestClient.waitTicks(10); return 1040; }
            case 1040 -> { server.execute(() -> HerbSelfTest.goWild(server)); DevSelfTestClient.waitTicks(400); return 1020; }
            case 1020 -> { server.execute(() -> HerbSelfTest.countWild(server)); DevSelfTestClient.waitTicks(80); return 1021; }
            case 1021 -> { DevSelfTestClient.shot("herbs_wild"); return 140; }
            default -> { return 140; }
        }
    }
}
