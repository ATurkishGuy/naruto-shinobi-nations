package org.narutoshinobinations.mod;

/** GUI-scaled sidebar bands, including Minecraft's minimum 240-pixel GUI height. */
public record VillageLandUiLayout(int controlsTop,int rowStep,int buttonHeight,int paletteTop,int priceTop) {
    public record Squad(int rankStep,int rankHeight,int rosterLabel,int rosterTop,int rosterHeight) {}
    public static Squad squad(int panelHeight) {
        int step=Math.max(12,Math.min(25,(panelHeight-150)/5));
        int label=52+4*step+Math.min(20,step-2)+3;
        int rosterTop=label+20;
        return new Squad(step,Math.min(20,step-2),label,rosterTop,
                Math.max(0,panelHeight-90-rosterTop));
    }
    public static VillageLandUiLayout of(int panelHeight) {
        return panelHeight<240 ? new VillageLandUiLayout(100,20,18,164,76)
                : new VillageLandUiLayout(110,24,20,186,80);
    }
}
