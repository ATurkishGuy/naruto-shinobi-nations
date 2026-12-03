package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ServerboundAdminPanelPacket;

/** Operator-only client dashboard. All decisions and side effects belong to the server. */
public class AdminPanelScreen extends Screen {
    private static final int CYAN = 0x68E4EC;
    private static final int MUTED = 0x8CA9B9;
    private static final String[] CATEGORIES = {"clan", "jutsu", "mob", "world"};
    private final List<Button> rowButtons = new ArrayList<>();
    private List<ClientAdminPanelData.Row> filtered = List.of();
    private List<ClientAdminPanelData.Row> visibleRows = List.of();
    private EditBox search;
    private Button previous;
    private Button next;
    private int tab;
    private int page;
    private int x, y, panelWidth, panelHeight, contentX, contentWidth, pageSize;
    private String query = "";

    public AdminPanelScreen() { super(text("title")); }

    public static boolean canAdminister() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.hasPermissions(2);
    }

    static Component text(String key, Object... args) {
        return Component.translatable("screen.naruto_shinobi_nations.admin." + key, args);
    }

    @Override
    protected void init() {
        if (!canAdminister()) { onClose(); return; }
        panelWidth = Math.min(660, width - 16);
        panelHeight = Math.min(430, height - 16);
        x = (width - panelWidth) / 2;
        y = (height - panelHeight) / 2;
        int sidebar = panelWidth < 420 ? 92 : 118;
        contentX = x + sidebar + 12;
        contentWidth = panelWidth - sidebar - 24;
        pageSize = Math.max(1, (panelHeight - 116) / 38);
        rowButtons.clear();
        for (int i = 0; i < CATEGORIES.length; i++) {
            final int selected = i;
            addRenderableWidget(new AccentButton(x + 8, y + 65 + i * (panelHeight < 250 ? 25 : 30), sidebar - 12, 24,
                    text("tab." + CATEGORIES[i]), button -> selectTab(selected)));
        }
        addRenderableWidget(new AccentButton(x + 8, y + 65 + 4 * (panelHeight < 250 ? 25 : 30), sidebar - 12, 24,
                AnimationSettingsScreen.text("title"), button -> {   // user, 3 Dec: the Hand Seals tab became Animations
                    if (canAdminister()) minecraft.setScreen(new AnimationSettingsScreen(this, true));
                }));
        addRenderableWidget(new AccentButton(x + 8, y + 65 + 5 * (panelHeight < 250 ? 25 : 30), sidebar - 12, 24,
                PerformanceSettingsScreen.text("title"), button -> {
                    if (canAdminister()) minecraft.setScreen(new PerformanceSettingsScreen(this));
                }));
        addRenderableWidget(new AccentButton(x + 8, y + panelHeight - 30, sidebar - 12, 22,
                Component.translatable("gui.done"), button -> onClose()));
        search = new EditBox(font, contentX, y + 52, contentWidth - 66, 20, text("search"));
        search.setMaxLength(100);
        search.setHint(text("search"));
        search.setValue(query);
        search.setResponder(value -> { query = value; page = 0; refreshSnapshot(); });
        addRenderableWidget(search);
        addRenderableWidget(new AccentButton(contentX + contentWidth - 60, y + 52, 60, 20,
                text("refresh"), button -> requestSnapshot()));
        previous = addRenderableWidget(new AccentButton(contentX, y + panelHeight - 30, 28, 22,
                Component.literal("<"), button -> changePage(-1)));
        next = addRenderableWidget(new AccentButton(contentX + contentWidth - 28, y + panelHeight - 30, 28, 22,
                Component.literal(">"), button -> changePage(1)));
        requestSnapshot();
    }

    private void selectTab(int value) {
        tab = value;
        page = 0;
        query = "";
        search.setValue("");
        refreshSnapshot();
    }

    private void requestSnapshot() {
        if (!canAdminister()) return;
        ClientAdminPanelData.awaitSnapshot();
        refreshSnapshot();
        ModNetworking.CHANNEL.sendToServer(new ServerboundAdminPanelPacket("request", "", "", 0));
    }

    /** Called only for an already-open dashboard; never requests another snapshot. */
    public void refreshSnapshot() {
        if (search == null) return;
        rowButtons.forEach(this::removeWidget);
        rowButtons.clear();
        String needle = query.toLowerCase(Locale.ROOT).strip();
        filtered = ClientAdminPanelData.rows().stream()
                .filter(row -> row.category().equals(CATEGORIES[tab]))
                .filter(row -> row.label().getString().toLowerCase(Locale.ROOT).contains(needle)
                        || row.key().toLowerCase(Locale.ROOT).contains(needle))
                .sorted(Comparator.comparing(row -> row.label().getString(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        page = Math.max(0, Math.min(page, pageCount() - 1));
        int from = Math.min(page * pageSize, filtered.size());
        visibleRows = ClientAdminPanelData.ready()
                ? filtered.subList(from, Math.min(from + pageSize, filtered.size())) : List.of();
        search.visible = tab != 3;
        previous.visible = next.visible = tab != 3;
        previous.active = page > 0;
        next.active = page + 1 < pageCount();
        if (tab == 3) {
            Button settings = new AccentButton(contentX + 10, y + 150, contentWidth - 20, 24,
                    text("world.open"), button -> {
                        if (canAdminister()) minecraft.setScreen(new EyeAlignmentScreen(true, this));
                    });
            settings.active = canAdminister();
            rowButtons.add(addRenderableWidget(settings));
            return;
        }
        for (int i = 0; i < visibleRows.size(); i++) {
            ClientAdminPanelData.Row row = visibleRows.get(i);
            Button manage = new AccentButton(contentX + contentWidth - 76, y + 87 + i * 38, 70, 24,
                    text("manage"), button -> {
                        if (canAdminister() && ClientAdminPanelData.ready()) {
                            minecraft.setScreen(new PolicyScreen(this, row, ClientAdminPanelData.revision()));
                        }
                    });
            manage.active = canAdminister() && ClientAdminPanelData.ready();
            manage.setTooltip(Tooltip.create(Component.literal(row.key())));
            rowButtons.add(addRenderableWidget(manage));
        }
    }

    private int pageCount() { return Math.max(1, (filtered.size() + pageSize - 1) / pageSize); }

    private void changePage(int delta) {
        page = Math.max(0, Math.min(page + delta, pageCount() - 1));
        refreshSnapshot();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (tab != 3 && mouseX >= contentX && mouseY >= y + 80
                && mouseY < y + panelHeight - 35 && delta != 0) {
            changePage(delta < 0 ? 1 : -1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void tick() {
        if (!canAdminister()) { ClientAdminPanelData.clear(); onClose(); return; }
        if (search != null) search.tick();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.fill(0, 0, width, height, 0xB008101B);
        frame(graphics, x, y, panelWidth, panelHeight);
        graphics.fill(x + 1, y + 45, contentX - 8, y + panelHeight - 1, 0xFF0A1522);
        graphics.fill(contentX - 10, y + 46, contentX - 9, y + panelHeight - 9, 0xFF233B4B);
        graphics.drawString(font, title, x + 14, y + 12, CYAN, false);
        graphics.drawString(font, font.plainSubstrByWidth(text("subtitle").getString(), panelWidth - 28),
                x + 14, y + 28, MUTED, false);
        graphics.fill(x + 4, y + 65 + tab * (panelHeight < 250 ? 25 : 30),
                x + 6, y + 89 + tab * (panelHeight < 250 ? 25 : 30), 0xFF68E4EC);
        if (tab == 3) {
            graphics.drawString(font, text("tab.world"), contentX + 10, y + 86, CYAN, false);
            graphics.drawWordWrap(font, text("world.description"), contentX + 10, y + 102,
                    contentWidth - 20, MUTED);
        } else if (!ClientAdminPanelData.ready()) {
            graphics.drawCenteredString(font, text("loading"), contentX + contentWidth / 2, y + 96, MUTED);
        } else if (visibleRows.isEmpty()) {
            graphics.drawCenteredString(font, text("empty"), contentX + contentWidth / 2, y + 96, MUTED);
        } else {
            for (int i = 0; i < visibleRows.size(); i++) {
                ClientAdminPanelData.Row row = visibleRows.get(i);
                int rowY = y + 82 + i * 38;
                int color = row.enabled() ? 0x63E5AE : 0xF2B572;
                graphics.fill(contentX, rowY, contentX + contentWidth, rowY + 34, 0xFF132333);
                graphics.fill(contentX, rowY, contentX + 2, rowY + 34, 0xFF000000 | color);
                graphics.drawString(font, font.plainSubstrByWidth(row.label().getString(), contentWidth - 96),
                        contentX + 9, rowY + 5, 0xE5F5FA, false);
                graphics.drawString(font, font.plainSubstrByWidth(text("state." + row.mode()).getString(),
                        contentWidth - 96), contentX + 9, rowY + 20, color, false);
            }
        }
        if (tab != 3) {
            graphics.drawCenteredString(font, text("page", page + 1, pageCount(), filtered.size()),
                    contentX + contentWidth / 2, y + panelHeight - 23, MUTED);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    static void frame(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x + 3, y + 4, x + w + 3, y + h + 4, 0x80000000);
        graphics.fill(x, y, x + w, y + h, 0xFF0D1928);
        graphics.fill(x, y, x + w, y + 2, 0xFF68E4EC);
        graphics.fill(x, y + 44, x + w, y + 45, 0xFF294554);
        graphics.fill(x, y + h - 1, x + w, y + h, 0xFF294554);
    }

    static class AccentButton extends Button {
        AccentButton(int x, int y, int width, int height, Component label, OnPress action) {
            super(x, y, width, height, label, action, DEFAULT_NARRATION);
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int border = !active ? 0xFF263644 : isHoveredOrFocused() ? 0xFF68E4EC : 0xFF355466;
            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), border);
            graphics.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1,
                    isHoveredOrFocused() && active ? 0xFF1B3C4B : 0xFF132637);
            renderScrollingString(graphics, Minecraft.getInstance().font, 5, active ? 0xDDF9FF : 0x617789);
        }
    }

    private static final class PolicyScreen extends Screen {
        private final AdminPanelScreen parent;
        private final ClientAdminPanelData.Row row;
        private final int revision;
        private int left, top, boxWidth, boxHeight;
        private List<String> modes;

        PolicyScreen(AdminPanelScreen parent, ClientAdminPanelData.Row row, int revision) {
            super(row.label());
            this.parent = parent;
            this.row = row;
            this.revision = revision;
        }

        @Override
        protected void init() {
            if (!canAdminister()) { minecraft.setScreen(null); return; }
            boxWidth = Math.min(460, width - 24);
            boxHeight = Math.min(340, height - 20);
            left = (width - boxWidth) / 2;
            top = (height - boxHeight) / 2;
            modes = row.category().equals("mob") ? List.of("enabled", "preserve", "remove")
                    : List.of("enabled", "preserve", "suspend", "remove");
            int stride = Math.max(27, (boxHeight - 106) / modes.size());
            for (int i = 0; i < modes.size(); i++) {
                String mode = modes.get(i);
                Button choice = new AccentButton(left + 14, top + 70 + i * stride, boxWidth - 28, 22,
                        text("choice." + mode), button -> choose(mode));
                choice.setTooltip(Tooltip.create(description(mode)));
                choice.active = !mode.equals(row.mode()) && ClientAdminPanelData.ready();
                addRenderableWidget(choice);
            }
            addRenderableWidget(new AccentButton(left + 14, top + boxHeight - 29, boxWidth - 28, 21,
                    Component.translatable("gui.cancel"), button -> onClose()));
        }

        private Component description(String mode) {
            return text("effect." + row.category() + "." + mode);
        }

        private void choose(String mode) {
            if (!canAdminister() || !ClientAdminPanelData.ready()
                    || revision != ClientAdminPanelData.revision()) { onClose(); return; }
            if (mode.equals("remove")) {
                minecraft.setScreen(new ConfirmScreen(confirmed -> {
                    if (confirmed) apply(mode);
                    else minecraft.setScreen(this);
                }, text("confirm.remove", row.label()), description(mode)));
            } else apply(mode);
        }

        private void apply(String mode) {
            if (canAdminister() && ClientAdminPanelData.ready() && revision == ClientAdminPanelData.revision()) {
                ClientAdminPanelData.awaitSnapshot();
                ModNetworking.CHANNEL.sendToServer(new ServerboundAdminPanelPacket(
                        row.category(), row.key(), mode, revision));
            }
            onClose();
        }

        @Override
        public void tick() { if (!canAdminister()) minecraft.setScreen(null); }

        @Override
        public void onClose() { minecraft.setScreen(canAdminister() ? parent : null); }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            renderBackground(graphics);
            graphics.fill(0, 0, width, height, 0xD008101B);
            frame(graphics, left, top, boxWidth, boxHeight);
            graphics.drawString(font, font.plainSubstrByWidth(title.getString(), boxWidth - 28),
                    left + 14, top + 14, CYAN, false);
            graphics.drawString(font, font.plainSubstrByWidth(text("policy.subtitle").getString(),boxWidth-28), left + 14, top + 30, MUTED, false);
            graphics.drawString(font, font.plainSubstrByWidth(text("policy.hint").getString(),boxWidth-28), left + 14, top + 51, MUTED, false);
            int stride = Math.max(27, (boxHeight - 106) / modes.size());
            if (stride >= 42) {
                for (int i = 0; i < modes.size(); i++) {
                    graphics.drawString(font, font.plainSubstrByWidth(description(modes.get(i)).getString(),
                            boxWidth - 36), left + 18, top + 96 + i * stride, MUTED, false);
                }
            }
            super.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean isPauseScreen() { return false; }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
