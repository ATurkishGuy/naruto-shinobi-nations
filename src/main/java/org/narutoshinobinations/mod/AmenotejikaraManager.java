package org.narutoshinobinations.mod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;

public final class AmenotejikaraManager {
    private static final double RANGE = 64.0D;

    private AmenotejikaraManager() {
    }

    public static boolean cast(ServerPlayer player) {
        if (!PlayerMangekyouData.hasType(player, MangekyouType.SASUKE_AMATERASU)) {
            player.displayClientMessage(ModText.text(
                    "message.mangekyou.wrong_family",
                    PlayerMangekyouData.ensureType(player).displayComponent()
            ), true);
            return false;
        }

        Entity target = findTarget(player);
        if (target == null) {
            player.displayClientMessage(ModText.text("message.amenotejikara.no_target"), true);
            return false;
        }

        Vec3 playerPosition = player.position();
        Vec3 targetPosition = target.position();
        float playerYaw = player.getYRot();
        float playerPitch = player.getXRot();
        float targetYaw = target.getYRot();
        float targetPitch = target.getXRot();
        Vec3 playerMotion = player.getDeltaMovement();
        Vec3 targetMotion = target.getDeltaMovement();

        player.teleportTo(targetPosition.x, targetPosition.y, targetPosition.z);
        player.setYRot(playerYaw);
        player.setXRot(playerPitch);
        player.setDeltaMovement(targetMotion);

        if (target instanceof ServerPlayer targetPlayer) {
            targetPlayer.teleportTo(playerPosition.x, playerPosition.y, playerPosition.z);
        } else {
            target.teleportTo(playerPosition.x, playerPosition.y, playerPosition.z);
        }
        target.setYRot(targetYaw);
        target.setXRot(targetPitch);
        target.setDeltaMovement(playerMotion);
        target.fallDistance = 0.0F;
        player.fallDistance = 0.0F;

        player.serverLevel().sendParticles(
                net.minecraft.core.particles.ParticleTypes.PORTAL,
                playerPosition.x, playerPosition.y + 0.8D, playerPosition.z,
                45, 0.7D, 0.9D, 0.7D, 0.12D
        );
        player.serverLevel().sendParticles(
                net.minecraft.core.particles.ParticleTypes.PORTAL,
                targetPosition.x, targetPosition.y + 0.8D, targetPosition.z,
                45, 0.7D, 0.9D, 0.7D, 0.12D
        );
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1.1F, 1.35F);
        return true;
    }

    private static Entity findTarget(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(RANGE));
        BlockHitResult blockHit = player.level().clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player
        ));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }
        AABB search = player.getBoundingBox().expandTowards(look.scale(RANGE)).inflate(1.5D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player.level(), player, eye, end, search,
                entity -> entity != player
                        && entity.isAlive()
                        && !entity.isSpectator()
                        && (entity instanceof LivingEntity
                        || entity.isPickable()
                        || entity instanceof Projectile
                        || entity instanceof AbstractJutsuProjectileEntity),
                (float) (RANGE * RANGE)
        );
        if (hit != null) {
            return hit.getEntity();
        }

        Entity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity candidate : player.serverLevel().getEntities(
                player, player.getBoundingBox().inflate(RANGE),
                entity -> entity.isAlive()
                        && !entity.isSpectator()
                        && (entity instanceof LivingEntity
                        || entity instanceof Projectile
                        || entity instanceof AbstractJutsuProjectileEntity))) {
            Vec3 toTarget = candidate.getBoundingBox().getCenter().subtract(eye);
            double distance = toTarget.length();
            if (distance <= 0.01D || distance > RANGE) {
                continue;
            }
            double dot = look.dot(toTarget.scale(1.0D / distance));
            if (dot < 0.96D || !player.hasLineOfSight(candidate)) {
                continue;
            }
            double score = distance * (2.0D - dot);
            if (score < bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }
}
