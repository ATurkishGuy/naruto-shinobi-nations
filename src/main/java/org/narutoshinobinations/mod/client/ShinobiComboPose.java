package org.narutoshinobinations.mod.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.core.animation.Animation;

/**
 * The bare-hand combo's blows on the player model (user, 3 Dec 2026: "7-8 blow combos, the elbows bend, the body
 * moves"): each blow is one animation of shinobi_combo.animation.json (made by assets-source/combo/make_combo.py), read
 * the way the anime jump reads its file, with the elbows and knees folding the real skin (JumpKnees).
 */
public final class ShinobiComboPose {
    private static final ResourceLocation RESOURCE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "animations/shinobi_combo.animation.json");
    private static final String PREFIX = "animation.shinobi_combo.c";
    private static final float HIPS = 12;
    private static final float FADE = 3;   // ticks back to the plain pose after the last blow
    private static final Map<AbstractClientPlayer, Blow> BLOWS = new WeakHashMap<>();

    private record Blow(int set, int step, long start) {}

    // LIMBS-BEGIN (written by assets-source/combo/make_combo.py)
    public static final String[] LIMBS = {"LRLRLR", "rrllrr", "LRlrl", "RLRRLR", "rlRrr", "RLRRL", "LRRr", "lrrR", "rL", "rR", "rR", "rrr", "RLr", "LrR", "RR", "lr", "Rl", "RrR", "R", "Rr", "r", "rlR"};
    public static final int[][] AIMS = {{6, 7, 0, 71, -27, -12}, {4, -2, -21, 22, -48, -1}, {6, 2, 14, 18, 0}, {2, 2, 0, 59, -32, 6}, {-38, -5, 6, 1, 0}, {2, -43, -62, -9, -33}, {6, -4, 7, -6}, {22, -2, -40, -40}, {-50, -54}, {25, -29}, {-59, 49}, {5, -6, -40}, {10, 0, 10}, {-10, -10, 78}, {5, 2}, {-40, 20}, {10, 22}, {59, 59, 86}, {10}, {-14, -6}, {5}, {20, -40, 10}};
    // LIMBS-END

    /** The limb a blow strikes with: 'R'/'L' an arm, 'r'/'l' a leg. */
    public static char limb(int set, int step) {
        String blows = LIMBS[Math.floorMod(set, LIMBS.length)];
        return blows.charAt(Math.floorMod(step, blows.length()));
    }

    /** Degrees the striking limb points above (+) or below (-) the horizontal at the hit. */
    public static int aim(int set, int step) {
        int[] blows = AIMS[Math.floorMod(set, AIMS.length)];
        return blows[Math.floorMod(step, blows.length)];
    }

    private ShinobiComboPose() {}

    static void start(AbstractClientPlayer player, int set, int step, long now) {
        if (!org.narutoshinobinations.mod.ModClientConfig.COMBO_ANIMATION.get()) return;   // turned off in the Animations settings
        BLOWS.put(player, new Blow(set, step, now));
    }

    static void clear() {
        BLOWS.clear();
    }

    static void tick(long now) {
        BLOWS.entrySet().removeIf(entry -> entry.getKey().isRemoved() || now - entry.getValue().start() > 40);
    }

    static Runnable apply(AbstractClientPlayer player, PlayerModel<?> model, long now, float partial) {
        return apply(player, model, now, partial, false);
    }

    /**
     * The local player's own fists in first person (the arms of a spare model posed by the same blow, the elbows folding
     * too); the whole-body turn and hop stay out, the camera does not spin. True when it drew them.
     */
    static boolean renderFirstPerson(net.minecraftforge.client.event.RenderHandEvent event, long now) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null || !BLOWS.containsKey(player) || !player.getMainHandItem().isEmpty()
                || player.isSpectator() || player.isInvisible()) return false;
        boolean slim = player.getModelName().equals("slim");
        PlayerModel<AbstractClientPlayer> model = firstPersonModel(slim);
        for (ModelPart part : new ModelPart[] {model.body, model.head, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg,
                model.jacket, model.hat, model.rightSleeve, model.leftSleeve, model.rightPants, model.leftPants}) part.resetPose();
        boolean offhandItem = !player.getOffhandItem().isEmpty();
        if (event.getHand() == net.minecraft.world.InteractionHand.OFF_HAND && offhandItem) return false;   // the shield or torch stays drawn
        Runnable restore = apply(player, model, now, event.getPartialTick(), true);
        Blow blow = BLOWS.get(player);
        char limb = blow == null ? 'R' : limb(blow.set(), blow.step());
        if (restore == null) return false;
        event.setCanceled(true);
        if (event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) {
            var pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(0, -0.1, 0);   // the model's shoulder line (2 px under its pivot) lands ~0.23 under the eye, as on the body
            pose.scale(-1, -1, 1);   // model space to view space as the entity renderer does it: the right arm on the right
            var consumer = event.getMultiBufferSource().getBuffer(
                    net.minecraft.client.renderer.RenderType.entityCutoutNoCull(player.getSkinTextureLocation()));
            int light = event.getPackedLight(), overlay = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
            model.rightArm.render(pose, consumer, light, overlay);
            if (!offhandItem) model.leftArm.render(pose, consumer, light, overlay);
            if (player.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.RIGHT_SLEEVE)) model.rightSleeve.render(pose, consumer, light, overlay);
            if (!offhandItem && player.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.LEFT_SLEEVE)) model.leftSleeve.render(pose, consumer, light, overlay);
            if (limb == 'r' || limb == 'l') {   // a kick: the leg swings up into view (user, 3 Dec: "the kick does not read")
                // the real hip is ~0.85 under the eye, out of sight; it is drawn 0.4 higher and a little ahead, as the arms are
                pose.translate(0, -0.4, -0.15);
                boolean right = limb == 'r';
                (right ? model.rightLeg : model.leftLeg).render(pose, consumer, light, overlay);
                if (player.isModelPartShown(right ? net.minecraft.world.entity.player.PlayerModelPart.RIGHT_PANTS_LEG
                        : net.minecraft.world.entity.player.PlayerModelPart.LEFT_PANTS_LEG)) (right ? model.rightPants : model.leftPants).render(pose, consumer, light, overlay);
            }
            pose.popPose();
        }
        restore.run();
        return true;
    }

    private static PlayerModel<AbstractClientPlayer> steve, alex;

    private static PlayerModel<AbstractClientPlayer> firstPersonModel(boolean slim) {
        if (slim && alex == null) alex = new PlayerModel<>(net.minecraft.client.model.geom.builders.LayerDefinition.create(
                PlayerModel.createMesh(net.minecraft.client.model.geom.builders.CubeDeformation.NONE, true), 64, 64).bakeRoot(), true);
        if (!slim && steve == null) steve = new PlayerModel<>(net.minecraft.client.model.geom.builders.LayerDefinition.create(
                PlayerModel.createMesh(net.minecraft.client.model.geom.builders.CubeDeformation.NONE, false), 64, 64).bakeRoot(), false);
        return slim ? alex : steve;
    }

    private static Runnable apply(AbstractClientPlayer player, PlayerModel<?> model, long now, float partial, boolean firstPerson) {
        Blow blow = BLOWS.get(player);
        if (blow == null) return null;
        var baked = GeckoLibCache.getBakedAnimations().get(RESOURCE);
        Animation clip = baked == null ? null : baked.getAnimation(PREFIX + (blow.set() + 1) + "_hit" + (blow.step() + 1));
        if (clip == null) return null;
        float tick = now - blow.start() + partial;
        float length = (float) clip.length();
        if (tick > length + FADE) return null;
        float weight = ShinobiJumpPose.smooth(tick / 1.2F) * (1 - ShinobiJumpPose.smooth((tick - length) / FADE));

        ModelPart[] parts = {model.body, model.head, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg,
                model.jacket, model.hat, model.rightSleeve, model.leftSleeve, model.rightPants, model.leftPants};
        String[] bones = {"body", "head", "arm_right", "arm_left", "leg_right", "leg_left"};
        PartPose[] original = new PartPose[parts.length];
        for (int i = 0; i < parts.length; i++) original[i] = parts[i].storePose();

        Vector3f root = ShinobiJumpPose.sample(clip, "root", tick, true);
        Vector3f torso = ShinobiJumpPose.sample(clip, "body", tick, true);
        float lift = firstPerson ? 0 : -ShinobiJumpPose.sample(clip, "root", tick, false).y;
        Quaternionf hips = firstPerson ? new Quaternionf() : ShinobiJumpPose.orientation(root.x, root.y, root.z);
        Quaternionf upper = new Quaternionf(hips).mul(ShinobiJumpPose.orientation(torso.x, torso.y, torso.z));
        for (int i = 0; i < 6; i++) {
            ModelPart part = parts[i];
            boolean guardArms = firstPerson && (i == 2 || i == 3) && Character.isLowerCase(limb(blow.set(), blow.step()));
            Vector3f angles = i == 0 ? new Vector3f() : ShinobiJumpPose.sample(clip, bones[i], guardArms ? 0 : tick, true);
            if (i == 1) {   // the head keeps looking where the camera looks
                angles.x += original[i].xRot;
                angles.y += original[i].yRot;
            }
            float bindY = i < 2 ? 0 : i < 4 ? 2 : HIPS;
            Quaternionf parent = i < 4 ? upper : hips;
            Vector3f pivot = parent.transform(new Vector3f(original[i].x, bindY - HIPS, 0));
            Quaternionf rotation = new Quaternionf(parent).mul(ShinobiJumpPose.orientation(angles.x, angles.y, angles.z));
            rotation.getEulerAnglesZYX(angles);
            part.setPos(Mth.lerp(weight, original[i].x, pivot.x),
                    Mth.lerp(weight, original[i].y, pivot.y + HIPS + lift),
                    Mth.lerp(weight, original[i].z, pivot.z));
            part.setRotation(ShinobiJumpPose.lerpAngle(weight, original[i].xRot, angles.x),
                    ShinobiJumpPose.lerpAngle(weight, original[i].yRot, angles.y),
                    ShinobiJumpPose.lerpAngle(weight, original[i].zRot, angles.z));
            parts[i + 6].copyFrom(part);
        }
        JumpKnees.apply(model, bend(clip, "knee_right", tick, weight), bend(clip, "knee_left", tick, weight));
        JumpKnees.applyElbows(model, bend(clip, "elbow_right", tick, weight), bend(clip, "elbow_left", tick, weight));
        return () -> {
            JumpKnees.apply(model, 0, 0);
            JumpKnees.applyElbows(model, 0, 0);
            for (int i = 0; i < parts.length; i++) parts[i].loadPose(original[i]);
        };
    }

    private static float bend(Animation clip, String name, float tick, float weight) {
        return Mth.clamp(ShinobiJumpPose.sample(clip, name, tick, true).x, 0, 2.7F) * weight;
    }
}
