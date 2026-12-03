package org.narutoshinobinations.story.client;

import org.narutoshinobinations.mod.*;
import org.narutoshinobinations.mod.client.*;
import org.narutoshinobinations.story.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * The story's music (HIKAYE_UNUTULAN_SHINOBI.md, part 6): an ambient track the server picks for the chapter, which a
 * scene may cover with its own while it is read. Tracks loop and fade; Minecraft's own music keeps quiet meanwhile.
 */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID, value = Dist.CLIENT)
public final class StoryMusic {
    private static String ambient = "", cover = "", playing = "";
    private static Loop loop;

    private StoryMusic() {
    }

    public static void ambient(String track) {
        ambient = track == null ? "" : track;
        update();
    }

    /** A scene's own music while its screen is open ("" gives the ambient back). */
    public static void cover(String track) {
        cover = track == null ? "" : track;
        update();
    }

    private static void update() {
        String want = cover.isEmpty() ? ambient : cover;
        if (want.equals(playing)) return;
        if (loop != null) loop.fadeOut();
        loop = null;
        playing = want;
        if (want.isEmpty()) return;
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath(StoryMod.MOD_ID, "story." + want));
        if (sound == null) return;
        loop = new Loop(sound);
        Minecraft.getInstance().getSoundManager().play(loop);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            StorySealLayer.clear();
            if (!playing.isEmpty()) {
                ambient = cover = "";
                update();
            }
            return;
        }
        if (loop != null) mc.getMusicManager().stopPlaying();   // the story's music, not Minecraft's
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private float target = 0.8F;
        private boolean out;

        Loop(SoundEvent sound) {
            super(sound, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0.01F;
        }

        void fadeOut() {
            out = true;
        }

        @Override
        public void tick() {
            if (out) {
                volume -= 0.03F;
                if (volume <= 0.0F) stop();
            } else if (volume < target) {
                volume = Math.min(target, volume + 0.02F);
            }
        }
    }
}
