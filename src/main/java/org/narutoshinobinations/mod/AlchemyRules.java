package org.narutoshinobinations.mod;

import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

/**
 * The world's alchemy settings for operators (PLAN_SIMYA_DNA.md, part 9), as game rules ({@code /gamerule}):
 * alchemy on or off, blood from the living on or off, and how much of a body each clan transfer fills (percent).
 */
public final class AlchemyRules {
    public static final GameRules.Key<GameRules.BooleanValue> ALCHEMY =
            GameRules.register("nsnAlchemy", GameRules.Category.MISC, GameRules.BooleanValue.create(true));
    /** Earth Ripping tears the ground (true) or only copies it, leaving the world as it was (false). */
    public static final GameRules.Key<GameRules.BooleanValue> SAGE_TERRAIN =
            GameRules.register("nsnSageTerrain", GameRules.Category.MISC, GameRules.BooleanValue.create(true));
    public static final GameRules.Key<GameRules.BooleanValue> LIVING_BLOOD =
            GameRules.register("nsnLivingBloodDraw", GameRules.Category.MISC, GameRules.BooleanValue.create(true));
    public static final GameRules.Key<GameRules.IntegerValue> LOAD_PERCENT =
            GameRules.register("nsnTransferLoadPercent", GameRules.Category.MISC, GameRules.IntegerValue.create(100));

    private AlchemyRules() {
    }

    /** Loads the class (the rules must be registered before a world is made or loaded). */
    public static void init() {
    }

    public static boolean on(Level level) {
        return level.getGameRules().getBoolean(ALCHEMY);
    }

    public static boolean livingBlood(Level level) {
        return level.getGameRules().getBoolean(LIVING_BLOOD);
    }

    public static int loadPercent(Level level) {
        return Math.max(1, level.getGameRules().getInt(LOAD_PERCENT));
    }
}
