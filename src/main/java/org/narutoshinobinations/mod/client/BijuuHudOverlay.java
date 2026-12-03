package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.BijuuBombEntity;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT)
public final class BijuuHudOverlay {
    private BijuuHudOverlay() {}
    @SubscribeEvent public static void render(RenderGuiOverlayEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui) return;
        ClientBijuuData.State state = ClientBijuuData.get(minecraft.player.getId());
        if (state == null || state.activeStage() <= 0) return;
        int displayStage = state.type() == org.narutoshinobinations.mod.BijuuType.JUUBI
                ? state.activeStage() == 5 ? 1 : state.activeStage() == 4 ? 2 : state.activeStage()
                : state.activeStage();
        Component text = Component.translatable("hud.naruto_shinobi_nations.bijuu_stage",
                    Component.translatable("bijuu.naruto_shinobi_nations." + state.type().key()), displayStage);
        event.getGuiGraphics().drawCenteredString(minecraft.font, text,
                event.getWindow().getGuiScaledWidth() / 2, event.getWindow().getGuiScaledHeight() - 72, 0xFFAA33);
        if (state.activeStage() >= 4 && minecraft.level != null) {
            for (BijuuBombEntity bomb : minecraft.level.getEntitiesOfClass(BijuuBombEntity.class,
                    minecraft.player.getBoundingBox().inflate(120.0D))) {
                if (!bomb.isCharging() || bomb.formStage() != state.activeStage()
                        || !bomb.isChargeOwner(minecraft.player.getUUID())) continue;
                int center = event.getWindow().getGuiScaledWidth() / 2;
                int y = event.getWindow().getGuiScaledHeight() - 94;
                int percent = Math.min(100, Math.max(0, Math.round(bomb.chargeProgress() * 100.0F)));
                event.getGuiGraphics().fill(center - 52, y, center + 52, y + 8, 0xB0000000);
                event.getGuiGraphics().fill(center - 50, y + 2, center - 50 + percent, y + 6, 0xFF8D52D9);
                event.getGuiGraphics().drawCenteredString(minecraft.font,
                        Component.translatable("hud.naruto_shinobi_nations.bijuu_bomb_charge", percent),
                        center, y - 11, 0xFFFFFFFF);
                break;
            }
        }
    }
}
