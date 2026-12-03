package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.ShinobiHire;

/**
 * Hiring from an organisation (PLAN_CIRAKLIK_KIRALAMA_ANLASMA.md, part 2): the organisations down the left, their
 * members as cards in the middle (a click picks one), the days and the bill on the right, the two ready packages,
 * and under it all the village's running contracts.
 */
public final class HireScreen extends Screen {
    private static final int W = 452, H = 250, CARD_W = 104, CARD_H = 24;
    private static final int CARD_ROWS = 5, CARDS_PER_PAGE = 2 * CARD_ROWS;
    private static int orgIndex;
    private static int days = 30;
    private final ShinobiHire.Screen data;
    private final Set<String> picked = new LinkedHashSet<>();
    private Button sign;
    private int page;

    public HireScreen(ShinobiHire.Screen data) {
        super(ModText.text("screen.hire.title"));
        this.data = data;
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private ShinobiHire.Org org() { return ShinobiHire.Org.values()[orgIndex]; }

    /** 0 free, 1 with another village, 2 dead, 3 ours. */
    private int state(NarutoNpcVariant member) {
        String prefix = org().key + ":" + member.key() + ":";
        for (String entry : data.members()) if (entry.startsWith(prefix)) return entry.charAt(entry.length() - 1) - '0';
        return 0;
    }

    private List<NarutoNpcVariant> free() {
        List<NarutoNpcVariant> out = new ArrayList<>();
        for (NarutoNpcVariant m : org().members) if (state(m) == 0) out.add(m);
        return out;
    }

    private int price() {
        return ShinobiHire.price(org(), picked.size(), days);
    }

    @Override
    protected void init() {
        clearWidgets();
        int x = left(), y = top();
        for (int i = 0; i < ShinobiHire.Org.values().length; i++) {
            int index = i;
            Component label = ModText.text("hire.org." + ShinobiHire.Org.values()[i].key);
            Button.Builder builder = Button.builder(fitLabel(label, 88), b -> {
                orgIndex = index;
                picked.clear();
                page = 0;
                init();
            }).bounds(x + 8, y + 30 + i * 24, 96, 20);
            if (font.width(label) > 88) builder.tooltip(Tooltip.create(label));
            addRenderableWidget(builder.build()).active = i != orgIndex;
        }
        if (pageCount() > 1) {
            int arrowsY = y + 30 + ShinobiHire.Org.values().length * 24;
            addRenderableWidget(Button.builder(Component.literal("<"), b -> {
                page--;
                init();
            }).bounds(x + 8, arrowsY, 44, 18).build()).active = page > 0;
            addRenderableWidget(Button.builder(Component.literal(">"), b -> {
                page++;
                init();
            }).bounds(x + 60, arrowsY, 44, 18).build()).active = page + 1 < pageCount();
        }
        int gx = x + 112, gy = y + 30 + CARD_ROWS * (CARD_H + 4) + 2;
        addRenderableWidget(Button.builder(ModText.text("screen.hire.all"), b -> {
            picked.clear();
            free().forEach(m -> picked.add(m.key()));
            refresh();
        }).bounds(gx, gy, 104, 18).build());
        addRenderableWidget(Button.builder(ModText.text("screen.hire.clear"), b -> {
            picked.clear();
            refresh();
        }).bounds(gx + 108, gy, 104, 18).build());
        // the days
        int rx = x + W - 116;
        for (int i = 0; i < ShinobiHire.DAYS.length; i++) {
            int d = ShinobiHire.DAYS[i];
            Button day = addRenderableWidget(Button.builder(ModText.text("screen.hire.days", d), b -> {
                days = d;
                init();
            }).bounds(rx + i * 36, y + 40, 34, 18).build());
            day.active = d != days;
        }
        // the two ready packages
        addRenderableWidget(Button.builder(ModText.text("screen.hire.package_all"), b -> {
            days = 30;
            picked.clear();
            free().forEach(m -> picked.add(m.key()));
            init();
        }).bounds(rx, y + 76, 108, 18).build());
        addRenderableWidget(Button.builder(ModText.text("screen.hire.package_two"), b -> {
            days = 90;
            picked.clear();
            free().stream().limit(2).forEach(m -> picked.add(m.key()));
            init();
        }).bounds(rx, y + 98, 108, 18).build());
        sign = addRenderableWidget(Button.builder(ModText.text("screen.hire.sign").withStyle(ChatFormatting.BOLD), b -> {
            ModNetworking.CHANNEL.sendToServer(new ShinobiHire.Request(org().key, List.copyOf(picked), days));
            onClose();
        }).bounds(rx, y + 196, 108, 22).build());
        addRenderableWidget(Button.builder(ModText.text("screen.village_management.back"), b -> onClose())
                .bounds(x + 8, y + H - 28, 96, 20).build());
        refresh();
    }

    private int pageCount() {
        return (org().members.size() + CARDS_PER_PAGE - 1) / CARDS_PER_PAGE;
    }

    private List<NarutoNpcVariant> pageMembers() {
        int start = page * CARDS_PER_PAGE;
        return org().members.subList(start, Math.min(start + CARDS_PER_PAGE, org().members.size()));
    }

    private Component fitLabel(Component label, int width) {
        return font.width(label) <= width ? label
                : Component.literal(font.plainSubstrByWidth(label.getString(), width - font.width("...")) + "...");
    }

    private void refresh() {
        if (sign != null) sign.active = data.kage() && !picked.isEmpty() && data.ryo() >= price();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button != 0) return false;
        List<NarutoNpcVariant> members = pageMembers();
        for (int i = 0; i < members.size(); i++) {
            int cx = left() + 112 + (i % 2) * (CARD_W + 4), cy = top() + 30 + (i / 2) * (CARD_H + 4);
            if (mx >= cx && mx < cx + CARD_W && my >= cy && my < cy + CARD_H && state(members.get(i)) == 0) {
                String key = members.get(i).key();
                if (!picked.remove(key)) picked.add(key);
                refresh();
                return true;
            }
        }
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x = left(), y = top();
        // a dark cloak with a red cloud stripe
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, 0xFF0C0C10);
        g.fill(x, y, x + W, y + H, 0xFF1B1C24);
        g.fill(x, y, x + W, y + 22, 0xFF6E1018);
        g.fill(x, y + 22, x + W, y + 23, 0xFFC23B3B);
        g.drawString(font, title, x + 10, y + 7, 0xFFF4E6D0, false);
        Component purse = ModText.text("screen.hire.purse", data.ryo() >= 1_000_000 ? "∞" : String.valueOf(data.ryo()));
        g.drawString(font, purse, x + W - 10 - font.width(purse), y + 7, 0xFFF2D27A, false);
        if (pageCount() > 1) {
            g.drawCenteredString(font, ModText.text("screen.hire.page", page + 1, pageCount()),
                    x + 56, y + 52 + ShinobiHire.Org.values().length * 24, 0xFFD8D8E0);
        }
        Component hoveredLabel = null;
        // the cards
        List<NarutoNpcVariant> members = pageMembers();
        for (int i = 0; i < members.size(); i++) {
            NarutoNpcVariant m = members.get(i);
            int cx = x + 112 + (i % 2) * (CARD_W + 4), cy = y + 30 + (i / 2) * (CARD_H + 4);
            int state = state(m);
            boolean on = picked.contains(m.key());
            boolean hover = mouseX >= cx && mouseX < cx + CARD_W && mouseY >= cy && mouseY < cy + CARD_H;
            int back = state == 3 ? 0xFF1F4A2A : state != 0 ? 0xFF2A2A2E : on ? 0xFF7A1B22 : hover ? 0xFF34353F : 0xFF262731;
            g.fill(cx, cy, cx + CARD_W, cy + CARD_H, on ? 0xFFE04848 : 0xFF3A3B46);
            g.fill(cx + 1, cy + 1, cx + CARD_W - 1, cy + CARD_H - 1, back);
            Component label = m.displayComponent();
            if (hover && font.width(label) > CARD_W - 10) hoveredLabel = label;
            g.drawString(font, fitLabel(label, CARD_W - 10), cx + 5, cy + 4, state == 0 || state == 3 ? 0xFFF0F0F0 : 0xFF8A8A90, false);
            Component note = state == 1 ? ModText.text("screen.hire.state.busy") : state == 2 ? ModText.text("screen.hire.state.dead")
                    : state == 3 ? ModText.text("screen.hire.state.ours") : on ? ModText.text("screen.hire.state.picked")
                    : ModText.text("screen.hire.state.free");
            g.drawString(font, note, cx + 5, cy + 14, state == 3 ? 0xFF7CDB8F : on ? 0xFFFFC0C0 : 0xFF9A9AA6, false);
        }
        // the bill
        int rx = x + W - 116, ry = y + 30;
        g.drawString(font, ModText.text("screen.hire.duration"), rx, ry, 0xFFD8D8E0, false);
        g.drawString(font, ModText.text("screen.hire.packages"), rx, y + 65, 0xFF9A9AA6, false);
        int by = y + 124;
        int base = ShinobiHire.base(org(), picked.size(), days);
        g.drawString(font, ModText.text("screen.hire.weekly", org().weekly), rx, by - 4, 0xFFF2D27A, false);
        g.drawString(font, ModText.text("screen.hire.bill_base", picked.size(), days), rx, by + 7, 0xFFB8B8C4, false);
        g.drawString(font, Component.literal("= " + base + " ryo"), rx, by + 18, 0xFFB8B8C4, false);
        by += 31;
        if (!picked.isEmpty() && picked.size() >= org().members.size()) {
            g.drawString(font, ModText.text("screen.hire.discount_all"), rx, by, 0xFF7CDB8F, false);
            by += 11;
        }
        if (days >= 90) {
            g.drawString(font, ModText.text("screen.hire.discount_long"), rx, by, 0xFF7CDB8F, false);
            by += 11;
        }
        g.fill(rx, y + 176, rx + 108, y + 177, 0xFF55565F);
        g.drawString(font, ModText.text("screen.hire.total", price()).withStyle(ChatFormatting.BOLD), rx, y + 181,
                data.ryo() >= price() ? 0xFFF2D27A : 0xFFE06060, false);
        // the running contracts
        int cy = y + 30 + CARD_ROWS * (CARD_H + 4) + 26;
        g.drawString(font, ModText.text("screen.hire.contracts"), x + 112, cy, 0xFFD8D8E0, false);
        cy += 12;
        if (data.contracts().isEmpty()) g.drawString(font, ModText.text("screen.hire.no_contracts"), x + 112, cy, 0xFF7A7A86, false);
        for (String entry : data.contracts()) {
            String[] parts = entry.split(":", 3);
            if (parts.length < 3 || cy > y + H - 14) continue;
            List<String> names = new ArrayList<>();
            for (String key : parts[2].split(",")) names.add(NarutoNpcVariant.fromKey(key).displayComponent().getString());
            Component line = ModText.text("screen.hire.contract_line", ModText.text("hire.org." + parts[0]), String.join(", ", names), parts[1]);
            for (net.minecraft.util.FormattedCharSequence part : font.split(line, W - 232)) {   // wraps up to the bill column
                if (cy > y + H - 14) break;
                g.drawString(font, part, x + 112, cy, 0xFFB8B8C4, false);
                cy += 10;
            }
        }
        if (!data.kage()) g.drawString(font, ModText.text("screen.hire.kage_only"), x + 8, y + H - 44, 0xFFE06060, false);
        super.render(g, mouseX, mouseY, partialTick);
        if (hoveredLabel != null) g.renderTooltip(font, hoveredLabel, mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
