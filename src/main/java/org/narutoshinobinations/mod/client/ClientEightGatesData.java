package org.narutoshinobinations.mod.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ClientEightGatesData {
    private static final Map<UUID, Integer> STAGES = new HashMap<>();

    private ClientEightGatesData() {}

    public static void set(UUID playerId, int stage) {
        if (stage <= 0) STAGES.remove(playerId);
        else STAGES.put(playerId, Math.min(8, stage));
    }

    public static int get(UUID playerId) {
        return STAGES.getOrDefault(playerId, 0);
    }
}
