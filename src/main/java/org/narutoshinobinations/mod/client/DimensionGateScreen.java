package org.narutoshinobinations.mod.client;

import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ServerboundOpenDimensionGatePacket;

public final class DimensionGateScreen extends Screen {
    private static final int PAGE_SIZE = 8;
    private final List<String> dimensions;
    private int page;

    public DimensionGateScreen(List<String> dimensions) {
        super(ModText.text("screen.dimension_gate.title"));
        this.dimensions = dimensions.stream().distinct().sorted(Comparator.naturalOrder()).toList();
    }

    @Override
    protected void init() {
        rebuildButtons();
    }

    private void rebuildButtons() {
        clearWidgets();
        int first = page * PAGE_SIZE;
        int last = Math.min(dimensions.size(), first + PAGE_SIZE);
        int centerX = width / 2;
        int top = Math.max(42, height / 2 - 102);
        for (int index = first; index < last; index++) {
            String dimension = dimensions.get(index);
            int row = index - first;
            addRenderableWidget(Button.builder(Component.literal(dimension), button -> choose(dimension))
                    .bounds(centerX - 130, top + row * 22, 260, 20)
                    .build());
        }

        int pageCount = Math.max(1, (dimensions.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        Button previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> changePage(-1))
                .bounds(centerX - 130, top + PAGE_SIZE * 22 + 5, 42, 20).build());
        previous.active = page > 0;
        Button next = addRenderableWidget(Button.builder(Component.literal(">"), button -> changePage(1))
                .bounds(centerX + 88, top + PAGE_SIZE * 22 + 5, 42, 20).build());
        next.active = page + 1 < pageCount;
        addRenderableWidget(Button.builder(ModText.text("screen.dimension_gate.cancel"), button -> onClose())
                .bounds(centerX - 55, top + PAGE_SIZE * 22 + 5, 110, 20).build());
    }

    private void changePage(int amount) {
        int pageCount = Math.max(1, (dimensions.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(pageCount - 1, page + amount));
        rebuildButtons();
    }

    private void choose(String dimension) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundOpenDimensionGatePacket(dimension));
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        int pageCount = Math.max(1, (dimensions.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        graphics.drawCenteredString(font,
                ModText.text("screen.dimension_gate.page", page + 1, pageCount),
                width / 2, height - 22, 0xA0A0A0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
