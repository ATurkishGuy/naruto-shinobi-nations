package org.narutoshinobinations.mod;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

public final class AmaterasuManager {
    public static final int MAX_FIRE_BLOCKS = 2048;
    private static final Map<UUID, UUID> BURNING_TARGETS = new ConcurrentHashMap<>();
    private static final DustParticleOptions BLACK_FLAME =
            new DustParticleOptions(new Vector3f(0.025F, 0.005F, 0.035F), 1.25F);

    private AmaterasuManager() {
    }

    public static boolean castGround(ServerPlayer player) {
        HitResult result = player.pick(64.0D, 0.0F, false);
        if (!(result instanceof BlockHitResult hit) || result.getType() != HitResult.Type.BLOCK) {
            player.displayClientMessage(ModText.text("message.amaterasu.no_surface"), true);
            return false;
        }

        ServerLevel level = player.serverLevel();
        BlockPos center = hit.getBlockPos().relative(hit.getDirection());
        int placed = 0;
        for (int first = -1; first <= 1; first++) {
            for (int second = -1; second <= 1; second++) {
                BlockPos pos = planeOffset(center, hit.getDirection(), first, second);
                if (placeFire(level, pos, player.getUUID())) {
                    placed++;
                }
            }
        }

        if (placed == 0) {
            player.displayClientMessage(ModText.text("message.amaterasu.no_surface"), true);
            return false;
        }
        level.sendParticles(BLACK_FLAME, center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D,
                90, 1.35D, 0.65D, 1.35D, 0.025D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D,
                35, 1.1D, 0.45D, 1.1D, 0.02D);
        level.playSound(null, center, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.35F, 0.55F);
        return true;
    }

    public static boolean castTarget(ServerPlayer player) {
        LivingEntity target = findAimedLivingEntity(player, 64.0D);
        if (target == null) {
            player.displayClientMessage(ModText.text("message.amaterasu.no_target"), true);
            return false;
        }

        BURNING_TARGETS.put(target.getUUID(), player.getUUID());
        target.setSecondsOnFire(12);
        ServerLevel level = player.serverLevel();
        Vec3 center = target.getBoundingBox().getCenter();
        level.sendParticles(BLACK_FLAME, center.x, center.y, center.z,
                70, Math.max(0.35D, target.getBbWidth() * 0.55D),
                Math.max(0.65D, target.getBbHeight() * 0.45D),
                Math.max(0.35D, target.getBbWidth() * 0.55D), 0.018D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y, center.z,
                24, 0.35D, 0.6D, 0.35D, 0.015D);
        level.playSound(null, target.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 1.2F, 0.45F);
        return true;
    }

    public static void tick(ServerLevel level) {
        if (BURNING_TARGETS.isEmpty()) {
            return;
        }

        for (Map.Entry<UUID, UUID> entry : BURNING_TARGETS.entrySet()) {
            Entity entity = level.getEntity(entry.getKey());
            if (entity == null) {
                continue;
            }
            if (!(entity instanceof LivingEntity target) || !target.isAlive()) {
                BURNING_TARGETS.remove(entry.getKey(), entry.getValue());
                continue;
            }

            target.setSecondsOnFire(12);
            if (target.tickCount % 20 == 0) {
                target.hurt(level.damageSources().inFire(), 4.0F);
            }
            if (target.tickCount % 3 == 0) {
                Vec3 center = target.getBoundingBox().getCenter();
                level.sendParticles(BLACK_FLAME, center.x, center.y, center.z,
                        4, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.4D,
                        target.getBbWidth() * 0.4D, 0.008D);
            }

            BlockPos feet = target.blockPosition();
            if (target.onGround() && !level.getBlockState(feet.below()).isAir()) {
                placeFire(level, feet, entry.getValue());
            }
        }
    }

    public static boolean placeFire(ServerLevel level, BlockPos pos, UUID owner) {
        if (!ShinobiTerrainProtection.canDamage(level, pos)) {
            return false;
        }
        BlockState existing = level.getBlockState(pos);
        if (existing.is(ModBlocks.AMATERASU_FIRE.get())) {
            AmaterasuFireData.get(level).register(pos, owner);
            return false;
        }
        if (!existing.canBeReplaced()) {
            return false;
        }
        if (!level.setBlock(pos, ModBlocks.AMATERASU_FIRE.get().defaultBlockState(), 3)) {
            return false;
        }
        AmaterasuFireData.get(level).register(pos, owner);
        level.scheduleTick(pos, ModBlocks.AMATERASU_FIRE.get(), 40);
        return true;
    }

    public static int extinguishAll(MinecraftServer server, UUID owner) {
        int removed = 0;
        int burningTargets = 0;
        for (Map.Entry<UUID, UUID> entry : BURNING_TARGETS.entrySet()) {
            if (owner.equals(entry.getValue())
                    && BURNING_TARGETS.remove(entry.getKey(), entry.getValue())) {
                burningTargets++;
            }
        }
        for (ServerLevel level : server.getAllLevels()) {
            AmaterasuFireData data = AmaterasuFireData.get(level);
            List<BlockPos> positions = data.positions(owner);
            for (BlockPos pos : positions) {
                level.getChunkAt(pos);
                if (level.getBlockState(pos).is(ModBlocks.AMATERASU_FIRE.get())) {
                    level.removeBlock(pos, false);
                    removed++;
                } else {
                    data.remove(pos);
                }
            }
        }
        return removed + burningTargets;
    }

    private static LivingEntity findAimedLivingEntity(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB search = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.25D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player.level(), player, eye, end, search,
                entity -> entity instanceof LivingEntity living
                        && living.isAlive() && entity != player && !entity.isSpectator(),
                (float) (range * range)
        );
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    private static BlockPos planeOffset(BlockPos center, Direction face, int first, int second) {
        return switch (face.getAxis()) {
            case Y -> center.offset(first, 0, second);
            case X -> center.offset(0, second, first);
            case Z -> center.offset(first, second, 0);
        };
    }
}
