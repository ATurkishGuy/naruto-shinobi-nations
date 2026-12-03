package org.narutoshinobinations.mod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.narutoshinobinations.mod.DepotActions;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.VillageDepotMenu;

/** A depot chest or a joined group: 54 slots a page, the shared filter row and (for managers) the tier buttons. */
public final class DepotChestScreen extends AbstractContainerScreen<VillageDepotMenu> {
    private Button previous, next;

    public DepotChestScreen(VillageDepotMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 258;
        inventoryLabelY = 166;
    }

    @Override
    protected void init() {
        super.init();
        if (menu.manager()) {
            addRenderableWidget(Button.builder(Component.literal("-"), b -> tier(-1)).bounds(leftPos + 120, topPos + 3, 14, 12).build())
                    .active = menu.tier() > 1;
            addRenderableWidget(Button.builder(Component.literal("+"), b -> tier(1)).bounds(leftPos + 156, topPos + 3, 14, 12).build());
        }
        if (menu.pages() > 1) {
            previous = addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(-1)).bounds(leftPos - 22, topPos + 60, 18, 20).build());
            next = addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(1)).bounds(leftPos + imageWidth + 4, topPos + 60, 18, 20).build());
            turn(0);
        }
    }

    private void turn(int delta) {
        menu.setPage(menu.page() + delta);
        if (previous != null) previous.active = menu.page() > 0;
        if (next != null) next.active = menu.page() < menu.pages() - 1;
    }

    private void tier(int delta) {
        ModNetworking.CHANNEL.sendToServer(new DepotActions.TierPacket(menu.pos(), delta));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFC6C6C6);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 2, 0xFFFFFFFF);
        graphics.fill(leftPos, topPos + imageHeight - 2, leftPos + imageWidth, topPos + imageHeight, 0xFF555555);
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            if (!slot.isActive()) continue;
            int x = leftPos + slot.x - 1, y = topPos + slot.y - 1;
            boolean filter = i >= menu.filterStart && i < menu.playerStart;
            graphics.fill(x, y, x + 18, y + 18, 0xFFFFFFFF);
            graphics.fill(x, y, x + 17, y + 17, 0xFF555555);
            graphics.fill(x + 1, y + 1, x + 17, y + 17, filter ? 0xFF7A6A9A : 0xFF8B8B8B);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 5, 0x404040, false);
        if (menu.manager()) graphics.drawCenteredString(font, Integer.toString(menu.tier()), 145, 5, 0xFFFFFF);
        if (menu.chests() > 1) {
            graphics.drawString(font, ModText.text("screen.depot.group", menu.chests(), menu.page() + 1, menu.pages()), 8, 128, 0x404040, false);
        }
        graphics.drawString(font, ModText.text("screen.depot.filter"), 8, 138, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(8, 148, 162, 16, mouseX, mouseY) && menu.getCarried().isEmpty() && hoveredSlot != null && !hoveredSlot.hasItem()) {
            graphics.renderTooltip(font, ModText.text("screen.depot.filter.hint"), mouseX, mouseY);
        }
    }
}
