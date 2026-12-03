package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.narutoshinobinations.mod.AlchemyItems;
import org.narutoshinobinations.mod.AlchemyPills;
import org.narutoshinobinations.mod.AlchemyRecipes;
import org.narutoshinobinations.mod.AlchemyTableBlock;
import org.narutoshinobinations.mod.AlchemyTraits;
import org.narutoshinobinations.mod.GeneticData;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ShinobiClan;

/**
 * The Alchemy Table: a cauldron over a fire on parchment, the five things around it, the flask it pours into. The
 * brew takes the colour of the natures put in (clouded where they clash, bright where Yin and Yang balance) and
 * bubbles; the Five Natures Wheel glows on the cauldron's belly (PLAN_SIMYA_FAZ4.md part 3.4); a discovery draws a
 * parchment card with a red stamp. Texture: assets-source/alchemy/make_alchemy_gui.py. All drawn, no particles.
 */
public final class AlchemyScreen extends AbstractContainerScreen<AlchemyTableBlock.Menu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "textures/gui/alchemy_table.png");
    /** The liquid inside the cauldron's rim (texture pixels). */
    private static final int LIQUID_X0 = 63, LIQUID_X1 = 113, LIQUID_Y0 = 48, LIQUID_Y1 = 58;
    /** The wheel on the cauldron's belly (texture pixels). */
    private static final int WHEEL_X = 88, WHEEL_Y = 81, WHEEL_R = 16;
    /** Recipe keys this client has seen discovered here (the hint names a known pill). */
    private static final Set<String> SEEN = new HashSet<>();

    public AlchemyScreen(AlchemyTableBlock.Menu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 202;
    }

    @Override
    protected void init() {
        super.init();
        mixButton = addRenderableWidget(new MixButton(leftPos + 10, topPos + 88));
    }

    private List<ItemStack> things() {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < AlchemyTableBlock.Menu.INPUTS; i++) {
            ItemStack stack = menu.slots.get(i).getItem();
            if (!stack.isEmpty()) out.add(stack);
        }
        return out;
    }

    // ---------------------------------------------------------------- the brew

    /** The brew's colour: the natures in it (their colours mixed), else the blood's clans, else murky. */
    private int brewColor() {
        int[] sum = AlchemyTraits.sum(things());
        int total = 0, r = 0, g = 0, b = 0;
        for (AlchemyTraits.Nature nature : AlchemyTraits.Nature.values()) {
            int v = sum[nature.ordinal()];
            if (v <= 0 || nature == AlchemyTraits.Nature.BLOOD) continue;
            r += (nature.color >> 16 & 255) * v;
            g += (nature.color >> 8 & 255) * v;
            b += (nature.color & 255) * v;
            total += v;
        }
        if (total > 0) {
            int color = 0xFF000000 | (r / total) << 16 | (g / total) << 8 | b / total;
            if (AlchemyTraits.clashes(sum) > 0) color = murkier(color);
            return AlchemyTraits.balanced(sum) ? brighter(color) : color;
        }
        return clanColor();
    }

    /** The blood or essence in the slots (their clans mixed), else a murky green. */
    private int clanColor() {
        int r = 0, g = 0, b = 0, n = 0;
        boolean any = false;
        for (int i = 0; i < AlchemyTableBlock.Menu.INPUTS; i++) {
            ItemStack stack = menu.slots.get(i).getItem();
            if (stack.isEmpty()) continue;
            any = true;
            if (!(stack.getItem() instanceof AlchemyItems.BloodSampleItem || stack.getItem() instanceof AlchemyItems.DnaEssenceItem)) continue;
            int c = GeneticData.color(ShinobiClan.fromKey(stack.hasTag() ? stack.getTag().getString("Clan") : ""));
            r += c >> 16 & 255;
            g += c >> 8 & 255;
            b += c & 255;
            n++;
        }
        if (n > 0) return 0xFF000000 | (r / n) << 16 | (g / n) << 8 | b / n;
        return any ? 0xFF5E6B3A : 0xFF2F3A40;   // something in it: murky; empty: still water
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        // the brew: an ellipse inside the rim, row by row
        int color = brewColor();
        float cx = (LIQUID_X0 + LIQUID_X1) / 2.0F, cy = (LIQUID_Y0 + LIQUID_Y1) / 2.0F;
        float rx = (LIQUID_X1 - LIQUID_X0) / 2.0F, ry = (LIQUID_Y1 - LIQUID_Y0) / 2.0F;
        for (int y = LIQUID_Y0; y < LIQUID_Y1; y++) {
            float dy = (y + 0.5F - cy) / ry;
            int half = (int) (rx * Mth.sqrt(Math.max(0.0F, 1.0F - dy * dy)));
            graphics.fill(leftPos + (int) cx - half, topPos + y, leftPos + (int) cx + half, topPos + y + 1, y < cy ? brighter(color) : color);
        }
        // bubbles rising and bursting, quicker with more in the pot and hard where the natures clash (drawn, not particles)
        long time = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        int count = things().size();
        if (AlchemyTraits.clashes(AlchemyTraits.sum(things())) > 0) count += 3;
        for (int i = 0; i < 2 + count * 2; i++) {
            float phase = ((time + partialTick) * (0.04F + i * 0.011F) + i * 0.37F) % 1.0F;
            int bx = leftPos + LIQUID_X0 + 6 + (i * 13) % (LIQUID_X1 - LIQUID_X0 - 12);
            int by = topPos + LIQUID_Y1 - 2 - (int) (phase * 8);
            int size = phase > 0.85F ? 2 : 1;
            graphics.fill(bx, by, bx + size + 1, by + size + 1, brighter(brighter(color)));
        }
        float now = time + partialTick;
        renderLab(graphics);
        renderWheel(graphics, now);
        renderHint(graphics, now);
    }

    private static int brighter(int color) {
        int r = Math.min(255, (color >> 16 & 255) + 40), g = Math.min(255, (color >> 8 & 255) + 40), b = Math.min(255, (color & 255) + 40);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int murkier(int color) {
        int r = (color >> 16 & 255) * 3 / 5 + 30, g = (color >> 8 & 255) * 3 / 5 + 34, b = (color & 255) * 3 / 5 + 20;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    // ---------------------------------------------------------------- the laboratory's icons (PLAN_SIMYA_FAZ4.md part 8)

    private static final int LAB_X = 9, LAB_Y = 64, LAB_STEP = 13;
    private static final float LAB_SCALE = 0.75F;

    /** A small icon for each module, bright when it stands within four blocks, faded when not; a gold mark for a full lab. */
    private void renderLab(GuiGraphics g) {
        int mask = menu.lab();
        org.narutoshinobinations.mod.AlchemyLab.Module[] modules = org.narutoshinobinations.mod.AlchemyLab.Module.values();
        for (int i = 0; i < modules.length; i++) {
            int x = leftPos + LAB_X + (i % 3) * LAB_STEP, y = topPos + LAB_Y + (i / 3) * 12;
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(LAB_SCALE, LAB_SCALE, 1.0F);
            g.renderItem(new ItemStack(org.narutoshinobinations.mod.ModItems.LAB.get(modules[i]).get()), 0, 0);
            g.pose().popPose();
            if (!org.narutoshinobinations.mod.AlchemyLab.has(mask, modules[i])) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(x, y, x + 12, y + 12, 0xB0EDE0C4);
                g.pose().popPose();
            }
        }
        if (org.narutoshinobinations.mod.AlchemyLab.full(mask)) g.drawString(font, "\u2726", leftPos + LAB_X + 2 * LAB_STEP + 2, topPos + LAB_Y + 14, 0xFFC9961E, false);
    }

    private void renderLabTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        int col = (mouseX - leftPos - LAB_X) / LAB_STEP, row = (mouseY - topPos - LAB_Y) / 12, i = row * 3 + col;
        if (mouseX < leftPos + LAB_X || mouseY < topPos + LAB_Y || col > 2 || row > 1 || i > 4) return;
        org.narutoshinobinations.mod.AlchemyLab.Module module = org.narutoshinobinations.mod.AlchemyLab.Module.values()[i];
        boolean here = org.narutoshinobinations.mod.AlchemyLab.has(menu.lab(), module);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block.naruto_shinobi_nations." + module.key).withStyle(here ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        lines.add(ModText.text("screen.alchemy.lab." + module.key).withStyle(ChatFormatting.GRAY));
        lines.add(ModText.text(here ? "screen.alchemy.lab_here" : "screen.alchemy.lab_missing").withStyle(here ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        if (org.narutoshinobinations.mod.AlchemyLab.full(menu.lab())) lines.add(ModText.text("screen.alchemy.lab_full").withStyle(ChatFormatting.YELLOW));
        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    // ---------------------------------------------------------------- the Five Natures Wheel

    /** The natures of what is in the slots that this player has found out; unknown[0] counts the things not yet known. */
    private int[] knownSum(int[] unknown) {
        int[] sum = new int[AlchemyTraits.NATURES];
        for (ItemStack stack : things()) {
            if (!AlchemyTraits.has(stack)) continue;
            if (!AlchemyTraits.clientKnows(stack)) {
                unknown[0]++;
                continue;
            }
            int[] traits = AlchemyTraits.of(stack);
            for (int i = 0; i < sum.length; i++) sum[i] += traits[i];
        }
        return sum;
    }

    private static int[] vertex(int index, float radius) {
        double angle = -Math.PI / 2 + index * Math.PI * 2 / 5;
        return new int[]{(int) Math.round(Math.cos(angle) * radius), (int) Math.round(Math.sin(angle) * radius)};
    }

    private static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int color, int thick) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            int x = x0 + (steps == 0 ? 0 : (x1 - x0) * i / steps), y = y0 + (steps == 0 ? 0 : (y1 - y0) * i / steps);
            g.fill(x, y, x + thick, y + thick, color);
        }
    }

    private void renderWheel(GuiGraphics g, float time) {
        int cx = leftPos + WHEEL_X, cy = topPos + WHEEL_Y;
        int[] unknown = new int[1];
        int[] sum = knownSum(unknown);
        AlchemyTraits.Nature[] five = AlchemyTraits.Nature.FIVE;
        // the faint pentagon; an edge burns red where a nature and the one it beats (its neighbour) are both in the brew
        for (int i = 0; i < 5; i++) {
            int[] a = vertex(i, WHEEL_R), b = vertex((i + 1) % 5, WHEEL_R);
            boolean clash = sum[five[i].ordinal()] > 0 && sum[five[(i + 1) % 5].ordinal()] > 0;
            int color = clash ? ((int) (time / 4) % 2 == 0 ? 0xFFE0402A : 0xFF8A1A10) : 0x66C8B89A;
            line(g, cx + a[0], cy + a[1], cx + b[0], cy + b[1], color, 1);
        }
        // the brew's shape: a spoke to each nature as long as there is of it (five fills it), the tips joined
        int[][] tips = new int[5][];
        for (int i = 0; i < 5; i++) {
            float length = WHEEL_R * Math.min(5, sum[five[i].ordinal()]) / 5.0F;
            tips[i] = vertex(i, length);
            if (length > 0) line(g, cx, cy, cx + tips[i][0], cy + tips[i][1], 0xFF000000 | five[i].color, 2);
        }
        for (int i = 0; i < 5; i++) {
            int[] a = tips[i], b = tips[(i + 1) % 5];
            if (a[0] == 0 && a[1] == 0 && b[0] == 0 && b[1] == 0) continue;
            line(g, cx + a[0], cy + a[1], cx + b[0], cy + b[1], 0x99FFF4D0, 1);
        }
        for (int i = 0; i < 5; i++) {   // the five natures' dots
            int[] at = vertex(i, WHEEL_R + 2);
            g.fill(cx + at[0] - 1, cy + at[1] - 1, cx + at[0] + 2, cy + at[1] + 2, 0xFF000000 | five[i].color);
        }
        // Yin and Yang at the heart: purple left, cream right; a gold ring when they balance
        int yin = sum[AlchemyTraits.Nature.YIN.ordinal()], yang = sum[AlchemyTraits.Nature.YANG.ordinal()];
        if (AlchemyTraits.balanced(sum)) {
            int gold = (int) (time / 3) % 2 == 0 ? 0xFFF2C94C : 0xFFFFE89A;
            g.fill(cx - 4, cy - 4, cx + 5, cy - 3, gold);
            g.fill(cx - 4, cy + 4, cx + 5, cy + 5, gold);
            g.fill(cx - 4, cy - 3, cx - 3, cy + 4, gold);
            g.fill(cx + 4, cy - 3, cx + 5, cy + 4, gold);
        }
        if (yin > 0) g.fill(cx - 2 - Math.min(2, yin / 2), cy - 2, cx, cy + 3, 0xFF000000 | AlchemyTraits.Nature.YIN.color);
        if (yang > 0) g.fill(cx, cy - 2, cx + 3 + Math.min(2, yang / 2), cy + 3, 0xFF000000 | AlchemyTraits.Nature.YANG.color);
        int blood = sum[AlchemyTraits.Nature.BLOOD.ordinal()];
        for (int i = 0; i < Math.min(3, blood); i++) g.fill(cx - 3 + i * 3, cy + 7, cx - 1 + i * 3, cy + 9, 0xFF000000 | AlchemyTraits.Nature.BLOOD.color);
        if (unknown[0] > 0) g.drawCenteredString(font, "?".repeat(Math.min(3, unknown[0])), cx, cy + WHEEL_R + 3, 0xFFB0A080);
    }

    /** Under the cauldron: what the brew is turning into, as far as this player can tell. */
    private void renderHint(GuiGraphics g, float time) {
        List<ItemStack> things = things();
        if (things.isEmpty()) return;
        int[] sum = AlchemyTraits.sum(things);
        AlchemyPills.Kind takes = AlchemyPills.brew(sum, things.size());
        Component text;
        int color;
        if (takes != null) {
            text = SEEN.contains(takes.recipeKey()) || AlchemyTraits.CLIENT_KNOWN.contains(takes.recipeKey()) ? ModText.text("screen.alchemy.brew_clear", ModText.text("alchemy.recipe." + takes.recipeKey()))
                    : ModText.text("screen.alchemy.brew_clear_unknown");
            color = 0x8A5A0A;
        } else if (AlchemyRecipes.nearPill(sum, things.size()) != null) {
            text = ModText.text("screen.alchemy.brew_near");
            color = 0x6B4A2A;
        } else {
            return;
        }
        // on the parchment right of the cauldron, above the flask, a few short lines
        float pulse = 0.65F + 0.35F * Mth.sin(time * 0.25F);
        int alpha = Math.max(16, (int) (255 * pulse)) << 24;
        g.pose().pushPose();
        g.pose().translate(leftPos + 146, topPos + 62, 0);
        g.pose().scale(0.65F, 0.65F, 1.0F);
        int y = 0;
        for (net.minecraft.util.FormattedCharSequence line : font.split(text, 82)) {
            g.drawString(font, line, -font.width(line) / 2, y, alpha | color, false);
            y += font.lineHeight;
        }
        g.pose().popPose();
    }

    /** The discovery card: a parchment that draws itself open over the cauldron, the result, its name, a red stamp. */
    private void renderDiscovery(GuiGraphics g, float time) {
        if (AlchemyTraits.clientDiscovery.isEmpty()) return;
        float age = time - AlchemyTraits.clientDiscoveryAt;
        if (age < 0 || age > 80) return;
        AlchemyRecipes.Recipe recipe = AlchemyRecipes.byKey(AlchemyTraits.clientDiscovery);
        if (recipe == null) return;
        SEEN.add(recipe.key());
        int x0 = leftPos + 24, y0 = topPos + 18, w = 128, h = 76;
        float open = Math.min(1.0F, age / 10.0F);
        float fade = age > 66 ? 1.0F - (age - 66) / 14.0F : 1.0F;
        int shown = Math.max(2, (int) (w * open));
        int a = Math.max(8, (int) (255 * fade)) << 24;
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.enableScissor(x0 + (w - shown) / 2 - 1, y0 - 2, x0 + (w + shown) / 2 + 1, y0 + h + 2);
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, a | 0x4A2E18);
        g.fill(x0, y0, x0 + w, y0 + h, a | 0xF1E2C0);
        g.fill(x0 + 3, y0 + 3, x0 + w - 3, y0 + 4, a | 0xC9A86A);
        g.fill(x0 + 3, y0 + h - 4, x0 + w - 3, y0 + h - 3, a | 0xC9A86A);
        if (fade > 0.3F) {
            g.pose().pushPose();
            g.pose().translate(x0 + w / 2.0F - 16, y0 + 8, 0);
            g.pose().scale(2.0F, 2.0F, 1.0F);
            g.renderItem(recipe.result().get(), 0, 0);
            g.pose().popPose();
            g.drawCenteredString(font, recipe.title(), x0 + w / 2, y0 + 46, 0xFF4A2E18);
            boolean first = AlchemyTraits.clientFirstInWorld;
            g.drawCenteredString(font, ModText.text(first ? "screen.alchemy.first_in_world" : "screen.alchemy.new_recipe"),
                    x0 + w / 2, y0 + 58, first ? 0xFFB8860B : 0xFF7A5A30);
            if (age > 12) {   // the stamp lands a moment later, tilted
                float drop = Math.max(1.0F, 1.8F - (age - 12) / 6.0F);
                Component stamp = ModText.text("screen.alchemy.discovered_stamp");
                int sw = font.width(stamp) + 6;
                g.pose().pushPose();
                g.pose().translate(x0 + w - 28, y0 + 24, 100);
                g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-14));
                g.pose().scale(drop, drop, 1.0F);
                g.fill(-sw / 2 - 1, -7, sw / 2 + 1, 7, 0xFFB0281E);
                g.fill(-sw / 2, -6, sw / 2, 6, 0xFFF1E2C0);
                g.drawCenteredString(font, stamp, 0, -4, 0xFFB0281E);
                g.pose().popPose();
            }
        }
        g.disableScissor();
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, 0x4A2E18, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        renderWheelTooltip(graphics, mouseX, mouseY);
        renderLabTooltip(graphics, mouseX, mouseY);
        renderFlow(graphics);
        renderJudge(graphics);
        if (minecraft.level != null) renderDiscovery(graphics, minecraft.level.getGameTime() + partialTick);
    }

    /** Over the wheel: the natures of the brew in words, what clouds it, whether it balances. */
    private void renderWheelTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        int dx = mouseX - (leftPos + WHEEL_X), dy = mouseY - (topPos + WHEEL_Y);
        if (!menu.getCarried().isEmpty() || hoveredSlot != null || dx * dx + dy * dy > (WHEEL_R + 3) * (WHEEL_R + 3)) return;
        int[] unknown = new int[1];
        int[] sum = knownSum(unknown);
        List<Component> lines = new ArrayList<>();
        lines.add(ModText.text("screen.alchemy.wheel").withStyle(ChatFormatting.GOLD));
        Component natures = AlchemyTraits.describe(sum);
        lines.add(natures.getString().isEmpty() ? ModText.text("screen.alchemy.wheel_empty").withStyle(ChatFormatting.GRAY) : natures);
        if (unknown[0] > 0) lines.add(ModText.text("screen.alchemy.wheel_unknown", unknown[0]).withStyle(ChatFormatting.DARK_GRAY));
        if (AlchemyTraits.clashes(sum) > 0) lines.add(ModText.text("screen.alchemy.wheel_clash").withStyle(ChatFormatting.RED));
        if (AlchemyTraits.balanced(sum)) lines.add(ModText.text("screen.alchemy.wheel_balance").withStyle(ChatFormatting.YELLOW));
        lines.add(ModText.text("screen.alchemy.wheel_help").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    // ---------------------------------------------------------------- Chakra Flow: the stirring game (PLAN_SIMYA_FAZ4.md part 4)

    /** Degrees the needle turns each tick (a round in a second and a half), how close counts as perfect / good. */
    private static final float NEEDLE_SPEED = 12.0F, PERFECT = 13.0F, GOOD = 30.0F;
    private static final int FLOW_TIMEOUT = 200;
    private float flowStart = -1;
    private MixButton mixButton;

    /** Self-test: presses Mix as a player would. */
    public void selfTestPress() {
        mixButton.onPress();
    }

    /** Self-test: strikes when the needle is on the lit mark, as a steady hand would; true once the stirring is over. */
    public boolean selfTestAutoStrike() {
        if (!flowing()) return true;
        float diff = Math.abs(needle() - zones[hits]) % 360.0F;
        if (Math.min(diff, 360.0F - diff) <= 7.0F) mixButton.onPress();
        return !flowing();
    }
    private final float[] zones = new float[3];
    private int hits, flowScore, perfects;
    private Component judge = Component.empty();
    private float judgeAt = -100;

    private float now() {
        return minecraft.level == null ? 0 : minecraft.level.getGameTime() + minecraft.getFrameTime();
    }

    private float needle() {
        return ((now() - flowStart) * NEEDLE_SPEED) % 360.0F;
    }

    private void startFlow() {
        flowStart = now();
        hits = flowScore = perfects = 0;
        float first = 90 + minecraft.level.random.nextFloat() * 180;   // never right under the needle at the start
        for (int i = 0; i < zones.length; i++) zones[i] = (first + i * (100 + minecraft.level.random.nextFloat() * 60)) % 360.0F;
    }

    /** A click while the needle turns: how near it is to the lit mark; the third ends the stir and sends the mix. */
    private void strike() {
        float diff = Math.abs(needle() - zones[hits]) % 360.0F;
        diff = Math.min(diff, 360.0F - diff);
        if (diff <= PERFECT) {
            flowScore += 5;
            perfects++;
            judge = ModText.text("screen.alchemy.flow_perfect").withStyle(ChatFormatting.GOLD);
            minecraft.player.playSound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.4F + hits * 0.15F);
        } else if (diff <= GOOD) {
            flowScore += 2;
            judge = ModText.text("screen.alchemy.flow_good").withStyle(ChatFormatting.GREEN);
            minecraft.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), 0.6F, 1.0F);
        } else {
            judge = ModText.text("screen.alchemy.flow_miss").withStyle(ChatFormatting.GRAY);
            minecraft.player.playSound(net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, 0.3F, 1.6F);
        }
        judgeAt = now();
        if (++hits == zones.length) finishFlow();
    }

    private void finishFlow() {
        int bonus = flowScore + (perfects == zones.length ? 5 : 0);   // three perfect strokes: +20 in all
        flowStart = -1;
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AlchemyTableBlock.Menu.FLOW_BUTTON + bonus);
    }

    private boolean flowing() {
        return flowStart >= 0;
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (flowing() && now() - flowStart > FLOW_TIMEOUT) finishFlow();   // left alone: what was struck counts
    }

    /** The needle running round the wheel and the three marks it must be stopped on (the next one lit). */
    private void renderFlow(GuiGraphics g) {
        if (!flowing()) return;
        int cx = leftPos + WHEEL_X, cy = topPos + WHEEL_Y, r = WHEEL_R + 7;
        for (int i = 0; i < zones.length; i++) {
            if (i < hits) continue;
            boolean next = i == hits;
            for (float a = -GOOD; a <= GOOD; a += 4) {
                double rad = Math.toRadians(zones[i] + a - 90);
                int x = cx + (int) Math.round(Math.cos(rad) * r), y = cy + (int) Math.round(Math.sin(rad) * r);
                boolean core = Math.abs(a) <= PERFECT;
                int color = next ? (core ? 0xFFF2C94C : 0xAAB08A3A) : 0x55B08A3A;
                g.fill(x - 1, y - 1, x + 1 + (core ? 1 : 0), y + 1 + (core ? 1 : 0), color);
            }
        }
        float angle = needle();
        for (int t = 0; t < 6; t++) {   // the needle and a fading trail behind it
            double rad = Math.toRadians(angle - t * 6 - 90);
            int x = cx + (int) Math.round(Math.cos(rad) * r), y = cy + (int) Math.round(Math.sin(rad) * r);
            int alpha = 255 - t * 40;
            g.fill(x - 2 + t / 3, y - 2 + t / 3, x + 2 - t / 3, y + 2 - t / 3, alpha << 24 | 0xF8F4FF);
        }
    }

    /** "Mükemmel!" rising over the cauldron for a moment after each stroke. */
    private void renderJudge(GuiGraphics g) {
        float age = now() - judgeAt;
        if (age < 0 || age > 16) return;
        int alpha = (int) (255 * (1.0F - age / 16.0F));
        g.pose().pushPose();
        g.pose().translate(leftPos + WHEEL_X, topPos + 36 - age, 300);
        g.drawCenteredString(font, judge, 0, 0, Math.max(8, alpha) << 24 | 0xFFFFFF);
        g.pose().popPose();
    }

    /** A wooden "Mix" button from the texture: a click starts the stirring game (each further click strikes), Shift mixes at once. */
    private final class MixButton extends AbstractButton {
        MixButton(int x, int y) {
            super(x, y, 48, 18, ModText.text("screen.alchemy.mix"));
            setTooltip(Tooltip.create(ModText.text("screen.alchemy.mix_tooltip_flow", AlchemyTableBlock.Menu.CHAKRA)));
        }

        @Override
        public Component getMessage() {
            return flowing() ? ModText.text("screen.alchemy.flow_strike", hits + 1, zones.length) : super.getMessage();
        }

        @Override
        public void onPress() {
            if (flowing()) {
                strike();
            } else if (things().size() <= 1 || net.minecraft.client.gui.screens.Screen.hasShiftDown()) {
                // an analysis needs no stirring; Shift: quickly, at a cost
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, things().size() <= 1
                        ? AlchemyTableBlock.Menu.MIX_BUTTON : AlchemyTableBlock.Menu.QUICK_BUTTON);
            } else {
                startFlow();
            }
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.blit(TEXTURE, getX(), getY(), 176, isHoveredOrFocused() ? 18 : 0, width, height);
            graphics.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + 5, 0xFFF4E6C8);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
