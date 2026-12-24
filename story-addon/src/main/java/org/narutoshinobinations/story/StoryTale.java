package org.narutoshinobinations.story;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.ShinobiDimensions;

/**
 * Tales (22 Dec 2026): side quests with a choice that costs something, written in assets-source/story/story_tales.py.
 * A tale is first a rumour in the journal (pick it and the marker leads there), begins with a talk, and then runs on the
 * story's own quest engine beside the main story: every goal, objective and wave of a scene "tale_<id>_..." is kept in
 * the tale's own slot ({@link StoryQuest#slot}), so nothing here touches the main goal.
 */
final class StoryTale {
    /** after: known once this chapter is behind the player; who/variant: the one who waits at the place with the first words. */
    record Tale(String id, int after, String cond, String place, String who, String variant) {
    }

    static final List<Tale> ALL = List.of(
            new Tale("soup", 1, "", "stall_leaf", "cook_leaf", "CHIRIKU"),
            new Tale("deserter", 2, "seen:ch3_emi", "camp_child", "nanami", "MOEGI_KAZAMATSURI"),
            new Tale("mothers", 4, "nored", "field_grave", "kiyo", "AYAME_KAGUYA"),
            new Tale("clerk", 4, "nored&flag:voice_refused&flag:wit_done_cloud", "cloud_wit", "wit_cloud", "DODAI"));
    static final int NONE = 0, RUMOUR = 1, OPEN = 2, DONE = 3, FAILED = 4;
    static final int RYO = 180;
    private static final String ROOT = "Tales", Q = "Q", LOG = "Log";

    private StoryTale() {
    }

    static Tale get(String id) {
        for (Tale t : ALL) if (t.id.equals(id)) return t;
        return null;
    }

    static CompoundTag tag(ServerPlayer player, String id) {
        CompoundTag data = StoryManager.data(player);
        if (!data.contains(ROOT)) data.put(ROOT, new CompoundTag());
        CompoundTag root = data.getCompound(ROOT);
        if (!root.contains(id)) root.put(id, new CompoundTag());
        return root.getCompound(id);
    }

    static int state(ServerPlayer player, String id) {
        return tag(player, id).getInt(Q);
    }

    /** The tale a scene belongs to ("tale_soup_intro" -> "soup"), or "". */
    static String of(String scene) {
        String[] p = scene.split("_");
        return p.length > 2 && p[0].equals("tale") && get(p[1]) != null ? p[1] : "";
    }

    private static boolean known(ServerPlayer player, Tale t) {
        String stage = StoryManager.stage(player);
        return (StoryPanel.chapter(stage) > t.after || stage.equals("ch" + t.after + "_done")) && StoryManager.allowed(player, t.cond);
    }

    /** "tale:start", "tale:log|n" (a page of the journal), "tale:done", "tale:fail": of the tale whose scene is speaking. */
    static void run(ServerPlayer player, String arg) {
        Tale t = get(of(StoryQuest.acting));
        if (t == null) return;
        CompoundTag tag = tag(player, t.id);
        String[] a = arg.split("\\|");
        switch (a[0]) {
            case "start" -> {
                if (tag.getInt(Q) > RUMOUR) return;
                tag.putInt(Q, OPEN);
                StoryManager.data(player).putString(StoryManager.TRACK_ROM, "tale_" + t.id);   // the one just taken on is the one shown
                StoryManager.data(player).putBoolean(StoryPanel.NO_TRACK, false);
                note(player, "story.tale.started", t);
            }
            case "log" -> tag.putString(LOG, tag.getString(LOG).isEmpty() ? a[1] : tag.getString(LOG) + "," + a[1]);
            case "done", "fail" -> {
                if (tag.getInt(Q) > OPEN) return;
                tag.putInt(Q, a[0].equals("done") ? DONE : FAILED);
                tag.remove(StoryQuest.GOAL);
                if (StoryManager.data(player).getString(StoryManager.TRACK_ROM).equals("tale_" + t.id)) StoryManager.data(player).putString(StoryManager.TRACK_ROM, "");
                if (a[0].equals("done")) StorySide.ryo(player, RYO);
                note(player, a[0].equals("done") ? "story.tale.finished" : "story.tale.failed", t);
            }
            default -> {
            }
        }
    }

    private static void note(ServerPlayer player, String key, Tale t) {
        player.sendSystemMessage(ModText.text(key, ModText.text("story.tale." + t.id + ".title"), RYO).withStyle(ChatFormatting.GOLD));
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** Every second: a new rumour reaches the journal; at a rumour's place its first words are spoken once. */
    static void tick(ServerPlayer player) {
        if (!ShinobiDimensions.isShinobiWorld(player.level()) || !StoryManager.data(player).getString("Ended").isEmpty()) return;
        for (Tale t : ALL) {
            CompoundTag tag = tag(player, t.id);
            int q = tag.getInt(Q);
            if (q == NONE && player.tickCount % 200 == 110 && StoryManager.data(player).getString("Scene").isEmpty() && known(player, t)
                    && !StoryManager.duel(player)) {
                tag.putInt(Q, RUMOUR);
                note(player, "story.tale.rumour", t);
                return;   // one at a time
            }
            if (q != RUMOUR || !StoryManager.allowed(player, t.cond)) continue;
            BlockPos at = StoryPlaces.pos(player, t.place);
            if (at == null || player.blockPosition().distSqr(at) > 48 * 48) continue;
            String intro = "tale_" + t.id + "_intro";
            List<NarutoNpcEntity> there = StoryManager.tagged(player, t.who, 64);
            if (there.isEmpty()) StoryQuest.run(player, "npc", t.who + "|" + t.variant + "|" + t.place + "|who." + t.who + "|still|" + intro);
            else for (NarutoNpcEntity npc : there) if (npc.getPersistentData().getString(StoryQuest.TALK).isEmpty()) npc.getPersistentData().putString(StoryQuest.TALK, intro);
            if (!tag.getBoolean("Met") && player.blockPosition().distSqr(at) < 36 && StoryManager.data(player).getString("Scene").isEmpty()
                    && StorySide.calm(player)) {   // (a task of the story comes first; a right-click starts it all the same)
                tag.putBoolean("Met", true);
                StoryManager.play(player, intro);
                return;
            }
        }
    }

    /** Every open tale's own goal is watched like the main one. */
    static List<CompoundTag> slots(ServerPlayer player) {
        List<CompoundTag> out = new ArrayList<>();
        for (Tale t : ALL) if (state(player, t.id) == OPEN) out.add(tag(player, t.id));
        return out;
    }

    /** Journal rows: "tale_<id>|state|objective|log pages|x|z". */
    static List<String> rows(ServerPlayer player) {
        List<String> out = new ArrayList<>();
        for (Tale t : ALL) {
            CompoundTag tag = tag(player, t.id);
            int q = tag.getInt(Q);
            if (q == NONE || q == RUMOUR && !StoryManager.allowed(player, t.cond)) continue;
            BlockPos at = q == RUMOUR ? StoryPlaces.pos(player, t.place) : q == OPEN ? StoryQuest.target(player, tag) : null;
            out.add("tale_" + t.id + "|" + q + "|" + tag.getString("Objective") + "|" + tag.getString(LOG) + "|" + (at == null ? "" : at.getX() + "|" + at.getZ()));
        }
        return out;
    }
}
