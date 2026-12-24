package org.narutoshinobinations.story.client;

import org.narutoshinobinations.mod.*;
import org.narutoshinobinations.mod.client.*;
import org.narutoshinobinations.story.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraftforge.registries.ForgeRegistries;
import org.lwjgl.glfw.GLFW;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;


/**
 * The story's dialogue (HIKAYE_UNUTULAN_SHINOBI.md, part 4): the speaker's face on the left of a box at the foot of
 * the screen, the text written out letter by letter with a soft brush tick. The Whisper speaks in violet over a red
 * seal and may break a page off half-written; a memory turns the edges of the screen red. A timed choice runs a bar
 * and a quickening heartbeat; when it runs out the Whisper chooses.
 */
public final class StoryScreen extends Screen {
    private static final int BOX_W = 400, BOX_H = 100, FACE = 56;
    private final StoryManager.ScenePacket scene;
    private final List<Component> pages = new ArrayList<>();
    private final boolean memory;
    /** An ending: black, the words slow and alone in the middle, the last page large. */
    private final boolean ending;
    private int page, ticks, timerTicks, beat;
    private float shown;
    private boolean choicesUp, answered;

    public StoryScreen(StoryManager.ScenePacket scene) {
        super(ModText.text("story.journal.title"));
        this.scene = scene;
        for (String line : scene.lines()) pages.add(text(line));
        if (pages.isEmpty()) pages.add(Component.literal("..."));
        memory = scene.mode().equals("memory");
        ending = scene.mode().equals("ending");
    }

    /** "key|arg|arg"; an argument starting with @ is itself a lang key. */
    static MutableComponent text(String entry) {
        String[] parts = entry.split("\\|");
        Object[] args = new Object[parts.length - 1];
        for (int i = 1; i < parts.length; i++) args[i - 1] = parts[i].startsWith("@") ? ModText.text(parts[i].substring(1)) : parts[i];
        return ModText.text(parts[0], args);
    }

    private String who() {
        return page < scene.whos().size() ? scene.whos().get(page) : "narrator";
    }

    private boolean cutNext() {
        return page + 1 < scene.cuts().size() && scene.cuts().get(page + 1);
    }

    private int left() { return (width - BOX_W) / 2; }
    private int top() { return height - BOX_H - 16; }

    @Override
    protected void init() {
        StoryMusic.cover(scene.music());
        if (choicesUp) showChoices();
        if (page == 0 && ticks == 0) startPage();
    }

    private void startPage() {
        shown = 0;
        voice();
        if (who().equals("whisper")) sound("story.whisper", 0.7F, 1.0F);
        else if (who().equals("akari_ghost")) sound("story.whisper", 0.9F, 1.25F);   // the same voice, a child's now, nearer
    }

    private net.minecraft.client.resources.sounds.SoundInstance voice;

