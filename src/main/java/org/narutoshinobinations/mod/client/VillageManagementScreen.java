package org.narutoshinobinations.mod.client;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.narutoshinobinations.mod.ClientVillageManagementData;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ServerboundVillageDiplomacyPacket;
import org.narutoshinobinations.mod.ShinobiHire;
import org.narutoshinobinations.mod.ServerboundVillageRelationActionPacket;
import org.narutoshinobinations.mod.ServerboundOpenVillageStoragePacket;
import org.narutoshinobinations.mod.VillageRelation;

public final class VillageManagementScreen extends Screen {
    private static final int VISIBLE_ROWS = 10;
    private static final int ROW_HEIGHT = 25;
    private String selectedKey;
    private int page;
    private boolean pageInitialized;
    private int storageIconX;
    private int storageIconY;

    public VillageManagementScreen() {
        super(ModText.text("screen.village_management.title"));
        selectedKey = ClientVillageManagementData.selectedKey();
    }

    @Override
    protected void init() {
        int cx = width / 2;
        List<ClientVillageManagementData.Target> targets = ClientVillageManagementData.targets();
        int top = topFor(targets.size());
        addRenderableWidget(Button.builder(Component.literal("<"),
                button -> minecraft.setScreen(new EyeAlignmentScreen()))
                .bounds(cx - 330, top, 24, 20).build());

        if (targets.stream().noneMatch(target -> target.key().equals(selectedKey))) {
            selectedKey = targets.isEmpty() ? "" : targets.get(0).key();
        }
        int selectedIndex = indexOf(targets, selectedKey);
        int pageCount = pageCount(targets.size());
        if (!pageInitialized) {
            page = selectedIndex < 0 ? 0 : selectedIndex / VISIBLE_ROWS;
            pageInitialized = true;
        }
        page = Math.max(0, Math.min(page, pageCount - 1));
        if (pageCount > 1) {
            Button previous = addRenderableWidget(Button.builder(Component.literal("<"), ignored -> {
                page--;
                rebuildWidgets();
            }).bounds(cx + 278, top, 24, 20).build());
            previous.active = page > 0;
            Button next = addRenderableWidget(Button.builder(Component.literal(">"), ignored -> {
                page++;
                rebuildWidgets();
            }).bounds(cx + 306, top, 24, 20).build());
            next.active = page + 1 < pageCount;
        }

        int first = page * VISIBLE_ROWS;
        int y = top + 48;
        for (int i = first; i < Math.min(targets.size(), first + VISIBLE_ROWS); i++) {
            ClientVillageManagementData.Target target = targets.get(i);
            addRenderableWidget(Button.builder(Component.literal(target.name()), button -> {
                selectedKey = target.key();
                ClientVillageManagementData.setSelectedKey(target.key());
                rebuildWidgets();
            }).bounds(cx - 320, y, 118, 22).build());

            VillageRelation relation = target.relation();
            Button war = addRenderableWidget(Button.builder(ModText.text("screen.village_management.war"),
                    button -> diplomacy(target, VillageRelation.WAR, 0)).bounds(cx + 22, y, 46, 22).build());
            war.active = !target.self() && ClientVillageManagementData.isActiveKage() && relation == VillageRelation.PEACE
                    && target.score() <= 30;
            Button peace = addRenderableWidget(Button.builder(ModText.text("screen.village_management.peace"),
                    button -> diplomacy(target, VillageRelation.PEACE, 0)).bounds(cx + 72, y, 50, 22).build());
            peace.active = !target.self() && ClientVillageManagementData.isActiveKage() && relation == VillageRelation.WAR
                    && target.treatyDays() == 0;
            String allianceKey = relation == VillageRelation.ALLIANCE
                    ? "screen.village_management.end_alliance" : "screen.village_management.alliance_offer";
            Button alliance = addRenderableWidget(Button.builder(ModText.text(allianceKey),
                    button -> diplomacy(target, relation == VillageRelation.ALLIANCE
                            ? VillageRelation.PEACE : VillageRelation.ALLIANCE, 0))
                    .bounds(cx + 126, y, 78, 22).build());
            alliance.active = !target.self() && ClientVillageManagementData.isActiveKage()
                    && (relation == VillageRelation.ALLIANCE ? target.treatyDays() == 0
                    : relation == VillageRelation.PEACE && target.score() >= -30);
            Button nap = addRenderableWidget(Button.builder(
                    ModText.text("screen.village_management.non_aggression_offer"), button -> {
                        selectedKey = target.key();
                        ClientVillageManagementData.setSelectedKey(target.key());
                        minecraft.setScreen(new NonAggressionDurationScreen(target.key(), target.name()));
                    }).bounds(cx + 208, y, 106, 22).build());
            nap.active = !target.self() && ClientVillageManagementData.isActiveKage() && relation != VillageRelation.WAR
                    && relation != VillageRelation.NON_AGGRESSION && relation != VillageRelation.ALLIANCE;
            y += ROW_HEIGHT;
        }

        int actionY = top + actionYOffset(targets.size());
        addGiftButton(cx - 265, actionY, 82, "gift_ryo", ServerboundVillageRelationActionPacket.Action.GIFT_RYO);
        addGiftButton(cx - 177, actionY, 82, "gift_food", ServerboundVillageRelationActionPacket.Action.GIFT_FOOD);
        addGiftButton(cx - 89, actionY, 82, "gift_emerald", ServerboundVillageRelationActionPacket.Action.GIFT_EMERALD);
        addGiftButton(cx - 1, actionY, 82, "gift_iron", ServerboundVillageRelationActionPacket.Action.GIFT_IRON);
        addGiftButton(cx + 87, actionY, 82, "gift_diamond", ServerboundVillageRelationActionPacket.Action.GIFT_DIAMOND);
        addGiftButton(cx + 175, actionY, 90, "gift_netherite", ServerboundVillageRelationActionPacket.Action.GIFT_NETHERITE);
        Button insult = addRenderableWidget(Button.builder(ModText.text("screen.village_management.insult"),
                button -> relationAction(ServerboundVillageRelationActionPacket.Action.INSULT))
                .bounds(cx - 184, actionY + 28, 116, 22).build());
        insult.active = canActOnSelectedVillage();
        addRenderableWidget(Button.builder(ModText.text("screen.village_management.hire"),
                        button -> ModNetworking.CHANNEL.sendToServer(new ShinobiHire.Request("", java.util.List.of(), 0)))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.village_management.hire.hint")))
                .bounds(cx - 265, actionY + 28, 77, 22).build()).active = ClientVillageManagementData.isActiveKage();
        addRenderableWidget(Button.builder(ModText.text("screen.village_management.back"),
                button -> onClose()).bounds(cx - 60, actionY + 28, 116, 22).build());
        // the village storage and its access list moved to the workforce screen (N); here: mobilization
        addRenderableWidget(new MobilizationButton(cx + 64, actionY + 28, 200, 22)).active = ClientVillageManagementData.isActiveKage();
    }

