package org.narutoshinobinations.mod.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.BuiltInOrganization;
import org.narutoshinobinations.mod.ClientboundAffiliationRosterPacket;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ServerboundAffiliationCallPacket;
import org.narutoshinobinations.mod.ServerboundRequestSquadPacket;

public final class AffiliationRosterScreen extends Screen {
    private static final int ROWS = 16;
    private static final int ENTRIES_PER_SIDE_PER_ROW = 2;
    private static final int ENTRIES_PER_SIDE_PER_PAGE = ROWS * ENTRIES_PER_SIDE_PER_ROW;
    private final ClientboundAffiliationRosterPacket data;
    private int page;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;

    public AffiliationRosterScreen(ClientboundAffiliationRosterPacket data) {
        super(ModText.text("screen.affiliation_roster.title"));
        this.data = data;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(1180, width - 30);
        panelHeight = Math.min(650, height - 30);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        addRenderableWidget(Button.builder(Component.literal("<"), ignored ->
                        ModNetworking.CHANNEL.sendToServer(new ServerboundRequestSquadPacket()))
                .bounds(left + 16, top + 12, 26, 22).build());
        int halfWidth = panelWidth / 2;
        int headingWidth = Math.min(220, halfWidth - 48);
        addRenderableWidget(Button.builder(ModText.text("screen.affiliation_roster.players"), ignored -> { })
                .bounds(left + (halfWidth - headingWidth) / 2, top + 48, headingWidth, 24).build());
        addRenderableWidget(Button.builder(ModText.text("screen.affiliation_roster.npcs"), ignored -> { })
                .bounds(left + halfWidth + (halfWidth - headingWidth) / 2, top + 48, headingWidth, 24).build());
        int pageCount = pageCount();
        page = Math.max(0, Math.min(page, pageCount - 1));
        Button previous = addRenderableWidget(Button.builder(Component.literal("<"), ignored -> changePage(-1))
                .bounds(left + panelWidth - 74, top + 12, 26, 22).build());
        previous.active = page > 0;
        Button next = addRenderableWidget(Button.builder(Component.literal(">"), ignored -> changePage(1))
                .bounds(left + panelWidth - 42, top + 12, 26, 22).build());
        next.active = page + 1 < pageCount;
        addRows();
    }

    private void addRows() {
        int start = page * ENTRIES_PER_SIDE_PER_PAGE;
        int halfWidth = panelWidth / 2;
        int sidePadding = 28;
        int gap = 8;
        int buttonWidth = (halfWidth - sidePadding * 2 - gap) / 2;
        addPlayerRows(start, left + sidePadding, buttonWidth, gap);
        addNpcRows(start, left + halfWidth + sidePadding, buttonWidth, gap);
    }

    private void addPlayerRows(int start, int x, int buttonWidth, int gap) {
        List<ClientboundAffiliationRosterPacket.PlayerEntry> entries = data.players();
        for (int offset = 0; offset < Math.min(ENTRIES_PER_SIDE_PER_PAGE, entries.size() - start); offset++) {
            var entry = entries.get(start + offset);
            int row = offset / ENTRIES_PER_SIDE_PER_ROW;
            int column = offset % ENTRIES_PER_SIDE_PER_ROW;
            addRenderableWidget(Button.builder(Component.literal(entry.name()), ignored ->
                            ModNetworking.CHANNEL.sendToServer(new ServerboundAffiliationCallPacket(
                                    ServerboundAffiliationCallPacket.Type.PLAYER, entry.uuid().toString())))
                    .bounds(x + column * (buttonWidth + gap), top + 88 + row * 30, buttonWidth, 24).build());
        }
    }

    private void addNpcRows(int start, int x, int buttonWidth, int gap) {
        List<ClientboundAffiliationRosterPacket.NpcEntry> entries = data.npcs();
        for (int offset = 0; offset < Math.min(ENTRIES_PER_SIDE_PER_PAGE, entries.size() - start); offset++) {
            var entry = entries.get(start + offset);
            Component label = ModText.text("npc." + entry.variantKey());
            if (entry.unique()) label = label.copy().append(" ").append(ModText.text("screen.affiliation_roster.unique"));
            int row = offset / ENTRIES_PER_SIDE_PER_ROW;
            int column = offset % ENTRIES_PER_SIDE_PER_ROW;
            addRenderableWidget(Button.builder(label, ignored ->
                            ModNetworking.CHANNEL.sendToServer(new ServerboundAffiliationCallPacket(
                                    ServerboundAffiliationCallPacket.Type.NPC, entry.variantKey())))
                    .bounds(x + column * (buttonWidth + gap), top + 88 + row * 30, buttonWidth, 24).build());
        }
    }

    private void changePage(int delta) { page += delta; rebuildWidgets(); }
    private int pageCount() {
        int size = Math.max(data.players().size(), data.npcs().size());
        return Math.max(1, (size + ENTRIES_PER_SIDE_PER_PAGE - 1) / ENTRIES_PER_SIDE_PER_PAGE);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xF0121720);
        graphics.fill(left, top, left + panelWidth, top + 4, 0xFF28A9E8);
        graphics.fill(left, top, left + 4, top + panelHeight, 0xFF28A9E8);
        graphics.fill(left + panelWidth / 2, top + 42, left + panelWidth / 2 + 1,
                top + panelHeight - 18, 0xFF526173);
        BuiltInOrganization organization = BuiltInOrganization.fromKey(data.builtInOrganizationKey());
        Component name = organization == null ? Component.literal(data.affiliationName()) : organization.displayComponent();
        graphics.drawCenteredString(font, ModText.text("screen.affiliation_roster.heading", name),
                left + panelWidth / 2, top + 18, 0xFFFFFF);
        if (data.players().isEmpty()) {
            graphics.drawCenteredString(font, ModText.text("screen.affiliation_roster.empty"),
                    left + panelWidth / 4, top + 110, 0xA8B4C5);
        }
        if (data.npcs().isEmpty()) {
            graphics.drawCenteredString(font, ModText.text("screen.affiliation_roster.empty"),
                    left + panelWidth * 3 / 4, top + 110, 0xA8B4C5);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }
}
