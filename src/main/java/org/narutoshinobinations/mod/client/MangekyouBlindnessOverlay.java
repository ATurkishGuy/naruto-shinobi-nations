package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

@Mod.EventBusSubscriber(
        modid = NarutoShinobiNationsMod.MOD_ID,
        value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public final class MangekyouBlindnessOverlay {
    private MangekyouBlindnessOverlay() {
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        float progress = ClientMangekyouBlindnessData.progress();
        if (minecraft.player == null || progress <= 0.002F) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        float darkness = Mth.clamp((float) Math.pow(progress, 1.35D), 0.0F, 0.96F);
        int alpha = Math.min(244, Math.round(255.0F * darkness));
        int color = alpha << 24;

        float holeWidth = width * Mth.lerp(progress, 0.70F, 0.055F);
        float holeHeight = height * Mth.lerp(progress, 0.58F, 0.045F);
        int centerX = width / 2;
        int centerY = height / 2;
        int bands = Math.min(96, Math.max(32, height / 3));

        for (int band = 0; band < bands; band++) {
            int y0 = band * height / bands;
            int y1 = (band + 1) * height / bands;
            float sampleY = (y0 + y1) * 0.5F;
            float normalizedY = (sampleY - centerY) / Math.max(1.0F, holeHeight);
            float ellipse = 1.0F - normalizedY * normalizedY;
            int halfGap = ellipse > 0.0F ? Math.round(holeWidth * (float) Math.sqrt(ellipse)) : 0;
            graphics.fill(0, y0, Math.max(0, centerX - halfGap), y1, color);
            graphics.fill(Math.min(width, centerX + halfGap), y0, width, y1, color);
        }
    }
}
