package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.JutsuType;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.PlayerJutsuData;
import org.narutoshinobinations.mod.ShinobiAddonRegistry;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DojutsuInsightOverlay {
    private DojutsuInsightOverlay() {
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui
                || ClientDojutsuInsightData.targetName().isBlank()) return;

        String key = ClientDojutsuInsightData.jutsuKey();
        JutsuType type = JutsuType.fromKey(key);
        Component jutsu = type != null
                ? type.displayComponent()
                : PlayerJutsuData.GATE_RAISE_ACTION.equals(key)
                ? Component.translatable("item.naruto_shinobi_nations.eight_gates_increase")
                : PlayerJutsuData.GATE_LOWER_ACTION.equals(key)
                ? Component.translatable("item.naruto_shinobi_nations.eight_gates_decrease")
                : PlayerJutsuData.isBijuuStageAction(key)
                ? PlayerJutsuData.bijuuStageDisplayName(key)
                : ShinobiAddonRegistry.isSlotAction(key)
                ? ShinobiAddonRegistry.slotDisplayName(key)
                : Component.literal("-");
        Component text = Component.literal(ClientDojutsuInsightData.targetName() + " | ")
                .append(Component.literal((ClientDojutsuInsightData.selectedSlot() + 1) + ". "))
                .append(jutsu);
        int x = minecraft.getWindow().getGuiScaledWidth() / 2;
        int y = minecraft.getWindow().getGuiScaledHeight() - 68;
        event.getGuiGraphics().drawCenteredString(minecraft.font, text, x, y, 0xFF5555);
    }

}
