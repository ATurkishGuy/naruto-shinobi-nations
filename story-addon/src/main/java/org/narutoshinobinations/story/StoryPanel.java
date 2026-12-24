package org.narutoshinobinations.story;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import org.narutoshinobinations.mod.ShinobiDimensions;

/**
 * The story panel (HIKAYE_BOLUM5_6_PLAN.md 6), opened with U: the chapters, where to go now, the side stories and,
 * later, the tabs of the chosen path. The server holds everything; the panel only shows it and sends a choice back.
 */
public final class StoryPanel {
    /** Player data: the seal's warmth (the goal tracker) switched off from the panel. */
    static final String NO_TRACK = "NoTrack";
    /** Player data: the path chosen in chapter 5, "red" (war) or "white" (union); empty before. */
    static final String PATH = "Path";
    public static final int CHAPTERS = 7;
    /** "Forty-Two Lanterns", between chapters 3 and 4: it still counts as chapter 3, so no saved number moves. */
    static final String INTERLUDE = "ch3b";

    private StoryPanel() {
    }

    /** The chapter a stage belongs to: "ch3", "ch4_done" -> 3, 4; -1 before the story begins. */
    static int chapter(String stage) {
        if (stage.length() < 3 || !stage.startsWith("ch") || !Character.isDigit(stage.charAt(2))) return -1;
        return stage.charAt(2) - '0';
    }

    static PanelPacket packet(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        String stage = StoryManager.stage(player);
        boolean story = StoryManager.mode(player) == StoryManager.STORY;
        String pending = data.getString("Scene");
        String ended = data.getString("Ended"), path = data.getString(PATH);
        int chapter = ended.isEmpty() ? chapter(stage) : ended.equals("silence") ? 5 : 6;
        boolean done = !ended.isEmpty() || stage.endsWith("_done");
        List<String> objective = new ArrayList<>();
        if (story && !ended.isEmpty()) objective.add("story.panel.voice.end_" + ended);
        else if (story && chapter == 5 && !path.isEmpty()) objective.add("story.panel.voice.5_" + path);
        else if (story && chapter == 5 && StoryManager.flag(player, "voice_refused")) objective.add("story.panel.voice.5_quiet");
        else if (story && chapter >= 0) objective.add("story.panel.voice." + (stage.equals(INTERLUDE) ? "3b" : chapter) + (done ? "_done" : ""));
        if (story) objective.addAll(StoryManager.objectiveLines(player));
        int interlude = stage.equals(INTERLUDE) ? 1 : StoryManager.flag(player, "lanterns_lit") ? 2 : 0;
        return new PanelPacket(story, chapter, interlude, done, objective,
                story && !pending.isEmpty() && StoryScenes.get(pending) != null,
                !data.getBoolean(NO_TRACK), data.getString(PATH), StoryTrack.key(player), waits(player), sideStories(player),
                story && "red".equals(path) ? redRows(player) : story && "white".equals(path) ? StoryUnion.rows(player) : List.of());
    }

    /** "key|hour" for every open quest that waits for an hour (the journal's "Wait" button). */
    private static List<String> waits(ServerPlayer player) {
        if (StoryManager.mode(player) != StoryManager.STORY) return List.of();
        List<String> out = new ArrayList<>(), keys = new ArrayList<>(List.of("main"));
        for (String r : sideStories(player)) keys.add(r.substring(0, r.indexOf('|')));
        for (String key : keys) {
            String hour = StoryTrack.open(player, key) ? StoryTrack.waits(player, key) : "";
            if (!hour.isEmpty()) out.add(key + "|" + hour);
        }
        return out;
    }

    private static List<String> redRows(ServerPlayer player) {
        List<String> rows = new ArrayList<>(StoryRecruits.rows(player));
        rows.addAll(StoryWar.rows(player));
        return rows;
    }

    /** Everything beside the main story: hearts (StoryRomance.rows), errands (StorySide.rows), tales (StoryTale.rows). */
    static List<String> sideStories(ServerPlayer player) {
        if (StoryManager.mode(player) != StoryManager.STORY) return new ArrayList<>();
        List<String> rows = StoryRomance.rows(player);
        rows.addAll(StorySide.rows(player));
        rows.addAll(StoryTale.rows(player));
        return rows;
    }

