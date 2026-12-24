package org.narutoshinobinations.mod.client;

import com.eliotlash.mclib.math.IValue;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.keyframe.AnimationPoint;
import software.bernie.geckolib.core.keyframe.BoneAnimation;
import software.bernie.geckolib.core.keyframe.Keyframe;
import software.bernie.geckolib.core.keyframe.KeyframeStack;

final class ShinobiJumpPose {
    private static final ResourceLocation RESOURCE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "animations/shinobi_jump.animation.json");
    private static final String PREFIX = "animation.shinobi_jump.";
    private static final float HIPS = 12;
    private static final Map<AbstractClientPlayer, Jump> JUMPS = new WeakHashMap<>();

    private static final class Jump {
        final long start;
        long brace = -1, landed = -1;
        float forward, side, previousForward, previousSide;
        boolean leftLead;

        Jump(AbstractClientPlayer player, long start) {
            this.start = start;
            // Vary the lead leg while preserving the authored asymmetry.
            leftLead = (player.tickCount & 1) != 0;
        }
    }

    private record Clip(String name, float tick) {}

    private ShinobiJumpPose() {}

    static void start(AbstractClientPlayer player, long tick) {
        JUMPS.put(player, new Jump(player, tick));
    }

    static void clear() {
        JUMPS.clear();
    }

    static void tick(long now) {
        JUMPS.entrySet().removeIf(entry -> {
            var player = entry.getKey();
            var jump = entry.getValue();
            long age = now - jump.start;
            if (age >= 160 || player.isRemoved() || !player.isAlive() || player.isFallFlying()
                    || player.isInWaterOrBubble() || player.getAbilities().flying || player.isPassenger()) return true;

            jump.previousForward = jump.forward;
            jump.previousSide = jump.side;
            double dx = player.getX() - player.xo;
            double dz = player.getZ() - player.zo;
            float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
            float forward = (float) (-dx * Mth.sin(yaw) + dz * Mth.cos(yaw));
            float side = (float) (dx * Mth.cos(yaw) + dz * Mth.sin(yaw));
            jump.forward = Mth.lerp(0.38F, jump.forward, Mth.clamp(forward * 2.25F, -1, 1));
            jump.side = Mth.lerp(0.38F, jump.side, Mth.clamp(side * 2.25F, -1, 1));

            if (age >= 3 && player.onGround() && jump.landed < 0) jump.landed = now;
            if (age >= 6 && jump.brace < 0 && jump.landed < 0 && player.getY() - player.yo < -0.06
                    && groundNear(player)) jump.brace = now;
            return jump.landed >= 0 && now - jump.landed >= 7;
        });
    }

    private static boolean groundNear(AbstractClientPlayer player) {
        Vec3 feet = player.position();
        double reach = Mth.clamp((player.yo - player.getY()) * 4, 1.05, 3.5);
        var ray = new ClipContext(feet, feet.add(0, -reach, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
        return player.level().clip(ray).getType() == HitResult.Type.BLOCK;
    }

    static Runnable apply(AbstractClientPlayer player, PlayerModel<?> model, long now, float partial) {
        Jump jump = JUMPS.get(player);
        if (jump == null) return null;
        var baked = GeckoLibCache.getBakedAnimations().get(RESOURCE);
        if (baked == null) return null;

        float flightTick = (jump.landed < 0 ? now - jump.start + partial : jump.landed - jump.start);
        Clip flight = flight(jump, flightTick);
        Animation air = baked.getAnimation(PREFIX + flight.name());
        float landingTick = jump.landed < 0 ? 0 : now - jump.landed + partial;
        Animation landing = jump.landed < 0 ? null : baked.getAnimation(PREFIX + "landing");
        Animation previousAir = flight.name().equals("brace") && flight.tick() < 2
                ? baked.getAnimation(PREFIX + "air") : null;
        if (air == null) return null;
        Blend pose = new Blend(air, flight.tick(), previousAir, flightTick - 6,
                smooth(flight.tick() / 2), landing, landingTick, smooth(landingTick / 1.25F));
        float weight = landing == null ? 1 : 1 - smooth((landingTick - 4) / 3);
        float steer = 1 - smooth(landingTick / 4);
        float forward = Mth.lerp(partial, jump.previousForward, jump.forward) * steer;
        float side = Mth.lerp(partial, jump.previousSide, jump.side) * steer;

        ModelPart[] parts = {model.body, model.head, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg,
                model.jacket, model.hat, model.rightSleeve, model.leftSleeve, model.rightPants, model.leftPants};
        PartPose[] original = new PartPose[parts.length];
        for (int i = 0; i < parts.length; i++) original[i] = parts[i].storePose();

        float mirror = jump.leftLead ? -1 : 1;
        Vector3f root = pose.motion("root", true, mirror);
        Vector3f torso = pose.motion("body", true, mirror);
        float lift = -pose.motion("root", false, mirror).y;
        Quaternionf hips = orientation(root.x + forward * 0.25F, root.y, root.z - side * 0.27F);
        Quaternionf upper = new Quaternionf(hips).mul(orientation(torso.x, torso.y + side * 0.10F, torso.z));
        for (int i = 0; i < 6; i++) {
            ModelPart part = parts[i];
            String track = bone(i, jump.leftLead);
            Vector3f angles = i == 0 ? new Vector3f() :
                    pose.motion(track, true, mirror);
            if (i == 1) {
                // Head follows the camera, with the authored counter-rotation layered on top.
                angles.x += original[i].xRot * 0.75F;
                angles.y += original[i].yRot * 0.78F;
            }
            float bindY = i < 2 ? 0 : i < 4 ? 2 : HIPS;
            Quaternionf parent = i < 4 ? upper : hips;
            Vector3f pivot = parent.transform(new Vector3f(original[i].x, bindY - HIPS, 0));
            Quaternionf rotation = new Quaternionf(parent).mul(orientation(angles.x, angles.y, angles.z));
            eulerZYX(rotation, angles);
            part.setPos(Mth.lerp(weight, original[i].x, pivot.x),
                    Mth.lerp(weight, original[i].y, pivot.y + HIPS + lift),
                    Mth.lerp(weight, original[i].z, pivot.z));
            part.setRotation(lerpAngle(weight, original[i].xRot, angles.x),
                    lerpAngle(weight, original[i].yRot, angles.y),
                    lerpAngle(weight, original[i].zRot, angles.z));
            parts[i + 6].copyFrom(part);
        }
        float rightKnee = knee(pose, jump.leftLead ? "knee_left" : "knee_right", mirror, weight);
        float leftKnee = knee(pose, jump.leftLead ? "knee_right" : "knee_left", mirror, weight);
        JumpKnees.apply(model, rightKnee, leftKnee);
        if (jump.landed >= 0 && player.onGround()) {
            float foot = Math.max(footHeight(model.rightLeg, rightKnee), footHeight(model.leftLeg, leftKnee));
            float settle = Mth.clamp(24 - foot, -3, 3) * weight * smooth(landingTick / 0.8F);
            for (ModelPart part : parts) part.y += settle;
        }
        return () -> {
            JumpKnees.apply(model, 0, 0);
            for (int i = 0; i < parts.length; i++) parts[i].loadPose(original[i]);
        };
    }

    private static float knee(Blend pose, String name, float mirror, float weight) {
        return Mth.clamp(pose.motion(name, true, mirror).x, 0, 1.75F) * weight;
    }

    private static float footHeight(ModelPart thigh, float bend) {
        Vector3f foot = new Vector3f(0, 6, 0).rotateX(bend).add(0, 6, 0);
        return thigh.y + orientation(thigh.xRot, thigh.yRot, thigh.zRot).transform(foot).y;
    }

    private static Clip flight(Jump jump, float tick) {
        if (tick < 6) return new Clip("takeoff", tick);
        if (jump.brace < 0) return new Clip("air", tick - 6);
        float braceStart = Math.max(6, jump.brace - jump.start);
        return tick < braceStart ? new Clip("air", tick - 6)
                : new Clip("brace", tick - braceStart);
    }

    private static String bone(int index, boolean mirror) {
        return switch (index) {
            case 1 -> "head";
            case 2 -> mirror ? "arm_left" : "arm_right";
            case 3 -> mirror ? "arm_right" : "arm_left";
            case 4 -> mirror ? "leg_left" : "leg_right";
            default -> mirror ? "leg_right" : "leg_left";
        };
    }

    static Quaternionf orientation(float x, float y, float z) {
        return new Quaternionf().rotationZYX(z, y, x);
    }

    /** Inverse of orientation(): JOML 1.10.5's getEulerAnglesZYX does not invert rotationZYX past small angles. */
    static Vector3f eulerZYX(Quaternionf q, Vector3f dest) {
        Matrix3f m = new Matrix3f().set(q);
        return dest.set((float) Math.atan2(m.m12, m.m22), (float) Math.asin(Mth.clamp(-m.m02, -1, 1)), (float) Math.atan2(m.m01, m.m00));
    }

    private record Blend(Animation base, float tick, Animation previousAir, float airTick, float braceWeight,
                         Animation landing, float landingTick, float landingWeight) {
        Vector3f motion(String name, boolean rotation, float mirror) {
            Vector3f result = sample(base, name, tick, rotation);
            if (previousAir != null) result = sample(previousAir, name, airTick, rotation).lerp(result, braceWeight);
            if (landing != null) result.lerp(sample(landing, name, landingTick, rotation), landingWeight);
            return result.set(result.x, result.y * (rotation ? mirror : 1), result.z * mirror);
        }
    }

    static Vector3f sample(Animation animation, String name, float tick, boolean rotation) {
        for (BoneAnimation bone : animation.boneAnimations()) {
            if (!bone.boneName().equals(name)) continue;
            KeyframeStack<Keyframe<IValue>> keys = rotation ? bone.rotationKeyFrames() : bone.positionKeyFrames();
            return new Vector3f(axis(keys.xKeyframes(), tick), axis(keys.yKeyframes(), tick), axis(keys.zKeyframes(), tick));
        }
        return new Vector3f();
    }

    private static float axis(List<Keyframe<IValue>> frames, float tick) {
        double time = Math.max(0, tick);
        float value = 0;
        for (Keyframe<IValue> frame : frames) {
            double end = frame.endValue().get();
            if (time < frame.length()) {
                var point = new AnimationPoint(frame, time, frame.length(), frame.startValue().get(), end);
                return (float) EasingType.lerpWithOverride(point, null);
            }
            time -= frame.length();
            value = (float) end;
        }
        return value;
    }

    static float lerpAngle(float weight, float start, float end) {
        return start + weight * Mth.wrapDegrees((end - start) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
    }

    static float smooth(float value) {
        float t = Mth.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
