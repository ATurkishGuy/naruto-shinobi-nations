package org.narutoshinobinations.mod;

/** GUI-scaled hotbar coordinates shared with the layout contract tests. */
public final class OrbHudLayout {
    private OrbHudLayout() {}
    public static int left(int width) { return width / 2 - 91 - 6 - 120; }
    public static int top(int height) { return height - 22; }
    public static boolean showItem(boolean hidesHands, boolean orbItem) { return orbItem || !hidesHands; }
}
