package org.narutoshinobinations.mod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import org.narutoshinobinations.mod.ClientboundAffiliationConfirmationPacket;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ServerboundAffiliationDecisionPacket;

public final class AffiliationRequestConfirmationScreen extends Screen {
    private final ClientboundAffiliationConfirmationPacket packet;

    public AffiliationRequestConfirmationScreen(ClientboundAffiliationConfirmationPacket packet) {
        super(ModText.text("screen.affiliation.confirmation.title"));
        this.packet = packet;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int cy = height / 2;
        addRenderableWidget(Button.builder(ModText.text("screen.affiliation.confirmation.yes"), ignored -> {
                    ModNetworking.CHANNEL.sendToServer(new ServerboundAffiliationDecisionPacket(
                            packet.requestId(), packet.accept()));
                    onClose();
                }).bounds(cx - 106, cy + 22, 100, 22).build());
        addRenderableWidget(Button.builder(ModText.text("screen.affiliation.confirmation.no"), ignored -> onClose())
                .bounds(cx + 6, cy + 22, 100, 22).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int cx = width / 2;
        int cy = height / 2;
        graphics.fill(cx - 210, cy - 72, cx + 210, cy + 58, 0xE8121720);
        graphics.drawCenteredString(font, title, cx, cy - 54, 0xFFFFFF);
        graphics.drawCenteredString(font, ModText.text(packet.accept()
                        ? "screen.affiliation.confirmation.accept_message"
                        : "screen.affiliation.confirmation.reject_message",
                packet.applicantName(), packet.targetName()), cx, cy - 20,
                packet.accept() ? 0x62DF8B : 0xFF6666);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
