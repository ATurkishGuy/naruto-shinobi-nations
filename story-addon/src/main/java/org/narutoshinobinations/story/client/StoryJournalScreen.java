package org.narutoshinobinations.story.client;

import java.util.ArrayList;
import java.util.List;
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
 * The quest journal (user, 3 Dec 2026: "a quest screen in the Witcher 3 style"): a dark page with a bronze frame, the
 * quests on the left under their headings (the main story, matters of the heart, done), the chosen one on the right:
 * its title, what has happened, the objectives with the current one marked, and for a heroine how she feels.
 * It reads the same data as the story panel (StoryPanel.PanelPacket); only the look is its own.
 */
public final class StoryJournalScreen extends Screen {
    private static final int SHADE = 0xD0080605, PAGE = 0xF0161210, PAGE_LIGHT = 0xF0211B16, FRAME = 0xFF6E5836, FRAME_DARK = 0xFF3A2E1E,
            GOLD = 0xFFD9B66C, TEXT = 0xFFE4D9C4, DIM = 0xFF8E8372, RED = 0xFFC0392B, PICK = 0x50D9B66C;
    private static final int LIST_W = 150, ROW = 14;
    /** The journal was asked for with its key: the next panel data may open it. */
    private static boolean asked;

    private record Quest(String group, Component title, Component where, List<Component> story, List<Component> goals,
                         boolean main, int points, int stage, String key) {
        Quest(String group, Component title, Component where, List<Component> story, List<Component> goals, boolean main, int points, int stage) {
            this(group, title, where, story, goals, main, points, stage, main ? "main" : "");
        }
    }

    private StoryPanel.PanelPacket data;
    private final List<Quest> quests = new ArrayList<>();
    private int picked, scroll;

    private StoryJournalScreen(StoryPanel.PanelPacket data) {
        super(ModText.text("story.journal.title"));
        this.data = data;
        build();
    }

