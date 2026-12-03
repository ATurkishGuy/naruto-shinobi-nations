package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.MeleeCombo;
import org.narutoshinobinations.mod.ModClientConfig;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** The hit streak counter at the right edge (MeleeCombo.Streak): the count pops in, the damage bonus under it, then it fades. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT)
public final class ComboHud {
    private static int count;
    private static long at = Long.MIN_VALUE / 2;
    private static java.lang.ref.WeakReference<Object> level = new java.lang.ref.WeakReference<>(null);   // the streak belongs to the world it was earned in

    private ComboHud() {}

    public static void streak(int value) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        count = value;
        at = minecraft.level.getGameTime();
        level = new java.lang.ref.WeakReference<>(minecraft.level);
    }

    @SubscribeEvent
    public static void render(RenderGuiOverlayEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type() || minecraft.level == null || minecraft.options.hideGui
                || count < 2 || level.get() != minecraft.level || !ModClientConfig.COMBO_FX.get()) return;
        float age = minecraft.level.getGameTime() - at + event.getPartialTick();
        if (age < 0 || age > MeleeCombo.STREAK_WINDOW + 20) return;
        float alpha = Mth.clamp(1 - (age - MeleeCombo.STREAK_WINDOW) / 20, 0, 1);
        float pop = 1 + 0.5F * Mth.clamp(1 - age / 4, 0, 1);
        int color = count >= 10 ? 0xFF5530 : count >= 5 ? 0xFFC233 : 0xFFFFFF;
        int argb = ((int) (alpha * 255) << 24) | color;
        if (alpha < 0.05F) return;
        var graphics = event.getGuiGraphics();
        int x = event.getWindow().getGuiScaledWidth() - 46, y = event.getWindow().getGuiScaledHeight() / 2 - 30;
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(2.6F * pop, 2.6F * pop, 1);
        graphics.drawCenteredString(minecraft.font, String.valueOf(count), 0, -4, argb);
        pose.popPose();
        graphics.drawCenteredString(minecraft.font, Component.translatable("hud.naruto_shinobi_nations.combo.hits"), x, y + 16, argb);
        int bonus = Math.round((MeleeCombo.rhythm(count) - 1) * 100);
        graphics.drawCenteredString(minecraft.font, Component.translatable("hud.naruto_shinobi_nations.combo.bonus", bonus), x, y + 27,
                ((int) (alpha * 200) << 24) | 0xC8E6FF);
    }
}
