package org.narutoshinobinations.mod;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Shared, contact-driven client/server movement for water, walls and ceilings. */
public final class ChakraWalkPhysics {
    private static final int SURFACE_GRACE_TICKS = 2;
    private static final int AIRBORNE_CAMERA_TICKS = 40;
    private static final int JUMP_REATTACH_DELAY = 5;
    private static final double CONTACT_PROBE = 0.105D;
    private static final double TRANSITION_PROBE = 0.18D;
    private static final double ADHESION_SPEED = 0.105D;
    private static final double EDGE_SCAN_STEP = 0.08D;
    private static final double MAX_EDGE_LOOKAHEAD = 4.0D;
    private static final double TOP_WRAP_SPEED = 0.42D;
    private static final Map<Player, SurfaceAttachment> SURFACE_ATTACHMENTS = new WeakHashMap<>();
    private static final Map<Player, AirborneLock> AIRBORNE_LOCKS = new WeakHashMap<>();
    private static final Map<Player, EdgeWrap> EDGE_WRAPS = new WeakHashMap<>();
    private static final Map<Player, Integer> FORCED_DESCENTS = new WeakHashMap<>();

    private ChakraWalkPhysics() { }

    public static MovementMode apply(Player player) {
        if (player.isSpectator() || player.getAbilities().flying || player.isPassenger()) {
            reset(player);
            return MovementMode.NONE;
        }

        AirborneLock airborne = AIRBORNE_LOCKS.get(player);
        if (airborne != null) {
            Direction landed = findLandingSurface(player, airborne);
            if (landed != null) {
                AIRBORNE_LOCKS.remove(player);
                SURFACE_ATTACHMENTS.put(player, new SurfaceAttachment(landed, 0));
            } else if (airborne.remainingTicks() > 1) {
                player.setNoGravity(false);
                player.setOnGround(false);
                AIRBORNE_LOCKS.put(player, new AirborneLock(airborne.orientation(),
                        Math.max(0, airborne.ignoreTicks() - 1), airborne.remainingTicks() - 1));
                return MovementMode.AIRBORNE;
            } else {
                AIRBORNE_LOCKS.remove(player);
                SURFACE_ATTACHMENTS.remove(player);
                player.setNoGravity(false);
                return MovementMode.NONE;
            }
        }

        Double waterSurface = findWaterSurface(player);
        if (waterSurface != null && !player.isShiftKeyDown() && shouldStandOnWater(player, waterSurface)) {
            player.setNoGravity(false);
            Vec3 movement = player.getDeltaMovement();
            if (Math.abs(player.getY() - waterSurface) > 0.001D) {
                player.setPos(player.getX(), waterSurface, player.getZ());
            }
            player.setDeltaMovement(movement.x, 0.0D, movement.z);
            player.setOnGround(true);
            player.fallDistance = 0.0F;
            SURFACE_ATTACHMENTS.put(player, new SurfaceAttachment(Direction.DOWN, 0));
            return MovementMode.WATER;
        }

        Direction surface = resolveSurfaceDirection(player);
        if (surface == Direction.DOWN) {
            EdgeWrap wrap = EDGE_WRAPS.get(player);
            if (wrap != null && hasMovementInput(player)) {
                applyTopWrapMovement(player, wrap);
                return MovementMode.WALL;
            }
            player.setNoGravity(false);
            return MovementMode.NONE;
        }
        if (surface != null) {
            applySurfaceMovement(player, surface);
            return surface == Direction.UP ? MovementMode.CEILING : MovementMode.WALL;
        }

        player.setNoGravity(false);
        SURFACE_ATTACHMENTS.remove(player);
        return MovementMode.NONE;
    }

    /** Launches away from the contacted wall/ceiling and lets normal gravity take over. */
    public static boolean beginSurfaceJump(Player player) {
        return beginSurfaceJump(player, 1.0D);
    }

