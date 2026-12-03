package org.narutoshinobinations.mod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ServerboundSelectVillagePacket;
import org.narutoshinobinations.mod.ShinobiVillage;

public final class VillageSelectionScreen extends Screen {
    private static final int PANEL_WIDTH = 280;

    public VillageSelectionScreen() {
        super(ModText.text("screen.village_selection.title"));
    }

    @Override
    protected void init() {
        int x = (width - PANEL_WIDTH) / 2;
        int y = height / 2 - 72;
        int index = 0;
        for (ShinobiVillage village : ShinobiVillage.values()) {
            int column = index % 2;
            int row = index / 2;
            addRenderableWidget(Button.builder(village.displayComponent(), button -> choose(village))
                    .bounds(x + column * 142, y + row * 26, 138, 22)
                    .build());
            index++;
        }
    }

    private void choose(ShinobiVillage village) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundSelectVillagePacket(village.key()));
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int x = width / 2;
        int y = height / 2 - 112;
        graphics.drawCenteredString(font, title, x, y, 0xFFFFFF);
        graphics.drawCenteredString(font, ModText.text("screen.village_selection.warning"), x, y + 16, 0xFFB45E);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
