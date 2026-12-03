package org.narutoshinobinations.mod.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.MissionTemplate;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ServerboundNpcInteractionPacket;

public final class NpcInteractionScreen extends Screen {
    private final int entityId;
    private final String npcName;
    private final String npcRank;
    private final boolean commandMode;
    private final boolean following;
    private final List<String> missions;
    private final boolean canRename;
    private final boolean mentor;
    private int bottom;

    public NpcInteractionScreen(int entityId, String npcName, String npcRank, boolean commandMode,
                                boolean following, List<String> missions, boolean canRename, boolean mentor) {
        super(ModText.text(commandMode ? "screen.npc_interaction.command_title" : "screen.npc_interaction.mission_title"));
        this.entityId = entityId;
        this.npcName = npcName;
        this.npcRank = npcRank;
        this.commandMode = commandMode;
        this.following = following;
        this.missions = List.copyOf(missions);
        this.canRename = canRename;
        this.mentor = mentor;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int top = Math.max(44, height / 2 - 96);
        int row = top + 100;
        if (commandMode) {
            ServerboundNpcInteractionPacket.Action action = following
                    ? ServerboundNpcInteractionPacket.Action.STOP_FOLLOW
                    : ServerboundNpcInteractionPacket.Action.FOLLOW;
            addRenderableWidget(Button.builder(ModText.text(following
                            ? "screen.npc_interaction.stop_follow" : "screen.npc_interaction.follow"),
                    button -> send(action, "")).bounds(cx - 105, top + 70, 210, 22).build());
        } else {
            int y = top + 52;
            for (String key : missions) {
                MissionTemplate template = MissionTemplate.fromKey(key);
                if (template == null) continue;
                Component label = ModText.text("screen.npc_interaction.mission_offer",
                        ModText.text("mission." + key), template.missionPoints(), template.jutsuPoints());
                addRenderableWidget(Button.builder(label, button -> send(
                                ServerboundNpcInteractionPacket.Action.ACCEPT_MISSION, key))
                        .bounds(cx - 150, y, 300, 24).build());
                y += 30;
            }
            row = Math.max(row, y + 4);
        }
        // a new name only for those allowed (owner, Kage or those the Kage chose), under the missions
        if (canRename) {
            net.minecraft.client.gui.components.EditBox name = new net.minecraft.client.gui.components.EditBox(font, cx - 160, row + 1, 216, 18,
                    ModText.text("screen.npc_interaction.rename"));
            name.setMaxLength(32);
            name.setValue(npcName.length() > 32 ? npcName.substring(0, 32) : npcName);
            addRenderableWidget(name);
            addRenderableWidget(Button.builder(ModText.text("screen.npc_interaction.rename"), button -> {
                if (!name.getValue().isBlank()) send(ServerboundNpcInteractionPacket.Action.RENAME, name.getValue());
            }).bounds(cx + 60, row, 100, 20).build());
            row += 26;
        }
        addRenderableWidget(Button.builder(ModText.text("screen.npc_interaction.request_armor"),
                        button -> send(ServerboundNpcInteractionPacket.Action.REQUEST_ARMOR, ""))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.npc_interaction.request_armor.hint")))
                .bounds(cx - 160, row, 100, 20).build());
        addRenderableWidget(Button.builder(ModText.text("screen.village_management.back"), button -> onClose())
                .bounds(cx - 50, row, 100, 20).build());
        if (mentor) addRenderableWidget(Button.builder(ModText.text("screen.npc_interaction.alchemy"),
                        button -> send(ServerboundNpcInteractionPacket.Action.ALCHEMY, ""))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(ModText.text("screen.npc_interaction.alchemy.hint")))
                .bounds(cx + 60, row, 100, 20).build());
        bottom = row + 30;
    }

    private void send(ServerboundNpcInteractionPacket.Action action, String mission) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundNpcInteractionPacket(entityId, action, mission));
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int cx = width / 2;
        int top = Math.max(44, height / 2 - 96);
        graphics.fill(cx - 172, top - 16, cx + 172, bottom, 0xE8141820);
        graphics.fill(cx - 172, top - 16, cx - 168, bottom, 0xFF28A9E8);
        graphics.fill(cx - 172, top - 16, cx + 172, top - 13, 0xFF28A9E8);
        graphics.drawCenteredString(font, title, cx, top, 0xFFFFFF);
        graphics.drawCenteredString(font, Component.literal(npcName), cx, top + 20, 0xFFD36B);
        graphics.drawCenteredString(font, ModText.text("screen.npc_interaction.rank", ModText.text("rank." + npcRank)),
                cx, top + 34, 0xA7D8F0);
        if (commandMode) graphics.drawCenteredString(font, ModText.text("screen.npc_interaction.command_hint"),
                cx, top + 54, 0xB7BEC8);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }
}