    public static boolean beginSurfaceJump(Player player, double jumpMultiplier) {
        SurfaceAttachment attachment = SURFACE_ATTACHMENTS.get(player);
        if (attachment == null || attachment.direction() == Direction.DOWN
                || AIRBORNE_LOCKS.containsKey(player)
                || !touchesSurface(player, attachment.direction(), TRANSITION_PROBE)) return false;
        double orbFactor = player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                ? JuubiOrbManager.factor(serverPlayer) : clientOrbJumpFactor();
        if (orbFactor == 0) return false;

        Direction surface = attachment.direction();
        Vec3 normal = directionVector(surface);
        Vec3 movement = player.getDeltaMovement();
        Vec3 tangent = movement.subtract(normal.scale(movement.dot(normal)));
        double jumpEffect = player.hasEffect(net.minecraft.world.effect.MobEffects.JUMP)
                ? 0.1D * (player.getEffect(net.minecraft.world.effect.MobEffects.JUMP).getAmplifier() + 1) : 0.0D;
        double impulse = Math.max(0.42D, (0.42D + jumpEffect) * Math.max(1.0D, jumpMultiplier));
        if (surface == Direction.UP) {
            // A ceiling jump is an intentional downward launch, not a gravity-driven fall.
            // Keep a strong minimum and scale the instantaneous speed with the same Jump
            // skill multiplier used by ordinary trained jumps.
            impulse = Math.max(0.90D,
                    (0.42D + jumpEffect) * Math.max(1.0D, jumpMultiplier) * 2.0D);
        }
        player.setDeltaMovement(tangent.add(normal.scale(-impulse * orbFactor)));
        player.setOnGround(false);
        player.setNoGravity(false);
        player.fallDistance = 0.0F;
        SURFACE_ATTACHMENTS.remove(player);
        EDGE_WRAPS.remove(player);
        FORCED_DESCENTS.remove(player);
        AIRBORNE_LOCKS.put(player,
                new AirborneLock(surface, JUMP_REATTACH_DELAY, AIRBORNE_CAMERA_TICKS));
        return true;
    }

