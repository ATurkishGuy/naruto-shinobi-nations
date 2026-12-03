package org.narutoshinobinations.mod.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;
import org.narutoshinobinations.mod.MeleeCombo;
import org.narutoshinobinations.mod.ModClientConfig;

/**
 * The personal Animations settings (user, 3 Dec 2026: "make the Hand Seals part Animations: the jump, the hand seals and
 * the combos, each with an on/off"): the anime leap, the combo poses and effects, each of the 18 combo styles, and the
 * way on to the hand seal settings. Client config only; the server reads the combo mask from each swing.
 */
public class AnimationSettingsScreen extends Screen {
    private static final String[] COMBOS = {"boxer", "leaf", "thai", "palm", "kick", "brawl", "spin", "sky",
            "drop", "rise", "meteor", "tornado", "dash", "sweep", "counter", "slide", "dashknee", "dragon",
            "shunshin", "kawarimi", "escape", "lion"};
    private final Screen parent;
    private final boolean operator;   // opened from the admin panel: the hand seal button edits the server's rules

    public AnimationSettingsScreen(Screen parent) {
        this(parent, false);
    }

    public AnimationSettingsScreen(Screen parent, boolean operator) {
        super(text("title"));
        this.parent = parent;
        this.operator = operator;
    }

    static Component text(String key, Object... args) {
        return Component.translatable("screen.naruto_shinobi_nations.animations." + key, args);
    }

    @Override
    protected void init() {
        clearWidgets();
        int x = width / 2 - 180, y = top(), step = step(height);
        toggle(x, y, "anime_jump", ModClientConfig.ANIME_JUMP);
        toggle(x + 122, y, "combo_animation", ModClientConfig.COMBO_ANIMATION);
        toggle(x + 244, y, "combo_fx", ModClientConfig.COMBO_FX);
        int mask = ModClientConfig.COMBO_SETS.get();
        for (int i = 0; i < COMBOS.length; i++) {
            int set = i;
            boolean special = i >= MeleeCombo.REGULAR;
            int column = special ? 1 + (i - MeleeCombo.REGULAR) / 7 : 0;
            int row = special ? (i - MeleeCombo.REGULAR) % 7 : i;
            boolean on = (mask >> i & 1) == 1;
            Button button = Button.builder(text("combo." + COMBOS[i]).copy().withStyle(on ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY),
                    b -> flip(set)).bounds(x + column * 122, y + 40 + row * step, 116, step - 2).build();
            button.setTooltip(Tooltip.create(text("hint." + COMBOS[i])));
            addRenderableWidget(button);
        }
        addRenderableWidget(Button.builder(text("hand_seals"), b -> minecraft.setScreen(new HandSealSettingsScreen(operator, this)))
                .bounds(x, y + 40 + 8 * step + 4, 177, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(x + 183, y + 40 + 8 * step + 4, 177, 20).build());
    }

    /** Rows shrink on a small window (320x240 at a big GUI scale) so the footer stays on screen. */
    private static int step(int height) {
        return net.minecraft.util.Mth.clamp((height - 110) / 8, 14, 22);
    }

    private int top() {
        return Math.max(22, (height - (40 + 8 * step(height) + 24)) / 2 + 8);
    }

    private void toggle(int x, int y, String key, ForgeConfigSpec.BooleanValue value) {
        addRenderableWidget(Button.builder(text(key, text(value.get() ? "on" : "off")), b -> {
            value.set(!value.get());
            ModClientConfig.SPEC.save();
            init();
        }).bounds(x, y, 116, 20).build());
    }

    private void flip(int set) {
        int mask = ModClientConfig.COMBO_SETS.get() ^ (1 << set);
        if ((mask & (1 << MeleeCombo.REGULAR) - 1) == 0) return;   // at least one random style stays on
        ModClientConfig.COMBO_SETS.set(mask);
        ModClientConfig.SPEC.save();
        init();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int x = width / 2 - 180, y = top();
        graphics.drawCenteredString(font, title, width / 2, y - 18, 0xFFFFFF);
        graphics.drawString(font, text("regular"), x, y + 28, 0xFFD27F);
        graphics.drawString(font, text("special"), x + 122, y + 28, 0xFFD27F);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