    static void request() {
        asked = true;
        StoryNetworking.CHANNEL.sendToServer(new StoryPanel.ActionPacket("open"));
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
        quests.clear();
        List<Quest> done = new ArrayList<>();
        if (data.story() && data.chapter() >= 0) {
            List<Component> story = new ArrayList<>(), goals = new ArrayList<>();
            for (String entry : data.objective()) {
                if (entry.startsWith("story.panel.voice.")) story.add(StoryScreen.text(entry));
                else goals.add(StoryScreen.text(entry));
            }
            int ch = data.chapter();
            Component chapter = ModText.text(ch == 6 && !data.path().isEmpty() ? "story.panel.ch.6." + data.path() : "story.panel.ch." + ch);
            Quest main = new Quest("main", ModText.text("story.panel.chapter", ch, chapter), ModText.text("story.journal.where_main"), story, goals, true, 0, 0);
            if (data.chapterDone() && goals.isEmpty()) done.add(main);
            else quests.add(main);
        }
        for (String side : data.sides()) {
            String[] p = side.split("\\|");
            if (p[0].startsWith("side_") && p.length >= 5) {   // a village errand chain (StorySide.rows)
                side(p, done);
                continue;
            }
            if (!p[0].startsWith("rom_") || p.length < 7) continue;
            String id = p[0].substring(4);
            int points = Integer.parseInt(p[2]), stage = Integer.parseInt(p[3]), q = Integer.parseInt(p[4]);
            Component name = ModText.text("story.rom." + id + ".name");
            String heart = p.length > 7 ? p[7] : "";
            List<Component> extra = new ArrayList<>();   // her mood with him, and where she is now (user, 3 Dec: "show where to go")
            if (heart.startsWith("date")) extra.add(ModText.text("story.rom." + id + "." + heart + ".goal", name));   // her date (ROMANCE_PLAN §6.2)
            else if (!heart.isEmpty()) extra.add(ModText.text("story.journal.bond." + heart, name));
            if (heart.equals("crisis") || heart.equals("repair") || Integer.parseInt(p[2]) < 0) extra.add(ModText.text("story.rom." + id + ".makeup_hint", name));
            if (p.length > 9 && Minecraft.getInstance().player != null) {
                int dx = Integer.parseInt(p[8]) - Minecraft.getInstance().player.getBlockX(), dz = Integer.parseInt(p[9]) - Minecraft.getInstance().player.getBlockZ();
                int octant = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45.0D), 8);   // as StoryManager.objectiveLines
                extra.add(ModText.text("story.journal.where_her", name, (int) Math.sqrt((double) dx * dx + (double) dz * dz), ModText.text("story.dir." + octant)));
            }
            String rq = "story.rom." + id + ".j";   // her own three quests (story_romance.py)
            Component you = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getName() : Component.empty();
            for (int n = 1; n <= 3; n++) {   // her finished errands
                if (q >= n * 2) done.add(new Quest("done", ModText.text(rq + n + ".title", you), name,
                        List.of(ModText.text(rq + n + ".story", you)), List.of(ModText.text("story.journal.finished")), false, points, stage));
            }
            if (stage < 0) {
                done.add(new Quest("done", name, name, List.of(ModText.text("story.journal.parted." + stage, name)), List.of(), false, points, stage));
                continue;
            }
            if (q % 2 == 1) {   // an errand under way
                int n = (q + 1) / 2;
                List<Component> goals = new ArrayList<>(List.of(ModText.text(rq + n + ".goal", you)));
                goals.addAll(extra);
                quests.add(new Quest("heart", ModText.text(rq + n + ".title", you), name,
                        List.of(ModText.text(rq + n + ".story", you)), goals, false, points, stage, p[0]));
                continue;
            }
            String next = points < 0 ? "cold" : (q == 0 || (q == 2 && points >= 10) || (q == 4 && points >= 20)) ? "ask"
                    : stage == 3 && points >= 90 ? "propose" : stage < 3 && points >= 30 ? "confess" : stage == 5 ? "married" : "know";
            List<Component> goals = new ArrayList<>(List.of(ModText.text("story.journal.bond." + next, name)));
            goals.addAll(extra);
            quests.add(new Quest("heart", name, name, List.of(ModText.text("story.journal.bond.story", name)), goals, false, points, stage, p[0]));
        }
        quests.addAll(done);
        picked = Math.max(0, Math.min(picked, quests.size() - 1));
    }

    /** "side_<id>|state|q|steps|fallen|x|z": the finished steps go to "done", the open one (or the walk back to the giver) to "side". */
    private void side(String[] p, List<Quest> done) {
        String id = p[0].substring(5), base = "story.side." + id;
        int q = Integer.parseInt(p[2]), steps = Integer.parseInt(p[3]);
        Component title = ModText.text(base + ".title"), where = ModText.text(base + ".where");
        for (int n = 1; n <= steps; n++) {
            if (q >= n * 2) done.add(new Quest("done", ModText.text(base + ".j" + n + ".title"), where,
                    List.of(ModText.text(base + ".j" + n + ".story")), List.of(ModText.text("story.journal.finished")), false, 0, -1));
        }
        if (p[4].equals("1")) {
            done.add(new Quest("done", title, where, List.of(ModText.text("story.side.pupil.fallen")), List.of(), false, 0, -1));
            return;
        }
        if (q >= steps * 2) return;
        List<Component> goals = new ArrayList<>();
        List<Component> story;
        Component name;
        if (q % 2 == 1) {
            int n = (q + 1) / 2;
            name = ModText.text(base + ".j" + n + ".title");
            story = List.of(ModText.text(base + ".j" + n + ".story"));
            goals.add(ModText.text(base + ".j" + n + ".goal"));
        } else {
            name = title;
            story = List.of(ModText.text(base + ".story"));
            goals.add(ModText.text(base + ".next"));
        }
        if (p.length > 6 && !p[5].isEmpty() && Minecraft.getInstance().player != null) {
            int dx = Integer.parseInt(p[5]) - Minecraft.getInstance().player.getBlockX(), dz = Integer.parseInt(p[6]) - Minecraft.getInstance().player.getBlockZ();
            int octant = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45.0D), 8);
            goals.add(ModText.text("story.journal.where_goal", (int) Math.sqrt((double) dx * dx + (double) dz * dz), ModText.text("story.dir." + octant)));
        }
        quests.add(new Quest("side", name, where, story, goals, false, 0, -1, p[0]));
    }

    // ---------------------------------------------------------------- layout

    private int[] box() {
        int w = Math.min(480, width - 16), h = Math.min(290, height - 16);
        return new int[]{(width - w) / 2, (height - h) / 2, w, h};
    }

    @Override
    protected void init() {
        int[] b = box();
        int bx = b[0] + LIST_W + 22, by = b[1] + b[3] - 26;
        if (data.story()) {
            addRenderableWidget(Button.builder(ModText.text(data.track() ? "story.panel.track_on" : "story.panel.track_off"),
                    x -> StoryNetworking.CHANNEL.sendToServer(new StoryPanel.ActionPacket(pickedKey().isEmpty() || pickedKey().equals("main") ? "track"
                            : "track|" + pickedKey()))).bounds(bx, by, 96, 18).build());
            addRenderableWidget(Button.builder(ModText.text("story.panel.map"),
                    x -> StoryNetworking.CHANNEL.sendToServer(new StoryPanel.ActionPacket(pickedKey().startsWith("rom_") ? "map|" + pickedKey() : "map")))
                    .bounds(bx + 100, by, 70, 18).build());
        }
    }

    /** The picked quest's key: "main", "rom_<id>" or "" (a finished one). */
    private String pickedKey() {
        return picked >= 0 && picked < quests.size() ? quests.get(picked).key() : "";
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, SHADE);
        int[] b = box();
        int x = b[0], y = b[1], w = b[2], h = b[3];
        // the page and its double bronze frame
        g.fill(x, y, x + w, y + h, PAGE);
        frame(g, x, y, w, h, FRAME);
        frame(g, x + 3, y + 3, w - 6, h - 6, FRAME_DARK);
        // the heading, between two gold rules with a diamond at each end
        Component head = ModText.text("story.journal.title");
        int tw = font.width(head);
        g.drawString(font, head, x + (w - tw) / 2, y + 9, GOLD, false);
        rule(g, x + 14, x + (w - tw) / 2 - 8, y + 13);
        rule(g, x + (w + tw) / 2 + 8, x + w - 14, y + 13);
        int top = y + 26, listX = x + 10;
        // the list, under a darker strip
        g.fill(listX - 2, top - 2, listX + LIST_W + 2, y + h - 10, PAGE_LIGHT);
        g.fill(listX + LIST_W + 8, top, listX + LIST_W + 9, y + h - 12, FRAME);
        if (quests.isEmpty()) {
            wrap(g, ModText.text("story.journal.empty"), listX + LIST_W + 20, top, w - LIST_W - 40, DIM);
        }
        int ly = top - scroll, maxY = y + h - 12;
        String group = "";
        for (int i = 0; i < quests.size(); i++) {
            Quest q = quests.get(i);
            if (!q.group().equals(group)) {
                group = q.group();
                if (ly >= top - ROW && ly < maxY) g.drawString(font, ModText.text("story.journal.group." + group), listX + 2, ly + 3, GOLD, false);
                ly += ROW + 2;
            }
            if (ly >= top - ROW && ly + ROW <= maxY) {
                boolean on = i == picked, hover = mx >= listX && mx < listX + LIST_W && my >= ly && my < ly + ROW;
                if (on || hover) g.fill(listX, ly, listX + LIST_W, ly + ROW, on ? PICK : 0x22D9B66C);
                String mark = q.main() && data.track() ? "◆ " : q.group().equals("done") ? "✔ " : "◇ ";
                int color = q.group().equals("done") ? DIM : q.main() ? RED : TEXT;
                g.drawString(font, mark, listX + 4, ly + 3, q.main() ? RED : GOLD, false);
                g.drawString(font, font.plainSubstrByWidth(q.title().getString(), LIST_W - 18), listX + 14, ly + 3, color, false);
            }
            ly += ROW;
        }
        if (!quests.isEmpty()) details(g, quests.get(picked), listX + LIST_W + 20, top, w - LIST_W - 40, y + h - 32);
        g.drawString(font, ModText.text("story.journal.close"), x + w - 10 - font.width(ModText.text("story.journal.close")), y + h - 9 - 4, DIM, false);
        super.render(g, mx, my, partial);
    }

    private void details(GuiGraphics g, Quest q, int x, int y, int w, int bottom) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(1.3F, 1.3F, 1.0F);
        List<FormattedCharSequence> title = font.split(q.title(), (int) (w / 1.3F));
        int ty = 0;
        for (FormattedCharSequence line : title) {
            g.drawString(font, line, 0, ty, q.group().equals("done") ? DIM : GOLD, false);
            ty += 10;
        }
        g.pose().popPose();
        y += (int) (ty * 1.3F) + 2;
        g.drawString(font, ModText.text("story.journal.group." + q.group()).copy().append("  ·  ").append(q.where()), x, y, DIM, false);
        y += 12;
        rule(g, x, x + w, y);
        y += 7;
        for (Component line : q.story()) {
            if (y > bottom) return;
            y = wrap(g, line.copy().withStyle(net.minecraft.ChatFormatting.ITALIC), x, y, w, TEXT) + 5;
        }
        if (!q.main() && q.stage() >= 0) {   // how she feels: a bar from -100 to +100, the middle marked
            y = Math.min(y, bottom - 30);
            g.drawString(font, ModText.text("story.journal.heart", (q.points() > 0 ? "+" : "") + q.points()), x, y, GOLD, false);
            int barY = y + 11, mid = x + w / 2;
            g.fill(x, barY, x + w, barY + 4, FRAME_DARK);
            int fill = (int) (w / 2.0F * Math.abs(q.points()) / 100.0F);
            g.fill(q.points() >= 0 ? mid : mid - fill, barY, q.points() >= 0 ? mid + fill : mid, barY + 4, q.points() >= 0 ? RED : 0xFF5A6A8A);
            g.fill(mid, barY - 1, mid + 1, barY + 5, GOLD);
            y = barY + 10;
        }
        if (q.goals().isEmpty() || y > bottom) return;
        g.drawString(font, ModText.text("story.journal.goals"), x, y, GOLD, false);
        y += 12;
        boolean first = true;
        for (Component goal : q.goals()) {
            if (y > bottom) return;
            boolean done = q.group().equals("done");
            g.drawString(font, done ? "✔" : first ? "◆" : "◇", x + 2, y, done ? DIM : first ? RED : GOLD, false);
            y = wrap(g, goal, x + 14, y, w - 14, done ? DIM : TEXT) + 3;
            first = false;
        }
    }

    private void frame(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private void rule(GuiGraphics g, int x0, int x1, int y) {
        if (x1 <= x0) return;
        g.fill(x0, y, x1, y + 1, FRAME);
        for (int cx : new int[]{x0, x1}) {   // a small diamond at each end
            g.fill(cx - 1, y - 1, cx + 2, y + 2, GOLD);
        }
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
        int listX = b[0] + 10, ly = b[1] + 26 - scroll;
        if (mx < listX || mx >= listX + LIST_W) return -1;
        String group = "";
        for (int i = 0; i < quests.size(); i++) {
            if (!quests.get(i).group().equals(group)) {
                group = quests.get(i).group();
                ly += ROW + 2;
            }
            if (my >= ly && my < ly + ROW) return i;
            ly += ROW;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int row = rowAt(mx, my);
        if (row >= 0) {
            picked = row;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.4F, 0.25F));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Math.max(0, Math.min(Math.max(0, quests.size() * ROW + 3 * (ROW + 2) - (box()[3] - 40)), scroll - (int) (delta * ROW)));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S) picked = Math.min(quests.size() - 1, picked + 1);
        else if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) picked = Math.max(0, picked - 1);
        else if (StoryKeys.JOURNAL.matches(key, scan)) onClose();
        else return super.keyPressed(key, scan, mods);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
