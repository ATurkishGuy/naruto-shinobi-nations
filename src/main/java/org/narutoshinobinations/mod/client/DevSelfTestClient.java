package org.narutoshinobinations.mod.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * An in-game self-test for development, so screens and trips can be checked without anyone at the keyboard. It runs
 * only when the game folder holds {@code nsn_selftest.txt} (first line: the world to copy, default "Yeni Dünya").
 * It copies that world to "NSN Selftest" (the original is never opened), plays it: screenshots of the N screen's
 * tabs and the gift team screen, then a real gift trip followed from above with a screenshot at each phase, every
 * step written to {@code nsn_selftest.log}; then it quits. The flag file is removed at the start, so it runs once.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT)
public final class DevSelfTestClient {
    private static final String COPY = "NSN Selftest";
    private static int stage = -1;
    private static int wait;

    /** An add-on step waits this many ticks before the next. */
    public static void waitTicks(int ticks) {
        wait = ticks;
    }
    private static long ticks;
    private static String lastPhase = "";
    private static int visit;
    private static volatile String visiting;
    /** Second line "direct": the player's own world is played (no copy, no gift trip); all test changes are put back. */
    private static boolean direct;
    private static boolean visitZones;
    /** Second line "ranch" (copy only): just the test ranch with the brought kinds (bucket, lead, egg), then quit. */
    private static boolean ranchOnly;
    /** Second line "alchemy" (copy only): pictures of the Alchemy Table and of every tab of the codex and notebook. */
    private static boolean alchemyOnly;
    /** Second line "hire" (copy only): hiring two Akatsuki as Kage, the real hiring screen, the contract running out, a deal haggled. */
    private static boolean hireOnly;
    /** An add-on's own self-test (second line: its name, copy only), stage 1000 on; it returns the next stage (140 ends). */
    public interface Steps {
        int step(int stage, Minecraft mc, MinecraftServer server);
    }

    public static final java.util.Map<String, Steps> ADDON_MODES = new java.util.HashMap<>();
    private static Steps addon;
    private static org.narutoshinobinations.mod.client.AlchemyBookScreen book;
    private static int round;
    private static Boolean pauseWas;

    private DevSelfTestClient() {
    }

    private static Path dir() {
        return Minecraft.getInstance().gameDirectory.toPath();
    }

