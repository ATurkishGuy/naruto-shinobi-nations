package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.GiftCaravans;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;

/**
 * Picking the carrier team for a gift: the village's people who can go (couriers first, then the nearest), one row
 * each: a tick when chosen, the name, rank, job and how far. One to four; Send sets them out.
 */
public final class GiftSendScreen extends Screen {
    private static final int ROW = 20;
    private final Screen back;
    private final String target, targetName, giftKey;
    private final int action;
    private List<GiftCaravans.Candidate> list = List.of();
    private final Set<UUID> chosen = new LinkedHashSet<>();
    private int scroll;
    private Button send;

    private GiftSendScreen(Screen back, String target, String targetName, String giftKey, int action) {
        super(ModText.text("screen.gift.title", ModText.text("screen.village_management." + giftKey), targetName));
        this.back = back;
        this.target = target;
        this.targetName = targetName;
        this.giftKey = giftKey;
        this.action = action;
    }

    /** From the village screen: asks the server who can carry, and shows this screen meanwhile. */
    public static void open(String target, String targetName, String giftKey, int action) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new GiftSendScreen(mc.screen, target, targetName, giftKey, action));
        ModNetworking.CHANNEL.sendToServer(new GiftCaravans.Request(0, target, action, List.of()));
    }

    public static void receive(GiftCaravans.Candidates packet) {
        if (Minecraft.getInstance().screen instanceof GiftSendScreen screen && screen.target.equals(packet.target()) && screen.action == packet.action()) {
            screen.list = packet.list();
            screen.chosen.removeIf(id -> screen.list.stream().noneMatch(c -> c.id().equals(id)));
            screen.rebuildWidgets();
        }
    }

    private int panelW() { return Math.min(440, width - 20); }
    private int panelH() { return Math.min(320, height - 20); }
    private int left() { return (width - panelW()) / 2; }
    private int top() { return (height - panelH()) / 2; }
    private int listTop() { return top() + 66; }
    private int listBottom() { return top() + panelH() - 36; }
    private int rows() { return Math.max(1, (listBottom() - listTop()) / ROW); }

    @Override
    protected void init() {
        int x = left(), w = panelW(), by = top() + panelH() - 28;
        scroll = Math.max(0, Math.min(scroll, list.size() - rows()));
        addRenderableWidget(Button.builder(ModText.text("screen.gift.back"), b -> onClose()).bounds(x + 10, by, 90, 20).build());
        send = addRenderableWidget(Button.builder(ModText.text("screen.gift.send", chosen.size()), b -> {
            ModNetworking.CHANNEL.sendToServer(new GiftCaravans.Request(1, target, action, new ArrayList<>(chosen)));
            onClose();
        }).bounds(x + w - 140, by, 130, 20).build());
        send.active = !chosen.isEmpty();
        if (list.size() > rows()) {   // arrows beside the list, besides the wheel
            addRenderableWidget(Button.builder(Component.literal("▲"), b -> scrollBy(-rows())).bounds(x + w - 24, listTop(), 16, 16).build()).active = scroll > 0;
            addRenderableWidget(Button.builder(Component.literal("▼"), b -> scrollBy(rows())).bounds(x + w - 24, listBottom() - 16, 16, 16).build())
                    .active = scroll + rows() < list.size();
        }
    }

    private void scrollBy(int by) {
        scroll = Math.max(0, Math.min(scroll + by, list.size() - rows()));
        rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x = left(), y = top(), w = panelW(), h = panelH();
        g.fill(x, y, x + w, y + h, 0xF0101620);
        g.fill(x, y, x + w, y + 2, 0xFFE0A030);
        g.fill(x, y + h - 1, x + w, y + h, 0xFF2A3442);
        g.drawString(font, font.plainSubstrByWidth(title.getString(), w - 20), x + 10, y + 10, 0xFFE6B0, false);
        g.drawWordWrap(font, ModText.text("screen.gift.hint"), x + 10, y + 24, w - 20, 0x9AA4B0);
        int lw = w - (list.size() > rows() ? 40 : 20);
        if (list.isEmpty()) {
            g.drawWordWrap(font, ModText.text("screen.gift.none"), x + 14, listTop() + 8, w - 28, 0xC8A060);
        }
        for (int i = 0; i < rows() && scroll + i < list.size(); i++) {
            GiftCaravans.Candidate c = list.get(scroll + i);
            int ry = listTop() + i * ROW;
            boolean on = chosen.contains(c.id()), hover = mouseX >= x + 10 && mouseX < x + 10 + lw && mouseY >= ry && mouseY < ry + ROW - 2;
            g.fill(x + 10, ry, x + 10 + lw, ry + ROW - 2, on ? 0x6632A060 : hover ? 0x33FFFFFF : 0x2A1E2836);
            if (on) g.fill(x + 10, ry, x + 13, ry + ROW - 2, 0xFF50D080);
            g.drawString(font, on ? "✔" : "○", x + 18, ry + 5, on ? 0x74E8A8 : 0x6A7684, false);
            int nameW = Math.min(150, lw / 3);
            g.drawString(font, font.plainSubstrByWidth(c.name(), nameW), x + 32, ry + 5, 0xF0F0F0, false);
            String rank = ModText.text("rank." + c.rank()).getString(), job = ModText.text(c.job()).getString();
            g.drawString(font, font.plainSubstrByWidth(rank + "  ·  " + job, lw - nameW - 100), x + 38 + nameW, ry + 5, 0x9AA4B0, false);
            String far = c.distance() < 0 ? ModText.text("screen.gift.other_world").getString() : ModText.text("screen.gift.far", c.distance()).getString();
            g.drawString(font, far, x + 6 + lw - font.width(far), ry + 5, 0x7C8896, false);
        }
        g.drawString(font, ModText.text("screen.gift.chosen", chosen.size()), x + 110, y + h - 22, chosen.isEmpty() ? 0x8A96A4 : 0x74E8A8, false);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = left(), lw = panelW() - (list.size() > rows() ? 40 : 20);
        if (button == 0 && mouseX >= x + 10 && mouseX < x + 10 + lw && mouseY >= listTop() && mouseY < listTop() + rows() * ROW) {
            int i = scroll + (int) ((mouseY - listTop()) / ROW);
            if (i < list.size()) {
                UUID id = list.get(i).id();
                if (!chosen.remove(id) && chosen.size() < GiftCaravans.MAX_CARRIERS) chosen.add(id);
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scrollBy(-(int) Math.signum(delta) * 3);
        return true;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(back);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
