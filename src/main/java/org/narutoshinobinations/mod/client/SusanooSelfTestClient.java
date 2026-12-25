package org.narutoshinobinations.mod.client;

import java.util.ArrayDeque;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Self-test modes "susanoo" (stages, blows, weapons), "susanoosword" (every way of fighting, side and own eyes), "susanoocut" (flight, own eyes, the mountain cut on real ground), "mangekyou" (each eye, each power), "susanooleft" (bow, shuriken, mirror), "uchiha" (all of the clan's in one go, named on screen, at a pace to watch), "mangekyouwake" (third line "fresh": the eye by loss, the serum) and "amaterasu" (the flames, the big mirror). */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SusanooSelfTestClient {
    private static final int FLOOR = 200;
    /** What to do, how many ticks later the picture is taken, its name (null: none). */
    private record Scene(Consumer<ServerPlayer> act, int ticks, String shot) {}
    private static final ArrayDeque<Scene> SCENES = new ArrayDeque<>();
    private static Entity stand;
    private static Vec3 home;
    private static Scene now;
    /** Where he looks, up and down. */
    private static float pitch;

    private SusanooSelfTestClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("susanoo", (stage, mc, server) -> step(stage, mc, server, "susanoo"));
        DevSelfTestClient.ADDON_MODES.put("susanoocut", (stage, mc, server) -> step(stage, mc, server, "susanoocut"));
        DevSelfTestClient.ADDON_MODES.put("susanoosword", (stage, mc, server) -> step(stage, mc, server, "susanoosword"));
        DevSelfTestClient.ADDON_MODES.put("susanooleft", (stage, mc, server) -> step(stage, mc, server, "susanooleft"));
        DevSelfTestClient.ADDON_MODES.put("mangekyouwake", (stage, mc, server) -> step(stage, mc, server, "mangekyouwake"));
        DevSelfTestClient.ADDON_MODES.put("amaterasu", (stage, mc, server) -> step(stage, mc, server, "amaterasu"));
        DevSelfTestClient.ADDON_MODES.put("galleryforms", (stage, mc, server) -> step(stage, mc, server, "galleryforms"));
        DevSelfTestClient.ADDON_MODES.put("gallery", (stage, mc, server) -> step(stage, mc, server, "gallery"));
        DevSelfTestClient.ADDON_MODES.put("gallerychibaku", (stage, mc, server) -> step(stage, mc, server, "gallerychibaku"));
        DevSelfTestClient.ADDON_MODES.put("uchiha", (stage, mc, server) -> step(stage, mc, server, "uchiha"));
        DevSelfTestClient.ADDON_MODES.put("mangekyou", (stage, mc, server) -> step(stage, mc, server, "mangekyou"));
    }

    private static void add(Consumer<ServerPlayer> act, int wait, String shot) {
        SCENES.add(new Scene(act, wait, shot));
    }

    /** The camera at this angle round him (0 = before his face, 90 = his left), this far off, looking at height at. */
    private static void look(ServerPlayer p, double angle, double far, double high, double at) {
        double a = Math.toRadians(p.getYRot() + angle);
        Vec3 eye = p.position().add(-Math.sin(a) * far, high, Math.cos(a) * far);
        eye = new Vec3(eye.x, Math.max(eye.y, p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(eye.x), Mth.floor(eye.z)) + .6), eye.z);   // never in the ground
        Vec3 to = p.position().add(0, at, 0).subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        stand.moveTo(eye.x, eye.y - 1.78, eye.z, yaw, pitch);
        stand.setYHeadRot(yaw);
    }

    /** The camera here, from his place at the start of the cut (which runs to +z), looking there. */
    private static void view(ServerPlayer p, Vec3 from, Vec3 at) {
        Vec3 eye = p.position().add(from), to = p.position().add(at).subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        stand.moveTo(eye.x, eye.y - 1.78, eye.z, yaw, pitch);
        stand.setYHeadRot(yaw);
    }

    /** The land on the cut's line, he and his giant out of the way. */
    private static void land(String when) {
        add(p -> { org.narutoshinobinations.mod.DevSelfTest.susanooAway(p); view(p, new Vec3(3, 75, 5), new Vec3(0, 10, 90)); }, 60, "sus_cut_" + when + "_along");
        add(p -> view(p, new Vec3(-55, 85, 40), new Vec3(0, 5, 85)), 30, "sus_cut_" + when + "_side");
        add(p -> view(p, new Vec3(-22, 60, 22), new Vec3(0, 25, 70)), 30, "sus_cut_" + when + "_near");
    }

    /** Every way of fighting: the five blows from the side, then out of his own eyes; the bone fists; the weapons at rest. */
    private static void swords() {
        SCENES.clear();
        float[] high = {0, 4, 8, 10.5F, 12.5F, 20, 84};
        Object[][] who = {{"itachi", 5}, {"fugaku", 5}, {"madara", 5}, {"baru", 5}, {"shisui", 3}, {"madara", 6}};
        for (Object[] w : who) {
            String user = (String) w[0], name = user + w[1];
            int n = (int) w[1];
            add(p -> { DevSelfTest.susanoo(p, user, n); look(p, 60, high[n] * (n == 6 ? 1.75 : 2.5), high[n] * .7, high[n] * .65); }, n == 6 ? 60 : 24, "sword_" + name + "_rest");
            for (int t = 0; t <= 52; t++) add(p -> DevSelfTest.susanooSwing(p, true, false), 1, t % 2 == 0 ? "sword_" + name + "_" + String.format("%02d", t) : null);
            add(p -> { DevSelfTest.susanooSwing(p, false, false); eyesOwn(); }, 30, "eyes_" + name + "_rest");
            for (int t = 0; t <= 50; t++) add(p -> DevSelfTest.susanooSwing(p, true, false), 1, t % 5 == 0 ? "eyes_" + name + "_" + String.format("%02d", t) : null);
            add(p -> { DevSelfTest.susanooSwing(p, false, false); eyesStand(); }, 20, null);
        }
        for (int s = 1; s <= 2; s++) {
            int n = s;
            add(p -> { DevSelfTest.susanoo(p, "shisui", n); look(p, 55, high[n] * 2 + 2, high[n] * .6, high[n] * .5); }, 24, null);
            for (int t = 0; t <= 36; t++) add(p -> DevSelfTest.susanooSwing(p, true, false), 1, t % 2 == 0 ? "fist_" + s + "_" + String.format("%02d", t) : null);
            add(p -> DevSelfTest.susanooSwing(p, false, false), 16, null);
        }
        for (String user : new String[] {"itachi", "sasuke", "madara", "obito", "shisui", "izuna", "fugaku", "indra", "shin", "sarada", "naori", "naka", "rai", "baru", "hagoromo"})
            add(p -> { DevSelfTest.susanoo(p, user, 5); look(p, 30, 34, 13, 11); }, 14, "sus_of_" + user);
    }

    /** What the left hand does with bow, shuriken and mirror: from the side, from behind, out of his own eyes. */
    private static void leftHand() {
        SCENES.clear();
        float[] high = {0, 4, 8, 10.5F, 12.5F, 20, 84};
        Object[][] who = {{"sasuke", 5, 29}, {"obito", 5, 30}, {"itachi", 5, 24}, {"sasuke", 3, 20}, {"obito", 4, 20}, {"indra", 6, 34}, {"sasuke", 6, 34}};
        for (Object[] w : who) {
            String user = (String) w[0], name = "left_" + user + w[1];
            int n = (int) w[1], ticks = (int) w[2];
            boolean mirror = user.equals("itachi");
            double far = n == 6 ? 150 : 28 + high[n] * 0.6, off = n == 6 ? 60 : 22;
            float down = mirror ? 0 : (float) Math.toDegrees(Math.atan(high[n] * (n == 6 ? .85 : .6) / off));   // at the foes
            add(p -> { pitch = down; DevSelfTest.susanoo(p, user, n); DevSelfTest.foes(p, EntityType.IRON_GOLEM, 3, off, false); look(p, mirror ? 40 : 75, far, high[n] * .8, high[n] * .55); }, n == 6 ? 60 : 26, null);
            for (int t = 0; t <= ticks; t++) {
                int at = t;
                add(p -> { DevSelfTest.susanooLeft(p, mirror ? at < 20 : at < 3); if (mirror && at == 12) DevSelfTest.susanooStruck(p); }, 1, t % 2 == 0 ? name + "_" + String.format("%02d", t) : null);
            }
            add(p -> DevSelfTest.foesLeft(p, name), 20, null);
            add(p -> { DevSelfTest.foes(p, EntityType.IRON_GOLEM, 3, off, false); eyesOwn(); }, 24, null);
            for (int t = 0; t <= 24; t++) {
                int at = t;
                add(p -> DevSelfTest.susanooLeft(p, mirror ? at < 20 : at < 3), 1, t % 3 == 0 ? "eyes_" + name + "_" + String.format("%02d", t) : null);
            }
            add(p -> eyesStand(), 20, null);
        }
    }

    /** Sasuke's flames on blade and arrow, whoever burns, the ground, by day and by night; the big mirror. */
    private static void amaterasu() {
        SCENES.clear();
        var golem = EntityType.IRON_GOLEM;
        for (String time : new String[] {"day", "night"}) {
            boolean day = time.equals("day");
            add(p -> { p.serverLevel().setDayTime(day ? 5000 : 17500); DevSelfTest.susanoo(p, "sasuke", 5); DevSelfTest.susanooFlames(p); DevSelfTest.foes(p, golem, 3, 11, false); pitch = 45; look(p, 35, 34, 14, 11); }, 50, "ama_" + time + "_rest");
            add(p -> look(p, 60, 42, 12, 10), 5, null);
            for (int t = 0; t <= (day ? 46 : 18); t++) add(p -> DevSelfTest.susanooSwing(p, true, false), 1, t % 2 == 0 ? "ama_" + time + "_blow_" + String.format("%02d", t) : null);
            add(p -> { DevSelfTest.susanooSwing(p, false, false); look(p, 0, 22, 6, 1); }, 20, "ama_" + time + "_foes");
            add(p -> { DevSelfTest.blackGround(p, 11); look(p, 0, 22, 5, 1); }, 6, "ama_" + time + "_ground_near");
            add(p -> look(p, 0, 60, 26, 1), 6, "ama_" + time + "_ground_far");
            add(p -> { DevSelfTest.eye(p, "sasuke", false); }, 30, "ama_" + time + "_out");
        }
        add(p -> { p.serverLevel().setDayTime(5000); DevSelfTest.susanoo(p, "sasuke", 5); DevSelfTest.susanooFlames(p); DevSelfTest.foes(p, org.narutoshinobinations.mod.ModEntities.NARUTO_NPC.get(), 3, 24, false); pitch = 26; look(p, 75, 42, 13, 9); }, 40, null);
        for (int t = 0; t <= 30; t++) { int at = t; add(p -> DevSelfTest.susanooLeft(p, at < 3), 1, t % 2 == 0 || t > 13 && t < 24 ? "ama_bow_" + String.format("%02d", t) : null); }
        add(p -> look(p, 20, 40, 6, 1), 30, "ama_bow_struck");
        add(p -> DevSelfTest.foesLeft(p, "struck"), 2, null);
        add(p -> { DevSelfTest.eye(p, "sasuke", false); DevSelfTest.foes(p, golem, 3, 14, false); pitch = 0; look(p, 130, 12, 5, 1.5); }, 10, null);
        add(p -> DevSelfTest.eyeCast(p, "kagutsuchi"), 47, "ama_spears_a");
        add(p -> { }, 4, "ama_spears_b");
        add(p -> { }, 20, "ama_spears_c");
        add(p -> { DevSelfTest.susanoo(p, "sasuke", 5); DevSelfTest.eyeCast(p, "kagutsuchi"); eyesOwn(); }, 25, "ama_eyes_rest");
        for (int t = 0; t <= 40; t++) add(p -> DevSelfTest.susanooSwing(p, true, false), 1, t % 4 == 0 ? "ama_eyes_blow_" + String.format("%02d", t) : null);
        add(p -> { DevSelfTest.susanooSwing(p, false, false); DevSelfTest.susanooAway(p); DevSelfTest.blackGround(p, 0); }, 15, "ama_eyes_burning");
        for (int n : new int[] {3, 5, 6}) {
            double tall = n == 3 ? 8 : n == 5 ? 20 : 84;
            add(p -> { DevSelfTest.blackOut(p); DevSelfTest.susanoo(p, "itachi", n); eyesStand(); look(p, 25, tall * 1.7, tall * .6, tall * .52); }, n == 6 ? 80 : 30, "mirror_" + n + "_rest");
            for (int t = 0; t <= 16; t++) { int at = t; add(p -> DevSelfTest.susanooLeft(p, at < 14), 1, t == 12 ? "mirror_" + n + "_up" : null); }
            add(p -> eyesOwn(), 25, "mirror_" + n + "_eyes_rest");
            for (int t = 0; t <= 16; t++) { int at = t; add(p -> DevSelfTest.susanooLeft(p, at < 14), 1, t == 12 ? "mirror_" + n + "_eyes_up" : null); }
        }
    }

    /** A tailed beast this far ahead of him, face to face (null: gone). */
    private static org.narutoshinobinations.mod.BijuuEntity beast;
    private static void beast(ServerPlayer p, org.narutoshinobinations.mod.BijuuType type, double off, float yaw) {
        if (beast != null) beast.discard();
        beast = null;
        if (type == null) return;
        beast = org.narutoshinobinations.mod.ModEntities.BIJUU.get().create(p.serverLevel());
        beast.setBijuuType(type);
        beast.setNoAi(true);
        double z = p.getZ() + off;
        beast.moveTo(p.getX(), p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(p.getX()), Mth.floor(z)), z, yaw, 0);
        beast.setYBodyRot(yaw);
        beast.setYHeadRot(yaw);
        p.serverLevel().addFreshEntity(beast);
    }

    /** To this side of the mountain (home stands north of it): from the south it lies behind him in the picture. */
    private static void stand(ServerPlayer p, double dz) {
        double z = home.z + dz;
        p.teleportTo(home.x, p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(home.x), Mth.floor(z)), z);
    }

    /** The highest bare ground of the mountain south of home. */
    private static void top(ServerPlayer p) {
        var level = p.serverLevel();
        BlockPos best = p.blockPosition();
        for (int x = -60; x <= 60; x += 2) for (int z = 20; z <= 140; z += 2) {
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(home.x + x, 0, home.z + z));
            if (at.getY() > best.getY()) best = at;
        }
        DevSelfTest.say("top: " + best);
        p.teleportTo(best.getX() + .5, best.getY(), best.getZ() + .5);
    }

    private static void swing(String shot, int from, int to) {
        for (int t = 0; t <= to; t++) add(p -> DevSelfTest.susanooSwing(p, true, false), 1, t >= from && t % 3 == 0 ? shot + "_" + String.format("%02d", t) : null);
        add(p -> DevSelfTest.susanooSwing(p, false, false), 20, null);
    }

    /** The ten Ōtsutsuki on the same mountain top, one after the other. */
    private static void forms() {
        SCENES.clear();
        add(p -> { home = p.position(); p.serverLevel().setDayTime(11300); DevSelfTest.foes(p, EntityType.HUSK, 0, 1, false); top(p); }, 200, null);
        String[] names = {"kinshiki", "kaguya", "momoshiki", "isshiki", "urashiki", "toneri", "hagoromo", "hamura", "indra", "asura"};
        for (int i = 0; i < names.length; i++) {
            int kind = i + 1;
            add(p -> {
                org.narutoshinobinations.mod.OtsutsukiLineage.force(p, org.narutoshinobinations.mod.OtsutsukiLineage.valueOf(names[kind - 1].toUpperCase(java.util.Locale.ROOT)));
                org.narutoshinobinations.mod.KinshikiForm.setKind(p, kind);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, kind == 1 ? new net.minecraft.world.item.ItemStack(org.narutoshinobinations.mod.ModItems.KINSHIKI_AXE.get()) : net.minecraft.world.item.ItemStack.EMPTY);
                look(p, 28, 3.6, 1.1, 1.35);
            }, 40, "gal_form_" + names[i]);
        }
        add(p -> org.narutoshinobinations.mod.KinshikiForm.setKind(p, 0), 20, null);
    }

    /** Pictures for the mod's page: real mountains, a low camera, a low sun. */
    private static void gallery() {
        SCENES.clear();
        var npc = org.narutoshinobinations.mod.ModEntities.NARUTO_NPC.get();
        var kurama = org.narutoshinobinations.mod.BijuuType.KURAMA;
        add(p -> { home = p.position(); p.serverLevel().setDayTime(11300); top(p); }, 200, null);
        add(p -> { beast(p, null, 0, 0); DevSelfTest.susanoo(p, "sasuke", 5); DevSelfTest.susanooFlames(p); DevSelfTest.foes(p, npc, 3, 13, false); look(p, 28, 27, 4, 11); }, 50, "gal_sasuke_burning");
        add(p -> look(p, 55, 34, 5, 9), 5, null);
        swing("gal_sasuke_blow", 8, 44);
        add(p -> { DevSelfTest.foes(p, npc, 3, 26, false); pitch = 20; look(p, 60, 32, 7, 9); }, 20, null);
        for (int t = 0; t <= 26; t++) { int at = t; add(p -> DevSelfTest.susanooLeft(p, at < 3), 1, t > 5 && t % 2 == 0 ? "gal_arrow_" + String.format("%02d", t) : null); }
        add(p -> { pitch = 0; DevSelfTest.susanoo(p, "itachi", 5); DevSelfTest.foes(p, npc, 3, 13, false); look(p, 24, 28, 4, 10.5); }, 40, null);
        for (int t = 0; t <= 16; t++) { int at = t; add(p -> DevSelfTest.susanooLeft(p, at < 14), 1, t == 9 || t == 12 ? "gal_itachi_mirror_" + t : null); }
        add(p -> { DevSelfTest.susanoo(p, "shisui", 5); look(p, 50, 34, 5, 10); }, 40, null);
        swing("gal_shisui", 8, 40);
        add(p -> { DevSelfTest.susanooAway(p); DevSelfTest.foes(p, npc, 0, 1, false); beast(p, kurama, 0, 270); view(p, new Vec3(20, 2, 34), new Vec3(4, 9, 0)); }, 60, "gal_kurama");
        add(p -> {
            beast.triggerAction("bomb");
            var ball = new org.narutoshinobinations.mod.BijuuBombEntity(org.narutoshinobinations.mod.ModEntities.BIJUU_BOMB.get(), beast.level());
            ball.configure(beast, new Vec3(0, 1, 0), 21, 1);
            ball.setPos(beast.position().add(0, 8, 0));
            beast.level().addFreshEntity(ball);
        }, 14, "gal_kurama_bomb_a");
        add(p -> { }, 5, "gal_kurama_bomb_b");
        for (String user : new String[] {"itachi", "sasuke", "madara", "shisui"}) add(p -> { DevSelfTest.eye(p, user, false); look(p, 0, .7, 1.64, 1.64); }, 20, "gal_eye_" + user);
    }

    /** The physical Chibaku Tensei over the mountain at sunset: its climb, the rocks in the air, the packed sphere. */
    private static void chibaku() {
        SCENES.clear();
        Vec3[] from = {new Vec3(80, 60, -45), new Vec3(115, 40, 30), new Vec3(75, 12, -20), new Vec3(100, 75, 100)};
        Vec3 at = new Vec3(0, 50, 60);
        add(p -> {
            home = p.position();
            p.serverLevel().setDayTime(11800);
            p.getAbilities().mayfly = p.getAbilities().flying = true;   // the ground under him goes too
            p.onUpdateAbilities();
            org.narutoshinobinations.mod.PerformanceSettings.get(p.server).change(org.narutoshinobinations.mod.PerformanceSettings.CHIBAKU_PHYSICAL, "1");
            clear(p, from[0], at);
        }, 200, "chi_before");
        add(p -> {
            var level = p.serverLevel();
            int x = Mth.floor(home.x), z = Mth.floor(home.z) + 60;
            org.narutoshinobinations.mod.ChibakuTenseiManager.start(level, p, null, new Vec3(home.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), home.z + 60), 2);
        }, 50, "chi_climb");
        for (int t = 0; t < 60; t++) {
            Vec3 eye = from[t % from.length];
            add(p -> clear(p, eye, at), 16, "chi_" + String.format("%02d", t) + "_cam" + t % from.length);
        }
    }

    /** The camera there, from his place at the start, never in the ground. */
    private static void clear(ServerPlayer p, Vec3 from, Vec3 at) {
        Vec3 eye = home.add(from), to = home.add(at);
        eye = new Vec3(eye.x, Math.max(eye.y, p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(eye.x), Mth.floor(eye.z)) + 3), eye.z);
        view(p, eye.subtract(p.position()), to.subtract(p.position()));
    }

    /** One item's own tooltip, large and still. */
    private static void tooltip(net.minecraft.world.item.ItemStack stack) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component.empty()) {
            @Override public void render(net.minecraft.client.gui.GuiGraphics g, int x, int y, float partial) { renderBackground(g); g.renderItem(stack, 24, 40); g.renderTooltip(font, stack, 40, 50); }
            @Override public boolean isPauseScreen() { return false; }
        }));
        DevSelfTest.say("tooltip: " + stack.getTooltipLines(Minecraft.getInstance().player, net.minecraft.world.item.TooltipFlag.NORMAL).stream().map(net.minecraft.network.chat.Component::getString).toList());
    }

    private static void noScreen() { Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(null)); }

    private static void operator(String key, String value) {
        Minecraft.getInstance().execute(() -> org.narutoshinobinations.mod.ModNetworking.CHANNEL.sendToServer(new org.narutoshinobinations.mod.ServerboundAdminPanelPacket("perf", key, value, 0)));
    }

    /** All the player is told, chat and the line over the hotbar. */
    private static void reads(net.minecraftforge.client.event.ClientChatReceivedEvent.System event) {
        DevSelfTest.say("reads" + (event.isOverlay() ? " (over the hotbar): " : ": ") + event.getMessage().getString());
    }

    /** The first eye by the death of a tamed wolf, as a player lives it; then a second one from the serum. */
    private static void wake() {
        SCENES.clear();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(SusanooSelfTestClient::reads);
        String loss = org.narutoshinobinations.mod.PerformanceSettings.MANGEKYOU_LOSS;
        var scroll = new net.minecraft.world.item.ItemStack(org.narutoshinobinations.mod.ModItems.scrollFor(org.narutoshinobinations.mod.ShinobiClan.UCHIHA));
        add(p -> { DevSelfTest.uchiha(p); operator(loss, "0"); look(p, 0, 3.4, 1.9, 1.2); }, 30, null);
        add(p -> tooltip(scroll), 12, "wake_scroll_for_sale");
        add(p -> { noScreen(); operator(loss, "1"); }, 20, null);
        add(p -> tooltip(scroll), 12, "wake_scroll_by_loss");
        add(p -> { noScreen(); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, scroll.copy()); eyesOwn(); }, 10, null);
        add(p -> { DevSelfTest.useHeld(p); DevSelfTest.eyes("scroll used", p); }, 10, "wake_scroll_refused");
        add(p -> { DevSelfTest.tameWolf(p); eyesStand(); look(p, 20, 5.5, 2.2, .9); }, 40, "wake_wolf_tamed");
        add(p -> eyesOwn(), 10, null);
        add(p -> DevSelfTest.killWolf(p, 10), 16, "wake_title");
        add(p -> { }, 30, "wake_title_later");
        add(p -> { DevSelfTest.openEye(p); eyesStand(); look(p, 0, 1.1, 1.66, 1.64); }, 60, "wake_eye");
        add(p -> { eyesOwn(); DevSelfTest.serumTable(p); }, 20, "wake_serum_laid");
        add(p -> DevSelfTest.serumBrew(p), 10, "wake_serum_brewed");
        add(p -> DevSelfTest.serumDrink(p), 14, "wake_serum_drunk");
        add(p -> { DevSelfTest.openEye(p); eyesStand(); look(p, 0, 1.1, 1.66, 1.64); }, 60, "wake_serum_eye");
        add(p -> operator(loss, "0"), 10, null);
    }

    private static boolean ownEyes;
    private static void eyesOwn() { ownEyes = true; Minecraft.getInstance().execute(() -> Minecraft.getInstance().setCameraEntity(Minecraft.getInstance().player)); }
    private static void eyesStand() { ownEyes = false; Minecraft.getInstance().execute(() -> Minecraft.getInstance().setCameraEntity(Minecraft.getInstance().level.getEntity(stand.getId()))); }

    private static void scenes(boolean cut) {
        SCENES.clear();
        float[] high = {0, 4, 8, 10.5F, 12.5F, 20, 84};
        String[] whose = {"", "itachi", "shisui", "sasuke", "madara", "itachi", "madara"};
        if (!cut) {
            for (int s = 1; s <= 6; s++) {
                int n = s;
                double far = high[s] * 1.75 + 2;
                add(p -> { DevSelfTest.susanoo(p, whose[n], n); look(p, 20, far, high[n] * .6, high[n] * .5); }, n == 6 ? 80 : 30, "sus_" + s + "_front");
                add(p -> look(p, 90, far, high[n] * .6, high[n] * .5), 8, "sus_" + s + "_side");
                add(p -> { DevSelfTest.foes(p, org.narutoshinobinations.mod.ModEntities.NARUTO_NPC.get(), 1, n == 6 ? 24 : 2 + n * 1.2, false); look(p, 50, n == 6 ? 130 : far, high[n] * .35, high[n] * .5); }, n == 6 ? 60 : 20, "sus_" + s + "_size");
                if (s == 1 || s == 2) {
                    add(p -> DevSelfTest.susanooSwing(p, true, false), 4, "sus_" + s + "_punch_a");
                    add(p -> DevSelfTest.susanooSwing(p, true, false), 2, "sus_" + s + "_punch_b");
                    add(p -> DevSelfTest.susanooSwing(p, false, false), 20, null);
                } else {
                    add(p -> look(p, n == 6 ? 50 : 60, far, high[n] * .7, high[n] * .5), 8, null);
                    for (int t = 0; t <= 46; t++) add(p -> DevSelfTest.susanooSwing(p, true, false), 1, t % 2 == 0 ? "sus_" + s + "_blow_" + String.format("%02d", t) : null);
                    add(p -> DevSelfTest.susanooSwing(p, false, false), 26, null);
                }
            }
            for (String user : new String[] {"itachi", "sasuke", "obito", "shisui", "izuna", "fugaku", "indra", "shin", "sarada", "naori", "naka", "rai", "baru", "hagoromo"})
                add(p -> { DevSelfTest.susanoo(p, user, 4); look(p, 40, 20, 8, 6); }, 14, "sus_of_" + user);
            return;
        }
        land("before");
        add(p -> { DevSelfTest.susanoo(p, "sasuke", 6); home = p.position(); p.teleportTo(p.getX(), p.getY() + 45, p.getZ()); p.getAbilities().flying = true; p.onUpdateAbilities(); look(p, 30, 125, 45, 45); }, 40, "sus_fly_a");
        add(p -> { }, 8, "sus_fly_b");
        add(p -> { }, 8, "sus_fly_c");
        add(p -> { p.getAbilities().flying = false; p.onUpdateAbilities(); p.teleportTo(home.x, home.y, home.z); DevSelfTest.susanoo(p, "sasuke", 3); eyesOwn(); }, 30, "sus_eyes_3");
        for (int t = 0; t < 12; t++) add(p -> DevSelfTest.susanooSwing(p, true, false), 1, t % 4 == 3 ? "sus_eyes_3_" + t : null);
        add(p -> { DevSelfTest.susanooSwing(p, false, false); DevSelfTest.susanoo(p, "madara", 6); p.getAbilities().flying = false; p.onUpdateAbilities(); }, 40, "sus_eyes_6");
        add(p -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK)), 20, "sus_third_6");
        add(p -> { }, 1, null);
        for (int t = 0; t < 40; t++) { boolean first = t == 0; add(p -> DevSelfTest.susanooSwing(p, false, first), 1, t == 12 || t == 16 || t == 18 || t == 22 || t == 28 || t == 38 ? "sus_cut_back_" + t : null); }
        add(p -> { eyesStand(); view(p, new Vec3(-100, 80, 25), new Vec3(0, 38, 45)); }, 60, "sus_cut_ready");
        for (int t = 0; t < 40; t++) { boolean first = t == 0; add(p -> DevSelfTest.susanooSwing(p, false, first), 1, t == 13 || t == 17 || t == 20 || t == 26 || t == 32 || t == 38 ? "sus_cut_side_" + t : null); }
        for (int t = 0; t < 80; t++) add(p -> DevSelfTest.susanooSwing(p, false, false), 1, null);
        land("after");
        add(p -> { DevSelfTest.susanoo(p, "itachi", 5); look(p, 35, 38, 12, 9); }, 40, "sus_land_5");
        add(p -> { DevSelfTest.susanoo(p, "madara", 6); look(p, 35, 125, 40, 42); }, 40, "sus_land_6");
    }


    /** What is being shown, over the hotbar (mode "uchiha"). */
    private static boolean watch;
    private static net.minecraft.network.chat.Component caption;
    private static int shown;

    private static void name(net.minecraft.network.chat.Component what) {
        int n = ++shown;
        add(p -> caption = net.minecraft.network.chat.Component.literal(n + ".  ").append(what), 1, null);
    }

    private static net.minecraft.network.chat.Component whose(String user, String then) {
        var eye = java.util.Arrays.stream(org.narutoshinobinations.mod.MangekyouType.values()).filter(t -> t.user().equals(user)).findFirst().orElseThrow();
        return org.narutoshinobinations.mod.JutsuType.UCHIHA_SUSANOO.displayComponent().copy().append(" - ").append(eye.displayComponent()).append(then);
    }

    private static void captioned(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (caption != null && mc.player != null && mc.player.tickCount % 10 == 0) mc.gui.setOverlayMessage(caption, false);
    }

    /** Everything of the clan: the Sharingan's, each eye with its powers, the Susanoo. */
    private static void uchiha() {
        SCENES.clear();
        watch = true;
        shown = 0;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(SusanooSelfTestClient::captioned);
        var npc = org.narutoshinobinations.mod.ModEntities.NARUTO_NPC.get();
        var golem = EntityType.IRON_GOLEM;
        add(DevSelfTest::uchiha, 20, null);
        power("itachi", "great_fireball", golem, 3, 14, false, 130, 12, 20, 50, 60, 70, 85);
        power("itachi", "shuriken_prediction", golem, 3, 14, false, 130, 10, 3, 8, 14, 40);
        power("itachi", "eye_contact_genjutsu", npc, 1, 7, false, 120, 8, 4, 20, 50);
        power("itachi", "izanagi", golem, 1, 8, false, 40, 6, 62);
        add(p -> { DevSelfTest.say("izanagi: dies at " + p.getHealth()); p.invulnerableTime = 0; p.hurt(p.damageSources().magic(), 100000); DevSelfTest.say("izanagi: alive " + p.isAlive() + ", health " + p.getHealth()); }, 6, "pow_izanagi_saved");
        add(p -> { }, 50, null);

        face("obito");
        power("obito", "kamui_touch", npc, 1, 1.3, false, 90, 6, 40, 62, 66, 74);
        power("obito", "kamui_long_range", npc, 1, 14, false, 130, 12, 40, 62, 66, 74);
        power("obito", "kamui_intangibility", npc, 1, 6, false, 40, 6, 30, 70);
        add(p -> DevSelfTest.eyeCast(p, "kamui_intangibility"), 70, null);   // solid again
        face("sasuke");
        power("sasuke", "amaterasu_ground", golem, 3, 9, false, 130, 12, 62, 70, 110);
        power("sasuke", "amaterasu_target", golem, 1, 9, false, 130, 10, 62, 70, 110);
        power("sasuke", "kagutsuchi", golem, 3, 14, false, 130, 12, 44, 47, 50, 56);
        face("itachi");
        power("itachi", "tsukuyomi", npc, 1, 9, true, 120, 9, 40, 64, 110);
        face("madara");
        power("madara", "yasaka_magatama", golem, 3, 16, false, 125, 20, 46, 54, 62, 74);
        rest(true);

        float[] high = {0, 4, 8, 10.5F, 12.5F, 20, 84};
        String[] stages = {"", "itachi", "shisui", "sasuke", "madara", "itachi", "madara"};
        for (int s = 1; s <= 6; s++) {
            int n = s;
            name(whose(stages[n], "  " + n + "/6"));
            add(p -> { DevSelfTest.foes(p, npc, 0, 1, false); DevSelfTest.susanoo(p, stages[n], n); look(p, 25, high[n] * 1.75 + 2, high[n] * .6, high[n] * .5); }, n == 6 ? 90 : 50, "uch_stage_" + n);
        }
        for (String user : new String[] {"itachi", "sasuke", "madara", "obito", "shisui", "izuna", "fugaku", "indra", "shin", "sarada", "naori", "naka", "rai", "baru", "hagoromo"}) {
            name(whose(user, ""));
            add(p -> { DevSelfTest.susanoo(p, user, 5); if (user.equals("sasuke")) DevSelfTest.susanooFlames(p); look(p, 60, 42, 13, 10); }, 30, "uch_of_" + user);
            for (int t = 0; t <= 46; t++) add(p -> DevSelfTest.susanooSwing(p, true, false), 1, t == 14 || t == 32 ? "uch_blow_" + user + "_" + t : null);
            add(p -> DevSelfTest.susanooSwing(p, false, false), 14, null);
        }
        for (String user : new String[] {"sasuke", "obito", "itachi"}) {
            boolean mirror = user.equals("itachi");
            name(whose(user, mirror ? "  (Yata)" : ""));
            add(p -> { pitch = mirror ? 0 : 29; DevSelfTest.susanoo(p, user, 5); DevSelfTest.foes(p, golem, 3, 22, false); look(p, mirror ? 40 : 75, 40, 16, 11); }, 40, null);
            for (int t = 0; t <= 44; t++) { int at = t; add(p -> DevSelfTest.susanooLeft(p, at < (mirror ? 36 : 3)), 1, t == 12 || t == 18 || t == 26 ? "uch_left_" + user + "_" + t : null); }
            add(p -> { DevSelfTest.foesLeft(p, "left " + user); pitch = 0; }, 30, null);
        }
        name(whose("madara", "  6/6, Ctrl"));
        add(p -> { DevSelfTest.foes(p, npc, 0, 1, false); DevSelfTest.susanoo(p, "madara", 6); view(p, new Vec3(-120, 80, 25), new Vec3(0, 38, 45)); }, 90, "uch_cut_ready");
        for (int t = 0; t < 40; t++) { boolean first = t == 0; add(p -> DevSelfTest.susanooSwing(p, false, first), 1, t == 13 || t == 20 || t == 32 ? "uch_cut_" + t : null); }
        add(p -> DevSelfTest.susanooSwing(p, false, false), 60, null);
        add(p -> { caption = null; DevSelfTest.susanooAway(p); }, 10, null);
    }

    /** His eye from close by. */
    private static void face(String user) {
        name(java.util.Arrays.stream(org.narutoshinobinations.mod.MangekyouType.values()).filter(t -> t.user().equals(user)).findFirst().orElseThrow().displayComponent());
        add(p -> { DevSelfTest.eye(p, user, false); look(p, 0, 1.1, 1.66, 1.64); }, 40, "eye_" + user);
    }

    private static void power(String user, String jutsu, EntityType<? extends net.minecraft.world.entity.Mob> foe, int n, double off, boolean ai, double angle, double far, int... shots) {
        if (watch) name(org.narutoshinobinations.mod.JutsuType.fromKey("uchiha_" + jutsu).displayComponent());
        add(p -> { DevSelfTest.eye(p, user, false); DevSelfTest.foes(p, foe, n, off, ai); look(p, angle, far, far * .4, 1.5); }, watch ? 30 : 10, null);
        add(p -> DevSelfTest.eyeCast(p, jutsu), 1, null);
        int at = 1;
        for (int t : shots) { add(p -> { }, t - at, "pow_" + jutsu + "_" + t); at = t; }
        add(p -> DevSelfTest.foesLeft(p, jutsu), 40, null);
    }

    private static void eyes() {
        SCENES.clear();
        for (String user : new String[] {"obito", "sasuke", "madara", "itachi", "shisui", "izuna", "fugaku", "indra", "shin", "sarada", "naori", "naka", "rai", "baru", "hagoromo"})
            add(p -> { DevSelfTest.eye(p, user, false); look(p, 0, 1.1, 1.66, 1.64); }, 14, "eye_" + user);
        add(p -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new PerformanceSettingsScreen(null))), 30, "settings");
        add(p -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(null)), 5, null);
        var golem = EntityType.IRON_GOLEM;
        power("sasuke", "kagutsuchi", golem, 3, 14, false, 130, 12, 44, 47, 50, 56);
        power("madara", "yasaka_magatama", golem, 3, 16, false, 125, 20, 46, 54, 62, 74);
        rest(false);
    }

    /** The powers of the eyes of 1.7.0. */
    private static void rest(boolean faces) {
        var golem = EntityType.IRON_GOLEM;
        if (faces) face("indra");
        power("indra", "hinokagutsuchi", golem, 3, 14, false, 130, 14, 44, 48, 54, 64);
        if (faces) face("shin");
        power("shin", "marked_weapons", golem, 1, 12, false, 140, 11, 10, 17, 24, 32, 44);
        if (faces) face("sarada");
        power("sarada", "gravity_orbs", EntityType.HUSK, 5, 14, false, 130, 16, 46, 60, 80, 100, 118);
        if (faces) face("rai");
        power("rai", "eye_lightning", golem, 3, 16, false, 130, 16, 5, 8, 14, 22, 34);
        if (faces) face("shisui");
        power("shisui", "kotoamatsukami", EntityType.HUSK, 3, 8, true, 120, 13, 44, 70, 110);
        if (faces) face("naori");
        power("naori", "izanami", golem, 1, 9, true, 120, 12, 44, 90, 142, 146);
        if (faces) face("fugaku");
        power("fugaku", "suppression", org.narutoshinobinations.mod.ModEntities.NARUTO_NPC.get(), 3, 7, true, 40, 11, 44, 60, 120);
        if (faces) face("naka");
        power("naka", "foresight", EntityType.HUSK, 3, 3, true, 60, 8, 10, 30, 60);
        if (faces) face("baru");
        power("baru", "blood_wrath", golem, 1, 4, false, 60, 7, 5, 9, 26);
        if (faces) face("izuna");
        power("izuna", "brothers_bond", golem, 1, 4, false, 60, 7, 5, 9);
        if (faces) face("hagoromo");
        power("hagoromo", "quell", golem, 1, 8, false, 130, 26, 5, 8, 12);
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server, String mode) {
        boolean gallery = mode.startsWith("gallery"), cut = gallery || mode.equals("susanoocut");
        switch (stage) {
            case 1000 -> {
                mc.options.hideGui = !mode.equals("mangekyouwake") && !mode.equals("uchiha");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.fov().set(60);
                mc.options.renderDistance().set(cut ? 20 : 16);
                if (mode.equals("mangekyou")) eyes();
                else if (mode.equals("uchiha")) uchiha();
                else if (mode.equals("galleryforms")) forms();
                else if (mode.equals("gallerychibaku")) chibaku();
                else if (gallery) gallery();
                else if (mode.equals("susanoosword")) swords();
                else if (mode.equals("amaterasu")) amaterasu();
                else if (mode.equals("susanooleft")) leftHand();
                else if (mode.equals("mangekyouwake")) wake();
                else scenes(cut);
                server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    // the cut may not touch village land: a mountain in the plain overworld
                    var level = cut || mode.equals("amaterasu") || mode.equals("uchiha") ? server.overworld() : p.serverLevel();
                    var peak = cut ? level.findClosestBiome3d(b -> b.is(net.minecraft.world.level.biome.Biomes.STONY_PEAKS) || b.is(net.minecraft.world.level.biome.Biomes.JAGGED_PEAKS) || b.is(net.minecraft.world.level.biome.Biomes.FROZEN_PEAKS), BlockPos.ZERO, 6400, 64, 64) : null;
                    BlockPos spot = peak == null ? p.blockPosition() : peak.getFirst().north(70);
                    DevSelfTest.say("ground: " + peak);
                    level.setDayTime(5000);
                    level.setWeatherParameters(100000, 0, false, false);
                    if (cut) level.getChunk(spot);
                    BlockPos at = new BlockPos(spot.getX(), cut ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot.getX(), spot.getZ()) : FLOOR + 1, spot.getZ());
                    if (!cut) for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) level.setBlock(at.offset(x, -1, z), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 2);
                    p.getAbilities().flying = false;
                    p.onUpdateAbilities();
                    p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
                    stand = EntityType.ARMOR_STAND.create(level);
                    stand.setInvisible(true);
                    stand.setNoGravity(true);
                    look(p, 20, 10, 5, 3);
                    level.addFreshEntity(stand);
                });
                DevSelfTestClient.waitTicks(cut ? 700 : 120);
                return 1001;
            }
            case 1001 -> {
                mc.setCameraEntity(mc.level.getEntity(stand.getId()));
                DevSelfTestClient.waitTicks(20);
                return 1002;
            }
            case 1002 -> {
                if (now != null && now.shot != null) DevSelfTestClient.shot(now.shot);
                now = SCENES.poll();
                if (now == null) {
                    mc.setCameraEntity(mc.player);
                    DevSelfTest.say("susanoo: done, " + mc.getFps() + " fps");
                    return 140;
                }
                Scene scene = now;
                Entity cam = mc.level.getEntity(stand.getId());   // sent anew after it was out of range
                if (!ownEyes && cam != null && cam != mc.getCameraEntity()) mc.setCameraEntity(cam);
                mc.player.setYRot(0);   // the real mouse turns him
                mc.player.setXRot(pitch);
                server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    if (!ownEyes) { p.setYRot(0); p.setXRot(pitch); }   // his client tells it only while it looks out of his own eyes
                    scene.act.accept(p);
                });
                if (scene.ticks > 1) DevSelfTestClient.waitTicks(scene.ticks - 1);
                return 1002;
            }
            default -> { return 140; }
        }
    }
}
