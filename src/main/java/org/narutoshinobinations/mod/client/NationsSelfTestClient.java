package org.narutoshinobinations.mod.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.JutsuType;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.NationsCheck;

/**
 * Self-test mode "nations": casts every jutsu of the nation clans on a lawn and takes pictures. run/nsn_nations.txt may hold key
 * prefixes, one a line, to look at only those. A plan is "action@tick ...": s side, w wide side, b back, f front, e eyes (pictures);
 * c cast again, r turn right and cast again, h a husk hits him.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NationsSelfTestClient {
    private static final String PLAN = "b@18 s@34 s@60";
    private static final Map<String, String> PLANS = Map.ofEntries(
            Map.entry("greece_twelve_labours", "b@20 f@30 e@40"), Map.entry("greece_icarus_wings", "b@20 f@30 s@40 e@50"),
            Map.entry("greece_medusa_gaze", "b@18 s@40 e@55"), Map.entry("greece_three_hundred", "b@20 s@32 e@45"),
            Map.entry("greece_trojan_horse", "s@25 w@60 s@103 s@112"), Map.entry("greece_labyrinth", "w@30 w@60 e@75"),
            Map.entry("greece_zeus_bolt", "w@22 w@32 f@45 w@163"),
            Map.entry("korea_goblin_club", "b@14 s@24 s@28"), Map.entry("korea_goblin_hat", "b@14 f@22"), Map.entry("korea_ssireum", "s@30 s@44 s@50"),
            Map.entry("korea_haetae", "b@30 s@45 e@55"), Map.entry("korea_gumiho", "s@30 w@60 f@75"), Map.entry("korea_turtle_ship", "w@30 w@64 b@75 w@100"),
            Map.entry("iraq_enkidu", "b@18 f@26 c@30 s@50 s@66 s@80"), Map.entry("iraq_law_tablet", "b@18 h@22 f@28 e@40"),
            Map.entry("iraq_bull_of_heaven", "w@10 w@20 b@34"), Map.entry("iraq_tiamat", "w@25 w@42 b@50 f@70"), Map.entry("iraq_ziggurat", "w@20 w@45 f@60 w@80"),
            Map.entry("finland_kantele", "b@10 f@18 s@28"), Map.entry("finland_fire_fox", "b@14 w@30 w@52"), Map.entry("finland_vainamoinen", "s@20 f@45 w@80 w@245"),
            Map.entry("ghana_anansi_web", "r@6 r@12 b@30 s@55 s@75"), Map.entry("ghana_eight_limbs", "b@20 f@30 s@40 e@50"),
            Map.entry("ghana_sasabonsam", "s@6 s@18 s@30 s@46"), Map.entry("ghana_golden_stool", "w@20 s@45 b@60"), Map.entry("ghana_box_of_stories", "s@15 s@36 s@60 b@75"));

    private record Step(int at, char what) {}

    private static List<JutsuType> types;
    private static int index = -1, step, now;
    private static boolean luck = true;
    private static List<Step> plan = List.of();

    private NationsSelfTestClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("nations", NationsSelfTestClient::step);
    }

    private static void on(MinecraftServer server, Runnable run) {
        server.execute(() -> {
            try {
                run.run();
            } catch (Throwable t) {
                DevSelfTest.say("BROKEN " + t + " at " + t.getStackTrace()[0]);
            }
        });
    }

    private static List<JutsuType> chosen(Minecraft mc) throws java.io.IOException {
        Path file = mc.gameDirectory.toPath().resolve("nsn_nations.txt");
        List<String> order = Files.exists(file) ? Files.readAllLines(file).stream().map(String::trim).filter(s -> !s.isEmpty()).toList()
                : List.of("greece_", "korea_", "iraq_", "finland_", "ghana_", "egypt_", "iran_", "mexico_", "germany_", "spain_", "china_", "palestine_", "english_", "russia_");
        List<JutsuType> all = new ArrayList<>();
        for (String prefix : order) for (JutsuType type : JutsuType.values())
            if (type.key().startsWith(prefix) && !all.contains(type) && !org.narutoshinobinations.mod.HeritageClanJutsuManager.isRemovedLegacyJutsu(type)) all.add(type);
        return all;
    }

    private static void look(Minecraft mc, char view) {
        mc.setCameraEntity(mc.player);
        mc.options.setCameraType(view == 'b' ? CameraType.THIRD_PERSON_BACK : view == 'f' ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
        if (view != 's' && view != 'w') return;
        double far = view == 's' ? 13 : 25;
        ArmorStand eye = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
        eye.absMoveTo(mc.player.getX() + far, mc.player.getY() + far * 0.28D, mc.player.getZ() + (view == 's' ? 1 : -4), view == 's' ? 72 : 80, 14);
        eye.setYHeadRot(eye.getYRot());
        eye.yHeadRotO = eye.yRotO = eye.getYRot();
        mc.setCameraEntity(eye);
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) throws RuntimeException {
        if (stage == 1000) {
            try {
                types = chosen(mc);
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            mc.player.getInventory().selected = 8;
            mc.options.fov().set(70);
            mc.options.hideGui = false;
            on(server, () -> NationsCheck.arena(server));
            DevSelfTestClient.waitTicks(100);
            return 1001;
        }
        if (step >= plan.size()) {   // the next one: a clean stage first, then the cast
            if (stage == 1001) {
                if (index >= 0) {
                    String name = name();
                    on(server, () -> NationsCheck.report(server, name));
                }
                boolean again = index >= 0 && luck && types.get(index).key().startsWith("korea_");
                luck = !again;   // the sticks fall well first, then badly
                if (!again) index++;
                if (index >= types.size()) {
                    mc.setCameraEntity(mc.player);
                    on(server, () -> NationsCheck.clear(server));
                    return 140;
                }
                JutsuType type = types.get(index);
                look(mc, 'b');
                on(server, () -> NationsCheck.stage(server, type, true));
                DevSelfTestClient.waitTicks(14);
                return 1002;
            }
            JutsuType type = types.get(index);
            boolean good = luck;
            on(server, () -> NationsCheck.cast(server, type, good));
            plan = new ArrayList<>();
            for (String part : (luck ? PLANS.getOrDefault(type.key(), PLAN) : "f@20 s@42 s@48").split(" ")) plan.add(new Step(Integer.parseInt(part.substring(2)), part.charAt(0)));
            plan.sort(Comparator.comparingInt(Step::at));
            step = 0;
            now = 0;
            if ("bfesw".indexOf(plan.get(0).what) >= 0) look(mc, plan.get(0).what);
            DevSelfTestClient.waitTicks(plan.get(0).at);
            return 1001;
        }
        Step here = plan.get(step);
        JutsuType type = types.get(index);
        now = here.at;
        switch (here.what) {
            case 'c' -> on(server, () -> NationsCheck.cast(server, type, true));
            case 'r' -> {
                float yaw = 25 * (step + 1);
                on(server, () -> {
                    NationsCheck.turn(server, yaw, 14);
                    NationsCheck.cast(server, type, true);
                });
            }
            case 'h' -> on(server, () -> NationsCheck.blow(server));
            default -> DevSelfTestClient.shot("n_" + name() + "_" + step + here.what);
        }
        step++;
        if (step < plan.size()) {
            if ("bfesw".indexOf(plan.get(step).what) >= 0) look(mc, plan.get(step).what);
            DevSelfTestClient.waitTicks(Math.max(1, plan.get(step).at - now));
        } else DevSelfTestClient.waitTicks(2);
        return 1001;
    }

    private static String name() {
        return types.get(index).key() + (luck ? "" : "_flop");
    }
}
