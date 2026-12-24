package org.narutoshinobinations.mod;

/** A server clocked action. Contact can be observed once even if a tick is sampled twice. */
public final class AvatarAction {
    public enum Kind { IDLE, LEFT_PUNCH, RIGHT_PUNCH, DIVE_PREPARE, DIVING, RECOVER, SLASH_1, SLASH_2, SLASH_3, SLASH_4, SLASH_5, CUT, HOOK, OVERHEAD, BOW, THROW, MIRROR }
    private Kind kind=Kind.IDLE;
    private long startedAt;
    private boolean rightNext,contact;
    private long impactAt=-1,slashedAt=-100;
    private int slashes;
    public Kind kind(){return kind;}
    public long startedAt(){return startedAt;}
    public long elapsed(long now){return Math.max(0,now-startedAt);}
    public boolean idle(){return kind==Kind.IDLE;}
    public boolean startPunch(long now){
        if(!idle())return false;
        set(rightNext?Kind.RIGHT_PUNCH:Kind.LEFT_PUNCH,now);rightNext=!rightNext;return true;
    }
    private static final Kind[] FISTS={Kind.RIGHT_PUNCH,Kind.HOOK,Kind.OVERHEAD};
    private int fists;
    /** The bone fists of stages 1 and 2: straight, hook, from above. */
    public boolean startFist(long now){if(!idle())return false;set(FISTS[fists++%3],now);return true;}
    public boolean punching(){return kind==Kind.LEFT_PUNCH||kind==Kind.RIGHT_PUNCH||kind==Kind.HOOK||kind==Kind.OVERHEAD;}
    /** The clip of an action by its number, as it is synced. */
    public static String clip(int action){
        return switch(Kind.values()[action]){case LEFT_PUNCH->"left_punch";case RIGHT_PUNCH->"right_punch";case DIVE_PREPARE->"dive_prepare";case DIVING->"dive";case RECOVER->"recover";case CUT->"cut";case HOOK->"hook";case OVERHEAD->"overhead";case BOW->"bow";case THROW->"throw";case MIRROR->"mirror";
            case IDLE->"idle";default->"slash_"+(action-Kind.SLASH_1.ordinal()+1);};
    }
    /** The blow (1-5) being struck, or 0. */
    public int slash(){return kind.ordinal()>=Kind.SLASH_1.ordinal()&&kind.ordinal()<=Kind.SLASH_5.ordinal()?kind.ordinal()-Kind.SLASH_1.ordinal()+1:0;}
    public boolean free(long now){return idle()||kind==Kind.MIRROR||slash()>0&&elapsed(now)>=AvatarCombatRules.slashChain(slash());}
    /** The next of the five sword blows; a pause starts over. */
    public boolean startSlash(long now){
        if(!free(now))return false;
        int next=idle()&&now-slashedAt>AvatarCombatRules.SLASH_MEMORY||slashes==5?1:slashes+1;slashes=next;
        set(Kind.values()[Kind.SLASH_1.ordinal()+next-1],now);return true;
    }
    public void set(Kind next,long now){kind=next;startedAt=now;contact=false;impactAt=-1;}
    public void clear(){kind=Kind.IDLE;contact=false;impactAt=-1;}
    public boolean contacted(){return contact;}
    /** Game time the strike met a target or the ground, or -1. The frozen clip time is impactAt-startedAt. */
    public long impactAt(){return impactAt;}
    public void impact(long now){contact=true;impactAt=now;}
    public boolean advance(long now){
        long elapsed=elapsed(now);
        if(punching()){
            if(impactAt>=0){if(now>=impactAt+AvatarCombatRules.IMPACT_HOLD+AvatarCombatRules.IMPACT_RETRACT)clear();return false;}
            if(elapsed>=AvatarCombatRules.PUNCH_TICKS){clear();return false;}
            if(!contact&&elapsed>=AvatarCombatRules.CONTACT_TICK){contact=true;return true;}
        }else if(slash()>0){if(elapsed>=AvatarCombatRules.slashTicks(slash())){slashedAt=now;clear();}
        }else if(kind==Kind.CUT){if(elapsed>=AvatarCombatRules.CUT_TICKS)clear();
        }else if(kind==Kind.BOW){if(elapsed>=AvatarCombatRules.BOW_TICKS)clear();
        }else if(kind==Kind.THROW){if(elapsed>=AvatarCombatRules.THROW_TICKS)clear();
        }else if(kind==Kind.RECOVER&&elapsed>=AvatarCombatRules.RECOVERY_TICKS)clear();
        return false;
    }
}
