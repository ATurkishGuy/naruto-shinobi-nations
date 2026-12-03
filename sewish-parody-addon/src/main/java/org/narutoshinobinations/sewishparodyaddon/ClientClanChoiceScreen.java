package org.narutoshinobinations.sewishparodyaddon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ClientClanChoiceScreen extends Screen {
    private final int phase;

    private ClientClanChoiceScreen(int phase) {
        super(Component.translatable(phase == 1
                ? "screen.sewish_parody_addon.choice_title"
                : "screen.sewish_parody_addon.confirm_title"));
        this.phase = phase;
    }

    public static void open(int phase) {
        Minecraft.getInstance().setScreen(new ClientClanChoiceScreen(phase));
    }

    @Override
    protected void init() {
        int y = phase == 1 ? height - 46 : height / 2 + 18;
        int center = phase == 1 ? 132 : width / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.yes"), button -> respond(phase == 1 ? 1 : 2))
                .bounds(center - 104, y, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.no"), button -> respond(0))
                .bounds(center + 4, y, 100, 20).build());
    }

    private void respond(int response) {
        AddonNetworking.CHANNEL.sendToServer(new ServerboundClanChoicePacket(response));
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        if (phase == 1) {
            graphics.drawString(font, title, 28, height - 82, 0x55E6FF, true);
            graphics.drawString(font, Component.translatable("screen.sewish_parody_addon.choice_message"),
                    28, height - 66, 0xFFFFFF, true);
        } else {
            graphics.drawCenteredString(font, title, width / 2, height / 2 - 18, 0x55E6FF);
            graphics.drawCenteredString(font, Component.translatable("screen.sewish_parody_addon.confirm_message"),
                    width / 2, height / 2, 0xFFFFFF);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
