package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.List;
import org.narutoshinobinations.mod.ClientJutsuBarData;
import org.narutoshinobinations.mod.ClientShinobiData;
import org.narutoshinobinations.mod.ClientSkillData;
import org.narutoshinobinations.mod.ClanSkillAffinity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.KekkeiGenkai;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.MedicalJutsuLimit;
import org.narutoshinobinations.mod.NatureRelease;
import org.narutoshinobinations.mod.PlayerShinobiData;
import org.narutoshinobinations.mod.PlayerJutsuData;
import org.narutoshinobinations.mod.ServerboundAddJutsuSlotPacket;
import org.narutoshinobinations.mod.ServerboundAddRandomKekkeiGenkaiPacket;
import org.narutoshinobinations.mod.ServerboundAddRandomNaturePacket;
import org.narutoshinobinations.mod.ServerboundSpendSkillPacket;
import org.narutoshinobinations.mod.ServerboundLeaveVillagePacket;
import org.narutoshinobinations.mod.ServerboundRequestAffiliationDataPacket;
import org.narutoshinobinations.mod.ShinobiVillage;
import org.narutoshinobinations.mod.SkillType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

public class SkillScreen extends Screen {
    private static final int PANEL_WIDTH = 640;
    private static final int ROW_HEIGHT = 24;
    private static final int PANEL_Y = 20;
    private static final int PANEL_HEIGHT = 390;
    private static final int CLAN_ICON_SIZE = 58;
    private static final int CLAN_TEXTURE_SIZE = 512;
    private static final int JUTSU_ICON_SIZE = 14;
    private static final int JUTSU_ICON_STEP = 20;
    private static final int JUTSU_TEXTURE_SIZE = 64;
    private final List<SkillButton> skillButtons = new ArrayList<>();
    private Button addRandomNatureButton;
    private Button addRandomKekkeiGenkaiButton;
    private Button addJutsuSlotButton;
    private Button leaveVillageButton;
    private Component hoveredJutsuTooltip;

    public SkillScreen() {
        super(ModText.text("screen.profile.title"));
    }

    @Override
    protected void init() {
        rebuildButtons();
    }

