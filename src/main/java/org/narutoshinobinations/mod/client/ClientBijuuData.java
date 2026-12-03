package org.narutoshinobinations.mod.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import org.narutoshinobinations.mod.BijuuType;

public final class ClientBijuuData {
    public record State(BijuuType type, int activeStage, int unlockedStage, int sealedCount,
                        boolean juubiSealed, boolean controlled) {}
    public record Action(String name, long sequence) {}
    private static final Map<Integer, State> STATES = new ConcurrentHashMap<>();
    private static final Map<Integer, Action> ACTIONS = new ConcurrentHashMap<>();
    private static volatile boolean unlimited;
    private ClientBijuuData() {}
    public static void update(int entityId, int typeId, int activeStage, int unlockedStage, int sealedCount,
                              boolean juubiSealed, boolean controlled) {
        if (typeId <= 0 && activeStage <= 0) STATES.remove(entityId);
        else STATES.put(entityId, new State(BijuuType.byLegacyId(typeId), activeStage, unlockedStage,
                Math.max(0, sealedCount), juubiSealed, controlled));
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            net.minecraft.world.entity.Entity entity = minecraft.level.getEntity(entityId);
            if (entity != null) entity.refreshDimensions();
        }
    }
    public static State get(int entityId) { return STATES.get(entityId); }
    public static void action(int entityId, String name) {
        ACTIONS.compute(entityId, (ignored, previous) ->
                new Action(name, previous == null ? 1L : previous.sequence() + 1L));
    }
    public static Action getAction(int entityId) { return ACTIONS.get(entityId); }
    public static boolean unlimited() { return unlimited; }
    public static void setUnlimited(boolean value) { unlimited = value; }
    public static void clear() { STATES.clear(); ACTIONS.clear(); unlimited = false; }
}
