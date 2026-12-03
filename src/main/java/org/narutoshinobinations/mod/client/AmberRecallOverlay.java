package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AmberRecallOverlay {
    private AmberRecallOverlay() { }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ClientAmberRecallData.active() || minecraft.player == null || minecraft.options.hideGui) return;
        int x = minecraft.getWindow().getGuiScaledWidth() / 2;
        int y = minecraft.getWindow().getGuiScaledHeight() - 68;
        event.getGuiGraphics().drawCenteredString(minecraft.font,
                ModText.text("hud.amber_recall_active"), x, y, 0xFFBF48);
    }
}
