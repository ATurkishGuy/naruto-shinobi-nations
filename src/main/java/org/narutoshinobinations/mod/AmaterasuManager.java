package org.narutoshinobinations.mod;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

public final class AmaterasuManager {
    public static final int MAX_FIRE_BLOCKS = 2048;
    private static final Map<UUID, UUID> BURNING_TARGETS = new ConcurrentHashMap<>();
    /** The black flames drawn on whoever burns. */
    private static final Map<UUID, JutsuModelEntity> SHOWN = new ConcurrentHashMap<>();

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
        JutsuModelEntity.at(level, "ots_blast_black", Vec3.atCenterOf(center), 3, 14);
        level.playSound(null, center, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.35F, 0.55F);
        return true;
    }

    public static boolean castTarget(ServerPlayer player) {
        LivingEntity target = findAimedLivingEntity(player, 64.0D);
        if (target == null) {
            player.displayClientMessage(ModText.text("message.amaterasu.no_target"), true);
            return false;
        }

        ignite(target, player.getUUID());
        ServerLevel level = player.serverLevel();
        JutsuModelEntity.at(level, "ots_blast_black", target.getBoundingBox().getCenter(), target.getBbWidth() + 1.2F, 12);
        level.playSound(null, target.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 1.2F, 0.45F);
        return true;
    }

    static void ignite(LivingEntity target, UUID owner) {
        BURNING_TARGETS.put(target.getUUID(), owner);
        target.setSecondsOnFire(12);
        show(target, 40);
    }

    /** Black flames on him in place of the orange ones, for this long or until he no longer burns. */
    static void show(LivingEntity target, int ticks) {
        JutsuModelEntity shown = SHOWN.get(target.getUUID());
        if (shown != null && !shown.isRemoved() && shown.follows(target)) shown.keepAlive(ticks);
        else SHOWN.put(target.getUUID(), JutsuModelEntity.on((ServerLevel) target.level(), "ots_blackfire", target, 1, ticks));
    }

    public static void tick(ServerLevel level) {
        SHOWN.values().removeIf(Entity::isRemoved);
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
            show(target, 40);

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
                for (ServerLevel level : server.getAllLevels()) if (level.getEntity(entry.getKey()) instanceof LivingEntity target) target.clearFire();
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
                        && living.isAlive() && entity != player && !entity.isSpectator() && player.hasLineOfSight(entity),
                0.3F   /* how much the target's box grows */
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
