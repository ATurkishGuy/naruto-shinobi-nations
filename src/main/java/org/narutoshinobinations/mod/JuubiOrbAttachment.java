package org.narutoshinobinations.mod;

/** Attached visuals use the owner's render-frame position, never network entity lag. */
public final class JuubiOrbAttachment {
    private JuubiOrbAttachment() {}
    public record Point(double x,double y,double z) {}
    public static Point position(double x,double y,double z,int index,int state,double yaw) {
        if(state==1) return new Point(x,y+.9,z);
        if(state==2) return new Point(x,y-.08,z);
        if(state!=0 || index<0 || index>=6) throw new IllegalArgumentException("Not an attached orb");
        double angle=2*Math.PI*index/6,rotation=Math.toRadians(yaw);
        double side=Math.cos(angle)*.65;
        return new Point(x+Math.sin(rotation)*.7+Math.cos(rotation)*side,
                y+1.1+Math.sin(angle)*.6,z-Math.cos(rotation)*.7+Math.sin(rotation)*side);
    }
}
