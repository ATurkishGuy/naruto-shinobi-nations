package org.narutoshinobinations.story;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.PlayerShinobiData;
import org.narutoshinobinations.mod.PlayerSkillData;
import org.narutoshinobinations.mod.SkillType;

/**
 * What the story gives back (the user, 25 Nov): skill and jutsu points for each chapter finished, and in chapter 5, when the
 * player has their whole memory and chooses to live, the strength of the old self: +1000 ninjutsu, +1000 medical, +300
 * taijutsu (what medical or taijutsu cannot hold any more goes to ninjutsu). Each is paid once per player, ever: the marks
 * live in the data Forge keeps across deaths, outside the story's own (so a story begun again pays nothing twice).
 */
public final class StoryRewards {
    private StoryRewards() {
    }

    /** Skill points and jutsu points for chapters 0-6. */
    static final int[] SKILL = {100, 150, 200, 250, 300, 400, 500};
    static final int[] JUTSU = {50, 75, 100, 125, 150, 200, 250};
    static final int NINJUTSU = 1000, MEDICAL = 1000, TAIJUTSU = 300;
    private static final String KEY = "NsnStoryRewards";
    private static final int MEMORY_BIT = 1 << 10;

    private static CompoundTag kept(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** Marks a reward paid; false if it was paid before. */
    private static boolean once(ServerPlayer player, int bit) {
        CompoundTag kept = kept(player);
        int paid = kept.getInt(KEY);
        if ((paid & bit) != 0) return false;
        kept.putInt(KEY, paid | bit);
        return true;
    }

    static void chapter(ServerPlayer player, int chapter) {
        if (chapter < 0 || chapter >= SKILL.length || !once(player, 1 << chapter)) return;
        PlayerSkillData.addAvailablePoints(player, SKILL[chapter]);
        PlayerShinobiData.addJutsuPoints(player, JUTSU[chapter]);
        player.sendSystemMessage(ModText.text("story.reward.chapter", chapter, SKILL[chapter], JUTSU[chapter]).withStyle(ChatFormatting.GOLD));
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.9F);
    }

    /** +1000 ninjutsu, +1000 medical, +300 taijutsu; what a full medical or taijutsu cannot take goes to ninjutsu. */
    static void memory(ServerPlayer player) {
        if (!once(player, MEMORY_BIT)) return;
        int medical = room(player, SkillType.MEDICAL_JUTSU, MEDICAL);
        int taijutsu = room(player, SkillType.TAIJUTSU, TAIJUTSU);
        int ninjutsu = NINJUTSU + (MEDICAL - medical) + (TAIJUTSU - taijutsu);
        PlayerSkillData.grantLevels(player, SkillType.MEDICAL_JUTSU, medical);
        PlayerSkillData.grantLevels(player, SkillType.TAIJUTSU, taijutsu);
        PlayerSkillData.grantLevels(player, SkillType.NINJUTSU, ninjutsu);
        player.sendSystemMessage(ModText.text("story.reward.memory", ninjutsu, medical, taijutsu).withStyle(ChatFormatting.GOLD));
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    /** How much of this gift the skill can still hold (0 at its limit). */
    static int room(ServerPlayer player, SkillType skill, int gift) {
        long left = (long) PlayerSkillData.maximum(player, skill) - PlayerSkillData.get(player, skill);
        return (int) Math.max(0L, Math.min(gift, left));
    }
}
