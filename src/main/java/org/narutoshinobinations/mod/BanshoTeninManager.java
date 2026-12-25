package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;

public final class BanshoTeninManager {
    private static final int DURATION_TICKS = 20 * 10;
    private static final double AREA_RADIUS = 48.0D;
    private static final List<ActivePull> ACTIVE = new ArrayList<>();

    private BanshoTeninManager() {
    }

    public static boolean startSingle(ServerPlayer caster) {
        LivingEntity target = findTarget(caster, 64.0D);
        if (target == null) {
            caster.displayClientMessage(ModText.text("message.no_valid_target"), true);
            return false;
        }
        ACTIVE.add(new ActivePull(caster.level().dimension(), caster.getUUID(),
                new HashSet<>(Set.of(target.getUUID())), target.getUUID(), 1, caster.level().getGameTime()));
        startEffects(caster);
        return true;
    }

    public static boolean startArea(ServerPlayer caster) {
        AABB area = caster.getBoundingBox().inflate(AREA_RADIUS, AREA_RADIUS * 0.65D, AREA_RADIUS);
        LivingEntity lockedTarget = findTarget(caster, AREA_RADIUS);
        Set<UUID> targets = new HashSet<>();
        for (LivingEntity living : caster.serverLevel().getEntitiesOfClass(
                LivingEntity.class,
                area,
                living -> isValidTarget(caster, living, 2, false)
        )) {
            targets.add(living.getUUID());
        }
        if (lockedTarget != null) targets.add(lockedTarget.getUUID());
        if (targets.isEmpty()) {
            caster.displayClientMessage(ModText.text("message.no_valid_target"), true);
            return false;
        }
        ACTIVE.add(new ActivePull(caster.level().dimension(), caster.getUUID(), targets,
                lockedTarget == null ? null : lockedTarget.getUUID(), 2, caster.level().getGameTime()));
        startEffects(caster);
        return true;
    }

    public static void tick(ServerLevel level) {
        long now = level.getGameTime();
        Iterator<ActivePull> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            ActivePull pull = iterator.next();
            if (!pull.dimension.equals(level.dimension())) {
                continue;
            }
            if (now - pull.startedAt >= DURATION_TICKS || !pull.tick(level, now)) {
                iterator.remove();
            }
        }
    }

    public static void clear(ServerLevel level) {
        ACTIVE.removeIf(pull -> pull.dimension.equals(level.dimension()));
    }

    private static void startEffects(ServerPlayer caster) {
        caster.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        caster.serverLevel().playSound(null, caster.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                SoundSource.PLAYERS, 1.0F, 0.55F);
        caster.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL,
                caster.getX(), caster.getEyeY(), caster.getZ(), 42, 0.7D, 0.7D, 0.7D, 0.08D);
    }

    private static LivingEntity findTarget(ServerPlayer caster, double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB search = caster.getBoundingBox().expandTowards(look.scale(range)).inflate(3.0D);
        EntityHitResult result = ProjectileUtil.getEntityHitResult(
                caster.level(), caster, eye, end, search,
                entity -> entity instanceof LivingEntity living && isBasicTarget(caster, living) && caster.hasLineOfSight(living),
                0.3F
        );
        if (result != null && result.getEntity() instanceof LivingEntity living) {
            return living;
        }

        LivingEntity bestTarget = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity living : caster.serverLevel().getEntitiesOfClass(
                LivingEntity.class,
                search,
                target -> isBasicTarget(caster, target)
        )) {
            Vec3 targetCenter = living.getBoundingBox().getCenter();
            Vec3 toTarget = targetCenter.subtract(eye);
            double forwardDistance = toTarget.dot(look);
            if (forwardDistance <= 0.0D || forwardDistance > range) {
                continue;
            }

            Vec3 closestPoint = eye.add(look.scale(forwardDistance));
            double distanceFromAim = targetCenter.distanceTo(closestPoint);
            double tolerance = Math.max(1.5D, living.getBbWidth() * 0.75D + 1.0D);
            if (distanceFromAim > tolerance) {
                continue;
            }

            double score = distanceFromAim * 8.0D + forwardDistance * 0.01D;
            if (score < bestScore) {
                bestScore = score;
                bestTarget = living;
            }
        }
        return bestTarget;
    }

    private static boolean isBasicTarget(ServerPlayer caster, LivingEntity target) {
        return target != caster && target.isAlive() && !target.isSpectator();
    }

    private static boolean isValidTarget(ServerPlayer caster, LivingEntity target, int level, boolean locked) {
        if (!isBasicTarget(caster, target)) return false;
        if (locked) return true;
        if (caster.isAlliedTo(target)
                || VillageAffiliation.areProtectedAllies(caster.serverLevel(), caster, target)) return false;
        return !(target instanceof ServerPlayer player
                && PlayerSkillData.get(player, SkillType.NINJUTSU) >= (1000 << Math.max(0, level - 1))
                && PlayerSkillData.get(player, SkillType.TAIJUTSU) >= 500);
    }

    private static final class ActivePull {
        private final ResourceKey<Level> dimension;
        private final UUID casterId;
        private final Set<UUID> targetIds;
        private final UUID lockedTargetId;
        private final int level;
        private final long startedAt;

        private ActivePull(ResourceKey<Level> dimension, UUID casterId, Set<UUID> targetIds,
                           UUID lockedTargetId, int level, long startedAt) {
            this.dimension = dimension;
            this.casterId = casterId;
            this.targetIds = targetIds;
            this.lockedTargetId = lockedTargetId;
            this.level = level;
            this.startedAt = startedAt;
        }

        private boolean tick(ServerLevel level, long now) {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || caster.serverLevel() != level || !caster.isAlive()) {
                return false;
            }

            int elapsedSeconds = Math.min(9, (int) ((now - startedAt) / 20L));
            double blocksPerSecond = 0.5D * (1 << elapsedSeconds);
            double stepLength = blocksPerSecond / 20.0D;
            Iterator<UUID> targets = targetIds.iterator();
            while (targets.hasNext()) {
                LivingEntity target = level.getEntity(targets.next()) instanceof LivingEntity living ? living : null;
                boolean locked = target != null && target.getUUID().equals(lockedTargetId);
                if (target == null || !isValidTarget(caster, target, this.level, locked)) {
                    targets.remove();
                    continue;
                }

                Vec3 destination = caster.position().add(0.0D, caster.getBbHeight() * 0.45D, 0.0D);
                Vec3 origin = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
                Vec3 delta = destination.subtract(origin);
                if (delta.lengthSqr() <= 1.0D) {
                    target.setDeltaMovement(Vec3.ZERO);
                    targets.remove();
                    continue;
                }

                Vec3 movement = delta.normalize().scale(Math.min(stepLength, Math.max(0.0D, delta.length() - 1.0D)));
                target.setDeltaMovement(movement);
                target.hasImpulse = true;
                target.fallDistance = 0.0F;
                if (target instanceof ServerPlayer player) {
                    player.hurtMarked = true;
                }
                if ((now + target.getId()) % 3L == 0L) {
                    level.sendParticles(ParticleTypes.PORTAL, target.getX(), target.getY() + 0.8D, target.getZ(),
                            3, 0.25D, 0.4D, 0.25D, 0.04D);
                }
            }
            return !targetIds.isEmpty();
        }
    }
}
