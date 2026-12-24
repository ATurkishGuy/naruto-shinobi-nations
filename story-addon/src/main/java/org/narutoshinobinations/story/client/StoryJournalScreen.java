package org.narutoshinobinations.story.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.story.StoryNetworking;
import org.narutoshinobinations.story.StoryPanel;

/**
 * The quest journal (user, 3 and 22 Dec 2026: "like The Witcher: pick a quest and the game shows the way to it"). On the
 * left the quests under headings that fold; a click on an open quest follows it at once (StoryTrack), and the marker, the
 * words at the screen's edge and the map turn to it. On the right its page: what has happened, what to do now with its
 * progress, and "Wait" when it needs an hour. It reads the story panel's data (StoryPanel.PanelPacket).
 */
public final class StoryJournalScreen extends Screen {
    private static final int SHADE = 0xD0080605, PAGE = 0xF5161210, PAGE_LIGHT = 0xFF211B16, FRAME = 0xFF6E5836, FRAME_DARK = 0xFF3A2E1E,
            GOLD = 0xFFD9B66C, TEXT = 0xFFE4D9C4, DIM = 0xFF968B79, RED = 0xFFD8503F, PICK = 0x50D9B66C;
    private static final int ROW = 14;
    private static final List<String> GROUPS = List.of("main", "tale", "path", "side", "heart", "done", "failed");
    /** The journal was asked for with its key: the next panel data may open it. */
    private static boolean asked;
    /** Headings folded shut, kept while the game runs; what is over starts folded. */
    private static final Set<String> FOLDED = new HashSet<>(Set.of("done", "failed"));

    /** key: what the server calls it ("main", "rom_x", "side_x", "tale_x", "task|x", "recruit|x"), "" for one that is over. */
    private record Quest(String group, String key, Component title, Component where, List<Component> story, List<Component> goals, int points, boolean heart) {
    }

    /** One line of the list: a heading (quest -1) or a quest. */
    private record Row(String group, int quest, int count) {
    }

    private StoryPanel.PanelPacket data;
    private final List<Quest> quests = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final Map<String, String> waits = new HashMap<>();
    private int picked, scroll, pageScroll, pageHeight;

    private StoryJournalScreen(StoryPanel.PanelPacket data) {
        super(ModText.text("story.journal.title"));
        this.data = data;
        build();
        for (int i = 0; i < quests.size(); i++) if (!data.tracked().isEmpty() && followed(quests.get(i))) picked = i;   // opens on the quest being followed
    }

    static void request() {
        asked = true;
        send("open");
    }

    private static void send(String action) {
        StoryNetworking.CHANNEL.sendToServer(new StoryPanel.ActionPacket(action));
    }

