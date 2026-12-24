package org.narutoshinobinations.mod.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.HerbMp;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

import java.util.ArrayDeque;
import java.util.function.BiConsumer;

/**
 * Self-test mode "susanoomp": Susanoo and Mangekyou between two real players, started like "herbmp" (the second client with
 * -PquickPlay). The first client takes the pictures of its own view; the second one, which holds no server, takes one every
 * two seconds while nsn_mp_watch.txt lies in its game folder.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SusanooMpClient {
    private record Scene(BiConsumer<ServerPlayer, ServerPlayer> act, int ticks, String shot) {}
    private static final ArrayDeque<Scene> SCENES = new ArrayDeque<>();
    private static int waited, watched;
    private static Scene now;
    private static float before;

    private SusanooMpClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("susanoomp", SusanooMpClient::step);
        if (Minecraft.getInstance().gameDirectory.toPath().resolve("nsn_mp_watch.txt").toFile().exists()) MinecraftForge.EVENT_BUS.addListener(SusanooMpClient::watch);
    }

    private static void watch(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.player == null || mc.getSingleplayerServer() != null) return;
        mc.options.pauseOnLostFocus = false;
        mc.options.hideGui = true;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (++watched % 40 == 0) Screenshot.grab(mc.gameDirectory, String.format("nsn_guest_%03d.png", watched / 40), mc.getMainRenderTarget(), m -> {});
    }

    private static void add(int ticks, String shot, BiConsumer<ServerPlayer, ServerPlayer> act) { SCENES.add(new Scene(act, ticks, shot)); }

    /** Both on the floor, this far apart, face to face. */
    private static void apart(ServerPlayer host, ServerPlayer guest, double d) {
        ServerLevel l = host.serverLevel();
        BlockPos o = floor;
        host.teleportTo(l, o.getX() + .5, o.getY(), o.getZ() + .5 - d / 2, 0, 0);
        guest.teleportTo(l, o.getX() + .5, o.getY(), o.getZ() + .5 + d / 2, 180, 0);
        for (ServerPlayer p : new ServerPlayer[] {host, guest}) { p.setHealth(p.getMaxHealth()); p.invulnerableTime = 0; }
    }

    private static BlockPos floor;

    private static void hurt(String what, ServerPlayer p) {
        DevSelfTest.say("check " + (p.getHealth() < before ? "PASS" : "FAIL") + " mp_" + what + ": health " + before + " -> " + p.getHealth());
    }

    private static void scenes() {
        SCENES.clear();
        add(60, "mp_plain", (h, g) -> apart(h, g, 30));
        add(60, "mp_guest_sasuke5", (h, g) -> { DevSelfTest.susanoo(g, "sasuke", 5); DevSelfTest.susanoo(h, "madara", 5); });
        for (int t = 0; t < 48; t++) add(1, t % 8 == 4 ? "mp_guest_swings_" + t : null, (h, g) -> DevSelfTest.susanooSwing(g, true, false));
        add(20, null, (h, g) -> { DevSelfTest.susanooSwing(g, false, false); DevSelfTest.susanooAway(h); apart(h, g, 30); DevSelfTest.susanooAim(g, h); before = h.getHealth(); });
        for (int t = 0; t < 30; t++) { int at = t; add(1, t % 4 == 0 ? "mp_guest_bow_" + t : null, (h, g) -> { DevSelfTest.susanooLeft(g, at < 3); }); }
        add(20, null, (h, g) -> hurt("guests_arrow_hits_host", h));
        add(40, null, (h, g) -> { DevSelfTest.susanooAway(g); h.setHealth(h.getMaxHealth()); DevSelfTest.susanoo(h, "madara", 5); apart(h, g, 12); before = g.getHealth(); });
        for (int t = 0; t < 40; t++) add(1, null, (h, g) -> { h.setXRot(45); DevSelfTest.susanooSwing(h, true, false); });
        add(20, null, (h, g) -> { DevSelfTest.susanooSwing(h, false, false); hurt("hosts_sword_hits_guest", g); });
        add(60, "mp_two_complete", (h, g) -> { if (!g.isAlive()) DevSelfTest.say("the guest fell"); DevSelfTest.susanoo(g, "sasuke", 6); DevSelfTest.susanoo(h, "indra", 3); apart(h, g, 180); });
        add(60, "mp_guest_eye_indra", (h, g) -> { DevSelfTest.eye(g, "indra", false); DevSelfTest.eye(h, "naori", false); apart(h, g, 1.4); });
        add(60, "mp_guest_eye_sasuke", (h, g) -> { DevSelfTest.eye(g, "sasuke", true); DevSelfTest.eye(h, "madara", true); });
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> { server.execute(() -> HerbMp.openLan(server)); waited = 0; DevSelfTestClient.waitTicks(20); return 1001; }
            case 1001 -> {
                DevSelfTestClient.waitTicks(20);
                if (HerbMp.joined(server)) { DevSelfTestClient.waitTicks(100); return 1002; }
                if (++waited > 360) { DevSelfTest.say("susanoomp: FAIL nobody joined"); return 140; }
                return 1001;
            }
            case 1002 -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.fov().set(70);
                scenes();
                server.execute(() -> {
                    ServerPlayer h = server.getPlayerList().getPlayers().get(0);
                    floor = new BlockPos(h.getBlockX() + 600, 201, h.getBlockZ());
                    for (int x = -10; x <= 10; x++) for (int z = -100; z <= 100; z++) h.serverLevel().setBlock(floor.offset(x, -1, z), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 2);
                    h.serverLevel().setDayTime(5000);
                    for (ServerPlayer p : server.getPlayerList().getPlayers()) { p.setGameMode(GameType.SURVIVAL); p.setRespawnPosition(p.level().dimension(), floor, 0, true, false); }
                });
                DevSelfTestClient.waitTicks(60);
                return 1003;
            }
            case 1003 -> {
                if (now != null && now.shot != null) DevSelfTestClient.shot(now.shot);
                now = SCENES.poll();
                if (now == null) { DevSelfTest.say("susanoomp: done, players " + server.getPlayerList().getPlayerCount()); return 140; }
                Scene scene = now;
                mc.player.setYRot(0);
                mc.player.setXRot(0);
                server.execute(() -> {
                    var all = server.getPlayerList().getPlayers();
                    if (all.size() > 1) scene.act.accept(all.get(0), all.get(1)); else DevSelfTest.say("susanoomp: FAIL the guest is gone");
                });
                if (scene.ticks > 1) DevSelfTestClient.waitTicks(scene.ticks - 1);
                return 1003;
            }
            default -> { return 140; }
        }
    }
}
