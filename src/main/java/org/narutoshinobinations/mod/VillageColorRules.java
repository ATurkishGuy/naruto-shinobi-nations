package org.narutoshinobinations.mod;

/** RGB parsing shared by the player command; -1 means invalid input. */
public final class VillageColorRules {
    private static final int[] CHAT_COLORS={0x000000,0x0000AA,0x00AA00,0x00AAAA,0xAA0000,0xAA00AA,0xFFAA00,0xAAAAAA,
            0x555555,0x5555FF,0x55FF55,0x55FFFF,0xFF5555,0xFF55FF,0xFFFF55,0xFFFFFF};
    private VillageColorRules() {}
    public static int parse(String text) {
        if(text==null) return -1;
        if(text.matches("&[0-9a-fA-F]")) return CHAT_COLORS[Character.digit(text.charAt(1),16)];
        if(text.matches("#[0-9a-fA-F]{6}")) return Integer.parseInt(text.substring(1),16);
        return -1;
    }
}
