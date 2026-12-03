package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.TrueSeveralThousandHandsEntity;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TrueHandsModeOverlay {
    private TrueHandsModeOverlay() { }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui
                || !(minecraft.player.getVehicle() instanceof TrueSeveralThousandHandsEntity hands)) {
            return;
        }
        int x = minecraft.getWindow().getGuiScaledWidth() / 2;
        int y = minecraft.getWindow().getGuiScaledHeight() - 68;
        event.getGuiGraphics().drawCenteredString(
                minecraft.font,
                ModText.text(hands.isDirectAimMode()
                        ? "hud.true_hands.mode.direct"
                        : "hud.true_hands.mode.tracking"),
                x,
                y,
                hands.isDirectAimMode() ? 0x72E6A1 : 0xFFD36B
        );
    }
}
