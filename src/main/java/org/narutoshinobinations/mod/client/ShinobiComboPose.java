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
    /** Kinshiki's weapon moves (assets-source/otsutsuki-v2/make_kinshiki_set.py), same bones and terms. */
    private static final ResourceLocation WEAPON_RESOURCE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "animations/kinshiki_combo.animation.json");
    private static final float HIPS = 12;
    private static final float FADE = 3;   // ticks back to the plain pose after the last blow
    private static final float LINGER = 7, BLEND = 2;   // a bare-hand blow's closing stance stays up a moment; a new blow grows out of the last
    private static final Map<AbstractClientPlayer, Blow> BLOWS = new WeakHashMap<>();

    /** before: the blow it grows out of (its pose still shows until `start`, then blends away); null for the first. */
    private record Blow(int set, int step, long start, String clip, Blow before) {}

    // LIMBS-BEGIN (written by assets-source/combo/make_combo.py)
    public static final String[] LIMBS = {"LRLRLR", "rlrrlr", "LRrlr", "RLRLRR", "rlRrr", "RLRRR", "RRrr", "rlrR", "rL", "rR", "rR", "rrr", "RLr", "LrR", "RR", "lr", "Rl", "RrR", "R", "Rr", "r", "rlR"};
    public static final int[][] AIMS = {{-2, 2, -31, 59, -47, -11}, {9, 10, -29, 64, -14, 24}, {-2, -74, -78, -52, 5}, {4, 4, 34, -26, 2, 2}, {-30, 16, 2, 5, 22}, {-14, -27, 75, -41, -30}, {2, 4, -29, 18}, {-52, 4, -12, -58}, {-41, -58}, {-56, -32}, {-43, 39}, {0, -11, -29}, {-17, 48, 5}, {-32, -12, 80}, {-13, -11}, {3, 25}, {-16, -57}, {56, 52, 86}, {-23}, {23, -11}, {5}, {-45, -32, -10}};
    public static final int[][] HITS = {{3, 3, 3, 3, 3, 4}, {3, 4, 5, 4, 4, 5}, {3, 3, 3, 4, 4}, {3, 3, 3, 3, 5, 4}, {3, 3, 3, 5, 4}, {3, 3, 3, 3, 5}, {3, 4, 5, 6}, {4, 4, 4, 5}, {4, 4}, {4, 4}, {4, 4}, {4, 4, 4}, {4, 4, 4}, {4, 4, 4}, {4, 4}, {4, 4}, {4, 4}, {4, 4, 4}, {4}, {4, 4}, {4}, {4, 4, 4}};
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

    /** A blow never cuts off one that has not landed yet: under quick clicking it waits those few ticks (a waiting one is replaced). */
    static void start(AbstractClientPlayer player, int set, int step, long now) {
        if (!org.narutoshinobinations.mod.ModClientConfig.COMBO_ANIMATION.get()) return;   // turned off in the Animations settings
        Blow last = BLOWS.get(player);
        if (last == null || last.clip() != null) BLOWS.put(player, new Blow(set, step, now, null, null));
        else if (now < last.start()) BLOWS.put(player, new Blow(set, step, last.start(), null, last.before()));
        else BLOWS.put(player, new Blow(set, step, Math.max(now, last.start() + hitTick(last.set(), last.step()) + 1), null,
                    new Blow(last.set(), last.step(), last.start(), null, null)));
    }

    /** The tick of its clip a blow lands at. */
    private static int hitTick(int set, int step) {
        int[] blows = HITS[Math.floorMod(set, HITS.length)];
        return blows[Math.floorMod(step, blows.length)];
    }

    /** When the blow someone just threw lands, for the effects. */
    static long landsAt(net.minecraft.world.entity.Entity attacker, int set, int step, long now) {
        Blow blow = attacker instanceof AbstractClientPlayer player ? BLOWS.get(player) : null;
        return (blow != null && blow.clip() == null ? blow.start() : now) + hitTick(set, step);
    }

    /** A weapon move: a whole clip of kinshiki_combo.animation.json by name (the weapon stays in the hand). */
    static void startClip(AbstractClientPlayer player, String clip, long now) {
        if (!org.narutoshinobinations.mod.ModClientConfig.COMBO_ANIMATION.get()) return;
        BLOWS.put(player, new Blow(-1, 0, now, clip, null));
    }

    static void clear() {
        BLOWS.clear();
    }

    static void tick(long now) {
        BLOWS.entrySet().removeIf(entry -> entry.getKey().isRemoved() || now - entry.getValue().start() > 40 / slow);
    }

    /** Self-test only: the clips played slower (0.2 = five times slower) so a picture each tick shows the whole swing. */
    public static float slow = 1.0F;

    static Runnable apply(AbstractClientPlayer player, PlayerModel<?> model, long now, float partial) {
        return apply(player, model, now, partial, false);
    }

    /**
     * The local player's own fists in first person (the arms of a spare model posed by the same blow, the elbows folding
     * too); the whole-body turn and hop stay out, the camera does not spin. True when it drew them.
     */
    static boolean renderFirstPerson(net.minecraftforge.client.event.RenderHandEvent event, long now) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null || !BLOWS.containsKey(player) || BLOWS.get(player).clip() != null || !player.getMainHandItem().isEmpty()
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

    /** Everything a blow says about the body at one moment. Limbs: right arm, left arm, right leg, left leg. */
    private static final class Frame {
        final Quaternionf root, torso;
        final Quaternionf[] limbs = new Quaternionf[4];
        final float[] bends = new float[4];   // the limbs' elbows and knees
        final Vector3f move, rootAngles, torsoAngles, head;
        float weight;
        boolean kick;

        Frame(Animation clip, float tick, float armTick, boolean bareHand) {
            rootAngles = ShinobiJumpPose.sample(clip, "root", tick, true);
            torsoAngles = ShinobiJumpPose.sample(clip, "body", tick, true);
            head = ShinobiJumpPose.sample(clip, "head", tick, true);
            root = ShinobiJumpPose.orientation(rootAngles.x, rootAngles.y, rootAngles.z);
            torso = ShinobiJumpPose.orientation(torsoAngles.x, torsoAngles.y, torsoAngles.z);
            Vector3f at = ShinobiJumpPose.sample(clip, "root", tick, false);
            move = bareHand ? new Vector3f(at.x, -at.y, at.z) : new Vector3f(0, -at.y, 0);
            String[] names = {"arm_right", "arm_left", "leg_right", "leg_left"}, joints = {"elbow_right", "elbow_left", "knee_right", "knee_left"};
            for (int i = 0; i < 4; i++) {
                float t = i < 2 ? armTick : tick;
                Vector3f angles = ShinobiJumpPose.sample(clip, names[i], t, true);
                limbs[i] = ShinobiJumpPose.orientation(angles.x, angles.y, angles.z);
                bends[i] = Mth.clamp(ShinobiJumpPose.sample(clip, joints[i], t, true).x, 0, 2.7F);
            }
        }

        /** This pose, t of the way from the one before it. */
        void grownFrom(Frame before, float t) {
            before.root.slerp(root, t, root);
            before.torso.slerp(torso, t, torso);
            for (int i = 0; i < 4; i++) {
                before.limbs[i].slerp(limbs[i], t, limbs[i]);
                bends[i] = Mth.lerp(t, before.bends[i], bends[i]);
            }
            before.move.lerp(move, t, move);
            for (int i = 0; i < 3; i++) {
                rootAngles.setComponent(i, ShinobiJumpPose.lerpAngle(t, before.rootAngles.get(i), rootAngles.get(i)));
                torsoAngles.setComponent(i, ShinobiJumpPose.lerpAngle(t, before.torsoAngles.get(i), torsoAngles.get(i)));
            }
            weight = Mth.lerp(t, before.weight, weight);
        }
    }

    private static Frame frame(Blow blow, long now, float partial, boolean firstPerson) {
        boolean bareHand = blow.clip() == null;
        var baked = GeckoLibCache.getBakedAnimations().get(bareHand ? RESOURCE : WEAPON_RESOURCE);
        Animation clip = baked == null ? null : baked.getAnimation(bareHand ? PREFIX + (blow.set() + 1) + "_hit" + (blow.step() + 1) : blow.clip());
        if (clip == null) return null;
        float tick = (now - blow.start() + partial) * slow, end = (float) clip.length() + (bareHand ? LINGER : 0);
        Frame before = blow.before() == null || tick >= BLEND ? null : frame(blow.before(), now, partial, firstPerson);
        if (tick < 0) return before;   // waiting for the last blow to land
        if (tick > end + FADE) return null;
        boolean kick = bareHand && Character.isLowerCase(limb(blow.set(), blow.step()));
        Frame frame = new Frame(clip, tick, firstPerson && kick ? 0 : tick, bareHand);
        frame.kick = kick && tick < clip.length() * 0.8F;
        frame.weight = 1 - ShinobiJumpPose.smooth((tick - end) / FADE);
        if (before != null) frame.grownFrom(before, ShinobiJumpPose.smooth(tick / BLEND));
        else if (blow.before() == null) frame.weight *= ShinobiJumpPose.smooth(tick / 1.2F);
        return frame;
    }

    /** The head keeps its eyes on the foe as far as the neck turns (75 degrees), whipping round in a spin, and takes a third
     *  of the lean (combo_engine.head_turn does the same sum for the preview). */
    private static Quaternionf head(Frame frame) {
        float turn = Mth.wrapDegrees((frame.rootAngles.y + frame.torsoAngles.y) * Mth.RAD_TO_DEG), a = Math.abs(turn);
        float back = a <= 75 ? a : a <= 120 ? 75 : 75 * (180 - a) / 60;
        return ShinobiJumpPose.orientation(0.3F * (frame.rootAngles.x + frame.torsoAngles.x), (turn - Math.copySign(back, turn)) * Mth.DEG_TO_RAD,
                0.3F * (frame.rootAngles.z + frame.torsoAngles.z));
    }

    private static Runnable apply(AbstractClientPlayer player, PlayerModel<?> model, long now, float partial, boolean firstPerson) {
        Blow blow = BLOWS.get(player);
        Frame frame = blow == null ? null : frame(blow, now, partial, firstPerson);
        if (frame == null) return null;
        boolean bareHand = blow.clip() == null;
        // a punch on the move: the legs go on walking (standing still they take the blow's stance)
        float walk = bareHand && !frame.kick && !firstPerson ? Mth.clamp(player.walkAnimation.speed(partial) * 1.6F - 0.15F, 0, 1) : 0;
        float legs = frame.weight * (1 - walk);

        ModelPart[] parts = {model.body, model.head, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg,
                model.jacket, model.hat, model.rightSleeve, model.leftSleeve, model.rightPants, model.leftPants};
        PartPose[] original = new PartPose[parts.length];
        for (int i = 0; i < parts.length; i++) original[i] = parts[i].storePose();

        Quaternionf hips = firstPerson && !bareHand ? new Quaternionf() : frame.root;
        Quaternionf upper = new Quaternionf(hips).mul(frame.torso);
        Vector3f move = firstPerson ? new Vector3f() : new Vector3f(frame.move).mul(1 - walk);
        Vector3f angles = new Vector3f();
        for (int i = 0; i < 6; i++) {
            ModelPart part = parts[i];
            float bindY = i < 2 ? 0 : i < 4 ? 2 : HIPS, weight = i < 4 ? frame.weight : legs;
            Quaternionf parent = i < 4 ? upper : hips, rotation;
            Vector3f pivot = parent.transform(new Vector3f(original[i].x, bindY - HIPS, 0));
            if (i == 0) rotation = new Quaternionf(upper);
            else if (i > 1) rotation = new Quaternionf(parent).mul(frame.limbs[i - 2]);
            else {   // the head keeps looking where the camera looks
                Quaternionf look = ShinobiJumpPose.orientation(original[1].xRot + (bareHand ? 0 : frame.head.x),
                        original[1].yRot + (bareHand ? 0 : frame.head.y), bareHand ? 0 : frame.head.z);
                rotation = (bareHand ? head(frame) : new Quaternionf(upper)).mul(look);
            }
            ShinobiJumpPose.eulerZYX(rotation, angles);
            part.setPos(Mth.lerp(weight, original[i].x, pivot.x + move.x),
                    Mth.lerp(weight, original[i].y, pivot.y + HIPS + move.y),
                    Mth.lerp(weight, original[i].z, pivot.z + move.z));
            part.setRotation(ShinobiJumpPose.lerpAngle(weight, original[i].xRot, angles.x),
                    ShinobiJumpPose.lerpAngle(weight, original[i].yRot, angles.y),
                    ShinobiJumpPose.lerpAngle(weight, original[i].zRot, angles.z));
            parts[i + 6].copyFrom(part);
        }
        JumpKnees.apply(model, frame.bends[2] * legs, frame.bends[3] * legs);
        JumpKnees.applyElbows(model, frame.bends[0] * frame.weight, frame.bends[1] * frame.weight);
        return () -> {
            JumpKnees.apply(model, 0, 0);
            JumpKnees.applyElbows(model, 0, 0);
            for (int i = 0; i < parts.length; i++) parts[i].loadPose(original[i]);
        };
    }

    /** The whole-body turn (vanilla model space) and hop (px, down positive) of this player's running clip, weighted as
     *  apply() weighs it; null with none. The Kinshiki form puts it on its root bone. */
    record Hips(Quaternionf turn, float lift) {}

    static Hips hips(AbstractClientPlayer player, long now, float partial) {
        Blow blow = BLOWS.get(player);
        Frame frame = blow == null ? null : frame(blow, now, partial, false);
        return frame == null ? null : new Hips(new Quaternionf().slerp(frame.root, frame.weight), frame.move.y * frame.weight);
    }
}