    /** The "experimental settings" warning on loading the copy would hold an unattended test forever: answer "load" for it. */
    private static void skipLoadWarning(Minecraft mc) {
        if (!(mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen
                || mc.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen)) return;
        for (var child : mc.screen.children()) {
            if (child instanceof net.minecraft.client.gui.components.Button b
                    && b.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents k
                    && java.util.Set.of("selectWorld.backupJoinSkipButton", "gui.proceed", "gui.yes").contains(k.getKey())) {
                DevSelfTest.say("load warning '" + mc.screen.getTitle().getString() + "': pressed " + b.getMessage().getString());
                b.onPress();
                return;
            }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            if (stage == -1) {
                Path flag = dir().resolve("nsn_selftest.txt");
                if (!(mc.screen instanceof TitleScreen) || !Files.isRegularFile(flag)) return;
                java.util.List<String> lines = Files.readAllLines(flag, StandardCharsets.UTF_8);
                String world = lines.stream().findFirst().orElse("").replace("﻿", "").trim();   // a byte-order mark from the editor
                direct = lines.size() > 1 && lines.get(1).trim().equalsIgnoreCase("direct");
                visitZones = lines.size() > 2 && lines.get(2).trim().equalsIgnoreCase("jobs");
                ranchOnly = !direct && lines.size() > 1 && lines.get(1).trim().equalsIgnoreCase("ranch");
                alchemyOnly = !direct && lines.size() > 1 && lines.get(1).trim().equalsIgnoreCase("alchemy");
                hireOnly = !direct && lines.size() > 1 && lines.get(1).trim().equalsIgnoreCase("hire");
                addon = direct || lines.size() < 2 ? null : ADDON_MODES.get(lines.get(1).trim().toLowerCase(java.util.Locale.ROOT));
                DevSelfTest.broughtKinds = ranchOnly;
                if (world.isEmpty()) world = "Yeni Dünya";
                Files.delete(flag);
                DevSelfTest.log = dir().resolve("nsn_selftest.log");
                Files.deleteIfExists(DevSelfTest.log);
                if (direct) {
                    DevSelfTest.say("playing world '" + world + "' itself");
                    stage = 0;
                    mc.createWorldOpenFlows().loadLevel(mc.screen, world);
                    return;
                }
                Path saves = dir().resolve("saves"), from = saves.resolve(world);
                String copyName = lines.size() > 1 && lines.get(1).trim().equalsIgnoreCase("playthrough")
                        ? "NSN Story Playthrough " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                        : COPY;
                Path to = saves.resolve(copyName);
                DevSelfTest.say("copying world '" + world + "' to '" + copyName + "'");
                if (Files.exists(to) && lines.size() > 1 && lines.get(1).trim().equalsIgnoreCase("playthrough")) {
                    throw new IOException("refusing to overwrite existing playthrough world '" + copyName + "'");
                }
                if (Files.exists(to)) try (Stream<Path> old = Files.walk(to)) {
                    old.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
                }
                try (Stream<Path> all = Files.walk(from)) {
                    for (Path p : (Iterable<Path>) all::iterator) {
                        if (p.getFileName().toString().equals("session.lock")) continue;
                        Path target = to.resolve(from.relativize(p).toString());
                        if (Files.isDirectory(p)) Files.createDirectories(target);
                        else Files.copy(p, target);
                    }
                }
                if (lines.size() > 2 && lines.get(2).trim().equalsIgnoreCase("fresh")) {   // third line "fresh": the copy forgets its player, a new character joins
                    java.io.File dat = to.resolve("level.dat").toFile();
                    net.minecraft.nbt.CompoundTag level = net.minecraft.nbt.NbtIo.readCompressed(dat);
                    level.getCompound("Data").remove("Player");
                    net.minecraft.nbt.NbtIo.writeCompressed(level, dat);
                    Files.deleteIfExists(to.resolve("playerdata").resolve(mc.getUser().getProfileId() + ".dat"));
                    DevSelfTest.say("the copy forgot its player: a new character joins");
                }
                stage = 0;
                mc.createWorldOpenFlows().loadLevel(mc.screen, copyName);
                return;
            }
            if (mc.player == null || mc.level == null) {
                skipLoadWarning(mc);
                return;
            }
            ticks++;
            // the window losing focus pauses a single-player world: everything stood still while the test watched
            if (pauseWas == null) pauseWas = mc.options.pauseOnLostFocus;
            mc.options.pauseOnLostFocus = false;
            if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
            if (wait > 0) {
                wait--;
                return;
            }
            MinecraftServer server = mc.getSingleplayerServer();
            switch (stage) {
                case 0 -> {   // the player's own window (1920 x 1009 at GUI scale 2), then let the world settle
                    mc.getWindow().setWindowed(1920, 1009);
                    wait = 200;
                    stage++;
                }
                case 1 -> {
                    server.execute(() -> {
                        DevSelfTest.remember(server);
                        DevSelfTest.jobs(server, "at start");
                        if (!direct && !ranchOnly && !alchemyOnly && !hireOnly && addon == null) DevSelfTest.prepare(server);
                    });
                    wait = 60;
                    stage = ranchOnly ? 120 : alchemyOnly ? 200 : hireOnly ? 300 : addon != null ? 1000 : stage + 1;
                }
                case 2 -> { WorkforceScreen.openTab("all"); wait = 60; stage++; }
                case 3 -> { shot("n_people"); WorkforceScreen.openTab("farm"); wait = 60; stage++; }
                case 4 -> { shot("n_farm"); WorkforceScreen.openTab("mine"); wait = 60; stage++; }
                case 5 -> { shot("n_mine"); WorkforceScreen.openTab("repair"); wait = 80; stage++; }
                case 6 -> { shot("n_repair"); WorkforceScreen.openTab("courier"); wait = 60; stage++; }
                case 7 -> {
                    shot("n_courier");
                    mc.setScreen(null);
                    if (direct) {   // third line "jobs": the work zones are visited too (six minutes more)
                        stage = visitZones ? 99 : 110;
                        return;
                    }
                    if (!DevSelfTest.targetKey.isEmpty()) {
                        GiftSendScreen.open(DevSelfTest.targetKey, DevSelfTest.targetName, "gift_iron", 3);
                        wait = 60;
                    }
                    stage++;
                }
                case 8 -> {
                    if (!DevSelfTest.targetKey.isEmpty()) shot("gift_pick");
                    mc.setScreen(null);
                    if (DevSelfTest.targetKey.isEmpty()) {
                        DevSelfTest.say("no target: trip skipped");
                        stage = 99;
                    } else {
                        server.execute(() -> DevSelfTest.send(server));
                        wait = 20;
                        stage++;
                    }
                }
                case 9 -> {   // follow the trip, a picture at each new phase, three minutes at most
                    server.execute(() -> DevSelfTest.watch(server));
                    String phase = DevSelfTest.phase;
                    if (!phase.equals(lastPhase)) {
                        lastPhase = phase;
                        wait = 30;
                        stage = 10;
                        return;
                    }
                    wait = 20;
                    if (DevSelfTest.done || DevSelfTest.caravan == 0 || ticks > 20 * 60 * 5) stage = 99;
                }
                case 10 -> { shot("trip_" + lastPhase.replace('+', '_')); stage = 9; }
                case 99 -> {   // each work zone in turn: its land loaded, the workers at it for ten seconds, a picture
                    visit = 0;
                    stage = 95;
                }
                case 95 -> {
                    final int n = visit;
                    server.execute(() -> visiting = DevSelfTest.visit(server, n));
                    wait = 1400;   // over a minute: long enough for a worker to take its goods to the chest
                    stage = 96;
                }
                case 96 -> {
                    if (visiting == null) {
                        stage = 97;
                        return;
                    }
                    shot("zone_" + visit + "_" + visiting);
                    final String here = visiting;
                    server.execute(() -> DevSelfTest.jobs(server, "at " + here));
                    visit++;
                    stage = 95;
                }
                case 97 -> {
                    if (direct) {
                        stage = 110;
                        return;
                    }
                    server.execute(() -> DevSelfTest.jobs(server, "at the end"));
                    wait = 10;
                    stage = 98;
                }
                // the repairers at work for two minutes
                case 110 -> { server.execute(() -> DevSelfTest.repairStart(server)); round = 0; wait = 100; stage = 111; }
                case 111 -> {
                    final int r = round;
                    server.execute(() -> DevSelfTest.repairReport(server, "after " + r * 15 + " s"));
                    if (round == 2 || round == 8) shot("repair_" + round);
                    round++;
                    wait = 300;
                    if (round > 8) stage = 120;
                }
                // a test ranch for a hundred seconds
                case 120 -> { server.execute(() -> DevSelfTest.ranchStart(server)); round = 0; wait = 60; stage = 121; }
                case 121 -> {
                    final int r = round;
                    server.execute(() -> DevSelfTest.follow(server, "after " + r * 10 + " s", false));
                    if (round == 1 || round == 10 || (ranchOnly && (round == 4 || round == 7))) shot("ranch_" + round);
                    round++;
                    wait = 200;
                    if (round > 10 || DevSelfTest.testZone == 0) stage = ranchOnly ? 140 : 130;
                }
                // a test gatherer followed out for two and a half minutes
                case 130 -> { server.execute(() -> DevSelfTest.gatherStart(server)); round = 0; wait = 40; stage = 131; }
                case 131 -> {
                    final int r = round;
                    server.execute(() -> DevSelfTest.follow(server, "after " + r * 10 + " s", true));
                    if (round == 3 || round == 15) shot("gather_" + round);
                    round++;
                    wait = 200;
                    if (round > 15) stage = 140;
                }
                // the alchemy screens
                case 200 -> { server.execute(() -> DevSelfTest.openTable(server)); wait = 40; stage = 201; }
                case 201 -> {
                    shot("alchemy_table");
                    book = new org.narutoshinobinations.mod.client.AlchemyBookScreen(new org.narutoshinobinations.mod.AlchemyItems.OpenBook(true,
                            java.util.List.of(), 150, 110, 30, java.util.List.of("nara:70", "hyuga:100")));
                    mc.setScreen(book);
                    round = 0;
                    wait = 20;
                    stage = 202;
                }
                case 202 -> {   // every tab of the codex
                    book.showTab(round);
                    wait = 10;
                    stage = 203;
                }
                case 203 -> {
                    shot("codex_tab_" + round);
                    round++;
                    wait = 5;
                    stage = round < 6 ? 202 : 204;
                }
                case 204 -> {   // the notebook of someone who has found little
                    book = new org.narutoshinobinations.mod.client.AlchemyBookScreen(new org.narutoshinobinations.mod.AlchemyItems.OpenBook(false,
                            java.util.List.of("separating_salt", "hint:uchiha", "catalyst:senju", "seen:uchiha", "seen:senju"), 100, 0, 3, java.util.List.of()));
                    mc.setScreen(book);
                    book.showTab(2);
                    wait = 20;
                    stage = 205;
                }
                case 205 -> { shot("notebook_recipes"); book.showTab(4); wait = 10; stage = 206; }
                case 206 -> {
                    shot("notebook_catalysts");
                    // the quests tab of an apprentice halfway, then a mentor talking, then the hiring screen
                    book = new org.narutoshinobinations.mod.client.AlchemyBookScreen(new org.narutoshinobinations.mod.AlchemyItems.OpenBook(false,
                            java.util.List.of("title:1", "separating_salt", "made:separating_salt", "seen:uchiha", "done:corpse"), 100, 0, 9, java.util.List.of()));
                    mc.setScreen(book);
                    book.showTab(1);
                    wait = 20;
                    stage = 207;
                }
                case 207 -> {
                    shot("notebook_quests");
                    mc.setScreen(new MentorDialogueScreen(new org.narutoshinobinations.mod.AlchemyMentor.Dialogue(-1, "Tsunade", "leaf",
                            java.util.List.of("mentor.leaf.intro.2", "mentor.leaf.intro.3"), java.util.List.of("learn"))));
                    wait = 120;
                    stage = 208;
                }
                case 208 -> {
                    shot("mentor_dialogue");
                    if (mc.screen != null) {
                        mc.screen.mouseClicked(0, 0, 0);
                        mc.screen.mouseClicked(0, 0, 0);
                        mc.screen.mouseClicked(0, 0, 0);
                        mc.screen.mouseClicked(0, 0, 0);
                    }
                    wait = 20;
                    stage = 209;
                }
                case 209 -> {
                    shot("mentor_choices");
                    java.util.List<String> members = new java.util.ArrayList<>(java.util.List.of(
                            "akatsuki:itachi:0", "akatsuki:kisame:3", "akatsuki:deidara:0", "akatsuki:sasori:2",
                            "akatsuki:hidan:1", "akatsuki:kakuzu:0", "akatsuki:pain:0", "akatsuki:konan:0",
                            "akatsuki:obito:0", "akatsuki:zetsu:0", "swordsmen:kisame:3", "swordsmen:suigetsu:3",
                            "taka:suigetsu:3"));
                    for (var variant : org.narutoshinobinations.mod.ShinobiHire.Org.SOUND.members) {
                        members.add("sound:" + variant.key() + (variant == NarutoNpcVariant.SUIGETSU ? ":3" : ":0"));
                    }
                    mc.setScreen(new HireScreen(new org.narutoshinobinations.mod.ShinobiHire.Screen(true, 24000,
                            members, java.util.List.of("akatsuki:23:kisame", "sound:30:suigetsu"))));
                    wait = 20;
                    stage = 210;
                }
                case 210 -> { shot("hire_screen"); mc.setScreen(null); stage = 140; }
                // hiring and a deal in the real world
                case 300 -> { server.execute(() -> DevSelfTest.hireSetup(server)); wait = 80; stage = 301; }
                case 301 -> { server.execute(() -> DevSelfTest.hireStart(server)); wait = 160; stage = 302; }
                case 302 -> { shot("hire_world"); server.execute(() -> DevSelfTest.hireReport(server)); wait = 40; stage = 303; }
                case 303 -> { shot("hire_real_screen"); mc.setScreen(null); server.execute(() -> DevSelfTest.hireExpire(server)); wait = 360; stage = 304; }
                case 304 -> { shot("hire_expired"); server.execute(() -> DevSelfTest.hireGone(server)); wait = 20; stage = 305; }
                case 305 -> { server.execute(() -> DevSelfTest.dealStart(server)); wait = 30; stage = 306; }
                case 306 -> { mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen("")); wait = 10; stage = 307; }
                case 307 -> { shot("deal_offer"); mc.setScreen(null); server.execute(() -> DevSelfTest.dealHaggle(server)); wait = 30; stage = 308; }
                case 308 -> { server.execute(() -> DevSelfTest.dealSettle(server)); wait = 30; stage = 309; }
                case 309 -> { mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen("")); wait = 10; stage = 310; }
                case 310 -> { shot("deal_done"); mc.setScreen(null); server.execute(() -> DevSelfTest.hireRestore(server)); stage = 140; }
                case 140 -> {
                    server.execute(() -> {
                        DevSelfTest.restore(server);
                        DevSelfTest.jobs(server, "at the end");
                    });
                    wait = 60;
                    stage = 98;
                }
                case 98 -> {
                    DevSelfTest.say("self-test over");
                    if (pauseWas != null) mc.options.pauseOnLostFocus = pauseWas;   // the player's own setting back
                    stage = 100;
                    if (Files.exists(dir().resolve("nsn_selftest_keep"))) {   // the game stays open: back to the title, where the next flag file starts the next test
                        mc.level.disconnect();
                        mc.clearLevel(new net.minecraft.client.gui.screens.GenericDirtMessageScreen(net.minecraft.network.chat.Component.translatable("menu.savingLevel")));
                        mc.setScreen(new TitleScreen());
                        stage = -1;
                        ticks = 0;
                        wait = 0;
                        pauseWas = null;
                    } else mc.stop();
                }
                default -> {
                    if (addon != null && stage >= 1000) stage = addon.step(stage, mc, server);
                }
            }
        } catch (Exception error) {
            DevSelfTest.say("ERROR " + error);
            stage = direct && stage < 140 ? 140 : 99;   // in the player's world: always put things back
        }
    }

    /** Clicks the open screen n times (each click finishes a page or turns it). */
    public static void click(int n) {
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < n && mc.screen != null; i++) {
            mc.screen.mouseClicked(1, 1, 0);
            mc.screen.tick();
        }
    }

    public static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "nsn_" + name + ".png", mc.getMainRenderTarget(), message -> DevSelfTest.say("screenshot " + name));
    }
}
