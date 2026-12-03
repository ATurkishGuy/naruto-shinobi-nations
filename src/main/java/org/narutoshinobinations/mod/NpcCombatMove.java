package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

public record NpcCombatMove(String id, NpcSignatureJutsu.Kind kind, double minRange, double maxRange,
        SightRule sight, int windupTicks, int activeTicks, int recoverTicks, int missRecoverTicks,
        int cooldownTicks, String cooldownGroup, boolean breaksComboOnMiss, Telegraph telegraph,
        List<FollowUp> followUps, Executor executor) {
    public NpcCombatMove {
        followUps = List.copyOf(followUps);
    }

    public enum SightRule { NONE, EYES, POINT }
    public enum Result { CONTINUE, HIT, MISS, RELEASED }
    public enum Shape { MODEL, RING, DISC, GUIDE, BLADE, RIBS, CLOUD, MOON, CROWS, MIRROR }
    public enum Anchor { ORIGIN, POINT }

    public record Visual(int profile, Shape shape, Anchor anchor, Vec3 dimensions,
                         SoundEvent sound, float volume, float pitch) {}
    public record Telegraph(Visual charge, Visual active, Visual impact) {}
    public record FollowUp(String moveId, Result result, int priority, int openingTicks) {}
    public record Geometry(Vec3 feet, Vec3 origin, Vec3 direction, Vec3 point) {}

    public interface Executor {
        Geometry prepare(NpcMoveController controller, double maxRange);
        default void start(NpcMoveController controller) {}
        default void windup(NpcMoveController controller, int tick) {}
        default Geometry lock(NpcMoveController controller, Geometry preview) { return preview; }
        Result tickActive(NpcMoveController controller, int tick);
        default void end(NpcMoveController controller, Result result) {}
    }
}
