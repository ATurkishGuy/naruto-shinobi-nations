package org.narutoshinobinations.story;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.NarutoNpcEntity;

/**
 * Characters speak a few Japanese words in the tone of the moment (user, 3 Dec 2026: "the words don't matter, the
 * feeling does; at least 20 different lines each"). A voice is the sound event "voice.<speaker>.<emotion>", whose
 * variants sounds.json lists (assets-source/voice/make_voices.py writes both the files and the entries); Minecraft
 * picks one of them at random each time. A speaker or emotion with no files stays silent.
 */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID)
public final class StoryVoice {
    public static final String NORMAL = "normal", HAPPY = "happy", SHY = "shy", ANGRY = "angry", SAD = "sad", BATTLE = "battle", HURT = "hurt";
    private static final String AT = "NsnVoiceAt";
    private static final Map<String, Boolean> HAS = new ConcurrentHashMap<>();

    private StoryVoice() {
    }

    public static ResourceLocation id(String speaker, String emotion) {
        return ResourceLocation.fromNamespaceAndPath(StoryMod.MOD_ID, "voice." + speaker + "." + emotion);
    }

    /** Are there recordings for it (the add-on's own files, the same on server and client). */
    public static boolean has(String speaker, String emotion) {
        return HAS.computeIfAbsent(speaker + "." + emotion, k -> StoryVoice.class.getResource(
                "/assets/" + StoryMod.MOD_ID + "/sounds/voice/" + speaker + "/" + emotion + "_1.ogg") != null);
    }

    /** The speaker says something in this tone, heard by those near. */
    public static void say(Entity at, String speaker, String emotion) {
        if (at == null || at.level().isClientSide || !has(speaker, emotion)) return;
        at.level().playSeededSound(null, at.getX(), at.getEyeY(), at.getZ(), Holder.direct(SoundEvent.createVariableRangeEvent(id(speaker, emotion))),
                SoundSource.NEUTRAL, 1.0F, 1.0F, at.level().getRandom().nextLong());
    }

    /** Not more than once in so many ticks per character (a fight would chatter otherwise). */
    private static boolean rested(LivingEntity npc, long ticks) {
        long now = npc.level().getGameTime();
        if (now - npc.getPersistentData().getLong(AT) < ticks) return false;
        npc.getPersistentData().putLong(AT, now);
        return true;
    }

    private static String heroine(Entity entity) {
        if (!(entity instanceof NarutoNpcEntity npc) || npc.level().isClientSide || npc.isShadowClone()) return null;
        StoryRomance.Heroine h = StoryRomance.of(npc.getVariant());
        return h == null ? null : h.id();
    }

    @SubscribeEvent
    public static void target(LivingChangeTargetEvent event) {
        String id = heroine(event.getEntity());
        if (id != null && event.getNewTarget() != null && event.getNewTarget() != event.getOriginalTarget() && rested(event.getEntity(), 200)) {
            say(event.getEntity(), id, BATTLE);
        }
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        String id = heroine(event.getEntity());
        if (id != null && event.getAmount() > 0 && rested(event.getEntity(), 50)) say(event.getEntity(), id, HURT);
    }

    @SubscribeEvent
    public static void died(LivingDeathEvent event) {
        String id = heroine(event.getEntity());
        if (id != null) say(event.getEntity(), id, SAD);
    }

    /** The tone of a romance chat line (StoryRomance.say keys). */
    static String tone(String key) {
        if (key.startsWith("gift_love") || key.startsWith("gift_bouquet") || key.startsWith("gift_like")) return HAPPY;
        if (key.startsWith("gift_dislike") || key.endsWith("_cold")) return ANGRY;
        if (key.equals("hurt")) return HURT;
        return NORMAL;
    }

    /** The tone of a scene's lines, read from its id and its music (scenes carry no emotion of their own). */
    public static String tone(String sceneId, String music) {
        String s = sceneId == null ? "" : sceneId;
        if (s.contains("jealous_forgive") || s.contains("repair_done")) return HAPPY;   // the faithfulness scenes (StoryRomance)
        if (s.contains("jealous_leave") || s.contains("jealous_end") || s.endsWith("_breakup")) return SAD;
        if (s.contains("jealous") || s.endsWith("_rival") || s.contains("open_refuse")) return ANGRY;
        if (s.contains("_cold") || s.contains("reject") || s.contains("confront") || s.contains("betray")) return ANGRY;
        if (s.contains("grief") || s.contains("_dark_stay") || s.contains("death") || s.contains("farewell") || "grief".equals(music)) return SAD;
        if (s.contains("_talk1") || s.contains("date") || s.contains("propos")) return SHY;
        if (s.contains("_done") || s.contains("married") || s.contains("_talk2") || s.contains("gift") || "home".equals(music)) return HAPPY;
        if ("war".equals(music) || "tension".equals(music)) return BATTLE;
        return NORMAL;
    }

    /** "rec_sakura" -> "sakura"; the narrator and the player have no voice. */
    public static String speaker(String who) {
        if (who == null || who.equals("narrator") || who.equals("you") || who.contains("@")) return null;
        return who.startsWith("rec_") ? who.substring(4) : who;
    }
}
