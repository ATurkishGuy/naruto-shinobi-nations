package org.narutoshinobinations.mod.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ClientEyeAppearanceData {
    private static final Map<UUID, Appearance> VALUES = new HashMap<>();
    private ClientEyeAppearanceData() { }
    public static void set(UUID id, int x, int y, int size) { VALUES.put(id, new Appearance(x, y, size)); }
    public static Appearance get(UUID id) { return VALUES.getOrDefault(id, new Appearance(0, 0, 0)); }
    public static void clear() { VALUES.clear(); }
    public record Appearance(int x, int y, int size) { }
}
