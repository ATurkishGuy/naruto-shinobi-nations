package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.ClientboundBugDataPacket;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** The Aburame insect bar, bottom right, mirroring the Chakra bar on the left. Hidden without the clan. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AburameHudOverlay {
    private AburameHudOverlay() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        int capacity = ClientboundBugDataPacket.clientCapacity;
        if (minecraft.player == null || minecraft.options.hideGui || capacity <= 0) return;
        int bugs = Math.min(ClientboundBugDataPacket.clientBugs, capacity);
        int barWidth = 92;
        int x = minecraft.getWindow().getGuiScaledWidth() - 8 - barWidth;
        int y = minecraft.getWindow().getGuiScaledHeight() - 34;
        GuiGraphics graphics = event.getGuiGraphics();
        Component label = ModText.text("hud.insects", bugs, capacity);
        graphics.drawString(minecraft.font, label, x + barWidth - minecraft.font.width(label), y, 0xB8D86A, true);
        graphics.fill(x, y + 11, x + barWidth, y + 15, 0xFF2A3014);
        graphics.fill(x + barWidth - Math.round(barWidth * (bugs / (float)capacity)), y + 11, x + barWidth, y + 15, 0xFF8DB03A);
    }
}