    @Override
    public void tick() {
        updateButtonStates();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        hoveredJutsuTooltip = null;

        int panelX = (width - PANEL_WIDTH) / 2;
        int panelY = PANEL_Y;
        int panelHeight = PANEL_HEIGHT;
        int leftX = panelX;
        int rightX = panelX + 280;

        graphics.fill(panelX - 12, panelY - 16, panelX + PANEL_WIDTH + 12, panelY + panelHeight, 0xCC101014);
        graphics.fill(panelX - 12, panelY - 16, panelX + PANEL_WIDTH + 12, panelY - 13, 0xFF31A9FF);
        drawFitted(graphics, ModText.text("screen.profile.header"), panelX, panelY - 8, PANEL_WIDTH, 0xFFFFFF, true);
        drawFitted(graphics, ModText.text("screen.profile.skill_points", ClientSkillData.getAvailablePoints()), panelX, panelY + 8, 124, 0x55CCFF, true);
        drawFitted(graphics, ModText.text("screen.profile.jutsu_points", ClientShinobiData.getJutsuPoints()), panelX + 132, panelY + 8, 140, 0x55CCFF, true);
        drawFitted(graphics, ModText.text("screen.profile.max_chakra", ClientSkillData.getMaxChakra()), panelX + 280, panelY + 8, 128, 0x55CCFF, true);
        drawFitted(graphics, ModText.text("screen.profile.rank_mission",
                        ClientShinobiData.getNinjaRank().displayComponent(), ClientShinobiData.getMissionPoints()),
                panelX + 420, panelY + 8, 170, 0xFFD76A, true);

        renderClanAndNature(graphics, leftX, panelY + 34);
        renderJutsuAndKekkeiGenkai(graphics, leftX + 126, panelY + 34, mouseX, mouseY);

        drawFitted(graphics, ModText.text("screen.profile.village"), leftX, panelY + 230, 224, 0xFFFFFF, true);
        ShinobiVillage village = ClientShinobiData.getVillage();
        drawFitted(graphics, village == null ? ModText.text("screen.profile.village_unselected")
                        : ModText.text("screen.profile.village_selected", village.displayComponent()),
                leftX, panelY + 262, 224, 0xAAAAAA, false);

        graphics.fill(rightX - 12, panelY + 28, rightX - 9, panelY + panelHeight - 10, 0x5531A9FF);
        drawFitted(graphics, ModText.text("screen.profile.skills"), rightX, panelY + 34, 234, 0xFFFFFF, true);

        int rowY = panelY + 56;

        for (SkillType skillType : visibleSkills()) {
            int multiplier = ClanSkillAffinity.growthMultiplier(ClientShinobiData.getClans(), skillType);
            int maximum = clientMaximum(skillType);
            int value = ClientSkillData.get(skillType);
            drawFitted(graphics, skillType.displayComponent(), rightX, rowY + 6, 94, multiplier > 1 ? 0x8FE8B0 : 0xC8C8C8, false);
            drawFitted(graphics, Component.literal(skillType.hasMaximum() ? value + "/" + maximum : String.valueOf(value)),
                    rightX + 98, rowY + 6, 42, 0xFFFFFF, true);
            drawFitted(graphics, Component.literal(multiplier + "x"),
                    rightX + 142, rowY + 6, 34, multiplier > 1 ? 0x70E89A : 0xC8C8C8, true);
            rowY += rowHeight();
        }

        int slotCost = ClientJutsuBarData.getNextSlotCost();
        int slotsY = rowY + 6;
        drawFitted(graphics, ModText.text("screen.profile.jutsu_slots", ClientJutsuBarData.getUnlockedSlotCount(), PlayerJutsuData.MAX_SLOT_COUNT),
                rightX, slotsY, 142, 0xE8E8E8, false);

        if (ClientJutsuBarData.getUnlockedSlotCount() >= PlayerJutsuData.MAX_SLOT_COUNT) {
            drawFitted(graphics, ModText.text("screen.profile.maximum_slots"), rightX, slotsY + 12, 142, 0xAAAAAA, false);
        } else {
            drawFitted(graphics, ModText.text("screen.profile.next_slot_cost", slotCost, slotCost), rightX, slotsY + 12, 142, 0xAAAAAA, false);
        }

        super.render(graphics, mouseX, mouseY, partialTick);

        if (hoveredJutsuTooltip != null) {
            graphics.renderTooltip(font, hoveredJutsuTooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void rebuildButtons() {
        clearWidgets();
        skillButtons.clear();

        int panelX = (width - PANEL_WIDTH) / 2;
        int rightX = panelX + 280;
        int rowY = PANEL_Y + 56;

        for (SkillType skillType : visibleSkills()) {
            if (skillType.canDecrease()) {
                addSkillButton(skillType, -10, Component.literal("-10"), rightX + 178, rowY, 34);
                addSkillButton(skillType, -1, Component.literal("-"), rightX + 216, rowY, 26);
            }

            Button addOneButton = Button.builder(Component.literal("+"), button -> spend(skillType, 1))
                    .bounds(rightX + 246, rowY, 26, 20)
                    .build();
            Button addTenButton = Button.builder(Component.literal("+10"), button -> spend(skillType, 10))
                    .bounds(rightX + 276, rowY, 34, 20)
                    .build();
            Button addHundredButton = Button.builder(Component.literal("+100"), button -> spend(skillType, 100))
                    .bounds(rightX + 314, rowY, 42, 20)
                    .build();

            skillButtons.add(new SkillButton(addOneButton, skillType, 1));
            skillButtons.add(new SkillButton(addTenButton, skillType, 10));
            skillButtons.add(new SkillButton(addHundredButton, skillType, 100));
            addRenderableWidget(addOneButton);
            addRenderableWidget(addTenButton);
            addRenderableWidget(addHundredButton);
            rowY += rowHeight();
        }

        addJutsuSlotButton = Button.builder(
                        ModText.text("screen.profile.add_slot"),
                        button -> ModNetworking.CHANNEL.sendToServer(new ServerboundAddJutsuSlotPacket())
                )
                .bounds(rightX + 226, rowY + 6, 84, 20)
                .build();
        addRenderableWidget(addJutsuSlotButton);

        addRandomNatureButton = Button.builder(
                        ModText.text("screen.profile.add_nature", PlayerShinobiData.RANDOM_NATURE_COST),
                        button -> ModNetworking.CHANNEL.sendToServer(new ServerboundAddRandomNaturePacket())
                )
                .bounds(panelX, PANEL_Y + 200, 108, 20)
                .build();
        addRenderableWidget(addRandomNatureButton);

        addRandomKekkeiGenkaiButton = Button.builder(
                        ModText.text("screen.profile.add_kekkei", PlayerShinobiData.RANDOM_KEKKEI_GENKAI_COST),
                        button -> ModNetworking.CHANNEL.sendToServer(new ServerboundAddRandomKekkeiGenkaiPacket())
                )
                .bounds(panelX + 116, PANEL_Y + 200, 108, 20)
                .build();
        addRenderableWidget(addRandomKekkeiGenkaiButton);

        addRenderableWidget(Button.builder(Component.literal(">"), button ->
                        ModNetworking.CHANNEL.sendToServer(new ServerboundRequestAffiliationDataPacket()))
                .bounds(panelX + PANEL_WIDTH - 24, PANEL_Y - 10, 24, 20)
                .build());

        leaveVillageButton = Button.builder(ModText.text("screen.profile.leave_village"), button ->
                        minecraft.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(confirmed -> {
                            if (confirmed) {
                                ModNetworking.CHANNEL.sendToServer(new ServerboundLeaveVillagePacket());
                                minecraft.setScreen(null);
                            } else {
                                minecraft.setScreen(this);
                            }
                        }, ModText.text("screen.profile.leave_village.confirm_title"),
                                ModText.text("screen.profile.leave_village.confirm_message",
                                        ClientShinobiData.getVillage() == null ? ModText.text("none")
                                                : ClientShinobiData.getVillage().displayComponent()))))
                .bounds(panelX, PANEL_Y + 294, 150, 20)
                .build();
        addRenderableWidget(leaveVillageButton);

        updateButtonStates();
    }

    private void updateButtonStates() {
        int availablePoints = ClientSkillData.getAvailablePoints();

        for (SkillButton skillButton : skillButtons) {
            int current = ClientSkillData.get(skillButton.skillType());

            if (skillButton.amount() < 0) {
                skillButton.button().active = current > 0;
                continue;
            }

            if (skillButton.skillType() == SkillType.GENETIC_RESISTANCE) {   // 4 SP + 4 JP a level
                int cost = org.narutoshinobinations.mod.PlayerSkillData.RESISTANCE_COST;
                skillButton.button().active = current < skillButton.skillType().maximum()
                        && availablePoints >= cost && ClientShinobiData.getJutsuPoints() >= cost;
                continue;
            }
            int multiplier = ClanSkillAffinity.growthMultiplier(ClientShinobiData.getClans(), skillButton.skillType());
            int maximum = clientMaximum(skillButton.skillType());
            int pointCost = maximum == Integer.MAX_VALUE ? skillButton.amount()
                    : (int)Math.min(skillButton.amount(),
                    (Math.max(0L, (long)maximum - current) + multiplier - 1L) / multiplier);
            skillButton.button().active = pointCost > 0 && availablePoints >= pointCost;
        }

        if (addRandomNatureButton != null) {
            addRandomNatureButton.active = ClientShinobiData.getJutsuPoints() >= PlayerShinobiData.RANDOM_NATURE_COST
                    && !ClientShinobiData.hasAllNatureReleases();
        }

        if (addRandomKekkeiGenkaiButton != null) {
            addRandomKekkeiGenkaiButton.active = ClientShinobiData.getJutsuPoints() >= PlayerShinobiData.RANDOM_KEKKEI_GENKAI_COST
                    && ClientShinobiData.hasEligibleMissingKekkeiGenkai();
        }

        if (addJutsuSlotButton != null) {
            int slotCost = ClientJutsuBarData.getNextSlotCost();
            addJutsuSlotButton.active = ClientJutsuBarData.getUnlockedSlotCount() < PlayerJutsuData.MAX_SLOT_COUNT
                    && availablePoints >= slotCost
                    && ClientShinobiData.getJutsuPoints() >= slotCost;
        }

        if (leaveVillageButton != null) {
            leaveVillageButton.visible = ClientShinobiData.getVillage() != null;
            leaveVillageButton.active = leaveVillageButton.visible;
        }

    }

    /** Every skill, plus the Aburame hive's two only for an Aburame, and Senjutsu only once Sage Mode is learned. */
    private static java.util.List<SkillType> visibleSkills() {
        return java.util.Arrays.stream(SkillType.values())
                .filter(skill -> !skill.aburameOnly() || ClientShinobiData.hasClan(org.narutoshinobinations.mod.ShinobiClan.ABURAME))
                .filter(skill -> skill != SkillType.SENJUTSU || org.narutoshinobinations.mod.Senjutsu.CLIENT.stage() > 0).toList();
    }

    /** Rows squeeze a little when the hive's two extra rows are shown, so the panel still fits. */
    private static int rowHeight() {
        int rows = visibleSkills().size();
        return rows > 12 ? 20 : rows > 11 ? 22 : ROW_HEIGHT;
    }

    private void spend(SkillType skillType, int amount) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundSpendSkillPacket(skillType, amount));
    }

