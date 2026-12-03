package org.narutoshinobinations.mod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ServerboundRequestVillageManagementPacket;
import org.narutoshinobinations.mod.ServerboundOpenVillageStoragePacket;
import org.narutoshinobinations.mod.ServerboundUnlockVillageStoragePacket;
import org.narutoshinobinations.mod.VillageStorageData;
import org.narutoshinobinations.mod.VillageStorageMenu;

public final class VillageStorageScreen extends AbstractContainerScreen<VillageStorageMenu> {
    private static final int CONTENT_ROWS = 20;
    private int contentPage;
    private int contentPanelX;
    private int contentPanelWidth;
    private Button previousContentPage;
    private Button nextContentPage;

    public VillageStorageScreen(VillageStorageMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 736;
        imageHeight = 476;
        inventoryLabelY = 379;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("<"), ignored -> back())
                .bounds(leftPos + 8, topPos + 2, 22, 18).build());
        Button previous = addRenderableWidget(Button.builder(Component.literal("<"), ignored -> openTier(menu.tier() - 1))
                .bounds(leftPos + imageWidth - 142, topPos + 2, 22, 18).build());
        previous.active = menu.tier() > 1;
        Button next = addRenderableWidget(Button.builder(Component.literal(">"), ignored -> openTier(menu.tier() + 1))
                .bounds(leftPos + imageWidth - 28, topPos + 2, 22, 18).build());
        next.active = menu.tier() < menu.maxTier();
        contentPanelX = 2;
        contentPanelWidth = Math.max(0, leftPos - contentPanelX - 4);
        if (contentPanelWidth >= 74) {
            previousContentPage = addRenderableWidget(Button.builder(Component.literal("<"), ignored -> {
                        contentPage = Math.max(0, contentPage - 1);
                    }).bounds(contentPanelX + 5, topPos + 28, 20, 16).build());
            nextContentPage = addRenderableWidget(Button.builder(Component.literal(">"), ignored -> {
                        contentPage = Math.min(contentPageCount() - 1, contentPage + 1);
                    }).bounds(contentPanelX + contentPanelWidth - 25, topPos + 28, 20, 16).build());
            updateContentPageButtons();
        }
        if (!menu.tierUnlocked() && menu.canUnlock()) {
            addRenderableWidget(Button.builder(ModText.text("screen.village_storage.unlock_tier",
                            menu.tier(), menu.unlockCost()), ignored ->
                            ModNetworking.CHANNEL.sendToServer(new ServerboundUnlockVillageStoragePacket(menu.tier())))
                    .bounds(leftPos + imageWidth / 2 - 90, topPos + 213, 180, 24).build());
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateContentPageButtons();
    }

    private void updateContentPageButtons() {
        int pages = contentPageCount();
        contentPage = Math.max(0, Math.min(contentPage, pages - 1));
        if (previousContentPage != null) previousContentPage.active = contentPage > 0;
        if (nextContentPage != null) nextContentPage.active = contentPage + 1 < pages;
    }

    private int contentPageCount() {
        int perPage = contentsPerPage();
        return Math.max(1, (itemCounts().size() + perPage - 1) / perPage);
    }

    private int contentsPerPage() {
        return contentPanelWidth >= 200 ? CONTENT_ROWS * 2 : CONTENT_ROWS;
    }

    private void openTier(int tier) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundOpenVillageStoragePacket(false, tier));
    }

    private void back() {
        if (minecraft != null && minecraft.player != null) minecraft.player.closeContainer();
        ModNetworking.CHANNEL.sendToServer(new ServerboundRequestVillageManagementPacket());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFC6C6C6);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 3, 0xFFFFFFFF);
        graphics.fill(leftPos, topPos + imageHeight - 3, leftPos + imageWidth,
                topPos + imageHeight, 0xFF555555);
        for (int row = 0; row < 20; row++) {
            for (int column = 0; column < 40; column++) {
                int x = leftPos + 7 + column * 18;
                int y = topPos + 21 + row * 18;
                graphics.fill(x, y, x + 18, y + 18, 0xFFFFFFFF);
                graphics.fill(x, y, x + 17, y + 17, 0xFF555555);
                graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
            }
        }
        graphics.fill(leftPos + 294, topPos + 387, leftPos + 460, topPos + 467, 0xFFD8D8D8);
        graphics.fill(leftPos + 295, topPos + 388, leftPos + 459, topPos + 466, 0xFFBEBEBE);
        if (!menu.tierUnlocked()) {
            graphics.fill(leftPos + 7, topPos + 21, leftPos + imageWidth - 8, topPos + 382, 0xE0181C24);
            graphics.fill(leftPos + imageWidth / 2 - 112, topPos + 170,
                    leftPos + imageWidth / 2 + 112, topPos + 251, 0xF00C1016);
            graphics.fill(leftPos + imageWidth / 2 - 112, topPos + 170,
                    leftPos + imageWidth / 2 + 112, topPos + 173, 0xFF28A9E8);
        }
        if (menu.depotMode()) {
            // the inbox slots (old storage waiting for couriers)
            for (int slot = org.narutoshinobinations.mod.DepotStorageView.DEPOT_SLOTS; slot < VillageStorageData.SLOT_COUNT; slot++) {
                int x = leftPos + 8 + (slot % 40) * 18, y = topPos + 22 + (slot / 40) * 18;
                graphics.fill(x, y, x + 16, y + 16, 0x60E8A040);
            }
            graphics.fill(leftPos + 462, topPos + 387, leftPos + 730, topPos + 467, 0xE8101218);
            graphics.fill(leftPos + 462, topPos + 387, leftPos + 730, topPos + 389, 0xFF28A9E8);
        }
        renderCountPanel(graphics);
    }

    private static final int COURIER_LINE = 11;

    private void renderCouriers(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = 466, y = 391;
        graphics.drawString(font, ModText.text("screen.village_storage.couriers"), x, y, 0x74C8F0, false);
        java.util.List<org.narutoshinobinations.mod.CourierPackets.Entry> list = ClientCourierStatus.couriers();
        if (list.isEmpty()) {
            graphics.drawString(font, ModText.text("screen.village_storage.no_couriers"), x, y + 14, 0xB0B0B0, false);
            return;
        }
        boolean any = ClientCourierStatus.chosen() == null;
        graphics.drawString(font, ModText.text("screen.village_storage.any_courier"), x, y + 13, any ? 0x74E8A8 : 0xE5E5E5, false);
        for (int i = 0; i < Math.min(5, list.size()); i++) {
            org.narutoshinobinations.mod.CourierPackets.Entry entry = list.get(i);
            boolean chosen = entry.id().equals(ClientCourierStatus.chosen());
            int lineY = y + 13 + (i + 1) * COURIER_LINE;
            String left = (chosen ? "> " : "") + font.plainSubstrByWidth(entry.name(), 120);
            graphics.drawString(font, left, x, lineY, chosen ? 0x74E8A8 : 0xE5E5E5, false);
            Component state = entry.queue() > 0 ? ModText.text("screen.village_storage.courier_jobs", entry.queue())
                    : ModText.text("work.status." + entry.status());
            graphics.drawString(font, state, 726 - font.width(state), lineY, entry.queue() > 0 ? 0xF0C060 : 0x9AA4B0, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (menu.depotMode() && button == 0) {
            int localX = (int) mouseX - leftPos, localY = (int) mouseY - topPos;
            if (localX >= 462 && localX < 730 && localY >= 401 && localY < 467) {
                int line = (localY - 401) / COURIER_LINE;
                java.util.List<org.narutoshinobinations.mod.CourierPackets.Entry> list = ClientCourierStatus.couriers();
                java.util.UUID pick = line == 0 || line - 1 >= Math.min(5, list.size()) ? null : list.get(line - 1).id();
                ModNetworking.CHANNEL.sendToServer(new org.narutoshinobinations.mod.CourierPackets.Select(pick));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, ModText.text(menu.storageKind() == VillageStorageData.Kind.ORGANIZATION
                        ? "screen.village_storage.organization_title" : "screen.village_storage.village_title",
                        menu.storageDisplayName()),
                imageWidth / 2, 7, 0x404040);
        graphics.drawCenteredString(font, ModText.text("screen.village_storage.tier", menu.tier()),
                imageWidth - 84, 7, 0x404040);
        graphics.drawString(font, playerInventoryTitle, 296, inventoryLabelY, 0x404040, false);
        if (menu.depotMode()) {
            renderCouriers(graphics, mouseX, mouseY);
            // wrapped in the free space left of the inventory
            graphics.drawWordWrap(font, ModText.text("screen.village_storage.depot_hint"), 8, inventoryLabelY + 12, 280, 0x404040);
        }
        if (!menu.tierUnlocked()) {
            graphics.drawCenteredString(font, ModText.text("screen.village_storage.locked"),
                    imageWidth / 2, 184, 0xFF5555);
            graphics.drawCenteredString(font, ModText.text("screen.village_storage.unlock_cost", menu.unlockCost()),
                    imageWidth / 2, 199, 0xFFFFFF);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean isPauseScreen() { return false; }

    private void renderCountPanel(GuiGraphics graphics) {
        if (contentPanelWidth < 74) return;
        List<ItemCount> counts = itemCounts();
        int panelY = topPos + 24;
        int panelHeight = 366;
        graphics.fill(contentPanelX, panelY, contentPanelX + contentPanelWidth, panelY + panelHeight, 0xE8101218);
        graphics.fill(contentPanelX, panelY, contentPanelX + contentPanelWidth, panelY + 2, 0xFF28A9E8);
        graphics.fill(contentPanelX, panelY + 22, contentPanelX + contentPanelWidth, panelY + 24, 0xFF303946);
        graphics.drawCenteredString(font, Component.literal((contentPage + 1) + "/" + contentPageCount()),
                contentPanelX + contentPanelWidth / 2, panelY + 7, 0xFFFFFF);
        int columnCount = contentPanelWidth >= 200 ? 2 : 1;
        int columnWidth = contentPanelWidth / columnCount;
        int perPage = contentsPerPage();
        int from = contentPage * perPage;
        int to = Math.min(counts.size(), from + perPage);
        for (int i = from; i < to; i++) {
            ItemCount entry = counts.get(i);
            int localIndex = i - from;
            int column = localIndex / CONTENT_ROWS;
            int row = localIndex % CONTENT_ROWS;
            int x = contentPanelX + column * columnWidth;
            int lineY = panelY + 29 + row * 16;
            String count = "x" + entry.count;
            int countWidth = font.width(count);
            String name = font.plainSubstrByWidth(entry.name, Math.max(10, columnWidth - countWidth - 13));
            graphics.drawString(font, name, x + 5, lineY, 0xE5E5E5, false);
            graphics.drawString(font, count, x + columnWidth - countWidth - 5, lineY, 0x74E8A8, false);
        }
    }

    private List<ItemCount> itemCounts() {
        Map<String, Long> totals = new LinkedHashMap<>();
        for (int slot = 0; slot < VillageStorageData.SLOT_COUNT; slot++) {
            ItemStack stack = menu.slots.get(slot).getItem();
            if (!stack.isEmpty()) totals.merge(stack.getHoverName().getString(), (long) stack.getCount(), Long::sum);
        }
        List<ItemCount> result = new ArrayList<>();
        totals.forEach((name, count) -> result.add(new ItemCount(name, count)));
        result.sort(Comparator.comparingLong(ItemCount::count).reversed()
                .thenComparing(ItemCount::name, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private record ItemCount(String name, long count) { }
}
