package org.narutoshinobinations.story;

import org.narutoshinobinations.mod.*;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * The story's balance (HIKAYE_UNUTULAN_SHINOBI.md, part 5): a player's strength from their rank and their health, set
 * against what each chapter expects. Story enemies are scaled by the ratio, never below 0.7 or above 1.5, so the one
 * who ran ahead finds no easy prey and the one behind no wall.
 */
public final class StoryPower {
    /** What each chapter expects: 0 the waking (an academy student), then genin, chunin, jonin, ANBU. */
    private static final double[] EXPECTED = {1.0, 1.25, 1.5, 2.0, 2.5, 3.0};

    private StoryPower() {
    }

    public static double power(ServerPlayer player) {
        return 1.0D + 0.25D * PlayerNinjaProgressData.rank(player).ordinal() + Math.max(0.0D, player.getMaxHealth() - 20.0D) / 40.0D;
    }

    public static double scale(ServerPlayer player, int chapter) {
        return Mth.clamp(power(player) / EXPECTED[Mth.clamp(chapter, 0, EXPECTED.length - 1)], 0.7D, 1.5D);
    }

    static final String HP = "NsnStoryHp", ARMOR = "NsnStoryArmor";

    /**
     * Makes a story foe a match for this player (user, 2 Dec: "near the player's level the whole story"): health is a
     * share of the player's, armor never above the player's own +2, so an early player's blows land. Stored on the NPC
     * so a reload, which brings back the variant's own stats, cannot undo it (see {@link #reapply}).
     */
    static void match(ServerPlayer player, NarutoNpcEntity npc, double healthShare) {
        // never more hearts than the player (user, 3 Dec: "we are still not equal, they have tons of hearts"): a boss is
        // the player's equal, the rest of a group about half
        double health = Math.min(player.getMaxHealth(), Math.max(16.0D, player.getMaxHealth() * Math.min(1.0D, healthShare)));
        double armor = Math.min(npc.getAttribute(Attributes.ARMOR).getBaseValue(), player.getArmorValue() + 2.0D);
        npc.getPersistentData().putDouble(HP, health);
        npc.getPersistentData().putDouble(ARMOR, armor);
        npc.getPersistentData().putBoolean("NsnStoryFoe", true);
        apply(npc, true);
    }

    static void reapply(NarutoNpcEntity npc) {
        if (npc.getPersistentData().contains(HP)) apply(npc, false);
    }

    private static void apply(NarutoNpcEntity npc, boolean full) {
        double health = npc.getPersistentData().getDouble(HP);
        npc.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        npc.getAttribute(Attributes.ARMOR).setBaseValue(npc.getPersistentData().getDouble(ARMOR));
        npc.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        npc.setHealth(full ? (float) health : Math.min(npc.getHealth(), (float) health));
    }
}
