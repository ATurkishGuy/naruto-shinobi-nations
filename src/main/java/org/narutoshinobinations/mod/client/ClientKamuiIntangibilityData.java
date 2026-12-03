package org.narutoshinobinations.mod.client;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;

public final class ClientKamuiIntangibilityData {
    private static final Set<UUID> ACTIVE = new HashSet<>();

    private ClientKamuiIntangibilityData() {
    }

    public static void set(UUID playerId, boolean active) {
        if (active) {
            ACTIVE.add(playerId);
        } else {
            ACTIVE.remove(playerId);
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null
                    && minecraft.player.getUUID().equals(playerId)
                    && !minecraft.player.isSpectator()) {
                minecraft.player.noPhysics = false;
            }
        }
    }

    public static boolean isActive(UUID playerId) {
        return ACTIVE.contains(playerId);
    }

    public static void clear() {
        ACTIVE.clear();
    }
}
