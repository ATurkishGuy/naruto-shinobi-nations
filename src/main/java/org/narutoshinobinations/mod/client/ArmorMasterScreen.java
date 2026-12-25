package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.narutoshinobinations.mod.ArmorClothItem;
import org.narutoshinobinations.mod.ArmorMaster;
import org.narutoshinobinations.mod.ArmorMaster.Way;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.ShinobiArmorSet;

/** The armour master's shop on three scrolls: the sets, how the chosen one looks on the player, and its pieces. */
public final class ArmorMasterScreen extends Screen {
    private static final int CARD_W = NpcInteractionScreen.CARD_W, CARD_H = NpcInteractionScreen.CARD_H, GAP = NpcInteractionScreen.GAP;
    private static final int INK = NpcInteractionScreen.INK, FADED = NpcInteractionScreen.FADED, RED = NpcInteractionScreen.RED;
    private static final int LEFT = 25, LISTED = 9, ROW = 22, GREEN = 0xFF2F6B2C;

    private final ArmorMaster.Shop shop;
    private final List<ShinobiArmorSet> sets;
    private ShinobiArmorSet chosen;
    private int first;
    private float scale;
    private int cardsX, cardsY;
    private Player model;

    public ArmorMasterScreen(ArmorMaster.Shop shop) {
        super(ModText.text("screen.armor_master.title"));
        this.shop = shop;
        sets = new ArrayList<>(shop.ways().keySet());
        // what can be had now first: earned sets, then those there is cloth for
        sets.sort(Comparator.<ShinobiArmorSet>comparingInt(set -> shop.ways().get(set).ordinal())
                .thenComparingInt(set -> -ArmorClothItem.count(net.minecraft.client.Minecraft.getInstance().player, set)));
        chosen = sets.get(0);
    }

