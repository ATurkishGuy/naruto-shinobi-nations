package org.narutoshinobinations.mod;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class NpcCombatHit {
    private NpcCombatHit() {}

    public record Contact(Vec3 position, LivingEntity target) {}

    public static List<LivingEntity> candidates(ServerLevel level, AABB bounds, Predicate<LivingEntity> eligible) {
        return level.getEntitiesOfClass(LivingEntity.class, bounds, eligible);
    }

    static boolean loaded(ServerLevel level, AABB bounds) {
        if (bounds.minY < level.getMinBuildHeight() || bounds.maxY > level.getMaxBuildHeight()
                || !level.getWorldBorder().isWithinBounds(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ))
                || !level.getWorldBorder().isWithinBounds(BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ))) return false;
        for (int x = Mth.floor(bounds.minX) >> 4; x <= Mth.floor(bounds.maxX) >> 4; x++) {
            for (int z = Mth.floor(bounds.minZ) >> 4; z <= Mth.floor(bounds.maxZ) >> 4; z++) {
                if (!level.hasChunk(x, z)) return false;
            }
        }
        return true;
    }

    static boolean legal(NarutoNpcEntity owner, LivingEntity target) {
        return owner.level() instanceof ServerLevel level && target != owner && target.level() == level
                && target.isAlive() && !target.isRemoved() && target.attackable() && !target.isSpectator()
                && !(target instanceof Player player && player.getAbilities().instabuild)
                && loaded(level, target.getBoundingBox()) && !owner.isAlliedTo(target)
                && !owner.protectsCombatTarget(target);
    }

    static boolean pointRay(NarutoNpcEntity owner, Vec3 from, Vec3 to) {
        ServerLevel level = (ServerLevel) owner.level();
        return loaded(level, new AABB(from, to).inflate(1.0E-6))
                && level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, owner)).getType() == HitResult.Type.MISS;
    }

    static boolean eyes(NarutoNpcEntity owner, LivingEntity target) {
        return pointRay(owner, owner.getEyePosition(), target.getEyePosition());
    }

    static Vec3 closest(AABB box, Vec3 point) {
        return new Vec3(Mth.clamp(point.x, box.minX, box.maxX), Mth.clamp(point.y, box.minY, box.maxY),
                Mth.clamp(point.z, box.minZ, box.maxZ));
    }

    private static double time(Vec3 from, Vec3 to, AABB box) {
        Vec3 delta = to.subtract(from);
        double enter = 0, exit = 1;
        for (net.minecraft.core.Direction.Axis axis : net.minecraft.core.Direction.Axis.values()) {
            double start = from.get(axis), step = delta.get(axis);
            double min = box.min(axis), max = box.max(axis);
            if (Math.abs(step) < 1.0E-9) {
                if (start < min || start > max) return Double.POSITIVE_INFINITY;
                continue;
            }
            double a = (min - start) / step, b = (max - start) / step;
            enter = Math.max(enter, Math.min(a, b));
            exit = Math.min(exit, Math.max(a, b));
            if (enter > exit) return Double.POSITIVE_INFINITY;
        }
        return enter;
    }

    static double firstBlock(NarutoNpcEntity owner, Vec3 from, Vec3 to, Vec3 half) {
        ServerLevel level = (ServerLevel) owner.level();
        AABB bounds = new AABB(from, to).inflate(half.x, half.y, half.z);
        // Shapes can extend into the next block, as fences and walls do.
        if (!loaded(level, bounds.inflate(1))) return 0;
        double first = Double.POSITIVE_INFINITY;
        CollisionContext context = CollisionContext.of(owner);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(bounds.minX - 1, bounds.minY - 1, bounds.minZ - 1),
                BlockPos.containing(bounds.maxX + 1, bounds.maxY + 1, bounds.maxZ + 1))) {
            for (AABB box : level.getBlockState(pos).getCollisionShape(level, pos, context).toAabbs()) {
                first = Math.min(first, time(from, to, box.move(pos).inflate(half.x, half.y, half.z)));
            }
        }
        return first;
    }

    static Contact sweep(NpcMoveController controller, Vec3 from, Vec3 to, Vec3 half) {
        NarutoNpcEntity owner = controller.owner();
        double block = firstBlock(owner, from, to, half);
        AABB bounds = new AABB(from, to).inflate(half.x + 1.0E-7, half.y + 1.0E-7, half.z + 1.0E-7);
        record Timed(double time, LivingEntity entity) {}
        Timed hit = candidates(controller.level(), bounds, target -> legal(owner, target)).stream()
                .map(target -> new Timed(time(from, to, target.getBoundingBox().inflate(half.x, half.y, half.z)), target))
                .filter(candidate -> candidate.time() + 1.0E-8 < block)
                .filter(candidate -> pointRay(owner, from, closest(candidate.entity().getBoundingBox(),
                        from.lerp(to, candidate.time()))))
                .min(Comparator.comparingDouble(Timed::time).thenComparingInt(candidate -> candidate.entity().getId()))
                .orElse(null);
        if (hit != null) return new Contact(from.lerp(to, hit.time()), hit.entity());
        return Double.isFinite(block) ? new Contact(from.lerp(to, block), null) : null;
    }

    static float damage(NpcMoveController controller, NpcMoveController.ComboToken token, LivingEntity target, float raw) {
        if (!controller.validEncounter() || !legal(controller.owner(), target)) return 0;
        float reserved = token.reserve(target.getUUID(), raw);
        if (reserved <= 0) return 0;
        boolean accepted = false;
        try {
            accepted = target.hurt(controller.level().damageSources().mobAttack(controller.owner()), reserved);
            return accepted ? reserved : 0;
        } finally {
            if (!accepted) token.release(target.getUUID(), reserved);
        }
    }

    static boolean control(NpcMoveController controller, NpcMoveController.ComboToken token,
                           LivingEntity target, MobEffect effect, int ticks) {
        if (!controller.validEncounter() || !legal(controller.owner(), target)) return false;
        long now = controller.now();
        long previous = target.getPersistentData().getLong("NsnNpcControlUntil");
        if (now < previous || now < token.nextControl(target.getUUID())) return false;
        long next = now + ticks + 20;
        target.getPersistentData().putLong("NsnNpcControlUntil", next);
        if (target.addEffect(new MobEffectInstance(effect, ticks, 0, false, false, true), controller.owner())) {
            token.controlUntil(target.getUUID(), next);
            return true;
        }
        target.getPersistentData().putLong("NsnNpcControlUntil", previous);
        return false;
    }
}