    static void send(ServerPlayer player) {
        StoryNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet(player));
    }

    static void act(ServerPlayer player, String action) {
        CompoundTag data = StoryManager.data(player);
        long now = player.serverLevel().getGameTime();
        if (data.contains("PanelAt") && now - data.getLong("PanelAt") < 5 && now >= data.getLong("PanelAt")) return;   // a few ticks between requests
        data.putLong("PanelAt", now);
        boolean story = StoryManager.mode(player) == StoryManager.STORY;
        if (action.startsWith("buy|") || action.startsWith("buyorg|")) {   // the organisation page: ryo for who refused
            if (action.startsWith("buy|")) StoryRecruits.buy(player, action.substring(4));
            else StoryRecruits.buyOrg(player, action.substring(7));
            send(player);
            return;
        }
        if (action.startsWith("recruit|")) {   // the organisation page: go after this one
            StoryRecruits.start(player, action.substring(8));
            if (!data.getString("Scene").isEmpty()) return;   // the search began with a scene
            send(player);
            return;
        }
        if (action.startsWith("task|") || action.startsWith("decide|") || action.equals("summit") || action.startsWith("travel|")
                || action.startsWith("help|") || action.equals("request")) {
            if (action.startsWith("task|")) StoryUnion.start(player, action.substring(5));
            else if (action.startsWith("help|")) StoryUnion.help(player, action.substring(5));
            else if (action.startsWith("decide|")) StoryUnion.decide(player, action.substring(7));
            else if (action.equals("summit")) StoryUnion.summit(player);
            else if (action.equals("request")) StoryUnion.takeRequest(player);
            else StoryUnion.travel(player, action.substring(7));
            if (!data.getString("Scene").isEmpty()) return;
            send(player);
            return;
        }
        if (action.equals("declare")) {
            StoryWar.declare(player);
            if (!data.getString("Scene").isEmpty()) return;
            send(player);
            return;
        }
        if (action.startsWith("raid|")) {
            StoryWar.askRaid(player, action.substring(5));
            if (!data.getString("Scene").isEmpty()) return;
            send(player);
            return;
        }
        if (action.startsWith("pick|") || action.startsWith("wait|")) {   // the journal: follow this quest; sit until its hour
            if (story && action.startsWith("pick|")) StoryTrack.pick(player, action.substring(5));
            else if (story && StoryTrack.open(player, action.substring(5))) {
                StoryTrack.rest(player, action.substring(5));
                StoryTrack.send(player);
            }
            send(player);
            return;
        }
        if (action.startsWith("map|")) {   // the map with this quest's mark on it
            if (story) StoryTrack.pick(player, action.substring(4));
            action = "map";
        }
        if (action.startsWith("org|")) {
            if (StoryRecruits.open(player)) StoryRecruits.name(player, action.substring(4));
            send(player);
            return;
        }
        switch (action) {
            case "open" -> {
            }
            case "track" -> {
                if (story) StoryTrack.pick(player, StoryTrack.key(player).equals("main") ? "" : "main");
            }
            case "pending" -> {   // the scene still waiting for an answer, shown again
                String pending = data.getString("Scene");
                StoryScenes.Scene scene = pending.isEmpty() ? null : StoryScenes.get(pending);
                if (story && scene != null) {
                    StoryManager.send(player, scene);   // only shown again: its actions already ran
                    return;
                }
            }
            case "map" -> {
                if (story) {
                    StoryNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StoryManager.MapPacket(StoryManager.marks(player),
                            player.getBlockX(), player.getBlockZ(), ShinobiDimensions.isShinobiWorld(player.level())));
                    return;
                }
            }
            default -> {
                return;   // an action this version does not know
            }
        }
        send(player);
    }

    /** interlude: 0 not met, 1 under way, 2 behind him. */
    public record PanelPacket(boolean story, int chapter, int interlude, boolean chapterDone, List<String> objective, boolean pending,
                              boolean track, String path, String tracked, List<String> waits, List<String> sides, List<String> rows) {
        public static void encode(PanelPacket p, FriendlyByteBuf b) {
            b.writeBoolean(p.story);
            b.writeVarInt(p.chapter);
            b.writeVarInt(p.interlude);
            b.writeBoolean(p.chapterDone);
            b.writeCollection(p.objective, (buf, s) -> buf.writeUtf(s, 256));
            b.writeBoolean(p.pending);
            b.writeBoolean(p.track);
            b.writeUtf(p.path, 16);
            b.writeUtf(p.tracked, 64);
            b.writeCollection(p.waits, (buf, s) -> buf.writeUtf(s, 96));
            b.writeCollection(p.sides, (buf, s) -> buf.writeUtf(s, 128));
            b.writeCollection(p.rows, (buf, s) -> buf.writeUtf(s, 256));
        }

        public static PanelPacket decode(FriendlyByteBuf b) {
            return new PanelPacket(b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readList(buf -> buf.readUtf(256)), b.readBoolean(),
                    b.readBoolean(), b.readUtf(16), b.readUtf(64), b.readList(buf -> buf.readUtf(96)), b.readList(buf -> buf.readUtf(128)), b.readList(buf -> buf.readUtf(256)));
        }

        public static void handle(PanelPacket p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> ClientHandler.panel(p));
            c.get().setPacketHandled(true);
        }
    }

    public record ActionPacket(String action) {
        public static void encode(ActionPacket p, FriendlyByteBuf b) {
            b.writeUtf(p.action, 64);
        }

        public static ActionPacket decode(FriendlyByteBuf b) {
            return new ActionPacket(b.readUtf(64));
        }

        public static void handle(ActionPacket p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                ServerPlayer player = c.get().getSender();
                if (player != null) act(player, p.action);
            });
            c.get().setPacketHandled(true);
        }
    }

    /** Kept apart so a dedicated server never loads client classes. */
    private static final class ClientHandler {
        static void panel(PanelPacket p) {
            org.narutoshinobinations.story.client.StoryPanelScreen.show(p);
        }
    }
}
