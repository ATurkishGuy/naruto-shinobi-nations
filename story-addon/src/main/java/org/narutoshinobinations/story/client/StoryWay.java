package org.narutoshinobinations.story.client;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.story.StoryMod;

/**
 * The picked quest's way (user, 3 Dec: "when a quest is picked, show a small thing: the way, the place"): over the hotbar,
 * above the seal's word, an arrow that turns toward the goal as the player turns, the goal's name and its distance. The server
 * sends where the goal is (StoryManager.heat, every two seconds); the arrow and the distance follow the player live.
 */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID, value = Dist.CLIENT)
public final class StoryWay {
    private static volatile String label = "";
    private static volatile int x, z;

    private StoryWay() {
    }

    public static void set(String label, int x, int z) {
        StoryWay.label = label;
        StoryWay.x = x;
        StoryWay.z = z;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        label = "";
    }

    @SubscribeEvent
    public static void overlay(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (label.isEmpty() || mc.player == null || mc.options.hideGui || mc.screen != null
                || !event.getOverlay().id().getPath().equals("hotbar")) return;
        var g = event.getGuiGraphics();
        double dx = x + 0.5D - mc.player.getX(), dz = z + 0.5D - mc.player.getZ();
        int distance = (int) Math.sqrt(dx * dx + dz * dz);
        // Minecraft's yaw: 0 looks south (+z), 90 west; the goal's yaw the same way, then relative to where the player looks
        float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot());
        int color = distance < 8 ? 0xFF7CFC7C : distance < 80 ? 0xFFFF5050 : distance < 250 ? 0xFFFFB030 : distance < 600 ? 0xFFFFE060 : 0xFF70D8FF;
        Component name = ModText.text(label);
        Component far = distance < 8 ? ModText.text("story.way.here") : ModText.text("story.way.dist", distance);
        int textW = Math.max(mc.font.width(name), mc.font.width(far));
        int w = 26 + textW + 8, left = g.guiWidth() / 2 - w / 2, top = g.guiHeight() - 98;   // just over the seal's word: the top belongs to block-info mods
        g.fill(left, top, left + w, top + 24, 0x90101018);
        g.fill(left, top + 23, left + w, top + 24, color);
        g.pose().pushPose();   // the arrow: a head of widening rows and a shaft, turned toward the goal
        g.pose().translate(left + 13, top + 12, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        for (int i = 0; i < 6; i++) g.fill(-i, -8 + i, i + 1, -7 + i, color);
        g.fill(-1, -2, 2, 8, color);
        g.pose().popPose();
        g.drawString(mc.font, name, left + 26, top + 3, 0xFFFFFFFF);
        g.drawString(mc.font, far, left + 26, top + 13, color);
    }
}
