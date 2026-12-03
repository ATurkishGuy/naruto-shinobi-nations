package org.narutoshinobinations.mod;

/** Pure rules shared by runtime combat, animation timing and regression checks. */
public final class AvatarCombatRules {
    public static final int PUNCH_TICKS=12, CONTACT_TICK=6, DIVE_PREPARE_TICKS=8, RECOVERY_TICKS=16;
    public static final int INPUT_TIMEOUT=12;
    /** Swept strike window before the scheduled contact; a hit freezes the pose, then the arm retracts. */
    public static final int STRIKE_START=3, IMPACT_HOLD=3, IMPACT_RETRACT=5;
    private AvatarCombatRules() {}
    public static boolean canPunch(int stage){return stage>=2&&stage<=6;}
    public static boolean canDive(int stage){return stage==5||stage==6;}
    public static boolean validInput(float strafe,float forward,float yaw,float pitch){
        return Float.isFinite(strafe)&&Float.isFinite(forward)&&Float.isFinite(yaw)&&Float.isFinite(pitch);
    }
    /** Left-click in any Bijuu form deals this many times the fully buffed normal hit. */
    public static final float BIJUU_MELEE_MULTIPLIER=3;
    /** The player's normal hit (attack attribute + taijutsu, gates, seals) times the form multiplier. */
    public static float punchDamage(float normalHit,int stage,boolean wood){
        float multiplier=wood?3:switch(stage){case 2->2f;case 3->2.5f;case 4->3f;case 5->3.5f;case 6->4f;default->0;};
        return Float.isFinite(normalHit)&&multiplier>0?Math.max(0,normalHit)*multiplier:0;
    }
    /** Every 10 blocks fallen during a dive is one step, capped at 200 blocks (20 steps). */
    public static int diveSteps(double fallen){return Double.isFinite(fallen)?(int)Math.min(20,Math.max(0,fallen)/10):0;}
    public static float diveDamageScale(int steps){return 1+0.1f*steps;}
    public static double diveRadiusScale(int steps){return 1+0.05*steps;}
    /** Dive landings reach 4x farther for both the damage sphere and the crater. */
    public static final int DIVE_AREA_SCALE=4;
    public static int diveBlockRadius(int steps){return DIVE_AREA_SCALE*Math.min(12,5+(int)Math.round(steps*0.35));}
    public static double reach(int stage,boolean wood){return wood?20:switch(stage){case 2->6;case 3->7;case 4->8;case 5->10;case 6->20;default->0;};}
}
