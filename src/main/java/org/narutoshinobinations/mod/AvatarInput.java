package org.narutoshinobinations.mod;

/** dragonPressed: the right button; the Wood Human's dragon on a press, what a Susanoo has in its left hand as long as it is held. */
public record AvatarInput(float strafe,float forward,float yaw,float pitch,boolean jump,
                          boolean attackHeld,boolean shiftHeld,boolean dragonPressed,int sequence,boolean cut) {
    public AvatarInput(float strafe,float forward,float yaw,float pitch,boolean jump,boolean attackHeld,boolean shiftHeld,boolean dragonPressed,int sequence){
        this(strafe,forward,yaw,pitch,jump,attackHeld,shiftHeld,dragonPressed,sequence,false);
    }
    public boolean valid(){return AvatarCombatRules.validInput(strafe,forward,yaw,pitch)&&sequence>=0;}
}
