package org.narutoshinobinations.story.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.story.StoryMod;

/** U opens the story panel (L is vanilla's advancements), I the quest journal (K stays Susanoo's); both can be rebound in Controls. */
public final class StoryKeys {
    public static final KeyMapping PANEL = new KeyMapping("key.naruto_shinobi_nations_story.panel", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_U, "key.categories.naruto_shinobi_nations_story");
    public static final KeyMapping JOURNAL = new KeyMapping("key.naruto_shinobi_nations_story.journal", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_I, "key.categories.naruto_shinobi_nations_story");
    public static final KeyMapping WAY = new KeyMapping("key.naruto_shinobi_nations_story.way", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F7, "key.categories.naruto_shinobi_nations_story");

    private StoryKeys() {
    }

    @Mod.EventBusSubscriber(modid = StoryMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Register {
        private Register() {
        }

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(PANEL);
            event.register(JOURNAL);
            event.register(WAY);
        }
    }

    @Mod.EventBusSubscriber(modid = StoryMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Press {
        private Press() {
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            while (PANEL.consumeClick()) {
                if (Minecraft.getInstance().screen == null && Minecraft.getInstance().player != null) StoryPanelScreen.send("open");
            }
            while (JOURNAL.consumeClick()) {
                if (Minecraft.getInstance().screen == null && Minecraft.getInstance().player != null) StoryJournalScreen.request();
            }
            Minecraft mc = Minecraft.getInstance();
            while (WAY.consumeClick()) {
                if (mc.screen == null && mc.player != null) {
                    StoryWay.enabled = !StoryWay.enabled;
                    mc.player.displayClientMessage(ModText.text(StoryWay.enabled ? "story.way.on" : "story.way.off"), true);
                }
            }
        }
    }
}
