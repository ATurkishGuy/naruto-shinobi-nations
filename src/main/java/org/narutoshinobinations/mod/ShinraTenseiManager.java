package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;

public class ShinraTenseiManager {
    private static final List<ActiveShinraTensei> ACTIVE = new LinkedList<>();

    private ShinraTenseiManager() {
    }

    public static void start(ServerLevel level, ServerPlayer caster, int jutsuLevel) {
        ShinraSettings settings = ShinraSettings.forLevel(jutsuLevel);
        Vec3 center = caster.position().add(0.0D, 0.9D, 0.0D);
        LivingEntity lockedTarget = findTarget(caster, settings.entityPushRadius);
        ACTIVE.add(new ActiveShinraTensei(
                level.dimension(),
                caster.getUUID(),
                lockedTarget == null ? null : lockedTarget.getUUID(),
                center,
                BlockPos.containing(center),
                level.getGameTime(),
                settings
        ));

        level.playSound(null, caster.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, settings.startVolume, 0.45F);
        level.playSound(null, caster.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.4F + settings.level * 0.35F, 0.5F);
        level.sendParticles(
                ParticleTypes.EXPLOSION,
                center.x,
                center.y,
                center.z,
                settings.level == 1 ? 12 : 36,
                1.4D * settings.level,
                0.65D * settings.level,
                1.4D * settings.level,
                0.08D
        );
        level.sendParticles(
                ParticleTypes.CLOUD,
                center.x,
                center.y,
                center.z,
                settings.level == 1 ? 180 : 520,
                2.2D * settings.level,
                0.8D * settings.level,
                2.2D * settings.level,
                0.18D
        );
    }