    /** Panel data from the server: true when the journal took it (refreshed in place, or opened because it was asked for). */
    static boolean take(StoryPanel.PanelPacket data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof StoryJournalScreen open) {
            open.data = data;
            open.build();
            open.rebuildWidgets();
            return true;
        }
        if (asked && mc.screen == null) {
            asked = false;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.8F));
            mc.setScreen(new StoryJournalScreen(data));
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- the quests, from the panel data

    private void build() {
        String keep = picked < quests.size() ? quests.get(picked).key() + quests.get(picked).title().getString() : "";
        quests.clear();
        waits.clear();
        for (String w : data.waits()) waits.put(w.substring(0, w.indexOf('|')), w.substring(w.indexOf('|') + 1));
        List<Quest> done = new ArrayList<>();
        if (data.story() && data.chapter() >= 0) main(done);
        for (String side : data.sides()) {
            String[] p = side.split("\\|", -1);
            if (p[0].startsWith("tale_") && p.length >= 5) tale(p, done);
            else if (p[0].startsWith("side_") && p.length >= 6) side(p, done);
            else if (p[0].startsWith("rom_") && p.length >= 9) heart(p, done);
        }
        for (String row : data.rows()) path(row.split("\\|", -1), done);
        quests.addAll(done);
        quests.sort(java.util.Comparator.comparingInt(q -> GROUPS.indexOf(q.group())));
        picked = Math.max(0, Math.min(picked, quests.size() - 1));
        for (int i = 0; i < quests.size(); i++) if ((quests.get(i).key() + quests.get(i).title().getString()).equals(keep)) picked = i;
        rows();
    }

    private void rows() {
        rows.clear();
        for (String group : GROUPS) {
            int n = (int) quests.stream().filter(q -> q.group().equals(group)).count();
            if (n == 0) continue;
            rows.add(new Row(group, -1, n));
            if (!FOLDED.contains(group)) for (int i = 0; i < quests.size(); i++) if (quests.get(i).group().equals(group)) rows.add(new Row(group, i, 0));
        }
    }

    private void main(List<Quest> done) {
        List<Component> story = new ArrayList<>(), goals = new ArrayList<>();
        for (String entry : data.objective()) {
            if (entry.startsWith("story.panel.voice.")) story.add(StoryScreen.text(entry));
            else goals.add(StoryScreen.text(entry));
        }
        int ch = data.chapter();
        for (int i = 0; i <= ch; i++) {   // what he knows of his own story so far, a page for each chapter
            String c = i == 6 && !data.path().isEmpty() ? i + "." + data.path() : "" + i;
            Component title = ModText.text("story.panel.chapter", i, ModText.text("story.panel.ch." + c));
            if (i < ch || data.interlude() == 1 || data.chapterDone() && ch >= 6) done.add(new Quest("done", "", title, ModText.text("story.journal.where_main"), List.of(ModText.text("story.journal.ch." + c)), List.of(), 0, false));
            else {
                story.add(0, ModText.text("story.journal.now." + c));
                quests.add(new Quest("main", "main", title, ModText.text("story.journal.where_main"), story, goals, 0, false));
            }
            if (i != 3 || data.interlude() == 0) continue;
            title = ModText.text("story.panel.interlude", ModText.text("story.panel.ch.3b"));
            if (data.interlude() == 2) done.add(new Quest("done", "", title, ModText.text("story.journal.where_main"), List.of(ModText.text("story.journal.ch.3b")), List.of(), 0, false));
            else {
                story.add(0, ModText.text("story.journal.now.3b"));
                quests.add(new Quest("main", "main", title, ModText.text("story.journal.where_main"), story, goals, 0, false));
            }
        }
    }

    /** "tale_<id>|state|objective|log pages|x|z" (StoryTale.rows). */
    private void tale(String[] p, List<Quest> done) {
        String base = "story.tale." + p[0].substring(5);
        int state = Integer.parseInt(p[1]);
        List<Component> story = new ArrayList<>();
        story.add(ModText.text(base + ".rumour"));
        for (String page : p[3].split(",")) if (!page.isEmpty()) story.add(ModText.text(base + ".log." + page));
        List<Component> goals = new ArrayList<>();
        if (state == 1) goals.add(ModText.text(base + ".go"));
        else if (state == 2 && !p[2].isEmpty()) goals.add(StoryWay.goal("story.objective." + p[2] + "|#|#"));
        distance(goals, p, 4);
        (state > 2 ? done : quests).add(new Quest(state == 4 ? "failed" : state == 3 ? "done" : "tale", state > 2 ? "" : p[0],
                ModText.text(base + ".title"), ModText.text(base + ".where"), story, goals, 0, false));
    }

    /** "rom_<id>|state|points|stage|q|-|0|heart|x|z" (StoryRomance.rows). */
    private void heart(String[] p, List<Quest> done) {
        String id = p[0].substring(4);
        int points = Integer.parseInt(p[2]), stage = Integer.parseInt(p[3]), q = Integer.parseInt(p[4]);
        Component name = ModText.text("story.rom." + id + ".name");
        Component you = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getName() : Component.empty();
        String heart = p[7], rq = "story.rom." + id + ".j";   // her own three quests (story_romance.py)
        for (int n = 1; n <= 3; n++) {
            if (q >= n * 2) done.add(new Quest("done", "", ModText.text(rq + n + ".title", you), name, List.of(ModText.text(rq + n + ".story", you)), List.of(), points, false));
        }
        if (stage < 0) {
            done.add(new Quest("failed", "", name, name, List.of(ModText.text("story.journal.parted." + stage, name)), List.of(), points, true));
            return;
        }
        List<Component> goals = new ArrayList<>();
        Component title = name, story = ModText.text("story.journal.bond.story", name);
        if (heart.startsWith("date")) goals.add(ModText.text("story.rom." + id + "." + heart + ".goal", name));   // her date (ROMANCE_PLAN §6.2)
        if (q % 2 == 1) {   // an errand under way
            int n = (q + 1) / 2;
            title = ModText.text(rq + n + ".title", you);
            story = ModText.text(rq + n + ".story", you);
            goals.add(ModText.text(rq + n + ".goal", you));
        } else if (goals.isEmpty()) {
            String next = points < 0 ? "cold" : (q == 0 || (q == 2 && points >= 10) || (q == 4 && points >= 20)) ? "ask"
                    : stage == 3 && points >= 90 ? "propose" : stage < 3 && points >= 30 ? "confess" : stage == 5 ? "married" : "know";
            goals.add(ModText.text("story.journal.bond." + next, name));
        }
        if (!heart.isEmpty() && !heart.startsWith("date")) goals.add(0, ModText.text("story.journal.bond." + heart, name));
        if (heart.equals("crisis") || heart.equals("repair") || points < 0) goals.add(ModText.text("story.rom." + id + ".makeup_hint", name));
        if (p.length > 9 && !p[8].isEmpty() && Minecraft.getInstance().player != null) {
            goals.add(ModText.text("story.journal.where_her", name, far(p, 8), dir(p, 8)));
        }
        quests.add(new Quest("heart", p[0], title, name, List.of(story), goals, points, true));
    }

    /** "side_<id>|state|q|steps|fallen|x|z": the finished steps go to "done", the open one (or the walk back to the giver) to "side". */
    private void side(String[] p, List<Quest> done) {
        String id = p[0].substring(5), base = "story.side." + id;
        int q = Integer.parseInt(p[2]), steps = Integer.parseInt(p[3]);
        Component title = ModText.text(base + ".title"), where = ModText.text(base + ".where");
        List<Component> story = new ArrayList<>(List.of(ModText.text(base + ".story")));
        for (int n = 1; n <= steps; n++) if (q >= n * 2 - 1) story.add(ModText.text(base + ".j" + n + ".story"));
        if (p[4].equals("1")) {
            story.add(ModText.text("story.side.pupil.fallen"));
            done.add(new Quest("failed", "", title, where, story, List.of(), 0, false));
            return;
        }
        if (q >= steps * 2) {
            done.add(new Quest("done", "", title, where, story, List.of(), 0, false));
            return;
        }
        List<Component> goals = new ArrayList<>(List.of(ModText.text(q % 2 == 1 ? base + ".j" + (q + 1) / 2 + ".goal" : base + ".next")));
        distance(goals, p, 5);
        quests.add(new Quest("side", p[0], title, where, story, goals, 0, false));
    }

    /** The chosen road's own tasks: "ut|id|state" (the White Road), "rec|id|state|variant|..." (the Red Road's recruits). */
    private void path(String[] p, List<Quest> done) {
        if (p[0].equals("ut") && p.length >= 3) {
            Quest q = new Quest(p[2].equals("done") ? "done" : "path", p[2].equals("done") ? "" : "task|" + p[1], ModText.text("story.ut." + p[1] + ".title"),
                    ModText.text("story.panel.war.village." + p[1].substring(0, p[1].indexOf('_'))), List.of(ModText.text("story.journal.path.white")),
                    p[2].equals("active") || p[2].equals("done") ? List.of() : List.of(ModText.text("story.journal.path.begin")), 0, false);
            if (p[2].equals("active")) return;   // under way: it is the main story's goal now, shown there
            (p[2].equals("done") ? done : quests).add(q);
        } else if (p[0].equals("rec") && p.length >= 4 && (p[2].isEmpty() || p[2].equals("found") || p[2].equals("joined") || p[2].equals("refused") || p[2].equals("dead"))) {
            boolean whole = p[1].startsWith("org_"), over = !p[2].isEmpty() && !p[2].equals("found");
            Component name = whole ? ModText.text("story.panel.org.whole", ModText.text("story.panel.org.group." + p[1].substring(4))) : ModText.text("npc." + p[3]);
            if (data.rows().stream().anyMatch(r -> r.startsWith("org|") && r.endsWith("|" + p[1]))) return;   // being sought: the main story's goal
            if (data.rows().stream().anyMatch(r -> r.startsWith("war|") && !r.startsWith("war||"))) return;   // the war began: no more recruits
            (over ? done : quests).add(new Quest(p[2].equals("joined") ? "done" : over ? "failed" : "path", over ? "" : "recruit|" + p[1], name,
                    ModText.text("story.panel.tab.red"), List.of(ModText.text("story.journal.path.red")),
                    List.of(over ? ModText.text("story.panel.org.state." + p[2]) : ModText.text("story.journal.path.begin")), 0, false));
        }
    }

    private static void distance(List<Component> goals, String[] p, int i) {
        if (p.length > i + 1 && !p[i].isEmpty() && Minecraft.getInstance().player != null) goals.add(ModText.text("story.journal.where_goal", far(p, i), dir(p, i)));
    }

    private static int far(String[] p, int i) {
        var player = Minecraft.getInstance().player;
        return (int) Math.hypot(Integer.parseInt(p[i]) - player.getBlockX(), Integer.parseInt(p[i + 1]) - player.getBlockZ());
    }

    private static Component dir(String[] p, int i) {
        var player = Minecraft.getInstance().player;
        double dx = Integer.parseInt(p[i]) - player.getBlockX(), dz = Integer.parseInt(p[i + 1]) - player.getBlockZ();
        return ModText.text("story.dir." + Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45.0D), 8));   // as StoryManager.objectiveLines
    }

    private boolean followed(Quest q) {
        return !q.key().isEmpty() && q.key().equals(data.tracked());
    }

    // ---------------------------------------------------------------- layout

    /** x, y, width, height, the list's width. */
    private int[] box() {
        int w = Math.min(560, width - 12), h = Math.min(330, height - 12);
        return new int[]{(width - w) / 2, (height - h) / 2, w, h, Math.max(118, w * 36 / 100)};
    }

    private Quest current() {
        return picked >= 0 && picked < quests.size() ? quests.get(picked) : null;
    }

    @Override
    protected void init() {
        int[] b = box();
        Quest q = current();
        if (q == null || q.key().isEmpty()) return;
        int x = b[0] + b[4] + 22, y = b[1] + b[3] - 28, room = b[0] + b[2] - 12 - x;
        List<Button.Builder> all = new ArrayList<>();
        if (q.key().contains("|")) all.add(Button.builder(ModText.text("story.journal.begin"), c -> {
            send(q.key());
            onClose();
        }));
        else {
            all.add(Button.builder(ModText.text(followed(q) ? "story.journal.unfollow" : "story.journal.follow"), c -> send("pick|" + (followed(q) ? "" : q.key()))));
            all.add(Button.builder(ModText.text("story.panel.map"), c -> send("map|" + q.key())));
            if (waits.containsKey(q.key())) all.add(Button.builder(ModText.text("story.journal.wait." + waits.get(q.key())), c -> {
                send("wait|" + q.key());
                onClose();
            }));
            if (q.group().equals("main") && data.pending()) all.add(Button.builder(ModText.text("story.journal.pending"), c -> send("pending")));
        }
        int w = Math.min(130, (room - (all.size() - 1) * 4) / all.size());
        for (int i = 0; i < all.size(); i++) addRenderableWidget(new Plate(all.get(i).bounds(x + i * (w + 4), y, w, 18)));
    }

    /** A button in the book's own colours. */
    private static final class Plate extends Button {
        Plate(Builder builder) {
            super(builder);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            boolean lit = isHoveredOrFocused();
            g.fill(getX(), getY(), getX() + width, getY() + height, lit ? 0xFF4A3A22 : 0xFF2A2118);
            g.renderOutline(getX(), getY(), width, height, lit ? GOLD : FRAME);
            renderScrollingString(g, Minecraft.getInstance().font, 4, lit ? 0xFFFFE9B0 : TEXT);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, SHADE);
        int[] b = box();
        int x = b[0], y = b[1], w = b[2], h = b[3], listW = b[4];
        g.fill(x, y, x + w, y + h, PAGE);
        frame(g, x, y, w, h, FRAME);
        frame(g, x + 3, y + 3, w - 6, h - 6, FRAME_DARK);
        // the heading, between two gold rules with a diamond at each end
        int tw = font.width(title);
        g.drawString(font, title, x + (w - tw) / 2, y + 9, GOLD, false);
        rule(g, x + 14, x + (w - tw) / 2 - 8, y + 13);
        rule(g, x + (w + tw) / 2 + 8, x + w - 14, y + 13);
        int top = y + 26, listX = x + 10, listEnd = y + h - 12;
        g.fill(listX - 2, top - 2, listX + listW + 2, listEnd + 2, PAGE_LIGHT);
        g.fill(listX + listW + 6, top, listX + listW + 7, listEnd, FRAME);
        if (quests.isEmpty()) {
            wrap(g, ModText.text("story.journal.empty"), listX + listW + 18, top, w - listW - 40, DIM);
            super.render(g, mx, my, partial);
            return;
        }
        int hover = rowAt(mx, my);
        g.enableScissor(listX, top - 2, listX + listW, listEnd);
        for (int i = 0; i < rows.size(); i++) {
            int ly = top + i * ROW - scroll;
            if (ly < top - ROW || ly > listEnd) continue;
            Row row = rows.get(i);
            if (row.quest() < 0) {
                g.fill(listX, ly, listX + listW, ly + ROW - 1, i == hover ? 0x30D9B66C : 0x18D9B66C);
                fold(g, listX + 4, ly + 3, FOLDED.contains(row.group()));
                String n = String.valueOf(row.count());
                g.drawString(font, cut(ModText.text("story.journal.group." + row.group()).getString(), listW - 26 - font.width(n)), listX + 14, ly + 3, GOLD, false);
                g.drawString(font, n, listX + listW - 5 - font.width(n), ly + 3, DIM, false);
                continue;
            }
            Quest q = quests.get(row.quest());
            boolean over = q.key().isEmpty();
            if (row.quest() == picked || i == hover) g.fill(listX, ly, listX + listW, ly + ROW - 1, row.quest() == picked ? PICK : 0x22D9B66C);
            diamond(g, listX + 9, ly + 6, followed(q) ? GOLD : over ? FRAME_DARK : FRAME, followed(q));
            g.drawString(font, cut(q.title().getString(), listW - 22), listX + 18, ly + 3, over ? DIM : followed(q) ? GOLD : q.group().equals("main") ? RED : TEXT, false);
        }
        g.disableScissor();
        bar(g, listX + listW, top, listEnd, rows.size() * ROW, scroll);
        Quest q = current();
        int px = listX + listW + 16, pw = x + w - 14 - px, bottom = q.key().isEmpty() ? listEnd : y + h - 33;
        g.enableScissor(px - 2, top - 2, px + pw + 2, bottom);
        pageHeight = details(g, q, px, top + 2 - pageScroll, pw) - (top - pageScroll) - (bottom - top);
        g.disableScissor();
        bar(g, px + pw + 6, top, bottom, pageHeight + bottom - top, pageScroll);
        super.render(g, mx, my, partial);
    }

    /** The quest's page; returns the y where it ends (the wheel moves a page that is too long). */
    private int details(GuiGraphics g, Quest q, int x, int y, int w) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(1.3F, 1.3F, 1.0F);
        List<FormattedCharSequence> head = font.split(q.title(), (int) (w / 1.3F));
        for (int i = 0; i < head.size(); i++) g.drawString(font, head.get(i), 0, i * 10, q.key().isEmpty() ? DIM : GOLD, false);
        g.pose().popPose();
        y += (int) (head.size() * 13) + 3;
        String group = ModText.text("story.journal.group." + q.group()).getString(), where = q.where().getString();
        y = wrap(g, Component.literal(where.isEmpty() || where.equals(q.title().getString()) ? group : group + "  ·  " + where), x, y, w, DIM) + 2;
        rule(g, x + 1, x + w - 1, y);
        y += 7;
        if (followed(q)) y = wrap(g, ModText.text("story.journal.following"), x, y, w, GOLD) + 4;
        if (!q.goals().isEmpty()) {
            g.drawString(font, ModText.text("story.journal.goals"), x, y, GOLD, false);
            y += 12;
            for (int i = 0; i < q.goals().size(); i++) {
                diamond(g, x + 4, y + 3, i == 0 ? RED : FRAME, i == 0);
                y = wrap(g, q.goals().get(i), x + 13, y, w - 13, i == 0 ? TEXT : DIM) + 3;
            }
            if (followed(q) && StoryWay.track() != null && StoryWay.track().key().equals(q.key())) {   // the live progress of the one followed
                for (String c : StoryWay.track().counts()) {
                    g.drawString(font, StoryWay.count(c), x + 13, y, StoryWay.countColor(c), false);
                    y += 11;
                }
            }
            y += 5;
        } else if (q.key().isEmpty()) {
            g.drawString(font, ModText.text(q.group().equals("failed") ? "story.journal.failed" : "story.journal.finished"), x, y, q.group().equals("failed") ? RED : GOLD, false);
            y += 15;
        }
        if (q.heart()) {   // how she feels: a bar from -100 to +100, the middle marked
            g.drawString(font, ModText.text("story.journal.heart", (q.points() > 0 ? "+" : "") + q.points()), x, y, GOLD, false);
            int barY = y + 11, mid = x + w / 2, fill = (int) (w / 2.0F * Math.min(100, Math.abs(q.points())) / 100.0F);
            g.fill(x, barY, x + w, barY + 4, FRAME_DARK);
            g.fill(q.points() >= 0 ? mid : mid - fill, barY, q.points() >= 0 ? mid + fill : mid, barY + 4, q.points() >= 0 ? RED : 0xFF5A6A8A);
            g.fill(mid, barY - 1, mid + 1, barY + 5, GOLD);
            y = barY + 11;
        }
        for (Component line : q.story()) y = wrap(g, line.copy().withStyle(ChatFormatting.ITALIC), x, y, w, TEXT) + 5;
        return y;
    }

    private String cut(String text, int room) {
        return font.width(text) <= room ? text : font.plainSubstrByWidth(text, room - font.width("…")) + "…";
    }

    private void frame(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.renderOutline(x, y, w, h, c);
    }

    private void rule(GuiGraphics g, int x0, int x1, int y) {
        if (x1 <= x0) return;
        g.fill(x0, y, x1, y + 1, FRAME);
        for (int cx : new int[]{x0, x1}) diamond(g, cx, y, GOLD, true);
    }

    /** A small diamond, full or only its edge. */
    private void diamond(GuiGraphics g, int cx, int cy, int c, boolean full) {
        for (int i = -2; i <= 2; i++) {
            int r = 2 - Math.abs(i);
            if (full) g.fill(cx - r, cy + i, cx + r + 1, cy + i + 1, c);
            else {
                g.fill(cx - r, cy + i, cx - r + 1, cy + i + 1, c);
                g.fill(cx + r, cy + i, cx + r + 1, cy + i + 1, c);
            }
        }
    }

    /** The heading's triangle: to the right when folded, down when open. */
    private void fold(GuiGraphics g, int x, int y, boolean shut) {
        for (int i = 0; i < 3; i++) {
            if (shut) g.fill(x + 1 + i, y + 1 + i, x + 2 + i, y + 6 - i, GOLD);
            else g.fill(x + i, y + 2 + i, x + 5 - i, y + 3 + i, GOLD);
        }
    }

    private void bar(GuiGraphics g, int x, int top, int bottom, int content, int at) {
        int view = bottom - top;
        if (content <= view + ROW) return;
        int size = Math.max(12, view * view / content), room = view - size, max = Math.max(1, content - view);
        int by = top + Math.min(room, room * at / max);
        g.fill(x, by, x + 2, by + size, FRAME);
    }

    private int wrap(GuiGraphics g, Component text, int x, int y, int w, int color) {
        for (FormattedCharSequence line : font.split(text, w)) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    // ---------------------------------------------------------------- input

    private int rowAt(double mx, double my) {
        int[] b = box();
        int listX = b[0] + 10, top = b[1] + 26;
        if (mx < listX || mx >= listX + b[4] || my < top || my > b[1] + b[3] - 12) return -1;
        int i = (int) (my - top + scroll) / ROW;
        return i < rows.size() ? i : -1;
    }

    /** Opens the quest's page and, when it is an open one, follows it. */
    private void choose(int quest, boolean follow) {
        picked = quest;
        pageScroll = 0;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.4F, 0.25F));
        Quest q = quests.get(quest);
        if (follow && !q.key().isEmpty() && !q.key().contains("|") && !followed(q)) send("pick|" + q.key());
        rebuildWidgets();
    }

    /** The first open quest with this key, clicked (the self-test). */
    boolean clickQuest(String key) {
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int[] b = box();
            if (r.quest() >= 0 ? quests.get(r.quest()).key().equals(key) : r.group().equals(key)) return mouseClicked(b[0] + 30, b[1] + 26 + i * ROW - scroll + 5, 0);
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = rowAt(mx, my);
        if (i < 0) return super.mouseClicked(mx, my, button);
        Row row = rows.get(i);
        if (row.quest() >= 0) choose(row.quest(), true);
        else {
            if (!FOLDED.remove(row.group())) FOLDED.add(row.group());
            rows();
            mouseScrolled(mx, my, 0);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int[] b = box();
        if (mx < b[0] + 10 + b[4]) scroll = Math.max(0, Math.min(Math.max(0, rows.size() * ROW - (b[3] - 40)), scroll - (int) (delta * ROW * 2)));
        else pageScroll = Math.max(0, Math.min(Math.max(0, pageHeight), pageScroll - (int) (delta * 20)));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int step = key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S ? 1 : key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W ? -1 : 0;
        if (step != 0) {   // reading on with the keys follows nothing; a click does
            int at = -1;
            for (int i = 0; i < rows.size(); i++) if (rows.get(i).quest() == picked) at = i;
            do at += step; while (at >= 0 && at < rows.size() && rows.get(at).quest() < 0);
            if (at < 0 || at >= rows.size()) return true;
            choose(rows.get(at).quest(), false);
            int view = box()[3] - 40;
            scroll = Math.max(Math.min(scroll, at * ROW), at * ROW + ROW - view);
            return true;
        }
        if (StoryKeys.JOURNAL.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
