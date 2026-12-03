package org.narutoshinobinations.mod;

public record AvatarInput(float strafe,float forward,float yaw,float pitch,boolean jump,
                          boolean attackHeld,boolean shiftHeld,boolean dragonPressed,int sequence) {
    public boolean valid(){return AvatarCombatRules.validInput(strafe,forward,yaw,pitch)&&sequence>=0;}
}