    private static double clientOrbJumpFactor() {
        Double factor = net.minecraftforge.fml.DistExecutor.unsafeCallWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> org.narutoshinobinations.mod.client.ClientJuubiOrbs.remainingFactor());
        return factor == null ? 1.0D : factor;
    }

    public static Direction attachedDirection(Player player) {
        AirborneLock airborne = AIRBORNE_LOCKS.get(player);
        if (airborne != null) return airborne.orientation();
        SurfaceAttachment attachment = SURFACE_ATTACHMENTS.get(player);
        return attachment == null ? null : attachment.direction();
    }

    public static Direction visualDirection(Player player) {
        Direction direction = attachedDirection(player);
        return direction == Direction.DOWN ? null : direction;
    }

    public static Direction findWallDirection(Player player) {
        Direction direction = attachedDirection(player);
        return direction != null && direction.getAxis().isHorizontal() ? direction : null;
    }

    public static void reset(Player player) {
        player.setNoGravity(false);
        SURFACE_ATTACHMENTS.remove(player);
        AIRBORNE_LOCKS.remove(player);
        EDGE_WRAPS.remove(player);
        FORCED_DESCENTS.remove(player);
    }

    private static void applySurfaceMovement(Player player, Direction surface) {
        player.setNoGravity(true);
        player.setOnGround(false);
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED) * 2.16D;
        Vec3 normal = directionVector(surface);
        Integer descentTicks = FORCED_DESCENTS.get(player);
        if (descentTicks != null) {
            if (descentTicks <= 1 || !hasMovementInput(player)) FORCED_DESCENTS.remove(player);
            else FORCED_DESCENTS.put(player, descentTicks - 1);
        }
        if (player.level().isClientSide) {
            Vec3 intent = surfaceIntent(player, surface);
            player.setDeltaMovement(intent.scale(speed).add(normal.scale(ADHESION_SPEED)));
        } else {
            Vec3 movement = player.getDeltaMovement();
            Vec3 tangent = movement.subtract(normal.scale(movement.dot(normal)));
            player.setDeltaMovement(tangent.add(normal.scale(ADHESION_SPEED)));
        }
        player.fallDistance = 0.0F;
    }

    private static void applyTopWrapMovement(Player player, EdgeWrap wrap) {
        player.setNoGravity(true);
        player.setOnGround(false);
        Vec3 across = directionVector(wrap.originWall());
        Vec3 side = new Vec3(-across.z, 0.0D, across.x);
        double forward = Math.max(0.0D, player.zza);
        double lateral = Math.abs(player.xxa) < 0.05F ? 0.0D : player.xxa;
        Vec3 movement = across.scale(TOP_WRAP_SPEED * Math.max(0.35D, forward))
                .subtract(side.scale(TOP_WRAP_SPEED * lateral * 0.65D))
                .add(0.0D, -ADHESION_SPEED, 0.0D);
        player.setDeltaMovement(movement);
        player.fallDistance = 0.0F;
    }

    private static Direction resolveSurfaceDirection(Player player) {
        SurfaceAttachment previous = SURFACE_ATTACHMENTS.get(player);
        Direction preferred = previous == null ? null : previous.direction();

        EdgeWrap wrap = EDGE_WRAPS.get(player);
        if (wrap != null) {
            Direction oppositeFace = wrap.originWall().getOpposite();
            if (hasMovementInput(player) && touchesSurface(player, oppositeFace, 0.26D)) {
                EDGE_WRAPS.remove(player);
                FORCED_DESCENTS.put(player, 24);
                SURFACE_ATTACHMENTS.put(player, new SurfaceAttachment(oppositeFace, 0));
                return oppositeFace;
            }
            if (wrap.remainingTicks() <= 1 || !hasMovementInput(player)) EDGE_WRAPS.remove(player);
            else {
                EDGE_WRAPS.put(player, new EdgeWrap(wrap.originWall(), wrap.remainingTicks() - 1));
                if (preferred == Direction.DOWN) return Direction.DOWN;
            }
        }

        if (preferred != null && preferred.getAxis().isHorizontal()
                && surfaceIntent(player, preferred).y > 0.12D) {
            double edgeRise = findUpcomingTopEdge(player, preferred);
            if (edgeRise >= 0.0D) {
                if (edgeRise > 0.001D) {
                    player.setPos(player.getX(), player.getY() + edgeRise, player.getZ());
                }
                EDGE_WRAPS.put(player, new EdgeWrap(preferred, 100));
                SURFACE_ATTACHMENTS.put(player, new SurfaceAttachment(Direction.DOWN, 0));
                return Direction.DOWN;
            }
        }

        if (preferred != null && preferred.getAxis().isHorizontal()
                && surfaceIntent(player, preferred).y > 0.12D
                && touchesSurface(player, Direction.DOWN, TRANSITION_PROBE)) {
            EDGE_WRAPS.put(player, new EdgeWrap(preferred, 100));
            SURFACE_ATTACHMENTS.put(player, new SurfaceAttachment(Direction.DOWN, 0));
            return Direction.DOWN;
        }
        Direction transition = findTransitionSurface(player, preferred);
        if (transition != null) {
            SURFACE_ATTACHMENTS.put(player, new SurfaceAttachment(transition, 0));
            return transition;
        }
        if (preferred != null && touchesSurface(player, preferred, CONTACT_PROBE)) {
            SURFACE_ATTACHMENTS.put(player, new SurfaceAttachment(preferred, 0));
            return preferred;
        }
        Direction found = findAnySurface(player, preferred);
        if (found != null) {
            if (found == Direction.DOWN && preferred != null && preferred.getAxis().isHorizontal()
                    && surfaceIntent(player, preferred).y > 0.12D) {
                EDGE_WRAPS.put(player, new EdgeWrap(preferred, 100));
            }
            SURFACE_ATTACHMENTS.put(player, new SurfaceAttachment(found, 0));
            return found;
        }
        if (previous != null && previous.direction() != Direction.DOWN
                && previous.missedTicks() < SURFACE_GRACE_TICKS && hasMovementInput(player)) {
            SURFACE_ATTACHMENTS.put(player,
                    new SurfaceAttachment(previous.direction(), previous.missedTicks() + 1));
            return previous.direction();
        }
        return null;
    }

    private static Direction findTransitionSurface(Player player, Direction current) {
        if (current == null || !hasMovementInput(player)) return null;
        Vec3 intent = surfaceIntent(player, current);
        Direction best = null;
        double bestDot = 0.12D;
        for (Direction candidate : Direction.values()) {
            if (candidate == current || candidate == current.getOpposite()) continue;
            double dot = intent.dot(directionVector(candidate));
            if (dot > bestDot && touchesSurface(player, candidate, TRANSITION_PROBE)) {
                best = candidate;
                bestDot = dot;
            }
        }
        return best;
    }

    private static Direction findAnySurface(Player player, Direction excluded) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (direction != excluded && touchesSurface(player, direction, CONTACT_PROBE)) return direction;
        }
        if (excluded != Direction.UP && touchesSurface(player, Direction.UP, CONTACT_PROBE)) return Direction.UP;
        if ((player.onGround() || player.verticalCollision)
                && touchesSurface(player, Direction.DOWN, CONTACT_PROBE)) return Direction.DOWN;
        return null;
    }

    private static Direction findLandingSurface(Player player, AirborneLock airborne) {
        for (Direction direction : Direction.values()) {
            if (airborne.ignoreTicks() > 0 && direction == airborne.orientation()) continue;
            if (touchesSurface(player, direction, TRANSITION_PROBE)) return direction;
        }
        return null;
    }

    private static boolean touchesSurface(Player player, Direction direction, double distance) {
        Vec3 offset = directionVector(direction).scale(distance);
        return !player.level().noCollision(player, player.getBoundingBox().move(offset));
    }

    private static double findUpcomingTopEdge(Player player, Direction wall) {
        double speed = Math.max(0.25D, player.getAttributeValue(Attributes.MOVEMENT_SPEED) * 2.16D);
        double lookahead = Math.min(MAX_EDGE_LOOKAHEAD,
                Math.max(0.35D, speed + Math.max(0.0D, player.getDeltaMovement().y) + 0.30D));
        Vec3 wallProbe = directionVector(wall).scale(CONTACT_PROBE);
        Vec3 floorProbe = directionVector(Direction.DOWN).scale(TRANSITION_PROBE);
        for (double rise = 0.0D; rise <= lookahead; rise += EDGE_SCAN_STEP) {
            Vec3 upward = new Vec3(0.0D, rise, 0.0D);
            boolean stillBesideWall = !player.level().noCollision(player,
                    player.getBoundingBox().move(upward.add(wallProbe)));
            boolean topBelow = !player.level().noCollision(player,
                    player.getBoundingBox().move(upward.add(floorProbe)));
            if (!stillBesideWall && topBelow
                    && player.level().noCollision(player, player.getBoundingBox().move(upward))) {
                return rise;
            }
        }
        return -1.0D;
    }

    private static Vec3 surfaceIntent(Player player, Direction surface) {
        if (player.isShiftKeyDown() && surface.getAxis().isHorizontal()) return new Vec3(0.0D, -1.0D, 0.0D);
        double forwardInput = Math.abs(player.zza) < 0.05F ? 0.0D : player.zza;
        double leftInput = Math.abs(player.xxa) < 0.05F ? 0.0D : player.xxa;
        if (forwardInput == 0.0D && leftInput == 0.0D) return Vec3.ZERO;
        Vec3 normal = directionVector(surface);
        if (surface.getAxis().isHorizontal() && FORCED_DESCENTS.containsKey(player)
                && forwardInput > 0.0D) {
            Vec3 side = new Vec3(-normal.z, 0.0D, normal.x);
            Vec3 descending = new Vec3(0.0D, -forwardInput, 0.0D).subtract(side.scale(leftInput));
            return descending.lengthSqr() > 1.0D ? descending.normalize() : descending;
        }
        Vec3 surfaceUp = normal.scale(-1.0D);
        Vec3 look = player.getLookAngle();
        Vec3 forward = look.subtract(normal.scale(look.dot(normal)));
        if (forward.lengthSqr() < 0.0025D) forward = fallbackTangent(normal);
        else forward = forward.normalize();
        Vec3 right = forward.cross(surfaceUp);
        if (right.lengthSqr() < 0.0025D) right = fallbackTangent(normal);
        else right = right.normalize();
        Vec3 desired = forward.scale(forwardInput).subtract(right.scale(leftInput));
        return desired.lengthSqr() > 1.0D ? desired.normalize() : desired;
    }

    private static Vec3 fallbackTangent(Vec3 normal) {
        Vec3 axis = Math.abs(normal.y) < 0.9D ? new Vec3(0.0D, 1.0D, 0.0D) : new Vec3(0.0D, 0.0D, 1.0D);
        return axis.subtract(normal.scale(axis.dot(normal))).normalize();
    }

    private static Vec3 directionVector(Direction direction) {
        return new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
    }

    private static boolean hasMovementInput(Player player) {
        return Math.abs(player.zza) > 0.05F || Math.abs(player.xxa) > 0.05F || player.isShiftKeyDown();
    }

    private static Double findWaterSurface(Player player) {
        int feet = net.minecraft.util.Mth.floor(player.getY());
        double half = Math.max(0.18D, Math.min(0.46D, player.getBbWidth() * 0.42D));
        double[][] samples = {{0.0D, 0.0D}, {half, half}, {half, -half}, {-half, half}, {-half, -half}};
        Double best = null;
        for (double[] sample : samples) {
            int x = net.minecraft.util.Mth.floor(player.getX() + sample[0]);
            int z = net.minecraft.util.Mth.floor(player.getZ() + sample[1]);
            for (int y = feet + 8; y >= feet - 6; y--) {
                BlockPos water = new BlockPos(x, y, z);
                var fluid = player.level().getFluidState(water);
                if (fluid.is(FluidTags.WATER) && !player.level().getFluidState(water.above()).is(FluidTags.WATER)) {
                    double surface = y + fluid.getHeight(player.level(), water);
                    if (best == null || surface > best) best = surface;
                    break;
                }
            }
        }
        return best;
    }

    private static boolean shouldStandOnWater(Player player, double surfaceY) {
        Vec3 movement = player.getDeltaMovement();
        if (movement.y > 0.08D && player.getY() >= surfaceY - 0.05D) return false;
        double nextY = player.getY() + movement.y;
        boolean touchingOrInside = player.getY() <= surfaceY + 0.82D && player.getY() >= surfaceY - 6.5D;
        boolean crossesSurfaceThisTick = movement.y <= 0.0D && player.getY() > surfaceY && nextY <= surfaceY + 0.35D;
        return touchingOrInside || crossesSurfaceThisTick;
    }

    public enum MovementMode { NONE, WATER, WALL, CEILING, AIRBORNE }
    private record SurfaceAttachment(Direction direction, int missedTicks) { }
    private record AirborneLock(Direction orientation, int ignoreTicks, int remainingTicks) { }
    private record EdgeWrap(Direction originWall, int remainingTicks) { }
}
