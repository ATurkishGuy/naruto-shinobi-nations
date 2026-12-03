package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

public record NpcMoveSet(NarutoNpcVariant variant, List<NpcCombatMove> moves, ComboPolicy combo, Policy policy) {
    public NpcMoveSet {
        moves = List.copyOf(moves);
    }

    public record ComboPolicy(float total, float perTarget) {}
    public record OneShot(String moveId, double maxRange) {}
    public record Recovery(int ticks, boolean cough) {}

    public interface Policy {
        Object createState();
        int score(NpcMoveController controller, NpcCombatMove move, int phase);
        default OneShot oneShot(NpcMoveController controller) { return null; }
        default void spendOneShot(NpcMoveController controller) {}
        default void phase(NpcMoveController controller, int phase) {}
        default Recovery completed(NpcMoveController controller, NpcCombatMove move,
                                   NpcCombatMove.Result result, int normalRecovery) {
            return new Recovery(normalRecovery, false);
        }
        default int savedRecovery(NpcMoveController controller, NpcCombatMove move, int normalRecovery) {
            return normalRecovery;
        }
        default void recovery(NpcMoveController controller, int tick, boolean cough) {}
        default float guard(NpcMoveController controller, DamageSource source, float amount) { return amount; }
        default void pressured(NpcMoveController controller, Entity attacker) {}
        default void save(NpcMoveController controller, CompoundTag tag) {}
        default void load(NpcMoveController controller, CompoundTag tag) {}
    }
}
