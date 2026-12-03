package org.narutoshinobinations.mod.client;

public final class ClientAmberRecallData {
    private static boolean active;

    private ClientAmberRecallData() { }

    public static boolean active() { return active; }
    public static void setActive(boolean value) { active = value; }
    public static void clear() { active = false; }
}
