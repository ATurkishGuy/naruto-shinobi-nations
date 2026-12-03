package org.narutoshinobinations.mod.client;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.BedPackets;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;

/** Who sleeps in this bed: one of the village's shinobi or workers, nobody (kept for players), or open (found by itself). */
public final class BedAssignScreen extends Screen {
    private static final int ROWS = 10;
    private final BedPackets.Open data;
    private int page;

    public BedAssignScreen(BedPackets.Open data) {
        super(ModText.text("screen.bed_assign.title"));
        this.data = data;
    }

    private int left() { return (width - 300) / 2; }
    private int top() { return Math.max(4, (height - 300) / 2); }

    @Override
    protected void init() {
        int x = left(), y = top();
        addRenderableWidget(Button.builder(ModText.text("screen.bed_assign.keep").withStyle(data.closed() ? ChatFormatting.GREEN : ChatFormatting.WHITE),
                b -> choose(null, true)).tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.bed_assign.keep.hint")))
                .bounds(x + 10, y + 24, 136, 20).build());
        addRenderableWidget(Button.builder(ModText.text("screen.bed_assign.open"), b -> choose(null, false))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.bed_assign.open.hint")))
                .bounds(x + 154, y + 24, 136, 20).build());
        List<BedPackets.Entry> entries = data.entries();
        int pages = Math.max(1, (entries.size() + ROWS - 1) / ROWS);
        page = Math.min(page, pages - 1);
        for (int i = page * ROWS; i < Math.min(entries.size(), page * ROWS + ROWS); i++) {
            BedPackets.Entry entry = entries.get(i);
            boolean owner = entry.id().equals(data.owner());
            Component label = Component.literal((owner ? "> " : "") + entry.name() + "  ")
                    .append(ModText.text(entry.worker() ? "screen.bed_assign.worker" : "screen.bed_assign.shinobi").withStyle(ChatFormatting.GRAY));
            addRenderableWidget(Button.builder(label, b -> choose(entry, false)).bounds(x + 10, y + 52 + (i - page * ROWS) * 22, 280, 20).build())
                    .active = !owner;
        }
        if (pages > 1) {
            addRenderableWidget(Button.builder(Component.literal("<"), b -> { page--; rebuildWidgets(); }).bounds(x + 10, y + 274, 20, 18).build()).active = page > 0;
            addRenderableWidget(Button.builder(Component.literal(">"), b -> { page++; rebuildWidgets(); }).bounds(x + 270, y + 274, 20, 18).build()).active = page < pages - 1;
        }
    }

    private void choose(BedPackets.Entry entry, boolean keep) {
        ModNetworking.CHANNEL.sendToServer(new BedPackets.Choose(data.bed(), entry == null ? null : entry.id(), keep));
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int x = left(), y = top();
        graphics.fill(x, y, x + 300, y + 300, 0xEE101218);
        graphics.fill(x, y, x + 300, y + 2, 0xFF28A9E8);
        graphics.drawCenteredString(font, title, x + 150, y + 8, 0xFFFFFF);
        if (data.entries().isEmpty()) graphics.drawCenteredString(font, ModText.text("screen.bed_assign.none"), x + 150, y + 120, 0xB0B0B0);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
