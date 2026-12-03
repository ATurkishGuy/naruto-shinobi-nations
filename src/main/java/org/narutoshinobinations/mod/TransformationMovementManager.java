package org.narutoshinobinations.mod;

import java.util.UUID;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

/** Applies training that is intentionally dormant outside Bijuu and Susanoo forms. */
public final class TransformationMovementManager {
    private static final UUID SPEED_MODIFIER_ID = UUID.fromString("c63abeb5-d941-4aaa-8c7b-3bc57454e06d");
    private static final UUID STEP_MODIFIER_ID = UUID.fromString("3b1f7c52-6d0e-4b8a-9a51-2f4e8c7d1a06");
    private static final Set<Player> CLIENT_TRANSFORMATION_JUMPS =
            java.util.Collections.newSetFromMap(new WeakHashMap<>());

    private TransformationMovementManager() {}

    public static void tick(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;

        speed.removeModifier(SPEED_MODIFIER_ID);
        AttributeInstance step = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (step != null) step.removeModifier(STEP_MODIFIER_ID);
        double stageMultiplier = activeStageMultiplier(player);
        if (stageMultiplier <= 0.0D) {
            PlayerSkillData.restoreNormalSpeed(player);
            return;
        }

        // Normal Speed training is dormant during a transformation. Only the
        // dedicated transformation stat and the form's own movement apply.
        PlayerSkillData.suppressNormalSpeed(player);

        int level = PlayerSkillData.get(player, SkillType.TRANSFORMATION_SPEED);
        if (level <= 0) return;
        int stepBlocks = automaticStepBlocks(level);
        if (step != null && stepBlocks > 0) {
            step.addTransientModifier(new AttributeModifier(STEP_MODIFIER_ID,
                    "Naruto: Shinobi Nations transformation step height",
                    stepBlocks, AttributeModifier.Operation.ADDITION));
        }
        speed.addTransientModifier(new AttributeModifier(
                SPEED_MODIFIER_ID,
                "Naruto: Shinobi Nations transformation speed training",
                speedMultiplier(level, stageMultiplier) - 1.0D,
                AttributeModifier.Operation.MULTIPLY_BASE));
    }

    /** Twice the normal Speed ratio: one block per 50 levels, up to 10. */
    static int automaticStepBlocks(int transformationSpeedLevel) {
        return Math.min(10, Math.max(0, transformationSpeedLevel) / 50);
    }

    public static void applyJump(ServerPlayer player) {
        double stageMultiplier = activeStageMultiplier(player);
        if (stageMultiplier <= 0.0D) return;
        int level = PlayerSkillData.get(player, SkillType.TRANSFORMATION_JUMP);
        applyJump(player, level, stageMultiplier);
    }

    public static void applyJump(Player player, int level, double stageMultiplier) {
        if (level <= 0 || stageMultiplier <= 0.0D) return;
        level = Math.min(SkillType.TRANSFORMATION_JUMP.maximum(), level);
        Vec3 movement = player.getDeltaMovement();
        player.setDeltaMovement(movement.x, movement.y * jumpMultiplier(level, stageMultiplier), movement.z);
    }

    static double jumpMultiplier(int level, double stageMultiplier) {
        level = Math.max(0, Math.min(SkillType.TRANSFORMATION_JUMP.maximum(), level));
        return 1.0D + level * 0.025D * stageMultiplier;
    }

    static double speedMultiplier(int level, double stageMultiplier) {
        return 1.0D + Math.max(0, level) * 0.015D * stageMultiplier;
    }

    public static void markClientTransformationJump(Player player) {
        CLIENT_TRANSFORMATION_JUMPS.add(player);
    }

    public static boolean isClientTransformationJump(Player player) {
        return CLIENT_TRANSFORMATION_JUMPS.contains(player);
    }

    public static void clearClientTransformationJump(Player player) {
        CLIENT_TRANSFORMATION_JUMPS.remove(player);
    }

    public static double activeStageMultiplier(ServerPlayer player) {
        int bijuuStage = PlayerBijuuData.activeStage(player);
        int susanooStage = SusanooManager.stage(player);
        int stage = Math.max(bijuuStage, susanooStage);
        return switch (stage) {
            case 1 -> 0.25D;
            case 2 -> 0.5D;
            case 3 -> 1.0D;
            default -> stage >= 4 ? 2.0D : 0.0D;
        };
    }
}