    /** The speaker of this page says a few words in the scene's tone (StoryVoice); the last one stops. */
    private void voice() {
        var sounds = Minecraft.getInstance().getSoundManager();
        if (voice != null) sounds.stop(voice);
        voice = null;
        String speaker = org.narutoshinobinations.story.StoryVoice.speaker(who());
        if (speaker == null) return;
        ResourceLocation id = lineSound();   // the page read out whole (assets-source/voice/make_lines.py)
        if (sounds.getSoundEvent(id) == null) id = org.narutoshinobinations.story.StoryVoice.id(speaker,
                org.narutoshinobinations.story.StoryVoice.tone(scene.id(), scene.music()));
        if (sounds.getSoundEvent(id) == null) id = org.narutoshinobinations.story.StoryVoice.id(speaker, org.narutoshinobinations.story.StoryVoice.NORMAL);
        if (sounds.getSoundEvent(id) == null) return;   // no recordings for this one
        voice = new net.minecraft.client.resources.sounds.SimpleSoundInstance(id, net.minecraft.sounds.SoundSource.VOICE, 1.0F, 1.0F,
                net.minecraft.client.resources.sounds.SoundInstance.createUnseededRandom(), false, 0,
                net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        sounds.play(voice);
    }

    /** "story.ch0_hana.2|arg" -> line.ch0_hana_2, as make_lines.py names the files. */
    private ResourceLocation lineSound() {
        String key = page < scene.lines().size() ? scene.lines().get(page).split("\\|")[0] : "";
        if (key.startsWith("story.")) key = key.substring(6);
        key = key.toLowerCase(java.util.Locale.ROOT).replace('.', '_').replaceAll("[^a-z0-9_]", "_");
        return ResourceLocation.fromNamespaceAndPath(org.narutoshinobinations.story.StoryMod.MOD_ID, "line." + key);
    }

    private void showChoices() {
        choicesUp = true;
        clearWidgets();
        int count = Math.max(1, scene.choiceIds().size());
        int y = top() - 10 - count * 24 - (scene.timer() > 0 ? 8 : 0);
        if (scene.choiceIds().isEmpty()) {
            if (ending) addRenderableWidget(Button.builder(ModText.text("story.continue"), b -> finish("")).bounds(width / 2 - 60, height - 40, 120, 20).build());
            else addRenderableWidget(Button.builder(ModText.text("story.continue"), b -> finish("")).bounds(left() + BOX_W - 160, y, 160, 20).build());
            return;
        }
        for (int i = 0; i < scene.choiceIds().size(); i++) {
            String id = scene.choiceIds().get(i);
            boolean remember = i < scene.remember().size() && scene.remember().get(i);
            addRenderableWidget(Button.builder(text(scene.choiceTexts().get(i)), b -> choose(id, remember))
                    .bounds(left() + BOX_W - 240, y, 240, 20).build());
            y += 24;
        }
        timerTicks = scene.timer() * 20;
    }

    private void choose(String id, boolean remember) {
        if (remember) {
            Minecraft.getInstance().getToasts().addToast(SystemToast.multiline(Minecraft.getInstance(), SystemToast.SystemToastIds.PERIODIC_NOTIFICATION,
                    ModText.text("story.remember"), Component.empty()));
            sound("story.bell", 0.8F, 1.0F);
        }
        finish(id);
    }

    private void finish(String choice) {
        if (answered) return;
        answered = true;
        if (!scene.id().equals("journal")) StoryNetworking.CHANNEL.sendToServer(new StoryManager.AnswerPacket(scene.id(), choice));
        onClose();
    }

    private int length() {
        int full = pages.get(page).getString().length();
        return cutNext() ? (int) (full * 0.65F) : full;   // the Whisper breaks in
    }

    private void advance() {
        if (choicesUp) return;
        if (shown < length()) {
            shown = length();
        } else if (page + 1 < pages.size()) {
            page++;
            startPage();
        } else {
            showChoices();
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) return true;
        advance();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
            advance();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void tick() {
        ticks++;
        if (!choicesUp && shown < length()) {
            int before = (int) shown;
            shown = Math.min(length(), shown + (ending ? 0.7F : 1.8F));
            if (!ending && (int) shown / 3 != before / 3) sound("story.tick", 0.25F, 0.9F + (ticks % 5) * 0.05F);
            if (shown >= length() && cutNext()) {   // cut off: straight to the Whisper
                page++;
                startPage();
            }
        }
        if (choicesUp && timerTicks > 0 && !scene.choiceIds().isEmpty()) {
            timerTicks--;
            int gap = Mth.clamp(timerTicks / 12, 6, 20);   // the heart quickens as time runs out
            if (++beat >= gap) {
                beat = 0;
                sound("story.heartbeat", 0.8F, 1.0F);
            }
            if (timerTicks == 0) finish(scene.defaultChoice().isEmpty() ? scene.choiceIds().get(0) : scene.defaultChoice());
        }
    }

    private void sound(String name, float volume, float pitch) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath(StoryMod.MOD_ID, name));
        if (sound != null) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (ending) {
            renderEnding(g, partialTick);
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }
        g.fillGradient(0, height / 3, width, height, 0x00000000, 0xB0000000);
        if (memory) {   // a memory: red creeping in from the edges
            int a = 0x60 + (int) (Math.sin(ticks * 0.08) * 0x18);
            int red = (a << 24) | 0x8A0E0E;
            g.fillGradient(0, 0, width, 40, red, 0x00000000);
            g.fillGradient(0, height - 40, width, height, 0x00000000, red);
            for (int i = 0; i < 40; i += 4) {
                int alpha = (int) (a * (1 - i / 40.0F));
                g.fill(i, 0, i + 4, height, (alpha << 24) | 0x8A0E0E);
                g.fill(width - i - 4, 0, width - i, height, (alpha << 24) | 0x8A0E0E);
            }
        }
        String who = who();
        boolean ghost = who.equals("akari_ghost");
        boolean whisper = who.equals("whisper") || ghost, narrator = who.equals("narrator");
        int accent = accent(who);
        int x = left(), y = top();
        int back = whisper ? 0xF01A0F24 : memory ? 0xF0E6D2B0 : 0xF0EFE2C4;
        int ink = whisper ? 0xFFD9B3FF : memory ? 0xFF5A1A12 : 0xFF2B1D10;
        g.fill(x - 3, y - 3, x + BOX_W + 3, y + BOX_H + 3, 0xFF140C08);
        g.fill(x - 2, y - 2, x + BOX_W + 2, y + BOX_H + 2, accent);
        g.fill(x, y, x + BOX_W, y + BOX_H, back);
        int textX = x + 12;
        if (!narrator) {   // the face
            int fx = x + 10, fy = y + 10;
            g.fill(fx - 2, fy - 2, fx + FACE + 2, fy + FACE + 2, accent);
            g.fill(fx, fy, fx + FACE, fy + FACE, 0xFF000000);
            if (ghost) face(g, "akari", fx, fy);
            else if (whisper) seal(g, fx, fy);
            else face(g, who, fx, fy);
            textX = fx + FACE + 12;
            Component name = who.equals("you") ? nameArg() : ModText.text("story.who." + who);
            int plateW = font.width(name) + 16;
            g.fill(x + 8, y - 15, x + 8 + plateW, y + 1, 0xFF140C08);
            g.fill(x + 9, y - 14, x + 7 + plateW, y, accent);
            g.drawString(font, name, x + 16, y - 10, whisper ? 0xFFF4E6FF : 0xFF140C08, false);
        }
        String full = pages.get(page).getString();
        String part = full.substring(0, Mth.clamp((int) shown, 0, full.length()));
        MutableComponent body = Component.literal(part);
        if (whisper || narrator) body = body.withStyle(net.minecraft.ChatFormatting.ITALIC);
        List<FormattedCharSequence> lines = font.split(body, x + BOX_W - 12 - textX);
        int ly = y + 12;
        for (int i = 0; i < Math.min(lines.size(), 7); i++) {
            g.drawString(font, lines.get(i), textX, ly, narrator && !memory ? 0xFF4A3A2A : ink, false);
            ly += 11;
        }
        if (!choicesUp && shown >= full.length() && (ticks / 8) % 2 == 0) {
            g.drawString(font, "▼", x + BOX_W - 16, y + BOX_H - 13, whisper ? 0xFFB070E0 : 0xFF6B4A24, false);
        }
        if (choicesUp && scene.timer() > 0 && !scene.choiceIds().isEmpty()) {   // the timer bar over the answers
            int bw = 240, bx = x + BOX_W - bw, by = top() - 12;
            float left = timerTicks / (scene.timer() * 20.0F);
            g.fill(bx, by, bx + bw, by + 4, 0xFF2A0A0A);
            g.fill(bx, by, bx + (int) (bw * left), by + 4, left < 0.3F ? 0xFFFF3030 : 0xFFC02020);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    /** The screen goes black over two seconds; each page alone in the middle; the last one (the end) twice as large. */
    private void renderEnding(GuiGraphics g, float partialTick) {
        int alpha = Mth.clamp((int) ((ticks + partialTick) * 6.4F), 0, 255);
        g.fill(0, 0, width, height, alpha << 24);
        if (alpha < 255) return;
        String full = pages.get(page).getString();
        String part = full.substring(0, Mth.clamp((int) shown, 0, full.length()));
        boolean last = page == pages.size() - 1;
        if (last) {
            g.pose().pushPose();
            g.pose().translate(width / 2.0F, height / 2.0F - 8, 0);
            g.pose().scale(2.0F, 2.0F, 1.0F);
            g.drawString(font, part, -font.width(full) / 2, -4, 0xFFD8D0C0, false);
            g.pose().popPose();
        } else {
            List<FormattedCharSequence> lines = font.split(Component.literal(part).withStyle(net.minecraft.ChatFormatting.ITALIC), Math.min(320, width - 40));
            int y = height / 2 - lines.size() * 6;
            for (FormattedCharSequence line : lines) {
                g.drawString(font, line, (width - font.width(line)) / 2, y, 0xFFB8B0A0, false);
                y += 12;
            }
        }
        if (!choicesUp && shown >= full.length() && (ticks / 10) % 2 == 0) g.drawString(font, "▼", width / 2 - 3, height - 30, 0xFF6A6458, false);
    }

    private Component nameArg() {
        String line = page < scene.lines().size() ? scene.lines().get(page) : "";
        String[] parts = line.split("\\|");
        if (parts.length < 2) return Component.empty();
        return parts[1].startsWith("@") ? ModText.text(parts[1].substring(1)) : Component.literal(parts[1]);
    }

    /** The red seal for the Whisper: rings that breathe. */
    private void seal(GuiGraphics g, int fx, int fy) {
        int c = FACE / 2;
        float pulse = 0.5F + 0.5F * (float) Math.sin(ticks * 0.15);
        for (int r = c - 4; r > 4; r -= 6) {
            int alpha = 0x90 + (int) (pulse * 0x60);
            int color = (alpha << 24) | (r % 12 == 0 ? 0xD01818 : 0x7A0A2A);
            g.fill(fx + c - r, fy + c - r, fx + c + r, fy + c - r + 2, color);
            g.fill(fx + c - r, fy + c + r - 2, fx + c + r, fy + c + r, color);
            g.fill(fx + c - r, fy + c - r, fx + c - r + 2, fy + c + r, color);
            g.fill(fx + c + r - 2, fy + c - r, fx + c + r, fy + c + r, color);
        }
        g.fill(fx + c - 3, fy + c - 3, fx + c + 3, fy + c + 3, 0xFFFF4040);
    }

    /** A face cut from the speaker's skin (64x32 shinobi skins, the player's own 64x64): the head's front and its hat. */
    private void face(GuiGraphics g, String who, int fx, int fy) {
        ResourceLocation skin;
        int texH = 32;
        if (who.equals("you") && Minecraft.getInstance().player != null) {
            skin = Minecraft.getInstance().player.getSkinTextureLocation();
            texH = 64;
        } else {
            skin = ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "textures/entity/naruto_npc/" + skinOf(who));
        }
        int scale = FACE / 8;
        g.pose().pushPose();
        g.pose().translate(fx, fy, 0);
        g.pose().scale(scale, scale, 1);
        g.blit(skin, 0, 0, 8, 8, 8, 8, 64, texH);
        g.blit(skin, 0, 0, 40, 8, 8, 8, 64, texH);
        g.pose().popPose();
    }

    private static String skinOf(String who) {
        return switch (who) {
            case "hana" -> "shinobi_worker.png";
            case "raijin" -> "rogue_ninja_1.png";
            case "kage_leaf" -> "tsunade.png";
            case "kage_sand" -> "gaara.png";
            case "kage_mist" -> "mei.png";
            case "kage_cloud" -> "raikage.png";
            case "kage_stone" -> "onoki.png";
            case "oldkage" -> "hiruzen.png";
            case "wit_sand" -> "matsuri.png";
            case "wit_mist" -> "fuguki_suikazan.png";
            case "wit_cloud" -> "dodai.png";
            case "wit_stone" -> "roshi.png";
            case "mio" -> "karui.png";
            case "sayo" -> "miori_kamizuru.png";
            case "akari" -> "haruka_uzumori.png";
            case "toru" -> "renjiro_kagemori.png";
            case "child", "pupil", "wit_leaf" -> "leaf_genin.png";
            case "fujin", "robber", "bandit", "pirate", "raider", "saboteur", "shadow", "shadow2", "looter" -> "rogue_ninja_2.png";
            case "guard", "hothead" -> "cloud_jonin.png";
            case "nanami" -> "moegi_kazamatsuri.png";
            case "emi" -> "meiha_suzukaze.png";
            case "kenji" -> "genzan_iwagane.png";
            case "shiro" -> "daigo_arashiba.png";
            case "iwao" -> "ebizo.png";
            case "yui" -> "hotaru.png";
            case "tatsuo" -> "sazanami_hozuki.png";
            case "renzo" -> "hozan_fuma.png";
            case "cook_leaf" -> "chiriku.png";
            case "cook_cloud" -> "urakaku.png";
            case "deserter" -> "tetsuma_sarutobi.png";
            case "kiyo" -> "ayame_kaguya.png";
            case "tomoe" -> "natsuhi.png";
            case "rec_shizune" -> "leaf_jonin.png";
            default -> who.startsWith("guard_") ? who.substring(6) + "_jonin.png" : who.startsWith("rec_") ? who.substring(4) + ".png" : who.startsWith("ut@") ? who.split("@")[1] + ".png" : "anbu.png";
        };
    }

    private static int accent(String who) {
        return switch (who) {
            case "whisper", "akari_ghost" -> 0xFF8E44C9;
            case "hana" -> 0xFF4CAF7A;
            case "raijin" -> 0xFFB03A2E;
            case "you" -> 0xFFC9A04C;
            case "akari", "sayo" -> 0xFFE08AA0;
            case "toru" -> 0xFF7A8FB0;
            case "watcher", "shadow", "shadow2" -> 0xFF3A3A4A;
            case "guard_leaf", "kage_leaf" -> 0xFF5DBB4A;
            case "guard_sand", "kage_sand" -> 0xFFD9A955;
            case "guard_mist", "kage_mist" -> 0xFF4FB3B0;
            case "guard_cloud", "kage_cloud" -> 0xFFE8D24A;
            case "guard_stone", "kage_stone" -> 0xFFA0785A;
            default -> 0xFF6B5A44;
        };
    }

    @Override
    public void onClose() {
        StoryMusic.cover("");
        super.onClose();
    }

    /** Also when the next scene's screen replaces this one (setScreen calls removed, not onClose): two voices never overlap. */
    @Override
    public void removed() {
        if (voice != null) Minecraft.getInstance().getSoundManager().stop(voice);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
