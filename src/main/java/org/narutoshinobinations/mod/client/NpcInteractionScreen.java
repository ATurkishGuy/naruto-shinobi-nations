package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.narutoshinobinations.mod.ArmorMaster;
import org.narutoshinobinations.mod.MissionTemplate;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ServerboundNpcInteractionPacket;

/** A shinobi's offers, each on its own scroll (user, 24 Dec 2026). Textures: assets-source/gui/make_mission_scroll.py. */
public final class NpcInteractionScreen extends Screen {
    private static final ResourceLocation SCROLL = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/gui/mission_scroll.png");
    private static final ResourceLocation SEALS = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/gui/mission_seals.png");
    /** A scroll as drawn at scale 1; the paper's writable part is TEXT wide. */
    static final int CARD_W = 176, CARD_H = 300, ROLLER = 33, TEXT = 126, GAP = 8;
    static final int INK = 0xFF3A1E12, FADED = 0xFF6B4A32, RED = 0xFF96221C;

    private final int entityId;
    private final String npcName;
    private final String npcRank;
    private final boolean commandMode;
    private final boolean following;
    private final List<String> missions;
    private final boolean canRename;
    private final boolean mentor;
    private final long opened = Util.getMillis();
    private int cardsTop;
    private int cardsBottom;
    private int portrait;   // middle of the shinobi's picture; 0 when the window has no room for it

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
        List<MissionTemplate> offers = missions.stream().map(MissionTemplate::fromKey).filter(java.util.Objects::nonNull).toList();
        int count = commandMode ? 1 : Math.max(1, offers.size());
        cardsTop = 32;
        float scale = Math.min((width - 16F - GAP * (count - 1)) / count / CARD_W, (height - cardsTop - 30F) / CARD_H);
        double pixel = minecraft.getWindow().getGuiScale();
        if (scale >= 1) scale = Math.min(1.5F, (float) (Math.floor(scale * pixel) / pixel));   // whole pixels keep the letters sharp
        int w = Math.round(CARD_W * scale), h = Math.round(CARD_H * scale);
        int all = count * w + (count - 1) * GAP;
        cardsTop += Math.max(0, (height - cardsTop - 30 - h) / 2);
        cardsBottom = cardsTop + h;
        int room = width - all >= 116 ? 100 : 0;
        int x = (width - all - room) / 2 + room;
        portrait = room == 0 ? 0 : x - 54;
        if (commandMode) {
            addRenderableWidget(new Scroll(x, w, h, 0, MissionTemplate.Kind.DEFEND, Component.literal(npcName),
                    ModText.text("screen.npc_interaction.command_hint"), Component.empty(), null,
                    ModText.text(following ? "screen.npc_interaction.stop_follow" : "screen.npc_interaction.follow"),
                    () -> send(following ? ServerboundNpcInteractionPacket.Action.STOP_FOLLOW : ServerboundNpcInteractionPacket.Action.FOLLOW, "")));
        } else for (int i = 0; i < offers.size(); i++) {
            MissionTemplate m = offers.get(i);
            addRenderableWidget(new Scroll(x + i * (w + GAP), w, h, i, m.kind(), ModText.text("mission." + m.key()),
                    ModText.text("mission." + m.key() + ".brief"), m.instructions(), m, ModText.text("screen.npc_interaction.accept"),
                    () -> send(ServerboundNpcInteractionPacket.Action.ACCEPT_MISSION, m.key())));
        }
        footer();
    }

    /** One row under the scrolls. A new name only for those allowed: owner, Kage or those the Kage chose. */
    private void footer() {
        List<AbstractWidget> row = new java.util.ArrayList<>();
        int b = Math.min(100, (width - 16) / 5 - 4);
        if (canRename) {
            EditBox name = new EditBox(font, 0, 0, b, 18, ModText.text("screen.npc_interaction.rename"));
            name.setMaxLength(32);
            name.setValue(npcName.length() > 32 ? npcName.substring(0, 32) : npcName);
            row.add(name);
            row.add(Button.builder(ModText.text("screen.npc_interaction.rename"), button -> {
                if (!name.getValue().isBlank()) send(ServerboundNpcInteractionPacket.Action.RENAME, name.getValue());
            }).size(b, 20).build());
        }
        if (minecraft.level != null && minecraft.level.getEntity(entityId) instanceof NarutoNpcEntity npc && ArmorMaster.isMaster(npc))
            row.add(Button.builder(ModText.text("screen.npc_interaction.armor_master"),
                            button -> send(ServerboundNpcInteractionPacket.Action.ARMOR_MASTER, ""))
                    .tooltip(Tooltip.create(ModText.text("screen.npc_interaction.armor_master.hint"))).size(b, 20).build());
        if (mentor) row.add(Button.builder(ModText.text("screen.npc_interaction.alchemy"),
                        button -> send(ServerboundNpcInteractionPacket.Action.ALCHEMY, ""))
                .tooltip(Tooltip.create(ModText.text("screen.npc_interaction.alchemy.hint"))).size(b, 20).build());
        row.add(Button.builder(ModText.text("screen.village_management.back"), button -> onClose()).size(b, 20).build());
        int x = (width - row.size() * (b + 4) + 4) / 2;
        for (AbstractWidget widget : row) {
            widget.setPosition(x, cardsBottom + (widget instanceof EditBox ? 7 : 6));
            addRenderableWidget(widget);
            x += b + 4;
        }
    }

    private void send(ServerboundNpcInteractionPacket.Action action, String mission) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundNpcInteractionPacket(entityId, action, mission));
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        Component who = Component.literal(npcName).append("  -  ").append(ModText.text("screen.npc_interaction.rank", ModText.text("rank." + npcRank)));
        graphics.drawCenteredString(font, title, width / 2, cardsTop - 26, 0xFFE9B8);
        graphics.drawCenteredString(font, who, width / 2, cardsTop - 13, 0xD8C3A0);
        if (portrait > 0 && minecraft.level != null && minecraft.level.getEntity(entityId) instanceof LivingEntity npc) {
            int feet = (cardsTop + cardsBottom) / 2 + 80;
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, portrait, feet, 75, portrait - mouseX, feet - 125F - mouseY, npc);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }

    static void paper(GuiGraphics g, int tall) {
        g.blit(SCROLL, 0, ROLLER / 2, CARD_W, tall - ROLLER, 0, 48, 512, 928, 512, 1024);
    }

    static void rollers(GuiGraphics g, int tall) {
        g.blit(SCROLL, 0, 0, CARD_W, ROLLER, 0, 0, 512, 96, 512, 1024);
        g.blit(SCROLL, 0, tall - ROLLER, CARD_W, ROLLER, 0, 928, 512, 96, 512, 1024);
    }

    /** One scroll, a button as a whole: it unrolls, and lifts a little under the mouse. */
    private final class Scroll extends AbstractButton {
        private final int order;
        private final int seal;
        private final Component name;
        private final Component brief;
        private final Component task;
        private final MissionTemplate reward;
        private final Component action;
        private final Runnable press;
        private boolean heard;

        Scroll(int x, int w, int h, int order, MissionTemplate.Kind kind, Component name, Component brief, Component task,
               MissionTemplate reward, Component action, Runnable press) {
            super(x, cardsTop, w, h, CommonComponents.joinForNarration(name, brief, task, action));
            this.order = order;
            this.seal = kind.ordinal();
            this.name = name;
            this.brief = brief;
            this.task = task;
            this.reward = reward;
            this.action = action;
            this.press = press;
        }

        @Override public void onPress() { press.run(); }
        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            float t = Mth.clamp((Util.getMillis() - opened - order * 110) / 420F, 0, 1);
            if (t > 0 && !heard) {
                heard = true;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.9F + order * 0.08F));
            }
            float s = width / (float) CARD_W;
            int tall = Math.round(Mth.lerp(1 - (1 - t) * (1 - t) * (1 - t), ROLLER * 1.5F, CARD_H));   // how far it is unrolled
            boolean lit = t == 1 && isHoveredOrFocused();
            int up = lit ? 3 : 0;
            var pose = g.pose();
            pose.pushPose();
            pose.translate(getX(), getY() - up, 0);
            pose.scale(s, s, 1);
            RenderSystem.enableBlend();
            paper(g, tall);
            // the letters appear as the lower roller passes them
            g.enableScissor(getX(), getY() - up, getX() + width, getY() - up + Math.round((tall - ROLLER + 6) * s));
            letters(g, lit);
            g.disableScissor();
            RenderSystem.enableBlend();
            rollers(g, tall);
            pose.popPose();
        }

        private void letters(GuiGraphics g, boolean lit) {
            g.blit(SEALS, CARD_W / 2 - 23, 35, 46, 46, seal % 5 * 256, seal / 5 * 256, 256, 256, 1280, 512);
            int bottom = reward == null ? 238 : 212;
            // a long text in another language is written smaller, never cut
            float size = 1;
            while (size > 0.6F && 84 + textHeight(size) > bottom) size -= 0.05F;
            float y = 84;
            y = lines(g, name.copy().withStyle(net.minecraft.ChatFormatting.BOLD), y, size, INK) + 4;
            y = lines(g, brief, y, size, FADED) + 4;
            if (!task.getString().isEmpty()) {
                g.fill(CARD_W / 2 - 50, (int) y, CARD_W / 2 + 50, (int) y + 1, 0x90966E46);
                lines(g, task, y + 6, size, INK);
            }
            if (reward != null) {
                int[] points = {reward.missionPoints(), reward.jutsuPoints(), reward.skillPoints()};
                String[] units = ModText.text("screen.npc_interaction.mission_offer", "", "", "", "").getString().split("\\|");   // MP, JP, SP in this language
                for (int i = 0; i < 3; i++) {
                    int x = CARD_W / 2 + (i - 1) * 42;
                    plain(g, Component.literal("+" + points[i]).withStyle(net.minecraft.ChatFormatting.BOLD), x, 217, RED);
                    if (units.length == 4) plain(g, Component.literal(units[i + 1].trim()), x, 227, FADED);
                }
            }
            g.fill(CARD_W / 2 - 58, 242, CARD_W / 2 + 58, 260, lit ? 0xFFE2AC4A : 0xFF5E130F);
            g.fill(CARD_W / 2 - 57, 243, CARD_W / 2 + 57, 259, lit ? 0xFFB92C22 : RED);
            float fit = Math.min(1, 110F / font.width(action));
            g.pose().pushPose();
            g.pose().translate(CARD_W / 2F, 251, 0);
            g.pose().scale(fit, fit, 1);
            g.drawString(font, action, -font.width(action) / 2, -4, 0xFFFFF0D6, false);
            g.pose().popPose();
        }

        private void plain(GuiGraphics g, Component text, int x, int y, int color) {
            g.drawString(font, text, x - font.width(text) / 2, y, color, false);
        }

        private int textHeight(float size) {
            int wide = (int) (TEXT / size);
            int rows = font.split(name.copy().withStyle(net.minecraft.ChatFormatting.BOLD), wide).size() + font.split(brief, wide).size() + font.split(task, wide).size();
            return (int) (rows * 10 * size) + 14;
        }

        private float lines(GuiGraphics g, Component text, float y, float size, int color) {
            for (FormattedCharSequence line : font.split(text, (int) (TEXT / size))) {
                g.pose().pushPose();
                g.pose().translate(CARD_W / 2F, y, 0);
                g.pose().scale(size, size, 1);
                g.drawString(font, line, -font.width(line) / 2, 0, color, false);
                g.pose().popPose();
                y += 10 * size;
            }
            return y;
        }
    }
}
