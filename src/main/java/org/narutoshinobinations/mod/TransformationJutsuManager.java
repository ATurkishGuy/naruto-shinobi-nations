package org.narutoshinobinations.mod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;

public final class TransformationJutsuManager {
    private static final double RANGE = 16.0D;
    private TransformationJutsuManager() {}

    public static boolean cast(ServerPlayer player, int chakraCost) {
        if (player.isShiftKeyDown()) {
            PlayerDisguiseData.clear(player);
            burst(player);
            player.displayClientMessage(ModText.text("message.transformation_cleared"), true);
            return true;
        }
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(RANGE));
        BlockHitResult blockHit = player.level().clip(new ClipContext(start, end,
                // OUTLINE also selects non-colliding plants and modded decorative blocks
                // (grass, flowers, vines, crops, cables, etc.) while preserving BlockState.
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        double blockDistance = blockHit.getType() == HitResult.Type.MISS ? RANGE * RANGE
                : start.distanceToSqr(blockHit.getLocation());
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(player.level(), player, start, end,
                player.getBoundingBox().expandTowards(player.getLookAngle().scale(RANGE)).inflate(1.0D),
                entity -> entity instanceof LivingEntity && entity != player && entity.isPickable());
        boolean entityWins = entityHit != null && start.distanceToSqr(entityHit.getLocation()) < blockDistance;
        if (!entityWins && blockHit.getType() == HitResult.Type.MISS) {
            player.displayClientMessage(ModText.text("message.transformation_no_target"), true);
            return false;
        }
        if (!PlayerSkillData.consumeChakra(player, chakraCost)) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }
        if (entityWins) PlayerDisguiseData.setEntity(player, entityHit.getEntity());
        else PlayerDisguiseData.setBlock(player, player.level().getBlockState(blockHit.getBlockPos()));
        burst(player);
        player.displayClientMessage(ModText.text("message.transformation_active"), true);
        return true;
    }

    private static void burst(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 1.0D, player.getZ(),
                30, 0.65D, 0.9D, 0.65D, 0.06D);
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.PLAYERS, 0.55F, 1.6F);
    }
}
