package org.narutoshinobinations.mod.client;

import com.mojang.authlib.GameProfile;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.BuiltInOrganization;
import org.narutoshinobinations.mod.ClientboundVillageStorageAccessPacket;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ServerboundVillageStorageAccessPacket;
import org.narutoshinobinations.mod.VillageStorageData;

public final class VillageStorageAccessScreen extends Screen {
    private static final int ROWS_PER_PAGE = 10;
    private final int maxTier;
    private final List<VillageStorageData.AccessEntry> entries;
    private EditBox nameBox;
    private int page;

    public VillageStorageAccessScreen(ClientboundVillageStorageAccessPacket packet) {
        super(heading(packet));
        this.maxTier = packet.maxTier();
        this.entries = List.copyOf(packet.entries());
    }

    private static Component heading(ClientboundVillageStorageAccessPacket packet) {
        BuiltInOrganization organization = BuiltInOrganization.fromKey(packet.builtInOrganizationKey());
        return ModText.text("screen.village_storage.access_title",
                organization == null ? Component.literal(packet.storageName()) : organization.displayComponent());
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int top = Math.max(20, height / 2 - 170);
        addRenderableWidget(Button.builder(Component.literal("<"), ignored -> back())
                .bounds(cx - 250, top + 12, 24, 20).build());
        nameBox = addRenderableWidget(new EditBox(font, cx - 170, top + 48, 300, 22,
                ModText.text("screen.village_storage.player_name")));
        nameBox.setHint(ModText.text("screen.village_storage.player_name"));
        nameBox.setMaxLength(16);
        addRenderableWidget(Button.builder(Component.literal("+"), ignored -> add())
                .bounds(cx + 138, top + 48, 32, 22).build());
        int pages = Math.max(1, (entries.size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
        if (pages > 1) {
            Button previous = addRenderableWidget(Button.builder(Component.literal("<"), ignored -> {
                page = Math.max(0, page - 1); rebuildWidgets();
            }).bounds(cx + 180, top + 12, 24, 20).build());
            previous.active = page > 0;
            Button next = addRenderableWidget(Button.builder(Component.literal(">"), ignored -> {
                page = Math.min(pages - 1, page + 1); rebuildWidgets();
            }).bounds(cx + 210, top + 12, 24, 20).build());
            next.active = page + 1 < pages;
        }
        int y = top + 82;
        int from = page * ROWS_PER_PAGE;
        for (int i = from; i < Math.min(entries.size(), from + ROWS_PER_PAGE); i++) {
            VillageStorageData.AccessEntry entry = entries.get(i);
            if (!entry.manager()) {
                Button down = addRenderableWidget(Button.builder(Component.literal("<"), ignored -> tier(entry, -1))
                        .bounds(cx + 116, y, 22, 20).build());
                down.active = entry.tier() > 1;
                Button up = addRenderableWidget(Button.builder(Component.literal(">"), ignored -> tier(entry, 1))
                        .bounds(cx + 170, y, 22, 20).build());
                up.active = entry.tier() < maxTier;
                addRenderableWidget(Button.builder(Component.literal("-").withStyle(net.minecraft.ChatFormatting.RED),
                        ignored -> remove(entry)).bounds(cx + 202, y, 26, 20).build());
                // the right to run the village's workers (N screen)
                addRenderableWidget(Button.builder(ModText.text(entry.work() ? "screen.village_storage.work_on" : "screen.village_storage.work_off"),
                        ignored -> ModNetworking.CHANNEL.sendToServer(new ServerboundVillageStorageAccessPacket(
                                ServerboundVillageStorageAccessPacket.Action.TOGGLE_WORK, "", entry.uuid(), 0)))
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.village_storage.work.hint")))
                        .bounds(cx + 40, y, 70, 20).build());
            }
            y += 24;
        }
    }

    private void add() {
        String name = nameBox.getValue().trim();
        if (name.isEmpty()) return;
        ModNetworking.CHANNEL.sendToServer(new ServerboundVillageStorageAccessPacket(
                ServerboundVillageStorageAccessPacket.Action.ADD, name, null, 1));
    }

    private void remove(VillageStorageData.AccessEntry entry) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundVillageStorageAccessPacket(
                ServerboundVillageStorageAccessPacket.Action.REMOVE, "", entry.uuid(), 0));
    }

    private void tier(VillageStorageData.AccessEntry entry, int delta) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundVillageStorageAccessPacket(
                ServerboundVillageStorageAccessPacket.Action.SET_TIER, "", entry.uuid(), entry.tier() + delta));
    }

    private void back() {
        // the access list now opens from the N (workforce) screen
        if (minecraft != null) minecraft.setScreen(new WorkforceScreen());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int cx = width / 2;
        int top = Math.max(20, height / 2 - 170);
        graphics.fill(cx - 260, top, cx + 260, top + 340, 0xFFC6C6C6);
        graphics.fill(cx - 260, top, cx + 260, top + 4, 0xFFFFFFFF);
        graphics.fill(cx - 260, top + 337, cx + 260, top + 340, 0xFF555555);
        graphics.drawCenteredString(font, title,
                cx, top + 16, 0x404040);
        int y = top + 84;
        int from = page * ROWS_PER_PAGE;
        for (int i = from; i < Math.min(entries.size(), from + ROWS_PER_PAGE); i++) {
            VillageStorageData.AccessEntry entry = entries.get(i);
            graphics.fill(cx - 220, y - 2, cx + 230, y + 20, 0xFFE0E0E0);
            GameProfile profile = new GameProfile(entry.uuid(), entry.name());
            ResourceLocation skin = minecraft.getSkinManager().getInsecureSkinLocation(profile);
            PlayerFaceRenderer.draw(graphics, skin, cx - 214, y, 18);
            graphics.drawString(font, Component.literal(entry.name()), cx - 188, y + 1, 0x303030, false);
            graphics.drawString(font, ModText.text(entry.manager()
                            ? "screen.village_storage.kage_access" : "screen.village_storage.member_access"),
                    cx - 188, y + 11, entry.manager() ? 0xFFD45A : 0x8DD8FF, false);
            graphics.drawCenteredString(font, ModText.text("screen.village_storage.tier", entry.tier()),
                    cx + 154, y + 6, 0x303030);
            y += 24;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }
}
