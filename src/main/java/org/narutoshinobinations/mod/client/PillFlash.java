package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** A pill's colour washing in from the screen's edges for a second after it is taken (drawn, no particles). */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PillFlash {
    private static final int TICKS = 24;
    private static int color;
    private static long startedAt = -1000L;

    private PillFlash() {
    }

    public static void flash(int rgb) {
        color = rgb & 0xFFFFFF;
        startedAt = Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime();
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        float age = minecraft.level.getGameTime() - startedAt + event.getPartialTick();
        if (age < 0 || age > TICKS) return;
        float strength = age < 4 ? age / 4.0F : 1.0F - (age - 4) / (TICKS - 4);
        int alpha = (int) (110 * strength);
        if (alpha <= 0) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = minecraft.getWindow().getGuiScaledWidth(), h = minecraft.getWindow().getGuiScaledHeight(), band = Math.max(24, h / 5);
        int edge = alpha << 24 | color, clear = color;
        g.fillGradient(0, 0, w, band, edge, clear);              // top
        g.fillGradient(0, h - band, w, h, clear, edge);          // bottom
        // the sides: thin vertical strips fading inwards
        for (int i = 0; i < band; i += 2) {
            int a = (int) (alpha * (1.0F - (float) i / band));
            g.fill(i, 0, i + 2, h, a << 24 | color);
            g.fill(w - i - 2, 0, w - i, h, a << 24 | color);
        }
    }
}