    private void addGiftButton(int x, int y, int buttonWidth, String key,
                               ServerboundVillageRelationActionPacket.Action action) {
        // a gift is carried by a team the Kage picks: its screen opens
        Button button = addRenderableWidget(Button.builder(ModText.text("screen.village_management." + key), ignored -> {
            ClientVillageManagementData.Target selected = ClientVillageManagementData.target(selectedKey);
            if (canActOnSelectedVillage() && selected != null) GiftSendScreen.open(selectedKey, selected.name(), key, action.ordinal());
        }).bounds(x, y, buttonWidth, 22).build());
        button.active = canActOnSelectedVillage();
    }

    private void diplomacy(ClientVillageManagementData.Target target, VillageRelation relation, int days) {
        selectedKey = target.key();
        ClientVillageManagementData.setSelectedKey(selectedKey);
        ModNetworking.CHANNEL.sendToServer(new ServerboundVillageDiplomacyPacket(selectedKey, relation, days));
    }

    private void relationAction(ServerboundVillageRelationActionPacket.Action action) {
        if (canActOnSelectedVillage()) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundVillageRelationActionPacket(selectedKey, action));
        }
    }

    private boolean canActOnSelectedVillage() {
        ClientVillageManagementData.Target selected = ClientVillageManagementData.target(selectedKey);
        return ClientVillageManagementData.isActiveKage() && selected != null && !selected.self();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        List<ClientVillageManagementData.Target> targets = ClientVillageManagementData.targets();
        int pages = pageCount(targets.size());
        int top = topFor(targets.size());
        if (mouseX >= width / 2 - 330 && mouseX <= width / 2 + 330
                && mouseY >= top + 42
                && mouseY <= top + actionYOffset(targets.size()) - 22 && pages > 1) {
            page = Math.max(0, Math.min(page + (delta > 0 ? -1 : 1), pages - 1));
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int cx = width / 2;
        List<ClientVillageManagementData.Target> targets = ClientVillageManagementData.targets();
        int top = topFor(targets.size());
        int panelBottom = top + actionYOffset(targets.size()) + 78;
        graphics.fill(cx - 340, top - 12, cx + 340, panelBottom, 0xE8121720);
        graphics.fill(cx - 340, top - 12, cx - 336, panelBottom, 0xFF28A9E8);
        graphics.fill(cx - 340, top - 12, cx + 340, top - 8, 0xFF28A9E8);
        graphics.drawCenteredString(font, title, cx, top, 0xFFFFFF);
        graphics.drawCenteredString(font, ModText.text(ClientVillageManagementData.isActiveKage()
                        ? "screen.village_management.active_kage" : "screen.village_management.read_only"),
                cx, top + 18, ClientVillageManagementData.isActiveKage() ? 0xFFD45A : 0x9AA3AE);

        int pages = pageCount(targets.size());
        if (pages > 1) {
            graphics.drawString(font, Component.literal((page + 1) + " / " + pages),
                    cx + 238, top + 6, 0xB9C4D0, false);
        }
        int first = page * VISIBLE_ROWS;
        int y = top + 55;
        for (int i = first; i < Math.min(targets.size(), first + VISIBLE_ROWS); i++) {
            ClientVillageManagementData.Target target = targets.get(i);
            VillageRelation relation = target.relation();
            int color = relation == VillageRelation.WAR ? 0xFF625F
                    : relation == VillageRelation.ALLIANCE ? 0x5EE38D
                    : relation == VillageRelation.NON_AGGRESSION ? 0x65C7FF : 0xD0D4DA;
            graphics.drawString(font, ModText.text("relation." + relation.name().toLowerCase(Locale.ROOT)),
                    cx - 190, y, color, false);
            if (relation != VillageRelation.PEACE && target.treatyDays() > 0) {
                graphics.drawString(font, ModText.text("screen.village_management.days_remaining",
                        target.treatyDays()), cx - 190, y + 10, 0x65C7FF, false);
            }
            graphics.drawString(font, Component.literal(Integer.toString(target.score())), cx - 28, y,
                    target.score() >= 0 ? 0x72D99A : 0xFF7A72, false);
            graphics.fill(cx - 82, y + 11, cx + 8, y + 14, 0xFF343B46);
            int bar = Math.round((target.score() + 100) * 90.0F / 200.0F);
            graphics.fill(cx - 82, y + 11, cx - 82 + bar, y + 14,
                    target.score() >= 0 ? 0xFF36B875 : 0xFFE05A52);
            if (target.key().equals(selectedKey)) {
                graphics.fill(cx - 326, y - 6, cx - 322, y + 17, 0xFF28A9E8);
            }
            y += ROW_HEIGHT;
        }
        ClientVillageManagementData.Target selected = ClientVillageManagementData.target(selectedKey);
        int actionY = top + actionYOffset(targets.size());
        if (selected != null) {
            graphics.drawString(font, ModText.text("screen.village_management.selected",
                    Component.literal(selected.name())), cx - 320, actionY - 21, 0x8DD8FF, false);
        }
        graphics.drawString(font, ModText.text("screen.village_management.gift_hint"),
                cx - 184, actionY + 56, 0x89929E, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static int indexOf(List<ClientVillageManagementData.Target> targets, String key) {
        for (int i = 0; i < targets.size(); i++) if (targets.get(i).key().equals(key)) return i;
        return -1;
    }

    private static int pageCount(int targetCount) {
        return Math.max(1, (targetCount + VISIBLE_ROWS - 1) / VISIBLE_ROWS);
    }

    private int topFor(int targetCount) {
        int contentHeight = layoutRows(targetCount) * ROW_HEIGHT + 185;
        return Math.max(16, height / 2 - contentHeight / 2);
    }

    private static int actionYOffset(int targetCount) {
        return 74 + layoutRows(targetCount) * ROW_HEIGHT;
    }

    private static int layoutRows(int targetCount) {
        return targetCount > VISIBLE_ROWS ? VISIBLE_ROWS
                : Math.max(5, Math.min(VISIBLE_ROWS, targetCount));
    }

    @Override public boolean isPauseScreen() { return false; }

    /** A war-banner button: red "declare mobilization", or a pulsing ember "end mobilization" while it is on. */
    private static final class MobilizationButton extends Button {
        MobilizationButton(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), button -> ModNetworking.CHANNEL.sendToServer(
                    new org.narutoshinobinations.mod.MobilizationData.TogglePacket()), DEFAULT_NARRATION);
            setTooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.village_management.mobilize.hint")));
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean on = ClientVillageManagementData.mobilized();
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            float pulse = on ? 0.5F + 0.5F * (float) Math.sin(System.currentTimeMillis() / 220.0D) : 0.0F;
            int border = !active ? 0xFF3A2A2A : on ? lerp(0xFFB03A10, 0xFFFFB040, pulse) : isHoveredOrFocused() ? 0xFFFF6A50 : 0xFFB02828;
            int fill = !active ? 0xFF241A1A : on ? 0xFF3A1606 : isHoveredOrFocused() ? 0xFF5A1414 : 0xFF3E0E0E;
            graphics.fill(x, y, x + w, y + h, border);
            graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
            // banner stripes at both ends
            graphics.fill(x + 3, y + 3, x + 6, y + h - 3, border);
            graphics.fill(x + w - 6, y + 3, x + w - 3, y + h - 3, border);
            Component label = ModText.text(on ? "screen.village_management.mobilize_end" : "screen.village_management.mobilize");
            graphics.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font, label, x + w / 2, y + (h - 8) / 2,
                    !active ? 0x806060 : on ? 0xFFE0A0 : 0xFFD0D0);
        }

        private static int lerp(int a, int b, float t) {
            int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
            int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
            int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
            return 0xFF000000 | r << 16 | g << 8 | bl;
        }
    }
}