    @Override
    protected void init() {
        scale = Math.min((width - 16F - 2 * GAP) / 3 / CARD_W, (height - 62F) / CARD_H);
        double pixel = minecraft.getWindow().getGuiScale();
        if (scale >= 1) scale = Math.min(1.5F, (float) (Math.floor(scale * pixel) / pixel));
        cardsX = Math.round((width - 3 * CARD_W * scale - 2 * GAP) / 2);
        cardsY = Math.round(32 + Math.max(0, (height - 62 - CARD_H * scale) / 2));
        first = Mth.clamp(first, 0, Math.max(0, sets.size() - LISTED));
        for (int i = 0; i < Math.min(LISTED, sets.size()); i++) addRenderableWidget(new SetRow(sets.get(first + i), 40 + i * ROW));
        Way way = shop.ways().get(chosen);
        if (way == Way.BUY || way == Way.SEW) {
            for (ArmorItem.Type type : ShinobiArmorSet.TYPES) addRenderableWidget(new PieceRow(type, 66 + type.ordinal() * 47, way == Way.SEW));
        } else if (way == Way.TRIAL) addRenderableWidget(new TrialRow());
        addRenderableWidget(Button.builder(ModText.text("screen.village_management.back"), button -> onClose())
                .bounds(width / 2 - 50, Math.round(cardsY + CARD_H * scale) + 5, 100, 20).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int to = Mth.clamp(first - (int) Math.signum(delta), 0, Math.max(0, sets.size() - LISTED));
        if (to != first) {
            first = to;
            rebuildWidgets();
        }
        return true;
    }

    private int cardX(int card) {
        return Math.round(cardsX + card * (CARD_W * scale + GAP));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, cardsY - 26, 0xFFE9B8);
        g.drawCenteredString(font, Component.literal(shop.name() + "  -  ").append(ModText.text("screen.armor_master.ryo", NarutoNpcEntity.countRyo(minecraft.player))),
                width / 2, cardsY - 13, 0xD8C3A0);
        RenderSystem.enableBlend();
        for (int card = 0; card < 3; card++) {
            begin(g, card);
            NpcInteractionScreen.paper(g, CARD_H);
            NpcInteractionScreen.rollers(g, CARD_H);
            if (card == 0) list(g);
            else if (card == 1) look(g);
            else pieces(g);
            g.pose().popPose();
        }
        dressed(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void begin(GuiGraphics g, int card) {
        g.pose().pushPose();
        g.pose().translate(cardX(card), cardsY, 0);
        g.pose().scale(scale, scale, 1);
    }

    private void list(GuiGraphics g) {
        if (sets.size() <= LISTED) return;
        int track = LISTED * ROW - 2, tall = track * LISTED / sets.size(), y = 40 + (track - tall) * first / (sets.size() - LISTED);
        g.fill(152, 40, 154, 40 + track, 0x506B4A32);
        g.fill(152, y, 154, y + tall, RED);
    }

    private void look(GuiGraphics g) {
        float y = centered(g, chosen.displayName().withStyle(ChatFormatting.BOLD), 42, INK, 2);
        centered(g, ModText.text("tooltip.armor.set", ModText.text("tooltip.armor.tier." + chosen.tier().key())), y, FADED, 1);
        MutableComponent gift = Component.empty();
        for (MobEffect effect : chosen.bonusEffects()) gift.append(gift.getSiblings().isEmpty() ? "" : ", ").append(effect.getDisplayName());
        y = centered(g, ModText.text("tooltip.armor.cut", Math.round(chosen.tier().cut() * 100)), 218, GREEN, 2);
        y = centered(g, gift, y, INK, 1);
        if (chosen.special()) centered(g, ModText.text("tooltip.armor.special." + chosen.key()), y, RED, 2);
    }

    /** The player themselves in the set, turning after the mouse. */
    private void dressed(GuiGraphics g, int mouseX, int mouseY) {
        if (model == null) model = new RemotePlayer(minecraft.level, minecraft.player.getGameProfile()) {
            @Override public boolean isInvisibleTo(Player player) { return true; }   // no name over it
        };
        for (ArmorItem.Type type : ShinobiArmorSet.TYPES) {
            if (!model.getItemBySlot(type.getSlot()).is(chosen.item(type))) model.setItemSlot(type.getSlot(), new ItemStack(chosen.item(type)));
        }
        int x = Math.round(cardX(1) + CARD_W * scale / 2), feet = Math.round(cardsY + 208 * scale);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, feet, Math.round(66 * scale), x - mouseX, feet - 110 * scale - mouseY, model);
    }

    private void pieces(GuiGraphics g) {
        Way way = shop.ways().get(chosen);
        centered(g, ModText.text("screen.armor_master.way." + way.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.BOLD), 44, INK, 2);
        if (way == Way.TRIAL) paragraph(g, ModText.text("screen.armor_master.trial", ArmorMaster.rival(chosen).displayComponent()), 74);
        else if (way == Way.KAGE) paragraph(g, ModText.text("screen.armor_master.kage"), 74);
        else if (way == Way.RANK) paragraph(g, ModText.text("screen.armor_master.rank", ModText.text("rank." + chosen.rank().key())), 74);
    }

    private void paragraph(GuiGraphics g, Component text, int y) {
        centered(g, text, y, FADED, 15);
    }

    /** Lines in the middle of a scroll, written smaller when there would be more than allowed. */
    private float centered(GuiGraphics g, Component text, float y, int color, int most) {
        float size = 1;
        while (size > 0.55F && font.split(text, (int) (NpcInteractionScreen.TEXT / size)).size() > most) size -= 0.05F;
        for (FormattedCharSequence line : font.split(text, (int) (NpcInteractionScreen.TEXT / size))) {
            g.pose().pushPose();
            g.pose().translate(CARD_W / 2F, y, 0);
            g.pose().scale(size, size, 1);
            g.drawString(font, line, -font.width(line) / 2, 0, color, false);
            g.pose().popPose();
            y += 10 * size;
        }
        return y + 1;
    }

    private void fitted(GuiGraphics g, Component text, float x, float y, int room, int color) {
        float size = Math.min(1, room / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + 4 * (1 - size), 0);
        g.pose().scale(size, size, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private void order(ArmorItem.Type type) {
        ModNetworking.CHANNEL.sendToServer(new ArmorMaster.Order(shop.entity(), chosen, type));
    }

    @Override public boolean isPauseScreen() { return false; }

    /** A strip of a scroll that can be pressed; it draws in the scroll's own measure. */
    private abstract class Strip extends AbstractButton {
        private final int card, top;
        final int wide, tall;

        Strip(int card, int top, int wide, int tall, Component name) {
            super(Math.round(cardX(card) + LEFT * scale), Math.round(cardsY + top * scale), Math.round(wide * scale), Math.round(tall * scale), name);
            this.card = card;
            this.top = top;
            this.wide = wide;
            this.tall = tall;
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            begin(g, card);
            g.pose().translate(LEFT, top, 0);
            draw(g, active && isHoveredOrFocused());
            g.pose().popPose();
        }

        abstract void draw(GuiGraphics g, boolean lit);
    }

    private final class SetRow extends Strip {
        private final ShinobiArmorSet set;

        SetRow(ShinobiArmorSet set, int top) {
            super(0, top, 124, ROW - 2, set.displayName());
            this.set = set;
        }

        @Override
        public void onPress() {
            chosen = set;
            rebuildWidgets();
        }

        @Override
        void draw(GuiGraphics g, boolean lit) {
            boolean on = set == chosen;
            g.fill(0, 0, wide, tall, on ? 0xFF96221C : lit ? 0x60B9803C : 0x28966E46);
            g.renderItem(new ItemStack(set.item(ArmorItem.Type.CHESTPLATE)), 2, 2);
            fitted(g, set.displayName(), 21, 2, wide - 23, on ? 0xFFFFF0D6 : INK);
            Way way = shop.ways().get(set);
            Component note = way == Way.SEW ? ModText.text("screen.armor_master.cloth", ArmorClothItem.count(minecraft.player, set))
                    : ModText.text("screen.armor_master.note." + way.name().toLowerCase(java.util.Locale.ROOT));
            g.pose().pushPose();
            g.pose().translate(21, 12, 0);
            g.pose().scale(0.7F, 0.7F, 1);
            g.drawString(font, note, 0, 0, on ? 0xFFF0C9A0 : way == Way.BUY ? GREEN : FADED, false);
            g.pose().popPose();
        }
    }

    private final class PieceRow extends Strip {
        private final ArmorItem.Type type;
        private final boolean sewn;

        PieceRow(ArmorItem.Type type, int top, boolean sewn) {
            super(2, top, 126, 43, new ItemStack(chosen.item(type)).getHoverName());
            this.type = type;
            this.sewn = sewn;
        }

        private boolean cloth() {
            return !sewn || minecraft.player.isCreative() || ArmorClothItem.count(minecraft.player, chosen) >= ArmorMaster.cloth(type);
        }

        private boolean ryo() {
            return minecraft.player.isCreative() || NarutoNpcEntity.countRyo(minecraft.player) >= chosen.piecePrice();
        }

        @Override public void onPress() { order(type); }

        @Override
        void draw(GuiGraphics g, boolean lit) {
            active = cloth() && ryo();
            g.fill(0, 0, wide, tall, lit ? 0x80D89A3C : 0x28966E46);
            g.fill(0, tall - 1, wide, tall, 0x60966E46);
            g.renderItem(new ItemStack(chosen.item(type)), 3, 3);
            fitted(g, ModText.text("screen.armor_master.piece." + ShinobiArmorSet.pieceName(type)).withStyle(ChatFormatting.BOLD), 23, 7, wide - 26, active ? INK : FADED);
            int x = 4;
            if (sewn) {
                g.renderItem(ArmorClothItem.of(chosen, 1), x, 23);
                fitted(g, Component.literal(ArmorClothItem.count(minecraft.player, chosen) + "/" + ArmorMaster.cloth(type)), x + 18, 28, 30, cloth() ? GREEN : RED);
                x += 52;
            }
            g.renderItem(new ItemStack(org.narutoshinobinations.mod.ModItems.RYO.get()), x, 23);
            fitted(g, Component.literal(String.valueOf(chosen.piecePrice())), x + 18, 28, 30, ryo() ? GREEN : RED);
        }
    }

    private final class TrialRow extends Strip {
        TrialRow() {
            super(2, 236, 126, 20, ModText.text("screen.armor_master.trial_go"));
        }

        @Override
        public void onPress() {
            order(ArmorItem.Type.CHESTPLATE);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.8F));
            onClose();
        }

        @Override
        void draw(GuiGraphics g, boolean lit) {
            g.fill(0, 0, wide, tall, lit ? 0xFFE2AC4A : 0xFF5E130F);
            g.fill(1, 1, wide - 1, tall - 1, lit ? 0xFFB92C22 : RED);
            int room = Math.min(wide - 8, font.width(getMessage()));
            fitted(g, getMessage(), (wide - room) / 2F, 6, room, 0xFFFFF0D6);
        }
    }
}
