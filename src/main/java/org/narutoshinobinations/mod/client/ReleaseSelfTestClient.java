package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.JutsuType;
import org.narutoshinobinations.mod.KaguyaTechnique;
import org.narutoshinobinations.mod.KekkeiGenkai;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ReleaseManager;

/** Self-test mode "releases": every jutsu of the blended natures on five ninjas: two pictures and the damage each does. "kekkei": the same at a pace to watch, named on screen, Hyoton too. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ReleaseSelfTestClient {
    private static final List<JutsuType> ALL = Arrays.stream(JutsuType.values()).filter(j -> j.requiredKekkeiGenkai() != null && j.requiredKekkeiGenkai().isRelease()).toList();
    private static List<JutsuType> show = ALL;
    private static int wide, high;
    private static boolean watch;
    private static final int FLOOR = 220;
    private static final List<NarutoNpcEntity> HERD = new ArrayList<>();
    private static BlockPos center;
    private static int at;

    private ReleaseSelfTestClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("releases", ReleaseSelfTestClient::step);
        DevSelfTestClient.ADDON_MODES.put("kekkei", (stage, mc, server) -> {
            if (!watch) {
                watch = true;
                show = new ArrayList<>(ALL);
                show.addAll(Arrays.stream(JutsuType.values()).filter(j -> j.requiredKekkeiGenkai() == KekkeiGenkai.HYOTON).toList());   // last: the winter covers the land
            }
            return step(stage, mc, server);
        });
        DevSelfTestClient.ADDON_MODES.put("new155", ReleaseSelfTestClient::news);
        DevSelfTestClient.ADDON_MODES.put("armor157", ReleaseSelfTestClient::armor);
    }

    private static void press(Minecraft mc, Component name) {
        for (var child : mc.screen == null ? List.<net.minecraft.client.gui.components.events.GuiEventListener>of() : List.copyOf(mc.screen.children())) {
            if (child instanceof net.minecraft.client.gui.components.AbstractButton b && b.getMessage().getString().equals(name.getString())) {
                b.onPress();
                return;
            }
        }
        DevSelfTest.say("BROKEN no button " + name.getString() + " on " + mc.screen);
    }

    /** The armour master (24 Dec): gift, shop, sewing, duel. */
    private static int armor(int stage, Minecraft mc, MinecraftServer server) {
        java.util.function.Consumer<Runnable> on = r -> server.execute(() -> {
            try {
                r.run();
            } catch (Throwable t) {
                DevSelfTest.say("BROKEN " + t + " at " + t.getStackTrace()[0]);
            }
        });
        var itachi = org.narutoshinobinations.mod.ShinobiArmorSet.ITACHI;
        var madara = org.narutoshinobinations.mod.ShinobiArmorSet.MADARA;
        int wait = 12;
        switch (stage) {
            case 1000 -> { mc.options.fov().set(70); mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); on.accept(() -> org.narutoshinobinations.mod.ArmorCheck.rank(server)); wait = 60; }
            case 1001 -> { on.accept(() -> org.narutoshinobinations.mod.ArmorCheck.shop(server)); wait = 30; }
            case 1002 -> { DevSelfTestClient.shot("a_shop"); press(mc, itachi.displayName()); }
            case 1003 -> { DevSelfTestClient.shot("a_itachi"); press(mc, new net.minecraft.world.item.ItemStack(itachi.item(net.minecraft.world.item.ArmorItem.Type.HELMET)).getHoverName()); }
            case 1004 -> { DevSelfTestClient.shot("a_sewn"); on.accept(() -> org.narutoshinobinations.mod.ArmorCheck.sewn(server)); wide = mc.getWindow().getWidth(); high = mc.getWindow().getHeight(); mc.getWindow().setWindowed(854, 480); wait = 20; }
            case 1005 -> DevSelfTestClient.shot("a_small");
            case 1006 -> { mc.getWindow().setWindowed(wide, high); wait = 20; }
            case 1007 -> { mc.screen.mouseScrolled(0, 0, -1); for (int i = 0; i < 30; i++) mc.screen.mouseScrolled(0, 0, -1); press(mc, madara.displayName()); }
            case 1008 -> { DevSelfTestClient.shot("a_madara"); press(mc, org.narutoshinobinations.mod.ModText.text("screen.armor_master.trial_go")); wait = 30; }
            case 1009 -> { DevSelfTestClient.shot("a_arrow"); on.accept(() -> org.narutoshinobinations.mod.ArmorCheck.toDuel(server)); wait = 45; }
            case 1010 -> { DevSelfTestClient.shot("a_duel"); on.accept(() -> org.narutoshinobinations.mod.ArmorCheck.duel(server)); }
            case 1011 -> { on.accept(() -> org.narutoshinobinations.mod.ArmorCheck.won(server)); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); wait = 30; }
            case 1012 -> DevSelfTestClient.shot("a_won");
            default -> { return 140; }   // the end of the self-test: put back and close
        }
        DevSelfTestClient.waitTicks(wait);
        return stage + 1;
    }

    private static final String[] MISSIONS = {"genin_bell_test", "genin_tora", "chunin_kidnapped", "genin_bridge_builder", "chunin_great_bridge", "genin_field_pests", "anbu_spirit_fox", "chunin_scroll_run"};
    private static int mission;

    /** The work of 24 Dec: shoulder sages, Katsuyu on a ninja, missions; then Dust and Ice Release as in "releases". */
    private static int news(int stage, Minecraft mc, MinecraftServer server) {
        java.util.function.Consumer<Runnable> on = r -> server.execute(() -> {
            try {
                r.run();
            } catch (Throwable t) {
                DevSelfTest.say("BROKEN " + t + " at " + t.getStackTrace()[0]);
            }
        });
        switch (stage) {
            case 1000 -> {
                if (watch) return step(stage, mc, server);   // second time round: the releases
                watch = true;
                show = ALL.stream().filter(j -> j.key().startsWith("jinton")).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
                show.addAll(Arrays.stream(JutsuType.values()).filter(j -> j.requiredKekkeiGenkai() == KekkeiGenkai.HYOTON).toList());
                mc.options.fov().set(70);
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                on.accept(() -> org.narutoshinobinations.mod.SageLeftoversCheck.shoulders(server));
                DevSelfTestClient.waitTicks(150);
                return 1101;
            }
            case 1101 -> { DevSelfTestClient.shot("n_shoulders_a"); DevSelfTestClient.waitTicks(14); return 1102; }
            case 1102 -> { DevSelfTestClient.shot("n_shoulders_b"); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); DevSelfTestClient.waitTicks(10); return 1103; }
            case 1103 -> { DevSelfTestClient.shot("n_shoulders_back"); mc.options.setCameraType(CameraType.FIRST_PERSON); on.accept(() -> org.narutoshinobinations.mod.MissionCheck.katsuyu(server)); DevSelfTestClient.waitTicks(50); return 1104; }
            case 1104 -> { DevSelfTestClient.shot("n_katsuyu_ninja"); on.accept(() -> org.narutoshinobinations.mod.MissionCheck.katsuyuSting(server)); DevSelfTestClient.waitTicks(8); return 1105; }
            case 1105 -> { DevSelfTestClient.shot("n_katsuyu_acid"); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); DevSelfTestClient.waitTicks(20); return 1106; }
            case 1106 -> { DevSelfTestClient.shot("n_katsuyu_self"); mc.options.setCameraType(CameraType.FIRST_PERSON); on.accept(() -> org.narutoshinobinations.mod.MissionCheck.offer(server)); DevSelfTestClient.waitTicks(30); return 1107; }
            case 1107 -> { DevSelfTestClient.shot("n_offer_screen"); wide = mc.getWindow().getWidth(); high = mc.getWindow().getHeight(); DevSelfTestClient.waitTicks(4); return 1108; }
            case 1108 -> { mc.getWindow().setWindowed(854, 480); DevSelfTestClient.waitTicks(20); return 1109; }   // the smallest usual window
            case 1109 -> { DevSelfTestClient.shot("n_offer_small"); DevSelfTestClient.waitTicks(4); return 1115; }
            case 1115 -> { mc.getWindow().setWindowed(wide, high); DevSelfTestClient.waitTicks(10); return 1110; }
            case 1110 -> { mc.setScreen(null); String key = MISSIONS[mission]; on.accept(() -> org.narutoshinobinations.mod.MissionCheck.go(server, key)); DevSelfTestClient.waitTicks(90); return 1111; }
            case 1111 -> { mc.setScreen(null); String key = MISSIONS[mission]; on.accept(() -> org.narutoshinobinations.mod.MissionCheck.look(server, key)); DevSelfTestClient.waitTicks(16); return 1112; }
            case 1112 -> {
                String key = MISSIONS[mission];
                DevSelfTestClient.shot("n_" + key);
                if (key.equals("genin_tora")) on.accept(() -> org.narutoshinobinations.mod.MissionCheck.grab(server));
                boolean walk = key.equals("genin_bridge_builder");
                if (walk) on.accept(() -> org.narutoshinobinations.mod.MissionCheck.halfway(server));
                DevSelfTestClient.waitTicks(walk ? 60 : 10);
                return walk ? 1113 : ++mission < MISSIONS.length ? 1110 : 1114;
            }
            case 1113 -> { DevSelfTestClient.shot("n_ambush"); on.accept(() -> org.narutoshinobinations.mod.MissionCheck.ambushed(server)); DevSelfTestClient.waitTicks(10); mission++; return 1110; }
            case 1114 -> { on.accept(() -> org.narutoshinobinations.mod.MissionCheck.end(server)); DevSelfTestClient.waitTicks(10); return 1000; }
            default -> { return step(stage, mc, server); }
        }
    }

    /** How long it is left to run after the second picture. */
    private static int rest(JutsuType j) {
        if (!watch) return 45;
        return switch (j) {
            case HYOTON_BLACK_EAGLE_WINGS, HYOTON_DEMONIC_ICE_MIRRORS -> 140;
            case HYOTON_ENDLESS_WINTER -> 260;
            default -> 80;
        };
    }

    private static void title(Minecraft mc) {
        if (watch) mc.gui.setOverlayMessage(Component.literal((at + 1) + "/" + show.size() + "  ").append(show.get(at).requiredKekkeiGenkai().displayComponent()).append("  -  ").append(show.get(at).displayComponent()), false);
    }

    private static boolean worn(JutsuType j) {
        return j == JutsuType.HYOTON_BLACK_EAGLE_WINGS || j == JutsuType.HYOTON_DEMONIC_ICE_MIRRORS || j == JutsuType.HYOTON_ENDLESS_WINTER || j == JutsuType.FUTTON_STEAM_ARMOR || j == JutsuType.SHAKUTON_SCORCH_ORBS || j == JutsuType.JITON_SAND_SHIELD || j == JutsuType.SHOTON_CRYSTAL_FIELD || j == JutsuType.BAKUTON_EXPLOSION_WAVE || j == JutsuType.SHAKUTON_SCORCHING_SUN
                || j == JutsuType.SWIFT_HUNDRED_AFTERIMAGES || j == JutsuType.SWIFT_SONIC_STEP;
    }

    /** When the first and the second picture are taken. */
    private static int[] shots(JutsuType j) {
        return switch (j) {
            case YOTON_MELTING_APPARITION, YOTON_QUICKLIME -> new int[] {9, 22};
            case YOTON_SCORCHING_ROCKS -> new int[] {8, 12};
            case YOTON_RASENSHURIKEN -> new int[] {27, 16};
            case FUTTON_CORROSIVE_MIST, FUTTON_STEAM_ARMOR, SHAKUTON_SCORCH_ORBS, JITON_SAND_SHIELD -> new int[] {30, 20};
            case FUTTON_GEYSERS -> new int[] {8, 9};
            case RANTON_LASER_CIRCUS -> new int[] {6, 5};
            case RANTON_THUNDER_CLOUD -> new int[] {21, 24};
            case RANTON_BLACK_PANTHER -> new int[] {5, 8};
            case BAKUTON_LANDMINE_FIST -> new int[] {7, 4};
            case BAKUTON_GROUND_BLAST -> new int[] {10, 8};
            case BAKUTON_EXPLOSION_WAVE -> new int[] {18, 9};
            case SHAKUTON_STEAMING_MURDER -> new int[] {6, 8};
            case SHAKUTON_SCORCHING_SUN -> new int[] {30, 22};
            case JITON_IRON_DRIZZLE -> new int[] {8, 6};
            case JITON_SAND_COFFIN -> new int[] {30, 19};
            case JITON_IRON_WORLD -> new int[] {22, 16};
            case SHOTON_HEXAGONAL_SHURIKEN -> new int[] {5, 5};
            case SHOTON_CRYSTAL_PRISON -> new int[] {30, 73};
            case SHOTON_CRYSTAL_FIELD -> new int[] {6, 20};
            case SHOTON_CRYSTAL_DRAGON -> new int[] {12, 14};
            case JINTON_DETACHMENT_CUBE -> new int[] {11, 11};
            case JINTON_GREAT_CUBE -> new int[] {24, 16};
            case JINTON_DETACHMENT_BEAM -> new int[] {7, 8};
            case SWIFT_SHADOWLESS_FLIGHT, SWIFT_SONIC_STEP -> new int[] {6, 5};
            case SWIFT_HUNDRED_AFTERIMAGES -> new int[] {4, 6};
            case KOTON_PLASMA_LANCES -> new int[] {6, 5};
            case KOTON_CLOSING_HALO -> new int[] {24, 60};
            case KOTON_SKY_PILLAR -> new int[] {30, 60};
            default -> new int[] {20, 9};
        };
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        String name = at < show.size() ? show.get(at).key() : "";
        switch (stage) {
            case 1000 -> {
                mc.options.hideGui = !watch;
                mc.options.renderDistance().set(10);
                mc.options.fov().set(70);
                mc.options.fovEffectScale().set(0.0);
                server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    p.serverLevel().setDayTime(5000);
                    center = new BlockPos(p.getBlockX(), FLOOR, p.getBlockZ());
                });
                DevSelfTestClient.waitTicks(20);
                return 1001;
            }
            case 1001 -> {   // a whole floor and fresh ninjas
                title(mc);
                mc.options.setCameraType(worn(show.get(at)) ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
                server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    var level = p.serverLevel();
                    if (watch) DevSelfTest.clearReleases(p);
                    for (int x = -24; x <= 24; x++) for (int z = -10; z <= 40; z++) for (int y = -2; y <= 0; y++) level.setBlock(center.offset(x, y, z), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 2);
                    HERD.forEach(net.minecraft.world.entity.Entity::discard);
                    HERD.clear();
                    int far = show.get(at) == JutsuType.BAKUTON_LANDMINE_FIST ? 6 : worn(show.get(at)) ? 7 : 13;
                    for (int i = -2; i <= 2; i++) {
                        NarutoNpcEntity h = ModEntities.NARUTO_NPC.get().create(level);   // vanilla mobs are kept out of this world
                        h.setVariant(Arrays.stream(NarutoNpcVariant.values()).filter(v -> v.hostile() && !v.unique() && !v.heroine()).findFirst().orElseThrow());
                        h.markManualSpawn();
                        h.getPersistentData().putBoolean("NsnStoryFoe", true);
                        h.setNoAi(true);
                        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
                        h.setHealth(1000);
                        h.moveTo(center.getX() + .5 + i * 3, FLOOR + 1, center.getZ() + .5 + far + Math.abs(i), 180, 0);
                        level.addFreshEntity(h);
                        HERD.add(h);
                    }
                    p.getAbilities().flying = false;
                    p.teleportTo(level, center.getX() + .5, FLOOR + 1, center.getZ() + .5, 0, 4);
                });
                DevSelfTestClient.waitTicks(watch ? 40 : 12);
                return 1002;
            }
            case 1002 -> {
                server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    var aimed = KaguyaTechnique.looked(p, 60);
                    if (aimed != null && !HERD.contains(aimed)) DevSelfTest.say("release: bystander in the way: " + aimed + ", caster at " + p.position());
                    // villagers climb the floor and a friend in the crosshair stops an aimed jutsu
                    p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(center.offset(-26, 0, -12), center.offset(26, 12, 42)), e -> !(e instanceof Player) && !HERD.contains(e)).forEach(Entity::discard);
                    DevSelfTest.say("release: " + name + " cast " + ReleaseManager.testCast(p, show.get(at)));
                });
                DevSelfTestClient.waitTicks(shots(show.get(at))[0]);
                return 1003;
            }
            case 1003 -> {
                title(mc);
                DevSelfTestClient.shot("rel_" + name + "_a");
                DevSelfTestClient.waitTicks(shots(show.get(at))[1]);
                return 1004;
            }
            case 1004 -> {
                DevSelfTestClient.shot("rel_" + name + "_b");
                DevSelfTestClient.waitTicks(rest(show.get(at)));
                return 1005;
            }
            case 1005 -> {
                if (name.startsWith("jinton")) DevSelfTestClient.shot("rel_" + name + "_c");
                server.execute(() -> DevSelfTest.say("release: " + name + " hit " + HERD.stream().map(h -> h.isAlive() ? "" + Math.round(1000 - h.getHealth()) : "dead").toList()));
                DevSelfTestClient.waitTicks(6);
                return ++at < show.size() ? 1001 : 140;
            }
            default -> { return 140; }
        }
    }
}
