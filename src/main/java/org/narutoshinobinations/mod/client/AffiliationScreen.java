package org.narutoshinobinations.mod.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.BuiltInOrganization;
import org.narutoshinobinations.mod.ClientboundAffiliationDataPacket;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ServerboundAffiliationActionPacket;
import org.narutoshinobinations.mod.ShinobiVillage;

public final class AffiliationScreen extends Screen {
    private static final int PANEL_WIDTH = 620;
    private static final int PANEL_HEIGHT = 390;
    private static final int GROUPS_PER_PAGE = 8;
    private final ClientboundAffiliationDataPacket data;
    private EditBox nameField;
    private int groupOffset;

    public AffiliationScreen(ClientboundAffiliationDataPacket data) {
        super(ModText.text("screen.affiliation.title"));
        this.data = data;
    }

    @Override
    protected void init() {
        clearWidgets();
        int x = (width - PANEL_WIDTH) / 2;
        int y = (height - PANEL_HEIGHT) / 2;
        boolean affiliated = !"none".equals(data.currentType());

        int villageY = y + 82;
        ShinobiVillage[] villages = ShinobiVillage.values();
        for (int i = 0; i < villages.length; i++) {
            ShinobiVillage village = villages[i];
            int column = i % 3;
            int row = i / 3;
            Button button = Button.builder(village.displayComponent(), ignored -> send(
                            ServerboundAffiliationActionPacket.Action.JOIN_VILLAGE, village.key()))
                    .bounds(x + 20 + column * 126, villageY + row * 26, 118, 22).build();
            button.active = !affiliated;
            addRenderableWidget(button);
        }
        BuiltInOrganization[] organizations = BuiltInOrganization.values();
        ServerboundAffiliationActionPacket.Action[] joinActions = {
                ServerboundAffiliationActionPacket.Action.JOIN_AKATSUKI,
                ServerboundAffiliationActionPacket.Action.JOIN_SEVEN_SWORDSMEN,
                ServerboundAffiliationActionPacket.Action.JOIN_SOUND
        };
        for (int i = 0; i < organizations.length; i++) {
            ServerboundAffiliationActionPacket.Action action = joinActions[i];
            Button button = Button.builder(ModText.text("screen.affiliation." + organizations[i].key()),
                            ignored -> send(action, ""))
                    .bounds(x + 398, villageY + 26 * i, 202, 22).build();
            button.active = !affiliated;
            addRenderableWidget(button);
        }

        List<ClientboundAffiliationDataPacket.GroupEntry> groups = data.groups();
        int maximumOffset = Math.max(0, groups.size() - GROUPS_PER_PAGE);
        groupOffset = Math.min(groupOffset, maximumOffset);
        for (int visible = 0; visible < GROUPS_PER_PAGE && groupOffset + visible < groups.size(); visible++) {
            ClientboundAffiliationDataPacket.GroupEntry group = groups.get(groupOffset + visible);
            int column = visible % 2;
            int row = visible / 2;
            Component label = ModText.text("screen.affiliation.group_entry", group.name(),
                    ModText.text("screen.affiliation.kind." + group.kind()), group.memberCount());
            Button button = Button.builder(label, ignored -> send(
                            ServerboundAffiliationActionPacket.Action.JOIN_CUSTOM, group.id().toString()))
                    .bounds(x + 20 + column * 290, y + 184 + row * 25, 280, 21).build();
            button.active = !affiliated;
            addRenderableWidget(button);
        }

        if (data.canCreate() && !affiliated) {
            nameField = new EditBox(font, x + 20, y + 300, 260, 20,
                    ModText.text("screen.affiliation.name_field"));
            nameField.setMaxLength(24);
            nameField.setHint(ModText.text("screen.affiliation.name_hint"));
            addRenderableWidget(nameField);
            addRenderableWidget(Button.builder(ModText.text("screen.affiliation.create_village"), ignored ->
                            send(ServerboundAffiliationActionPacket.Action.CREATE_VILLAGE, nameField.getValue()))
                    .bounds(x + 290, y + 300, 145, 20).build());
            addRenderableWidget(Button.builder(ModText.text("screen.affiliation.create_organization"), ignored ->
                            send(ServerboundAffiliationActionPacket.Action.CREATE_ORGANIZATION, nameField.getValue()))
                    .bounds(x + 445, y + 300, 155, 20).build());
        }

        if (affiliated && !"village".equals(data.currentType())) {
            addRenderableWidget(Button.builder(ModText.text("screen.affiliation.leave_current"), ignored ->
                            send(ServerboundAffiliationActionPacket.Action.LEAVE_NON_VILLAGE, ""))
                    .bounds(x + 20, y + 330, 190, 22).build());
        }
        addRenderableWidget(Button.builder(ModText.text("screen.affiliation.back"), ignored ->
                        minecraft.setScreen(new SkillScreen()))
                .bounds(x + PANEL_WIDTH - 110, y + 354, 90, 22).build());
    }

    private void send(ServerboundAffiliationActionPacket.Action action, String value) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundAffiliationActionPacket(action, value));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (data.groups().size() <= GROUPS_PER_PAGE) return super.mouseScrolled(mouseX, mouseY, delta);
        int old = groupOffset;
        groupOffset = Math.max(0, Math.min(data.groups().size() - GROUPS_PER_PAGE,
                groupOffset + (delta < 0 ? 2 : -2)));
        if (groupOffset != old) init();
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int x = (width - PANEL_WIDTH) / 2;
        int y = (height - PANEL_HEIGHT) / 2;
        graphics.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xE8121720);
        graphics.fill(x, y, x + PANEL_WIDTH, y + 4, 0xFF31A9FF);
        graphics.drawCenteredString(font, title, width / 2, y + 14, 0xFFFFFF);
        graphics.drawString(font, ModText.text("screen.affiliation.current",
                currentDisplay()), x + 20, y + 42, 0xFFD76A, true);
        graphics.drawString(font, ModText.text("screen.affiliation.standard_villages"),
                x + 20, y + 65, 0xFFFFFF, true);
        graphics.drawString(font, ModText.text("screen.affiliation.player_groups"),
                x + 20, y + 164, 0xFFFFFF, true);
        if (data.groups().isEmpty()) {
            graphics.drawString(font, ModText.text("screen.affiliation.no_groups"),
                    x + 20, y + 188, 0x999999, false);
        } else if (data.groups().size() > GROUPS_PER_PAGE) {
            graphics.drawString(font, ModText.text("screen.affiliation.scroll_hint"),
                    x + 405, y + 164, 0x8CCEFF, false);
        }
        if (data.canCreate() && "none".equals(data.currentType())) {
            graphics.drawString(font, ModText.text("screen.affiliation.create_hint"),
                    x + 20, y + 284, 0xB8E8C8, false);
        } else if ("village".equals(data.currentType())) {
            graphics.drawString(font, ModText.text("screen.affiliation.leave_from_profile"),
                    x + 20, y + 330, 0xAAAAAA, false);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private Component currentDisplay() {
        if ("village".equals(data.currentType())) {
            ShinobiVillage village = ShinobiVillage.fromKey(data.currentKey());
            return village == null ? ModText.text("none") : village.displayComponent();
        }
        if ("organization".equals(data.currentType())) {
            BuiltInOrganization organization = BuiltInOrganization.fromKey(data.currentKey());
            if (organization != null) return organization.displayComponent();
        }
        if (!data.currentName().isEmpty()) return Component.literal(data.currentName());
        return ModText.text("screen.affiliation.none");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
