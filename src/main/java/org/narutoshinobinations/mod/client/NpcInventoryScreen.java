package org.narutoshinobinations.mod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NpcInventoryMenu;

/** A shinobi's armour, hands and bag, with the shinobi itself drawn beside them. */
public final class NpcInventoryScreen extends AbstractContainerScreen<NpcInventoryMenu> {
    public NpcInventoryScreen(NpcInventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 222;
        inventoryLabelY = 129;
    }

    private static final String[] JOBS = {"farm", "forest", "mine", "ranch", "repair", "courier", "craft", "gather"};

    @Override
    protected void init() {
        super.init();
        // the role panel, right of the inventory
        if (menu.canCommand() || menu.canDirect()) {
            int rx = leftPos + imageWidth + 6, ry = topPos + 36;
            boolean worker = menu.workerKind() || !menu.job().isEmpty() || menu.owned() && !menu.following();
            var shinobi = addRenderableWidget(net.minecraft.client.gui.components.Button.builder(ModText.text("screen.npc_inventory.role_shinobi"),
                    b -> role(0)).tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.npc_inventory.role_shinobi.hint")))
                    .bounds(rx, ry, 98, 20).build());
            shinobi.active = menu.canCommand() && !menu.following() && (!menu.workerKind() || menu.manager());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(ModText.text("screen.npc_inventory.role_worker"),
                    b -> role(1)).tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.npc_inventory.role_worker.hint")))
                    .bounds(rx, ry + 24, 98, 20).build()).active = menu.manager() && !menu.workerKind();
            if (menu.owned() && !menu.workerKind()) {
                addRenderableWidget(net.minecraft.client.gui.components.Button.builder(ModText.text("screen.npc_inventory.release"),
                        b -> role(2)).bounds(rx, ry + 56, 98, 20).build());
            }
        }
        if (!menu.canDirect()) return;
        // the job panel, left of the inventory
        int x = leftPos - 104, y = topPos + 36;
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(ModText.text(menu.workerKind() ? "screen.workforce.idle" : "screen.workforce.defending"),
                b -> job(-1)).bounds(x, y, 98, 18).build()).active = !menu.job().isEmpty();
        for (int i = 0; i < JOBS.length; i++) {
            final int index = i;
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(ModText.text("screen.workforce.tab." + JOBS[i]),
                    b -> job(index)).bounds(x, y + 20 + i * 20, 98, 18).build()).active = !JOBS[i].equals(menu.job());
        }
    }

    private void role(int role) {
        org.narutoshinobinations.mod.ModNetworking.CHANNEL.sendToServer(new NpcInventoryMenu.RolePacket(menu.npcId(), role));
    }

    private void job(int index) {
        org.narutoshinobinations.mod.ModNetworking.CHANNEL.sendToServer(new NpcInventoryMenu.JobPacket(menu.npcId(), index));
    }

    // a light panel like the game's own screens (it used to be dark)
    private static final int PANEL = 0xFFE6EAEF, EDGE = 0xFF9AA5B1, ACCENT = 0xFF28A9E8, HEAD = 0xFF1F78B0, TEXT = 0xFF2A2F36,
            MUTED = 0xFF5E6873, SLOT_EDGE = 0xFF8A949F, SLOT = 0xFFC9D0D8, VIEW = 0xFFD6DCE3;

    private void panel(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        graphics.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, EDGE);
        graphics.fill(x0, y0, x1, y1, PANEL);
        graphics.fill(x0, y0, x1, y0 + 2, ACCENT);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (menu.canCommand() || menu.canDirect()) {
            int rx = leftPos + imageWidth + 2;
            panel(graphics, rx, topPos, rx + 106, topPos + 120);
            graphics.drawString(font, ModText.text("screen.npc_inventory.role"), rx + 4, topPos + 6, HEAD, false);
            Component now = menu.workerKind() || !menu.job().isEmpty() ? ModText.text("screen.npc_inventory.role_worker")
                    : menu.following() ? ModText.text("screen.npc_inventory.role_shinobi") : menu.owned()
                    ? ModText.text("screen.npc_inventory.standing_by") : ModText.text("screen.npc_inventory.free");
            graphics.drawString(font, now, rx + 4, topPos + 18, TEXT, false);
        }
        if (menu.canDirect()) {
            int px = leftPos - 108;
            panel(graphics, px, topPos, leftPos - 2, topPos + 214);
            graphics.drawString(font, ModText.text("screen.npc_inventory.job"), px + 4, topPos + 6, HEAD, false);
            Component now = menu.job().isEmpty() ? ModText.text(menu.workerKind() ? "screen.workforce.idle" : "screen.workforce.defending")
                    : Component.literal(font.plainSubstrByWidth(menu.zoneName(), 96));
            graphics.drawString(font, now, px + 4, topPos + 17, TEXT, false);
            if (!menu.status().isEmpty()) {
                graphics.drawString(font, ModText.text("work.status." + menu.status()), px + 4, topPos + 202, MUTED, false);
            }
        }
        int x = leftPos, y = topPos;
        panel(graphics, x, y, x + imageWidth, y + imageHeight);
        graphics.fill(x + 50, y + 16, x + 168, y + 92, VIEW);
        for (Slot slot : menu.slots) {
            graphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, SLOT_EDGE);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, SLOT);
        }
        graphics.drawString(font, ModText.text("screen.npc_inventory.bag"), x + 8, y + 86, MUTED, false);
        if (menu.locked()) graphics.drawString(font, ModText.text("screen.npc_inventory.locked"), x + 60, y + 86, 0xFFB02020, false);
        if (minecraft != null && minecraft.level != null
                && minecraft.level.getEntity(menu.npcId()) instanceof LivingEntity npc) {
            // the shinobi a little smaller and higher: its health and hunger go under it
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x + 110, y + 66, 24,
                    (float) (x + 110 - mouseX), (float) (y + 30 - mouseY), npc);
            bar(graphics, x + 53, y + 70, ModText.text("screen.npc_inventory.health", (int) Math.ceil(npc.getHealth()), (int) Math.ceil(npc.getMaxHealth())),
                    npc.getHealth() / Math.max(1F, npc.getMaxHealth()), 0xFFD8312B);
            bar(graphics, x + 53, y + 81, ModText.text("screen.npc_inventory.food", menu.food(), 20), menu.food() / 20F, 0xFFC9822A);
            if (menu.tired()) graphics.drawString(font, ModText.text("screen.npc_inventory.tired"), x + 53, y + 19, 0xFFB02020, false);
        }
    }

    /** One line: what it is and how much, then a bar filled that far. */
    private void bar(GuiGraphics graphics, int x, int y, Component label, float part, int color) {
        graphics.drawString(font, label, x, y, TEXT, false);
        int bx = x + font.width(label) + 4, bw = Math.max(16, x + 112 - bx);
        graphics.fill(bx - 1, y, bx + bw + 1, y + 8, SLOT_EDGE);
        graphics.fill(bx, y + 1, bx + bw, y + 7, 0xFFF4F6F8);
        graphics.fill(bx, y + 1, bx + Math.round(bw * Math.max(0F, Math.min(1F, part))), y + 7, color);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
