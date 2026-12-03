package org.narutoshinobinations.story.client;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.story.StoryMod;

/**
 * How Yankı looks and sounds: a sepia veil over the whole screen like an old photograph, darker by night, with rain
 * when the memory is a rainy one. A screen layer and plain sounds only (no particles).
 */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID, value = Dist.CLIENT)
public final class StoryMood {
    /** "" none, else words joined: "sepia", "night", "rain", "red" (the memory montage), "black" (the edges close in), "shake". */
    public static volatile String mood = "";

    private StoryMood() {
    }

    @SubscribeEvent
    public static void overlay(RenderGuiOverlayEvent.Pre event) {
        if (mood.isEmpty() || !event.getOverlay().id().getPath().equals("vignette")) return;
        var g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        if (mood.contains("sepia")) g.fill(0, 0, w, h, 0x5AA27A48);
        if (mood.contains("night")) g.fill(0, 0, w, h, 0x7A080A18);
        if (mood.contains("rain")) g.fill(0, 0, w, h, 0x2A1A2430);
        if (mood.contains("black")) {   // the world narrows: black closing in from every edge
            for (int i = 0; i < 20; i++) {
                int a = (0xC0 - i * 9) << 24;
                g.fill(0, i * 4, w, i * 4 + 4, a);
                g.fill(0, h - i * 4 - 4, w, h - i * 4, a);
                g.fill(i * 4, 0, i * 4 + 4, h, a);
                g.fill(w - i * 4 - 4, 0, w - i * 4, h, a);
            }
        }
        if (mood.contains("red")) {   // the red edges of a memory, kept on while the montage runs
            for (int i = 0; i < 12; i++) {
                int a = (0x40 - i * 5) << 24 | 0x7A0A0A;
                g.fill(0, i * 3, w, i * 3 + 3, a);
                g.fill(0, h - i * 3 - 3, w, h - i * 3, a);
                g.fill(i * 3, 0, i * 3 + 3, h, a);
                g.fill(w - i * 3 - 3, 0, w - i * 3, h, a);
            }
        }
    }

    /** "shake": the view trembles, as hands do; small, never enough to make anyone sick. */
    @SubscribeEvent
    public static void shake(net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles event) {
        if (!mood.contains("shake")) return;
        double t = (Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.tickCount) + event.getPartialTick();
        event.setRoll(event.getRoll() + (float) (Math.sin(t * 0.9D) * 0.8D + Math.sin(t * 2.3D) * 0.35D));
        event.setPitch(event.getPitch() + (float) (Math.sin(t * 1.7D) * 0.3D));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.player == null || mc.level == null) {
            if (mc.level == null) mood = "";
            return;
        }
        if (mood.contains("black") && mc.player.tickCount % 24 == 0) {   // the heart, loud in the dark
            var beat = net.minecraftforge.registries.ForgeRegistries.SOUND_EVENTS.getValue(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(StoryMod.MOD_ID, "story.heartbeat"));
            if (beat != null) mc.level.playLocalSound(mc.player.getX(), mc.player.getY() + 1, mc.player.getZ(), beat, SoundSource.PLAYERS, 0.6F, 0.9F, false);
        }
        if (mood.contains("rain") && mc.player.tickCount % 30 == 0) {
            mc.level.playLocalSound(mc.player.getX(), mc.player.getY() + 1, mc.player.getZ(), SoundEvents.WEATHER_RAIN, SoundSource.WEATHER,
                    0.35F, 0.9F + mc.level.random.nextFloat() * 0.2F, false);
        }
    }
}
