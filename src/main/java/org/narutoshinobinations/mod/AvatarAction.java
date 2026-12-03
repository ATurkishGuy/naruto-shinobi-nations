package org.narutoshinobinations.mod;

/** A server clocked action. Contact can be observed once even if a tick is sampled twice. */
public final class AvatarAction {
    public enum Kind { IDLE, LEFT_PUNCH, RIGHT_PUNCH, DIVE_PREPARE, DIVING, RECOVER }
    private Kind kind=Kind.IDLE;
    private long startedAt;
    private boolean rightNext,contact;
    private long impactAt=-1;
    public Kind kind(){return kind;}
    public long startedAt(){return startedAt;}
    public long elapsed(long now){return Math.max(0,now-startedAt);}
    public boolean idle(){return kind==Kind.IDLE;}
    public boolean startPunch(long now){
        if(!idle())return false;
        set(rightNext?Kind.RIGHT_PUNCH:Kind.LEFT_PUNCH,now);rightNext=!rightNext;return true;
    }
    public void set(Kind next,long now){kind=next;startedAt=now;contact=false;impactAt=-1;}
    public void clear(){kind=Kind.IDLE;contact=false;impactAt=-1;}
    public boolean contacted(){return contact;}
    /** Game time the strike met a target or the ground, or -1. The frozen clip time is impactAt-startedAt. */
    public long impactAt(){return impactAt;}
    public void impact(long now){contact=true;impactAt=now;}
    public boolean advance(long now){
        long elapsed=elapsed(now);
        if(kind==Kind.LEFT_PUNCH||kind==Kind.RIGHT_PUNCH){
            if(impactAt>=0){if(now>=impactAt+AvatarCombatRules.IMPACT_HOLD+AvatarCombatRules.IMPACT_RETRACT)clear();return false;}
            if(elapsed>=AvatarCombatRules.PUNCH_TICKS){clear();return false;}
            if(!contact&&elapsed>=AvatarCombatRules.CONTACT_TICK){contact=true;return true;}
        }else if(kind==Kind.RECOVER&&elapsed>=AvatarCombatRules.RECOVERY_TICKS)clear();
        return false;
    }
}
