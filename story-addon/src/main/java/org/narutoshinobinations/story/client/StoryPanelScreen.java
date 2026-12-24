package org.narutoshinobinations.story.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.story.StoryNetworking;
import org.narutoshinobinations.story.StoryPanel;

/**
 * The story panel (U): an old journal. Tabs along the top (the main story, side stories, and later the chosen path's
 * own page), the chapters on the left with the one under way marked by the seal's red, where to go now on the right,
 * and the switches: follow the goal (the seal's warmth), Hana's map, the scene still waiting for an answer.
 */
public final class StoryPanelScreen extends Screen {
    private static final int PAPER = 0xF0E8DCC4, PAPER_DARK = 0xF0D2C3A3, INK = 0x3A2A1C, INK_SOFT = 0x7A6650, SEAL = 0xB0221E, EDGE = 0xFF5A4632;
    private enum Tab { MAIN, SIDE, PATH }

    private StoryPanel.PanelPacket data;
    private Tab tab = Tab.MAIN;
    /** The panel was asked for with U: the next answer may open it (a late refresh after closing may not). */
    private static boolean asked;

    private StoryPanelScreen(StoryPanel.PanelPacket data) {
        super(ModText.text("story.panel.title"));
        this.data = data;
    }

    /** A fresh copy from the server: refresh the open panel in place, or open it. */
    public static void show(StoryPanel.PanelPacket data) {
        if (StoryJournalScreen.take(data)) return;   // the quest journal (its own key) reads the same data
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof StoryPanelScreen open) {
            open.data = data;
            open.rebuildWidgets();
        } else if (mc.screen == null && asked) {
            asked = false;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
            mc.setScreen(new StoryPanelScreen(data));
        }
    }

    static void send(String action) {
        if (action.equals("open")) asked = true;
        StoryNetworking.CHANNEL.sendToServer(new StoryPanel.ActionPacket(action));
    }

    private int[] box() {
        int w = Math.min(380, width - 20), h = Math.min(230, height - 44);   // room above for the tabs
        return new int[]{(width - w) / 2, (height - h) / 2 + 12, w, h};
    }

    /** Where the buttons begin: the "now" text stops above it. */
    private int buttonsTop;
    /** The organisation page: the name box (until it has a name) and where each recruit's line was drawn. */
    private net.minecraft.client.gui.components.EditBox orgBox;
    private final List<int[]> recruitBoxes = new ArrayList<>();
    private final List<String> recruitIds = new ArrayList<>();
    /** The targets page: a village clicked once waits for the second click (it is for good). */
    private String confirmRaid = "";
    /** The White Road's page: 0 trust and tasks, 1 the decision cards (2 the council once the Union stands). */
    private int whitePage;
    /** The organisation tab's page: which group is listed (StoryRecruits.GROUPS, in order). */
    private int redPage;
    /** A purchase waits for its second click (it costs ryo). */
    private String confirmBuy = "";

    @Override
    protected void init() {
        orgBox = null;
        recruitBoxes.clear();
        recruitIds.clear();
        int[] b = box();
        buttonsTop = b[1] + b[3];
        List<Tab> tabs = new ArrayList<>(List.of(Tab.MAIN, Tab.SIDE));
        if (!data.path().isEmpty()) tabs.add(Tab.PATH);
        int tw = (b[2] - 16) / tabs.size();
        for (int i = 0; i < tabs.size(); i++) {
            Tab t = tabs.get(i);
            Button button = addRenderableWidget(Button.builder(tabName(t), x -> {
                tab = t;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2F));
                rebuildWidgets();
            }).bounds(b[0] + 8 + i * tw, b[1] - 20, tw - 2, 20).build());
            button.active = t != tab;
        }
        if (tab == Tab.PATH && data.path().equals("red") && war()[1].isEmpty() && !org()[1].isEmpty()) {
            addRenderableWidget(Button.builder(ModText.text("story.panel.war.declare"), x -> send("declare"))
                    .tooltip(Tooltip.create(ModText.text("story.panel.war.declare_hint")))
                    .bounds(b[0] + b[2] - 130, b[1] + 22, 120, 20).build());
        }
        if (tab == Tab.PATH && data.path().equals("red") && !data.rows().isEmpty() && org()[1].isEmpty()) {
            orgBox = new net.minecraft.client.gui.components.EditBox(font, b[0] + 10, b[1] + 40, Math.min(180, b[2] - 90), 18,
                    ModText.text("story.panel.org.name_hint"));
            orgBox.setMaxLength(24);
            orgBox.setHint(ModText.text("story.panel.org.name_hint"));
            addRenderableWidget(orgBox);
            addRenderableWidget(Button.builder(ModText.text("story.panel.org.found"), x -> {
                if (!orgBox.getValue().isBlank()) send("org|" + orgBox.getValue());
            }).bounds(b[0] + 14 + orgBox.getWidth(), b[1] + 39, 66, 20).build());
        }
        if (tab == Tab.PATH && data.path().equals("white") && !data.rows().isEmpty()) {
            String[] uni = row("uni");
            boolean formed = uni.length > 3 && uni[3].equals("true");
            if (formed) whitePage = 2;
            int bx = b[0] + b[2] - 10;
            if (!formed) {
                addRenderableWidget(Button.builder(ModText.text("story.panel.union.cards"), x -> {
                    whitePage = whitePage == 1 ? 0 : 1;
                    rebuildWidgets();
                }).bounds(bx - 92, b[1] + 6, 82, 16).build()).setMessage(ModText.text(whitePage == 1 ? "story.panel.union.tasks" : "story.panel.union.cards"));
                if (uni.length > 2 && uni[2].equals("true")) {
                    addRenderableWidget(Button.builder(ModText.text("story.panel.union.summit"), x -> send("summit"))
                            .bounds(b[0] + b[2] / 2 - 60, b[1] + b[3] - 24, 120, 20).build());
                }
            } else {
                int i = 0;
                for (String v : new String[]{"leaf", "sand", "mist", "cloud", "stone"}) {
                    int w = (b[2] - 30) / 5;
                    addRenderableWidget(Button.builder(ModText.text("story.panel.war.village." + v), x -> send("travel|" + v))
                            .tooltip(Tooltip.create(ModText.text("story.panel.union.travel_hint")))
                            .bounds(b[0] + 10 + i++ * (w + 2), b[1] + 70, w, 20).build());
                }
                String[] req = row("req");
                if (req.length > 2 && !req[1].isEmpty()) {   // the council's request of the day
                    boolean active = req.length > 2 && req[2].equals("active");
                    addRenderableWidget(Button.builder(ModText.text(active ? "story.panel.union.req_drop" : "story.panel.union.req_take"), x -> send("request"))
                            .bounds(b[0] + b[2] / 2 - 70, b[1] + b[3] - 26, 140, 20).build());
                }
            }
        }
        if (tab == Tab.MAIN && data.story()) {
            int x = b[0] + b[2] / 2 + 6, w = b[2] / 2 - 14, y = b[1] + b[3] - 26;
            boolean narrow = w < 150;
            Component trackText = ModText.text(data.track() ? "story.panel.track_on" : "story.panel.track_off");
            Button track = addRenderableWidget(Button.builder(trackText, x2 -> send("track"))
                    .bounds(x, narrow ? y - 22 : y, narrow ? w : w / 2 - 2, 20).build());
            track.setTooltip(Tooltip.create(ModText.text("story.panel.track_hint")));
            addRenderableWidget(Button.builder(ModText.text("story.panel.map"), x2 -> send("map"))
                    .bounds(narrow ? x : x + w / 2, y, narrow ? w : w / 2, 20).build());
            buttonsTop = narrow ? y - 22 : y;
            if (data.pending()) {
                buttonsTop -= 22;
                addRenderableWidget(Button.builder(ModText.text("story.panel.pending"), x2 -> send("pending")).bounds(x, buttonsTop, w, 20).build());
            }
        }
    }

    private Component tabName(Tab t) {
        return switch (t) {
            case MAIN -> ModText.text("story.panel.tab.main");
            case SIDE -> ModText.text("story.panel.tab.side");
            case PATH -> ModText.text("story.panel.tab." + data.path());
        };
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int[] b = box();
        g.fill(b[0] - 2, b[1] - 2, b[0] + b[2] + 2, b[1] + b[3] + 2, EDGE);
        g.fillGradient(b[0], b[1], b[0] + b[2], b[1] + b[3], PAPER, PAPER_DARK);
        g.fill(b[0] + b[2] - 22, b[1] + 6, b[0] + b[2] - 8, b[1] + 20, 0xFF000000 | SEAL);   // the red seal in the corner
        g.drawString(font, title, b[0] + 10, b[1] + 8, INK, false);
        switch (tab) {
            case MAIN -> renderMain(g, b);
            case SIDE -> renderSide(g, b);
            case PATH -> {
                if (data.path().equals("white") && !data.rows().isEmpty()) renderUnion(g, b, mouseX, mouseY);
                else if (data.path().equals("red") && !data.rows().isEmpty() && !war()[1].isEmpty()) renderTargets(g, b, mouseX, mouseY);
                else if (data.path().equals("red") && !data.rows().isEmpty()) renderOrganisation(g, b, mouseX, mouseY);
                else wrapped(g, ModText.text("story.panel.path_soon"), b[0] + 10, b[1] + 28, b[2] - 20, INK_SOFT);
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderMain(GuiGraphics g, int[] b) {
        int x = b[0] + 10, y = b[1] + 26;
        if (!data.story()) {
            wrapped(g, ModText.text("story.panel.not_started"), x, y, b[2] - 20, INK_SOFT);
            return;
        }
        g.drawString(font, ModText.text("story.panel.chapters"), x, y, INK_SOFT, false);
        y += 13;
        for (int i = 0; i < StoryPanel.CHAPTERS; i++) {
            boolean done = i < data.chapter() || (i == data.chapter() && (data.chapterDone() || data.interlude() == 1));
            boolean now = i == data.chapter() && !done;
            Component name = i <= data.chapter() ? chapterTitle(i) : Component.literal("???");
            chapterRow(g, ModText.text("story.panel.chapter", i, name), done, now, x, y, b[2] / 2 - 14);
            y += 13;
            if (i == 3 && data.interlude() > 0) {
                chapterRow(g, ModText.text("story.panel.interlude", ModText.text("story.panel.ch.3b")), data.interlude() == 2, data.interlude() == 1, x, y, b[2] / 2 - 14);
                y += 13;
            }
        }
        int rx = b[0] + b[2] / 2 + 6, rw = b[2] / 2 - 14, ry = b[1] + 26;
        g.drawString(font, ModText.text("story.panel.now"), rx, ry, INK_SOFT, false);
        ry += 13;
        for (String entry : data.objective()) {
            boolean voice = entry.startsWith("story.panel.voice.");
            Component text = voice ? StoryScreen.text(entry).withStyle(net.minecraft.ChatFormatting.ITALIC) : StoryScreen.text(entry);
            for (FormattedCharSequence line : font.split(text, rw)) {
                if (ry + 10 > buttonsTop - 4) return;   // no room left above the buttons
                g.drawString(font, line, rx, ry, voice ? INK_SOFT : INK, false);
                ry += 10;
            }
            ry += 4;
        }
    }

    /** "org|name|joined|refused|active" */
    private String[] org() {
        String[] p = data.rows().get(0).split("\\|", -1);
        return p.length >= 5 ? p : new String[]{"org", "", "0", "0", ""};
    }

    /** The Red Road's page: the organisation's name, how many stand with it, and the eighteen, two columns. */
    private void renderOrganisation(GuiGraphics g, int[] b, int mouseX, int mouseY) {
        String[] org = org();
        int x = b[0] + 10, y = b[1] + 26;
        if (org[1].isEmpty()) {
            g.drawString(font, ModText.text("story.panel.org.unnamed"), x, y, INK_SOFT, false);
        } else {
            g.drawString(font, org[1], x, y, SEAL, false);
        }
        y = org[1].isEmpty() ? b[1] + 64 : b[1] + 40;
        g.drawString(font, ModText.text("story.panel.org.count", org[2], org[3]), x, y, INK, false);
        y += 14;
        recruitBoxes.clear();
        recruitIds.clear();
        java.util.List<String[]> groups = new java.util.ArrayList<>();
        for (String raw : data.rows()) if (raw.startsWith("grp|")) groups.add(raw.split("\\|", -1));
        if (redPage >= groups.size()) redPage = 0;
        int gx = x;
        for (int gi = 0; gi < groups.size(); gi++) {   // the pages: one per organisation
            String label = ModText.text("story.panel.org.group." + groups.get(gi)[1]).getString();
            int w = font.width(label) + 8;
            boolean on = gi == redPage;
            g.fill(gx - 2, y - 2, gx + w - 2, y + 10, on ? 0x60B0221E : 0x20000000);
            g.drawString(font, label, gx + 2, y, on ? SEAL : INK, false);
            recruitBoxes.add(new int[]{gx - 2, y - 2, w, 12});
            recruitIds.add("page|" + gi);
            gx += w + 4;
        }
        String group = groups.isEmpty() ? "" : groups.get(redPage)[1];
        boolean buyable = !groups.isEmpty() && groups.get(redPage).length > 2 && groups.get(redPage)[2].equals("true");
        y += 16;
        int colW = (b[2] - 20) / 2, rowH = 11, shown = 0;
        for (int i = 1; i < data.rows().size(); i++) {
            String[] r = data.rows().get(i).split("\\|", -1);
            if (r.length < 3 || !r[0].equals("rec")) continue;
            if (r.length > 5 && !java.util.Arrays.asList(r[5].split(",")).contains(group)) continue;
            int col = shown / 8, row = shown % 8;
            shown++;
            int rx = x + col * colW, ry = y + row * rowH;
            String state = r[1].equals(org[4]) ? "active" : r[2];
            boolean whole = r[1].startsWith("org_");   // the organisation itself, asked as a whole
            int color = switch (state) {
                case "joined" -> 0x2E6B2E;
                case "refused", "dead" -> INK_SOFT;
                case "active" -> SEAL;
                case "locked", "orglocked" -> 0x9A8A70;
                default -> whole ? SEAL : INK;
            };
            String mark = whole && (state.isEmpty() || state.equals("found")) ? "★ " : switch (state) {
                case "joined" -> "✔ ";
                case "refused" -> "✘ ";
                case "dead" -> "† ";
                case "active" -> "▶ ";
                case "locked", "orglocked" -> "◌ ";
                default -> "· ";
            };
            Component name = whole ? ModText.text("story.panel.org.whole", ModText.text("story.panel.org.group." + r[1].substring(4)))
                    : ModText.text("npc." + (r.length > 3 && !r[3].isEmpty() ? r[3] : r[1]));
            boolean refused = state.equals("refused") && !whole;
            String statusText = refused && r.length > 4
                    ? ModText.text(("buy|" + r[1]).equals(confirmBuy) ? "story.panel.org.buy_confirm" : "story.panel.org.buy", r[4]).getString()
                    : ModText.text("story.panel.org.state." + (state.isEmpty() ? "none" : state)).getString();
            String tail = " — " + statusText;
            String shortName = name.getString();
            int room = colW - 6 - font.width(mark + tail);   // the state and the price always show; the name gives way
            if (font.width(shortName) > room) shortName = font.plainSubstrByWidth(shortName, Math.max(0, room - font.width("…"))) + "…";
            String line = mark + shortName + tail;
            boolean hover = mouseX >= rx && mouseX < rx + colW - 4 && mouseY >= ry - 1 && mouseY < ry + rowH - 1;
            boolean pickable = state.isEmpty() || state.equals("found") || state.equals("active");   // active: a click lets it go
            if (hover && (pickable || refused)) g.fill(rx - 2, ry - 1, rx + colW - 6, ry + rowH - 2, refused ? 0x30C8A040 : 0x30B0221E);
            g.drawString(font, line, rx, ry, ("buy|" + r[1]).equals(confirmBuy) ? SEAL : refused ? 0x8A6A20 : color, false);
            if (pickable) {
                recruitBoxes.add(new int[]{rx, ry - 1, colW - 4, rowH});
                recruitIds.add(r[1]);
            } else if (refused) {
                recruitBoxes.add(new int[]{rx, ry - 1, colW - 4, rowH});
                recruitIds.add("buy|" + r[1]);
            }
        }
        y += 8 * rowH + 4;
        if (buyable) {   // the whole organisation, once one of them said no
            String key = "buyorg|" + group;
            String label = ModText.text(key.equals(confirmBuy) ? "story.panel.org.buy_org_confirm" : "story.panel.org.buy_org",
                    ModText.text("story.panel.org.group." + group), 512).getString();
            int w = font.width(label) + 10;
            boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y - 2 && mouseY < y + 10;
            g.fill(x - 2, y - 2, x + w - 2, y + 10, hover || key.equals(confirmBuy) ? 0x60C8A040 : 0x30C8A040);
            g.drawString(font, label, x + 2, y, key.equals(confirmBuy) ? SEAL : 0x6A4A10, false);
            recruitBoxes.add(new int[]{x - 2, y - 2, w, 12});
            recruitIds.add(key);
        }
        if (y + 16 < b[1] + b[3] - 22) wrapped(g, ModText.text("story.panel.org.hint"), x, b[1] + b[3] - 22, b[2] - 20, INK_SOFT);
    }

    private String[] row(String kind) {
        for (String r : data.rows()) if (r.startsWith(kind + "|")) return r.split("\\|", -1);
        return new String[]{kind};
    }

    /** The White Road: five trust bars, each with its village's three tasks; or the twelve cards; or the council. */
    private void renderUnion(GuiGraphics g, int[] b, int mouseX, int mouseY) {
        String[] uni = row("uni");
        int x = b[0] + 10, y = b[1] + 26;
        recruitBoxes.clear();
        recruitIds.clear();
        if (whitePage == 2) {
            g.drawString(font, ModText.text("story.panel.union.formed", uni.length > 1 ? uni[1] : ""), x, y, SEAL, false);
            wrapped(g, ModText.text("story.panel.union.council"), x, y + 14, b[2] - 20, INK);
            String[] req = row("req");
            int ry = b[1] + 100;
            g.drawString(font, ModText.text("story.panel.union.req_title"), x, ry, INK_SOFT, false);
            if (req.length > 2 && !req[1].isEmpty()) {
                wrapped(g, ModText.text("story.ureq." + req[1] + ".title"), x, ry + 13, b[2] - 20, req[2].equals("active") ? SEAL : INK);
            } else {
                wrapped(g, ModText.text("story.panel.union.req_none"), x, ry + 13, b[2] - 20, INK_SOFT);
            }
            if (req.length >= 3) g.drawString(font, ModText.text("story.panel.union.req_count", req[req.length - 1]), x, ry + 44, INK_SOFT, false);
            return;
        }
        if (whitePage == 1) {
            g.drawString(font, ModText.text("story.panel.union.cards_title"), x, y, INK_SOFT, false);
            y += 14;
            int colW = (b[2] - 20) / 2, i = 0;
            for (String r : data.rows()) {
                if (!r.startsWith("uc|")) continue;
                String[] c = r.split("\\|", -1);
                int rx = x + (i / 6) * colW, ry = y + (i % 6) * 13;
                i++;
                boolean open = c[2].equals("open");
                String line = (c[2].equals("decided") ? "✔ " : open ? "▶ " : "· ") + ModText.text("story.uc." + c[1] + ".title").getString();
                if (font.width(line) > colW - 6) line = font.plainSubstrByWidth(line, colW - 6 - font.width("…")) + "…";
                boolean hover = mouseX >= rx && mouseX < rx + colW - 4 && mouseY >= ry - 1 && mouseY < ry + 12;
                if (hover && open) g.fill(rx - 2, ry - 2, rx + colW - 6, ry + 10, 0x30B0221E);
                g.drawString(font, line, rx, ry, open ? SEAL : c[2].equals("decided") ? INK : 0x9A8A70, false);
                if (open) {
                    recruitBoxes.add(new int[]{rx, ry - 1, colW - 4, 12});
                    recruitIds.add("decide|" + c[1]);
                }
            }
            wrapped(g, ModText.text("story.panel.union.cards_hint"), x, y + 6 * 13 + 8, b[2] - 20, INK_SOFT);
            return;
        }
        g.drawString(font, ModText.text("story.panel.union.trust_title", 70), x, y, INK_SOFT, false);
        y += 13;
        int barW = 70;
        for (String v : new String[]{"leaf", "sand", "mist", "cloud", "stone"}) {
            int value = 10;
            boolean helpable = false;
            for (String r : data.rows()) {
                if (!r.startsWith("trust|" + v + "|")) continue;
                String[] tr = r.split("\\|");
                value = Integer.parseInt(tr[2]);
                helpable = tr.length > 3 && tr[3].equals("true");
            }
            String name = ModText.text("story.panel.war.village." + v).getString();
            g.drawString(font, name, x, y, INK, false);
            int bx = x + 42;
            g.fill(bx, y + 1, bx + barW, y + 7, 0xFF8A7A60);
            g.fill(bx, y + 1, bx + barW * value / 100, y + 7, value >= 70 ? 0xFF2E7D32 : 0xFFB0221E);
            g.fill(bx + barW * 70 / 100, y, bx + barW * 70 / 100 + 1, y + 8, 0xFF3A2A1C);
            g.drawString(font, String.valueOf(value), bx + barW + 4, y, INK, false);
            int tx = bx + barW + 24;
            for (String r : data.rows()) {
                if (!r.startsWith("ut|" + v + "_")) continue;
                String[] t = r.split("\\|", -1);
                boolean doneT = t[2].equals("done"), active = t[2].equals("active");
                String label = (doneT ? "✔" : active ? "▶" : "·") + ModText.text("story.ut." + t[1] + ".title").getString();
                int w = Math.min(font.width(label), (b[0] + b[2] - 10 - tx) / 2);
                if (tx + w > b[0] + b[2] - 10) break;
                String shown = font.width(label) > w ? font.plainSubstrByWidth(label, w - font.width("…")) + "…" : label;
                boolean pick = !doneT;
                boolean hover = mouseX >= tx && mouseX < tx + w && mouseY >= y - 1 && mouseY < y + 10;
                if (hover && pick) g.fill(tx - 1, y - 1, tx + w + 1, y + 9, 0x30B0221E);
                g.drawString(font, shown, tx, y, active ? SEAL : doneT ? INK_SOFT : INK, false);
                if (pick) {
                    recruitBoxes.add(new int[]{tx, y - 1, w, 11});
                    recruitIds.add("task|" + t[1]);
                }
                tx += w + 8;
            }
            if (helpable) {   // its tasks are done and it still holds back: help it again
                String label = "✚" + ModText.text("story.panel.union.help").getString();
                int w = font.width(label);
                int hx = Math.min(tx, b[0] + b[2] - 10 - w);
                boolean hover = mouseX >= hx && mouseX < hx + w && mouseY >= y - 1 && mouseY < y + 10;
                if (hover) g.fill(hx - 1, y - 1, hx + w + 1, y + 9, 0x30B0221E);
                g.drawString(font, label, hx, y, SEAL, false);
                recruitBoxes.add(new int[]{hx, y - 1, w, 11});
                recruitIds.add("help|" + v);
            }
            y += 15;
        }
        wrapped(g, ModText.text(uni.length > 2 && uni[2].equals("true") ? "story.panel.union.ready" : "story.panel.union.hint"),
                x, y + 4, b[2] - 20, INK_SOFT);
    }

    /** "war|state|round|raid" (empty state before the war). */
    private String[] war() {
        for (String row : data.rows()) if (row.startsWith("war|")) return row.split("\\|", -1);
        return new String[]{"war", "", "0", ""};
    }

    /** The Red Road after the declaration: the war's state, then the five villages; one click asks, the second burns. */
    private void renderTargets(GuiGraphics g, int[] b, int mouseX, int mouseY) {
        String[] war = war();
        int x = b[0] + 10, y = b[1] + 26;
        g.drawString(font, org()[1], x, y, SEAL, false);
        y += 14;
        Component state = war[1].equals("battle") ? ModText.text("story.panel.war.battle", war[2])
                : war[1].equals("done") ? ModText.text("story.panel.war.done") : ModText.text("story.panel.war.campaign");
        y = wrapped(g, state, x, y, b[2] - 20, INK) + 8;
        recruitBoxes.clear();
        recruitIds.clear();
        boolean campaign = war[1].equals("campaign") && war[3].isEmpty();
        for (String row : data.rows()) {
            if (!row.startsWith("vil|")) continue;
            String[] v = row.split("\\|", -1);
            boolean ruined = v[2].equals("ruined"), attacked = v[2].equals("attacked");
            boolean asking = v[1].equals(confirmRaid);
            String line = (ruined ? "† " : attacked ? "※ " : campaign ? "▶ " : "· ") + ModText.text("story.panel.war.village." + v[1]).getString()
                    + " — " + ModText.text(asking ? "story.panel.war.sure" : "story.panel.war.state." + v[2]).getString();
            boolean pickable = campaign && !ruined && !attacked;
            boolean hover = mouseX >= x && mouseX < x + b[2] - 20 && mouseY >= y - 1 && mouseY < y + 12;
            if (hover && pickable) g.fill(x - 2, y - 2, x + b[2] - 22, y + 10, 0x30B0221E);
            g.drawString(font, line, x, y, asking ? SEAL : ruined ? INK_SOFT : INK, false);
            if (pickable) {
                recruitBoxes.add(new int[]{x, y - 1, b[2] - 20, 13});
                recruitIds.add("raid|" + v[1]);
            }
            y += 16;
        }
        if (campaign) wrapped(g, ModText.text("story.panel.war.hint"), x, Math.min(y + 6, b[1] + b[3] - 24), b[2] - 20, INK_SOFT);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (tab == Tab.PATH && button == 0) {
            for (int i = 0; i < recruitBoxes.size(); i++) {
                int[] r = recruitBoxes.get(i);
                if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
                    String id = recruitIds.get(i);
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.9F));
                    if (id.startsWith("task|") || id.startsWith("decide|") || id.startsWith("help|")) {
                        send(id);
                        return true;
                    }
                    if (id.startsWith("page|")) {   // another organisation's page
                        redPage = Integer.parseInt(id.substring(5));
                        confirmBuy = "";
                        return true;
                    }
                    if (id.startsWith("buy|") || id.startsWith("buyorg|")) {   // it costs ryo: the second click only
                        if (!id.equals(confirmBuy)) {
                            confirmBuy = id;
                            return true;
                        }
                        confirmBuy = "";
                        send(id);
                        return true;
                    }
                    if (id.startsWith("raid|")) {   // it is for good: the second click only
                        String key = id.substring(5);
                        if (!key.equals(confirmRaid)) {
                            confirmRaid = key;
                            return true;
                        }
                        confirmRaid = "";
                        send(id);
                    } else {
                        send("recruit|" + id);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void chapterRow(GuiGraphics g, Component line, boolean done, boolean now, int x, int y, int room) {
        if (now) g.fill(x - 4, y - 2, x - 2, y + 9, 0xFF000000 | SEAL);
        String shown = (done ? "✔ " : now ? "▶ " : "· ") + line.getString();
        if (font.width(shown) > room) shown = font.plainSubstrByWidth(shown, room - font.width("…")) + "…";
        g.drawString(font, shown, x, y, now ? SEAL : done ? INK : INK_SOFT, false);
    }

    private Component chapterTitle(int i) {
        if (i == 6 && !data.path().isEmpty()) return ModText.text("story.panel.ch.6." + data.path());
        return ModText.text("story.panel.ch." + i);
    }

    private void renderSide(GuiGraphics g, int[] b) {
        int x = b[0] + 10, y = b[1] + 26;
        if (data.sides().isEmpty()) {
            wrapped(g, ModText.text("story.panel.side_none"), x, y, b[2] - 20, INK_SOFT);
            return;
        }
        boolean heart = data.sides().stream().anyMatch(s -> s.startsWith("rom_"));
        if (heart) {
            g.drawString(font, ModText.text("story.panel.side.rom_title"), x, y, SEAL, false);
            y = wrapped(g, ModText.text("story.panel.side.rom_help"), x, y + 12, b[2] - 20, INK_SOFT) + 6;
            y = wrapped(g, ModText.text("story.panel.side.rom_rules"), x, y, b[2] - 20, INK_SOFT) + 6;   // one partner; who hears of what
        }
        for (String side : data.sides()) {
            String[] p = side.split("\\|");
            if (p[0].startsWith("rom_") && p.length >= 4) {   // a heroine: name, points, where they stand
                int points = Integer.parseInt(p[2]), stage = Integer.parseInt(p[3]);
                String standing = ModText.text(stage == 1 && points >= 40 ? "story.rom.stage.friend" : "story.rom.stage." + stage).getString();
                g.drawString(font, (stage < 0 ? "✕ " : "♥ ") + ModText.text("story.rom." + p[0].substring(4) + ".name").getString()
                        + "  " + (points > 0 ? "+" : "") + points + "  · " + standing, x, y,
                        stage < 0 ? INK_SOFT : points >= 30 ? SEAL : INK, false);
                y += 13;
                continue;
            }
            Component name = ModText.text("story.side." + p[0] + ".title");
            String state = p.length > 1 ? p[1] : "open";
            g.drawString(font, (state.equals("done") ? "✔ " : state.equals("active") ? "▶ " : "· ") + name.getString(), x, y,
                    state.equals("active") ? SEAL : INK, false);
            y += 13;
        }
    }

    /** Draws a paragraph wrapped to the width; returns the y below it. */
    private int wrapped(GuiGraphics g, Component text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : font.split(text, width)) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (orgBox != null && orgBox.isFocused() && key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) return super.keyPressed(key, scan, modifiers);
        if (StoryKeys.PANEL.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
