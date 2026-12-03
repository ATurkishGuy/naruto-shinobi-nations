package org.narutoshinobinations.mod;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

public final class NinjaRangedMovementGoal extends Goal {
    private final NarutoNpcEntity ninja;
    private boolean clockwise;
    private int directionTicks;

    public NinjaRangedMovementGoal(NarutoNpcEntity ninja) {
        this.ninja = ninja;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = ninja.getTarget();
        return !ninja.blocksCombatGoal() && !ninja.hasActiveShinobiOrder() && ninja.prefersRangedCombat() && !DeidaraClanJutsuManager.riding(ninja)
                && target != null && target.isAlive();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        directionTicks = 0;
        clockwise = ninja.getRandom().nextBoolean();
    }

    @Override
    public void tick() {
        if (ninja.blocksCombatGoal()) return;
        LivingEntity target = ninja.getTarget();
        if (target == null) return;
        ninja.getLookControl().setLookAt(target, 35.0F, 30.0F);
        double distance = ninja.distanceTo(target);

        if (distance > 12.0D || !ninja.hasLineOfSight(target)) {
            ninja.getNavigation().moveTo(target, 1.08D);
            return;
        }
        if (distance < 5.5D) {
            Vec3 away = DefaultRandomPos.getPosAway(ninja, 10, 5, target.position());
            if (away != null) ninja.getNavigation().moveTo(away.x, away.y, away.z, 1.22D);
            return;
        }

        ninja.getNavigation().stop();
        if (--directionTicks <= 0) {
            clockwise = ninja.getRandom().nextBoolean();
            directionTicks = 30 + ninja.getRandom().nextInt(35);
        }
        ninja.getMoveControl().strafe(0.12F, clockwise ? 0.62F : -0.62F);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
