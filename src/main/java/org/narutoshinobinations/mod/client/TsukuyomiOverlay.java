package org.narutoshinobinations.mod.client;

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
public final class TsukuyomiOverlay {
    private TsukuyomiOverlay() {
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        if (!ClientTsukuyomiData.active()) {
            return;
        }

        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        event.getGuiGraphics().fill(0, 0, width, height, 0x38A00000);

        int bands = Math.max(20, height / 8);
        int centerY = height / 2;
        for (int i = 0; i < bands; i++) {
            float normalized = i / (float) Math.max(1, bands - 1);
            int bandHeight = Math.max(1, height / (bands * 2));
            int top = i * bandHeight;
            int bottom = height - top;
            int alpha = Math.max(0, Math.min(185, (int) (185.0F * (1.0F - normalized))));
            int color = alpha << 24;
            event.getGuiGraphics().fill(0, top, width, top + bandHeight, color);
            event.getGuiGraphics().fill(0, bottom - bandHeight, width, bottom, color);
        }

        int sideWidth = Math.max(10, width / 9);
        event.getGuiGraphics().fill(0, centerY - height / 3, sideWidth, centerY + height / 3, 0x70000000);
        event.getGuiGraphics().fill(width - sideWidth, centerY - height / 3, width, centerY + height / 3, 0x70000000);
    }
}