    private static LivingEntity findTarget(ServerPlayer caster, double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB search = caster.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0D);
        EntityHitResult result = ProjectileUtil.getEntityHitResult(caster.level(), caster, eye, end, search,
                entity -> entity instanceof LivingEntity living && living != caster
                        && living.isAlive() && !living.isSpectator() && caster.hasLineOfSight(living), 0.3F);
        return result != null && result.getEntity() instanceof LivingEntity living ? living : null;
    }

    public static void tick(ServerLevel level) {
        long now = level.getGameTime();
        Iterator<ActiveShinraTensei> iterator = ACTIVE.iterator();

        while (iterator.hasNext()) {
            ActiveShinraTensei active = iterator.next();

            if (!active.dimension.equals(level.dimension())) {
                continue;
            }

            if (now - active.startTick > active.settings.durationTicks) {
                iterator.remove();
                continue;
            }

            active.tick(level, now);
        }
    }

    public static void clear(ServerLevel level) {
        ACTIVE.removeIf(active -> active.dimension.equals(level.dimension()));
    }

    private static boolean isDestroyable(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir()
                || state.hasBlockEntity()
                || state.is(Blocks.BEDROCK)
                || state.is(Blocks.END_PORTAL_FRAME)
                || state.is(Blocks.END_PORTAL)
                || state.is(Blocks.NETHER_PORTAL)) {
            return false;
        }

        float destroySpeed = state.getDestroySpeed(level, pos);
        return destroySpeed >= 0.0F && destroySpeed <= 80.0F;
    }

    private static class ActiveShinraTensei {
        private final ResourceKey<Level> dimension;
        private final UUID casterId;
        private final UUID lockedTargetId;
        private final Vec3 center;
        private final BlockPos centerBlock;
        private final long startTick;
        private final ShinraSettings settings;
        private final Set<UUID> damagedEntities = new HashSet<>();
        private final List<BlockPos> destroyOffsets = new ArrayList<>();
        private int destroyedBlocks;
        private int destroyOffsetIndex;
        private int universalTemplateIndex;
        private BlockPos universalTemplateOffset;
        private int universalCellX;
        private int universalCellZ;
        private int universalCellMaxX;
        private int universalCellMinZ;
        private int universalCellMaxZ;

        private ActiveShinraTensei(
                ResourceKey<Level> dimension,
                UUID casterId,
                UUID lockedTargetId,
                Vec3 center,
                BlockPos centerBlock,
                long startTick,
                ShinraSettings settings
        ) {
            this.dimension = dimension;
            this.casterId = casterId;
            this.lockedTargetId = lockedTargetId;
            this.center = center;
            this.centerBlock = centerBlock;
            this.startTick = startTick;
            this.settings = settings;
            buildDestroyOffsets();
        }

        private void tick(ServerLevel level, long gameTime) {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);

            if (caster == null) {
                return;
            }

            int age = (int) (gameTime - startTick);
            double progress = Math.min(1.0D, Math.max(0.08D, age / (double) settings.durationTicks));
            double currentRadius = settings.horizontalRadius * progress;

            pushEntities(level, caster, Math.min(currentRadius, settings.entityPushRadius));
            destroyBlocks(level, progress);
            spawnWaveParticles(level, currentRadius, age);

            if (age % settings.soundIntervalTicks == 0) {
                level.playSound(
                        null,
                        centerBlock,
                        SoundEvents.GENERIC_EXPLODE,
                        SoundSource.PLAYERS,
                        settings.pulseVolume,
                        0.65F + age * 0.006F
                );
            }
        }

        private void pushEntities(ServerLevel level, ServerPlayer caster, double currentRadius) {
            AABB area = new AABB(center, center).inflate(
                    settings.entityPushRadius + 4.0D,
                    settings.verticalRadius + 6.0D,
                    settings.entityPushRadius + 4.0D
            );
            Set<UUID> pushed = new HashSet<>();

            for (LivingEntity livingEntity : level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
                if (livingEntity == caster || livingEntity.isSpectator()) {
                    continue;
                }

                if (pushEntity(level, caster, livingEntity, currentRadius)) {
                    pushed.add(livingEntity.getUUID());
                }
            }

            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                if (player.serverLevel() != level
                        || player == caster
                        || pushed.contains(player.getUUID())
                        || player.isSpectator()) {
                    continue;
                }

                pushEntity(level, caster, player, currentRadius);
            }
        }

        private boolean pushEntity(ServerLevel level, ServerPlayer caster, LivingEntity livingEntity, double currentRadius) {
            boolean locked = livingEntity.getUUID().equals(lockedTargetId);
            if (!locked && (caster.isAlliedTo(livingEntity)
                    || VillageAffiliation.areProtectedAllies(level, caster, livingEntity))) return false;
            if (!locked && livingEntity instanceof ServerPlayer player
                    && PlayerSkillData.get(player, SkillType.NINJUTSU)
                    >= (1000 << Math.max(0, Math.min(2, settings.level - 1)))
                    && PlayerSkillData.get(player, SkillType.TAIJUTSU) >= 500) return false;
            Vec3 bodyCenter = livingEntity.position().add(0.0D, livingEntity.getBbHeight() * 0.55D, 0.0D);
            Vec3 fromCenter = bodyCenter.subtract(center);
            double horizontalDistance = Math.sqrt(fromCenter.x * fromCenter.x + fromCenter.z * fromCenter.z);
            double verticalDistance = Math.abs(fromCenter.y);

            if (horizontalDistance > currentRadius + 3.0D || verticalDistance > settings.verticalRadius + 5.0D) {
                return false;
            }

            Vec3 direction = new Vec3(
                    fromCenter.x,
                    Math.max(0.25D, fromCenter.y * 0.45D + 0.4D),
                    fromCenter.z
            );

            if (direction.lengthSqr() < 0.0001D) {
                direction = new Vec3(0.0D, 0.65D, 1.0D);
            }

            double closeness = 1.0D - Math.min(1.0D, horizontalDistance / (settings.entityPushRadius + 3.0D));
            double strength = settings.basePushStrength + closeness * settings.bonusPushStrength;
            Vec3 push = direction.normalize().scale(strength);

            if (livingEntity instanceof ServerPlayer serverPlayer) {
                serverPlayer.setDeltaMovement(push);
                serverPlayer.connection.teleport(
                        serverPlayer.getX() + push.x * 0.72D,
                        serverPlayer.getY() + push.y * 0.58D,
                        serverPlayer.getZ() + push.z * 0.72D,
                        serverPlayer.getYRot(),
                        serverPlayer.getXRot()
                );
            } else {
                livingEntity.setDeltaMovement(livingEntity.getDeltaMovement().scale(0.18D).add(push));
                livingEntity.hasImpulse = true;
            }

            livingEntity.fallDistance = 0.0F;

            if (damagedEntities.add(livingEntity.getUUID())) {
                livingEntity.hurt(
                        level.damageSources().playerAttack(caster),
                        (float) (settings.baseDamage + closeness * settings.bonusDamage)
                );
            }

            level.sendParticles(
                    ParticleTypes.CLOUD,
                    livingEntity.getX(),
                    livingEntity.getY() + livingEntity.getBbHeight() * 0.5D,
                    livingEntity.getZ(),
                    settings.level == 1 ? 8 : 18,
                    0.35D,
                    0.35D,
                    0.35D,
                    0.12D
            );
            return true;
        }

        private void destroyBlocks(ServerLevel level, double progress) {
            if (settings.level >= 3) {
                destroyBlocksProcedurally(level, progress);
                return;
            }
            int changed = 0;
            int checked = 0;
            int availableOffsets = Math.min(
                    destroyOffsets.size(),
                    (int) Math.ceil(destroyOffsets.size() * progress)
            );

            while (changed < settings.blocksPerTick
                    && checked < settings.blocksPerTick * 48
                    && destroyOffsetIndex < availableOffsets
                    && destroyedBlocks < settings.maxDestroyedBlocks) {
                checked++;
                BlockPos pos = centerBlock.offset((Vec3i) destroyOffsets.get(destroyOffsetIndex++));
                BlockState state = level.getBlockState(pos);

                if (!isDestroyable(level, pos, state)) {
                    continue;
                }

                if (!ShinobiTerrainProtection.canDamage(level, pos)) continue;
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                changed++;
                destroyedBlocks++;

                if (changed % 9 == 0) {
                    level.sendParticles(
                            ParticleTypes.POOF,
                            pos.getX() + 0.5D,
                            pos.getY() + 0.5D,
                            pos.getZ() + 0.5D,
                            3,
                            0.2D,
                            0.2D,
                            0.2D,
                            0.04D
                    );
                }
            }
        }

        private void destroyBlocksProcedurally(ServerLevel level, double progress) {
            int changed = 0;
            int checked = 0;
            int availableTemplates = Math.min(
                    destroyOffsets.size(),
                    (int) Math.ceil(destroyOffsets.size() * progress)
            );

            while (changed < settings.blocksPerTick
                    && checked < settings.blocksPerTick * 64
                    && destroyedBlocks < settings.maxDestroyedBlocks) {
                BlockPos offset = nextUniversalOffset(availableTemplates);
                if (offset == null) {
                    return;
                }
                checked++;
                BlockPos pos = centerBlock.offset(offset);
                if (!level.hasChunkAt(pos)) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                if (!isDestroyable(level, pos, state)) {
                    continue;
                }
                if (!ShinobiTerrainProtection.canDamage(level, pos)) continue;
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                changed++;
                destroyedBlocks++;
                if (changed % 16 == 0) {
                    level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5D, pos.getY() + 0.5D,
                            pos.getZ() + 0.5D, 2, 0.2D, 0.2D, 0.2D, 0.03D);
                }
            }
        }

        private BlockPos nextUniversalOffset(int availableTemplates) {
            ShinraSettings template = ShinraSettings.forLevel(2);
            double scale = settings.horizontalRadius / (double) template.horizontalRadius;

            while (true) {
                if (universalTemplateOffset != null && universalCellX <= universalCellMaxX) {
                    BlockPos result = new BlockPos(
                            universalCellX,
                            universalTemplateOffset.getY(),
                            universalCellZ
                    );
                    universalCellZ++;
                    if (universalCellZ > universalCellMaxZ) {
                        universalCellX++;
                        universalCellZ = universalCellMinZ;
                    }
                    return result;
                }

                if (universalTemplateIndex >= availableTemplates) {
                    return null;
                }

                universalTemplateOffset = destroyOffsets.get(universalTemplateIndex++);
                universalCellX = (int) Math.floor((universalTemplateOffset.getX() - 0.5D) * scale);
                universalCellMaxX = (int) Math.floor((universalTemplateOffset.getX() + 0.5D) * scale) - 1;
                universalCellMinZ = (int) Math.floor((universalTemplateOffset.getZ() - 0.5D) * scale);
                universalCellMaxZ = (int) Math.floor((universalTemplateOffset.getZ() + 0.5D) * scale) - 1;
                universalCellZ = universalCellMinZ;
            }
        }

        private void buildDestroyOffsets() {
            ShinraSettings geometry = settings.level >= 3
                    ? ShinraSettings.forLevel(2)
                    : settings;
            int topY = geometry.verticalRadius;
            int bottomY = -geometry.verticalRadius
                    - (int) Math.ceil(geometry.downwardBias)
                    - geometry.surfaceJitter;

            for (int x = -geometry.horizontalRadius; x <= geometry.horizontalRadius; x++) {
                for (int y = bottomY; y <= topY; y++) {
                    for (int z = -geometry.horizontalRadius; z <= geometry.horizontalRadius; z++) {
                        if (isInsideShockwave(x, y, z, geometry)) {
                            destroyOffsets.add(new BlockPos(x, y, z));
                        }
                    }
                }
            }

            destroyOffsets.sort((left, right) -> Double.compare(
                    offsetOrder(left, geometry),
                    offsetOrder(right, geometry)
            ));

            int templateLimit = geometry.maxDestroyedBlocks * 3;
            if (destroyOffsets.size() > templateLimit) {
                destroyOffsets.subList(templateLimit, destroyOffsets.size()).clear();
            }
        }

        private boolean isInsideShockwave(int x, int y, int z) {
            return isInsideShockwave(x, y, z, settings);
        }

        private boolean isInsideShockwave(int x, int y, int z, ShinraSettings geometry) {
            double horizontal = Math.sqrt(x * x + z * z);
            double horizontalScale = horizontal / geometry.horizontalRadius;

            if (horizontalScale > 1.0D) {
                return false;
            }

            double shiftedY = y + geometry.downwardBias * (1.0D - horizontalScale * 0.35D);
            double normalized = horizontalScale * horizontalScale
                    + (shiftedY * shiftedY) / (geometry.verticalRadius * geometry.verticalRadius);
            double surfaceNoise = (randomUnit(x, y, z) - 0.5D) * geometry.surfaceJitter * 0.012D;
            return normalized <= 1.0D + surfaceNoise;
        }

        private double offsetOrder(BlockPos offset) {
            return offsetOrder(offset, settings);
        }

        private double offsetOrder(BlockPos offset, ShinraSettings geometry) {
            double horizontal = Math.sqrt(
                    offset.getX() * offset.getX() + offset.getZ() * offset.getZ()
            );
            double horizontalScale = horizontal / geometry.horizontalRadius;
            double shiftedY = offset.getY()
                    + geometry.downwardBias * (1.0D - Math.min(1.0D, horizontalScale) * 0.35D);
            double normalized = Math.sqrt(
                    horizontalScale * horizontalScale
                            + (shiftedY * shiftedY) / (geometry.verticalRadius * geometry.verticalRadius)
            );
            double downwardPreference = Math.max(0.0D, -offset.getY()) * 0.0018D;
            return normalized
                    + downwardPreference
                    + randomUnit(offset.getX(), offset.getY(), offset.getZ()) * 0.045D;
        }

        private static double randomUnit(int x, int y, int z) {
            long value = (long) x * 0x9E3779B97F4A7C15L
                    + (long) y * 0xBF58476D1CE4E5B9L
                    + (long) z * 0x94D049BB133111EBL;
            value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
            value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
            value = value ^ (value >>> 31);
            return (value >>> 11) * 0x1.0p-53;
        }

        private void spawnWaveParticles(ServerLevel level, double currentRadius, int age) {
            int points = Math.max(
                    36,
                    Math.min(settings.maxParticlePoints, (int) (currentRadius * settings.particleDensity))
            );

            for (int i = 0; i < points; i++) {
                double angle = (Math.PI * 2.0D * i) / points;
                double x = center.x + Math.cos(angle) * currentRadius;
                double z = center.z + Math.sin(angle) * currentRadius;
                double y = center.y + Math.sin(age * 0.28D + i * 0.19D) * 0.8D;

                level.sendParticles(ParticleTypes.CLOUD, x, y, z, 1, 0.05D, 0.03D, 0.05D, 0.05D);

                if (i % settings.explosionParticleStep == 0) {
                    level.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
                }
            }

            level.sendParticles(
                    ParticleTypes.EXPLOSION,
                    center.x,
                    center.y,
                    center.z,
                    settings.level == 1 ? 1 : 3,
                    0.25D * settings.level,
                    0.12D * settings.level,
                    0.25D * settings.level,
                    0.01D
            );
        }
    }

    private record ShinraSettings(
            int level,
            int durationTicks,
            int horizontalRadius,
            int entityPushRadius,
            int verticalRadius,
            int blocksPerTick,
            int maxDestroyedBlocks,
            int maxParticlePoints,
            int explosionParticleStep,
            int soundIntervalTicks,
            double particleDensity,
            double basePushStrength,
            double bonusPushStrength,
            double baseDamage,
            double bonusDamage,
            float startVolume,
            float pulseVolume,
            double downwardBias,
            int surfaceJitter
    ) {
        private static ShinraSettings forLevel(int level) {
            if (level >= 3) {
                return new ShinraSettings(
                        3,
                        2800,
                        269,
                        85,
                        30,
                        360,
                        960000,
                        320,
                        8,
                        20,
                        1.4D,
                        3.4D,
                        7.2D,
                        104.0D,
                        112.0D,
                        4.5F,
                        2.4F,
                        5.0D,
                        5
                );
            }
            if (level >= 2) {
                return new ShinraSettings(
                        2,
                        140,
                        85,
                        85,
                        30,
                        900,
                        96000,
                        260,
                        5,
                        6,
                        3.8D,
                        3.4D,
                        7.2D,
                        104.0D,
                        112.0D,
                        3.8F,
                        2.2F,
                        5.0D,
                        5
                );
            }

            return new ShinraSettings(
                    1,
                    46,
                    30,
                    30,
                    12,
                    360,
                    12000,
                    120,
                    8,
                    8,
                    5.0D,
                    1.65D,
                    3.1D,
                    13.0D,
                    14.0D,
                    2.3F,
                    1.0F,
                    2.0D,
                    3
            );
        }
    }
}