    private int clientMaximum(SkillType skillType) {
        int maximum = ClanSkillAffinity.maximum(ClientShinobiData.getClans(), skillType);
        if (skillType == SkillType.MEDICAL_JUTSU && maximum != Integer.MAX_VALUE && minecraft.player != null) {
            ClientBijuuData.State bijuu = ClientBijuuData.get(minecraft.player.getId());
            if (bijuu != null) {
                maximum = MedicalJutsuLimit.maximum(maximum,bijuu.sealedCount(),bijuu.juubiSealed());
            }
        }
        return maximum;
    }

    private void addSkillButton(SkillType skillType, int amount, Component label, int x, int y, int width) {
        Button button = Button.builder(label, ignored -> spend(skillType, amount))
                .bounds(x, y, width, 20)
                .build();
        skillButtons.add(new SkillButton(button, skillType, amount));
        addRenderableWidget(button);
    }

    private void renderClanAndNature(GuiGraphics graphics, int x, int y) {
        drawFitted(graphics, ModText.text("screen.profile.clan"), x, y, 112, 0xFFFFFF, true);

        String clanKey = ClientShinobiData.getClanKey();

        if (clanKey.isEmpty()) {
            graphics.fill(x + 34, y + 18, x + 34 + CLAN_ICON_SIZE, y + 18 + CLAN_ICON_SIZE, 0xAA25252C);
            graphics.drawCenteredString(font, "?", x + 34 + CLAN_ICON_SIZE / 2, y + 18 + 24, 0x888888);
        } else {
            ResourceLocation clanTexture = ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, "textures/gui/clan/" + clanKey + ".png");

            if (clanTexture != null && ("nara_clan".equals(clanKey) || "aburame_clan".equals(clanKey) || "yamanaka_clan".equals(clanKey))) {
                // full 256 px emblems, scaled down to the icon
                graphics.blit(clanTexture, x + 34, y + 18, CLAN_ICON_SIZE, CLAN_ICON_SIZE, 0.0F, 0.0F, 256, 256, 256, 256);
            } else if (clanTexture != null) {
                int textureSize = "lee".equals(clanKey) ? 282 : CLAN_TEXTURE_SIZE;
                graphics.blit(clanTexture, x + 34, y + 18, 0.0F, 0.0F,
                        CLAN_ICON_SIZE, CLAN_ICON_SIZE, textureSize, textureSize);
            }
        }

