package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class NpcCombatMotion {
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2};

    private NpcCombatMotion() {}

    public record Movement(Vec3 from, Vec3 to) {
        public boolean moved() { return !from.equals(to); }
    }

    public static Vec3 findLanding(ServerLevel level, Mob actor, Vec3 desiredFeet, double maxDistance) {
        Vec3 forward = Vec3.directionFromRotation(0, actor.getYRot());
        for (int ring = 0; ring <= 2; ring++) {
            for (int direction = 0; direction < (ring == 0 ? 1 : 8); direction++) {
                Vec3 offset = forward.yRot((float) (-direction * Math.PI / 4)).scale(ring * 0.5);
                for (int height : HEIGHTS) {
                    Vec3 candidate = desiredFeet.add(offset).add(0, height, 0);
                    if (validLanding(level, actor, candidate, maxDistance)) return candidate;
                }
            }
        }
        return null;
    }

    static boolean validLanding(ServerLevel level, Mob actor, Vec3 feet, double maxDistance) {
        if (actor.level() != level || actor.position().distanceToSqr(feet) > maxDistance * maxDistance) return false;
        AABB body = actor.getBoundingBox().move(feet.subtract(actor.position()));
        if (!clearBody(level, actor, body) || !level.getEntities(actor, body, entity -> entity.isAlive()
                && !entity.isSpectator() && entity.isPickable()).isEmpty()) return false;
        double minX = body.minX + 0.001, maxX = body.maxX - 0.001;
        double minZ = body.minZ + 0.001, maxZ = body.maxZ - 0.001;
        return supported(level, actor, feet.x, feet.y, feet.z)
                && supported(level, actor, minX, feet.y, minZ) && supported(level, actor, minX, feet.y, maxZ)
                && supported(level, actor, maxX, feet.y, minZ) && supported(level, actor, maxX, feet.y, maxZ);
    }

    private static boolean supported(ServerLevel level, Mob actor, double x, double y, double z) {
        Double surface = surface(level, actor, new Vec3(x, y + 0.001, z), 0.025);
        return surface != null && Math.abs(surface - y) < 0.024;
    }

    static Double surface(ServerLevel level, Mob actor, Vec3 point, double depth) {
        if (!NpcCombatHit.loaded(level, new AABB(point, point.subtract(0, depth + 1, 0)))) return null;
        double highest = Double.NEGATIVE_INFINITY;
        BlockPos top = BlockPos.containing(point);
        for (int y = top.getY(); y >= Math.floor(point.y - depth) - 1; y--) {
            BlockPos pos = new BlockPos(top.getX(), y, top.getZ());
            var state = level.getBlockState(pos);
            if (hazard(state)) return null;
            for (AABB box : state.getCollisionShape(level, pos, CollisionContext.of(actor)).toAabbs()) {
                AABB shape = box.move(pos);
                if (point.x >= shape.minX && point.x <= shape.maxX && point.z >= shape.minZ
                        && point.z <= shape.maxZ && shape.maxY <= point.y + 1.0E-7) {
                    highest = Math.max(highest, shape.maxY);
                }
            }
            if (highest >= y) break;
        }
        return highest >= point.y - depth ? highest : null;
    }

    static boolean clearBody(ServerLevel level, Mob actor, AABB body) {
        if (!NpcCombatHit.loaded(level, body.inflate(1)) || level.getBlockCollisions(actor, body).iterator().hasNext()) return false;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(body.minX, body.minY, body.minZ),
                BlockPos.containing(body.maxX, body.maxY, body.maxZ))) {
            if (hazard(level.getBlockState(pos))) return false;
        }
        return true;
    }

    private static boolean hazard(net.minecraft.world.level.block.state.BlockState state) {
        return !state.getFluidState().isEmpty() || state.is(BlockTags.FIRE) || state.is(Blocks.CACTUS)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.WITHER_ROSE)
                || state.is(BlockTags.CAMPFIRES);
    }

    public static Movement teleport(ServerLevel level, Mob actor, Vec3 exactFeet, double maxDistance) {
        Vec3 from = actor.position();
        if (!validLanding(level, actor, exactFeet, maxDistance)) return new Movement(from, from);
        actor.getNavigation().stop();
        actor.teleportTo(exactFeet.x, exactFeet.y, exactFeet.z);
        actor.setDeltaMovement(Vec3.ZERO);
        actor.fallDistance = 0;
        return new Movement(from, actor.position());
    }

    public static Movement dash(ServerLevel level, Mob actor, Vec3 movement) {
        Vec3 from = actor.position();
        if (actor.level() != level || !Double.isFinite(movement.lengthSqr())) return new Movement(from, from);
        int steps = (int) Math.ceil(movement.length() / 0.25);
        AABB body = actor.getBoundingBox();
        Vec3 last = from;
        for (int step = 1; step <= steps; step++) {
            Vec3 offset = movement.scale((double) step / steps);
            if (!clearBody(level, actor, body.move(offset))) break;
            last = from.add(offset);
        }
        actor.getNavigation().stop();
        actor.setPos(last.x, last.y, last.z);
        return new Movement(from, last);
    }
}