        List<FormattedCharSequence> clanLines = font.split(ClientShinobiData.getClanDisplayComponent(), 214);
        int clanNameCenterX = x + 34 + CLAN_ICON_SIZE / 2;

        for (int i = 0; i < Math.min(2, clanLines.size()); i++) {
            graphics.drawCenteredString(font, clanLines.get(i), clanNameCenterX, y + 82 + i * 10, 0xE8E8E8);
        }

        // genetic resistance: the clan's inborn part, and the trained part from the skill row
        org.narutoshinobinations.mod.ShinobiClan birth = org.narutoshinobinations.mod.ShinobiClan.fromKey(ClientShinobiData.getClanKey());
        int inborn = org.narutoshinobinations.mod.GeneticData.resistanceOf(birth);
        int trained = ClientSkillData.get(SkillType.GENETIC_RESISTANCE);
        drawFitted(graphics, ModText.text("screen.profile.genetic", inborn, trained, inborn + trained), x, y + 104, 214, 0xE07A7A, false);

        int natureY = y + 118;
        drawFitted(graphics, ModText.text("screen.profile.nature_release"), x, natureY, 112, 0xFFFFFF, true);

        int lineY = natureY + 16;
        List<NatureRelease> releases = ClientShinobiData.getNatureReleases();

        if (releases.isEmpty()) {
            graphics.drawString(font, ModText.text("none"), x, lineY, 0x999999, false);
        } else {
            int itemX = x;
            int itemY = lineY;

            for (NatureRelease release : releases) {
                Component name = release.displayComponent();
                int nameWidth = font.width(name);

                if (itemX > x && itemX + nameWidth > x + 112) {
                    itemX = x;
                    itemY += 12;
                }

                graphics.drawString(font, name, itemX, itemY, natureColor(release), false);
                itemX += nameWidth + 12;
            }
        }

    }

    private int natureColor(NatureRelease release) {
        return switch (release) {
            case FIRE -> 0xFF6B3A;
            case WATER -> 0x4AA3FF;
            case EARTH -> 0xB28A52;
            case WIND -> 0x9CF0C8;
            case LIGHTNING -> 0xF6E66A;
        };
    }

    private void renderJutsuAndKekkeiGenkai(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        drawFitted(graphics, ModText.text("screen.profile.jutsus"), x, y, 100, 0xFFFFFF, true);
        drawFitted(graphics, ModText.text("screen.profile.kekkei_genkais"), x, y + 10, 100, 0xFFFFFF, true);

        int iconX = x;
        int iconY = y + 30;
        int index = 0;

        for (KekkeiGenkai kekkeiGenkai : ClientShinobiData.getKekkeiGenkai()) {
            drawJutsuIcon(graphics, kekkeiGenkai.key(), kekkeiGenkai.displayComponent(), iconX, iconY, index++, mouseX, mouseY);
        }

        for (NatureRelease release : ClientShinobiData.getNatureReleases()) {
            drawJutsuIcon(graphics, release.key(), ModText.text("release_name", release.displayComponent()), iconX, iconY, index++, mouseX, mouseY);
        }

        if (index == 0) {
            graphics.drawString(font, ModText.text("none"), x, y + 32, 0x999999, false);
        }
    }

    private void drawJutsuIcon(GuiGraphics graphics, String textureName, Component label, int startX, int startY, int index, int mouseX, int mouseY) {
        int column = index % 5;
        int row = index / 5;
        int x = startX + column * JUTSU_ICON_STEP;
        int y = startY + row * (JUTSU_ICON_STEP + 6);
        ResourceLocation texture = ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, "textures/gui/jutsu/" + textureName + ".png");

        graphics.fill(x - 2, y - 2, x + JUTSU_ICON_SIZE + 2, y + JUTSU_ICON_SIZE + 2, 0xAA25252C);

        if (texture != null) {
            int textureSize = textureName.equals("sharingan") || textureName.equals("mangekyou_sharingan") || textureName.equals("rinnegan")
                    ? 32
                    : JUTSU_TEXTURE_SIZE;
            graphics.blit(texture, x, y, JUTSU_ICON_SIZE, JUTSU_ICON_SIZE, 0.0F, 0.0F, textureSize, textureSize, textureSize, textureSize);
        }

        if (mouseX >= x - 2 && mouseX <= x + JUTSU_ICON_SIZE + 2 && mouseY >= y - 2 && mouseY <= y + JUTSU_ICON_SIZE + 2) {
            hoveredJutsuTooltip = label;
        }
    }

    private void drawFitted(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color, boolean shadow) {
        int textWidth = font.width(text);

        if (textWidth <= maxWidth) {
            graphics.drawString(font, text, x, y, color, shadow);
            return;
        }

        float scale = Math.max(0.65F, maxWidth / (float) textWidth);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, color, shadow);
        graphics.pose().popPose();
    }

    private record SkillButton(Button button, SkillType skillType, int amount) {
    }

}
