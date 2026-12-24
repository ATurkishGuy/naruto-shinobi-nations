package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;
import software.bernie.geckolib.util.RenderUtils;

/**
 * A player in the Kinshiki form (KinshikiForm) drawn as geo/entity/kinshiki_form (the hand-made block model,
 * assets-source/otsutsuki-v2/make_kinshiki_cubes.py) instead of the skin. The pose is the player model's own: walking,
 * looking, and every weapon move of kinshiki_combo.animation.json (ShinobiComboPose) are worked out on the vanilla model
 * first and copied onto the bones, elbows and knees too; the weapon in hand is drawn at the right_item bone.
 */
public final class KinshikiFormRenderer {
    /** By KinshikiForm kind: Kinshiki's own 3.3-block model, Kaguya's (assets-source/romance/make_heroine_cubes.py kaguya). */
    private static final String[] MODEL = {"", "kinshiki_form", "kaguya_form", "momoshiki_form", "isshiki_form", "urashiki_form", "toneri_form", "hagoromo_form", "hamura_form",
            "indra_form", "asura_form"};
    /** Kaguya's model is built about 36 px tall: drawn at a player's height, her eyes at the camera. */
    private static final float[] SCALE = {1, 1, 0.85F, 0.85F, 0.85F, 0.85F, 0.85F, 0.85F, 0.85F, 0.85F, 0.85F};
    private static final ResourceLocation ANIMATION = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "animations/entity/kinshiki_form.animation.json");
    /** The weapons were sized for a player's hand; Kinshiki's hand is bigger. */
    private static final float WEAPON_SCALE = 1.25F;   // 0.8 looked like toys in his hands (user, 19 Dec); 1.35 filled the screen
    private static final Map<Integer, Body> BODIES = new HashMap<>();
    /** Self-test only: Kinshiki is drawn 2.6 blocks to the player's right and the normal player is drawn too, to compare poses. */
    public static boolean compare;
    /** Self-test only: the form drawn turned this many degrees from the player, and its head turned this far from the body and looking this far
     * up or down (NaN: as the player). */
    public static float testTurn, testHead, testPitch = Float.NaN;
    private static final GeoObjectRenderer<Body>[] RENDERERS = new GeoObjectRenderer[11];

    /** The pose of one frame, in GeckoLib bone terms (radians; positions in px). */
    private static final class Pose {
        final Map<String, Vector3f> rotations = new HashMap<>();
        float lift;
        Matrix4f hand, leftHand;
        Matrix3f handNormal, leftHandNormal;
    }

    private static final class Body implements GeoAnimatable {
        final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        Pose pose = new Pose();
        final KaguyaHair hair = new KaguyaHair();
        float tick;

        @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { }
        @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
        @Override public double getTick(Object object) { return tick; }
    }

    private KinshikiFormRenderer() {}

    public static void clear() {
        BODIES.clear();
    }

    public static boolean render(AbstractClientPlayer player, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer)) return false;
        if (player.isInvisible() && !player.isSpectator()) return true;   // Isshiki shrunk out of sight
        Body body = BODIES.computeIfAbsent(player.getId(), id -> new Body());
        body.tick = player.tickCount + partial;
        int kind = org.narutoshinobinations.mod.KinshikiForm.kind(player);
        body.pose = pose(player, playerRenderer.getModel(), minecraft.level.getGameTime(), partial,
                kind == org.narutoshinobinations.mod.KinshikiForm.KAGUYA ? body.hair : null);

        float scale = SCALE[kind];
        float bodyYaw = bodyYaw(player, partial);
        stack.pushPose();
        if (compare) {
            float yaw = bodyYaw * Mth.DEG_TO_RAD;
            stack.translate(-Mth.cos(yaw) * 2.6, 0, -Mth.sin(yaw) * 2.6);
        }
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        if (player.isCrouching()) stack.translate(0, -0.125, 0);
        stack.scale(scale, scale, scale);
        stack.translate(-0.5, -0.51, -0.5);   // GeoObjectRenderer centres a block
        body.pose.hand = null;
        body.pose.leftHand = null;
        renderer(kind).render(stack, body, buffers, null, null, light);
        stack.popPose();

        ItemStack held = player.getMainHandItem();
        float weapon = kind == org.narutoshinobinations.mod.KinshikiForm.KINSHIKI ? WEAPON_SCALE : 1.0F;
        if (!held.isEmpty() && body.pose.hand != null) {   // the weapon at the right_item bone, after the body is drawn
            inHand(minecraft, player, held, stack, buffers, light, body.pose.hand, body.pose.handNormal, weapon, false);
        }
        // the odachi is a pair: its twin in the left hand; the spear comes with the shield (user, 19 Dec)
        ItemStack left = leftHand(player);
        if (!left.isEmpty() && body.pose.leftHand != null) {
            inHand(minecraft, player, left, stack, buffers, light, body.pose.leftHand, body.pose.leftHandNormal, weapon, true);
        }
        stack.popPose();
        return true;
    }

    private static ItemStack shield;

    /** What his left hand holds with this weapon: the odachi's twin, the shield with the spear (not while it is thrown). */
    public static ItemStack leftHand(net.minecraft.world.entity.player.Player player) {
        if (!(player.getMainHandItem().getItem() instanceof org.narutoshinobinations.mod.KinshikiWeaponItem w)) return ItemStack.EMPTY;
        if (w.form == org.narutoshinobinations.mod.KinshikiWeaponItem.Form.ODACHI) return player.getMainHandItem();
        if (w.form != org.narutoshinobinations.mod.KinshikiWeaponItem.Form.TRIDENT || org.narutoshinobinations.mod.KinshikiCombo.shieldOut(player)) return ItemStack.EMPTY;
        if (shield == null) shield = new ItemStack(org.narutoshinobinations.mod.ModItems.KINSHIKI_SHIELD.get());
        return shield;
    }

    private static void inHand(Minecraft minecraft, AbstractClientPlayer player, ItemStack held, PoseStack stack, MultiBufferSource buffers,
                               int light, Matrix4f hand, Matrix3f normal, float weapon, boolean left) {
        stack.pushPose();
        stack.last().pose().set(hand);
        stack.last().normal().set(normal);
        // into the vanilla hand's frame (y down, as ItemInHandLayer draws it)
        stack.scale(-1, -1, 1);
        stack.mulPose(Axis.XP.rotationDegrees(-90));
        stack.mulPose(Axis.YP.rotationDegrees(180));
        stack.translate(0, 0.125, 0);
        stack.scale(weapon, weapon, weapon);
        minecraft.getItemRenderer().renderStatic(player, held, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                left, stack, buffers, player.level(), light, OverlayTexture.NO_OVERLAY, player.getId() + (left ? 1 : 0));
        stack.popPose();
    }

    private static float bodyYaw(AbstractClientPlayer player, float partial) {
        if (!Float.isNaN(testPitch)) return Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot) + testTurn - testHead;
        return Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot) + testTurn;
    }

    /** The vanilla model posed for this frame (walk, look, the running combo clip), read into bone rotations. */
    private static Pose pose(AbstractClientPlayer player, PlayerModel<AbstractClientPlayer> model, long now, float partial, KaguyaHair hair) {
        float bodyYaw = bodyYaw(player, partial);
        float headYaw = Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot) + testTurn;
        float pitch = Float.isNaN(testPitch) ? Mth.lerp(partial, player.xRotO, player.getXRot()) : testPitch;
        float speed = Math.min(1.0F, player.walkAnimation.speed(partial));
        float position = player.walkAnimation.position(partial);
        model.attackTime = player.getAttackAnim(partial);
        model.riding = player.isPassenger();
        model.young = false;
        model.crouching = player.isCrouching();
        model.rightArmPose = player.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        model.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        model.prepareMobModel(player, position, speed, partial);
        model.setupAnim(player, position, speed * 0.7F, player.tickCount + partial, headYaw - bodyYaw, pitch);   // a heavier stride
        if (player.getMainHandItem().getItem() instanceof org.narutoshinobinations.mod.KinshikiWeaponItem w) {
            // a long weapon swinging with the stride whipped about: carried steady, just a little sway (user, 19 Dec)
            float sway = Mth.cos(position * 0.6662F) * 0.12F * speed;
            if (w.form == org.narutoshinobinations.mod.KinshikiWeaponItem.Form.ODACHI) {   // a blade in each hand, both held low and ready
                model.rightArm.xRot = -0.45F + sway;
                model.rightArm.yRot = -0.15F;
                model.rightArm.zRot = 0.0F;
                model.leftArm.xRot = -0.45F - sway;
                model.leftArm.yRot = 0.15F;
                model.leftArm.zRot = 0.0F;
            } else if (w.form == org.narutoshinobinations.mod.KinshikiWeaponItem.Form.TRIDENT) {   // spear at the side, shield up in front
                model.rightArm.xRot = -0.55F + sway;
                model.rightArm.yRot = -0.1F;
                model.rightArm.zRot = 0.0F;
                model.leftArm.xRot = -1.0F - sway * 0.5F;
                model.leftArm.yRot = 0.45F;
                model.leftArm.zRot = 0.0F;
            } else {   // both hands on the haft, across the body (the kanabo, the axe)
                model.rightArm.xRot = -0.75F + sway;
                model.rightArm.yRot = -0.35F;
                model.rightArm.zRot = 0.0F;
                model.leftArm.xRot = -1.1F + sway;   // higher than the right: up the haft, not under the pommel
                model.leftArm.yRot = 0.55F;
                model.leftArm.zRot = 0.0F;
            }
        }
        Runnable restore = ShinobiComboPose.apply(player, model, now, partial);
        ShinobiComboPose.Hips hips = restore == null ? null : ShinobiComboPose.hips(player, now, partial);

        Pose out = new Pose();
        Quaternionf hipTurn = hips == null ? new Quaternionf() : gecko(hips.turn());
        Quaternionf torso = gecko(model.body);
        put(out, "root", hipTurn);
        put(out, "body", new Quaternionf(hipTurn).conjugate().mul(torso));
        Quaternionf torsoInverse = new Quaternionf(torso).conjugate();
        put(out, "head", new Quaternionf(torsoInverse).mul(gecko(model.head)));
        put(out, "right_arm", new Quaternionf(torsoInverse).mul(gecko(model.rightArm)));
        put(out, "left_arm", new Quaternionf(torsoInverse).mul(gecko(model.leftArm)));
        Quaternionf hipInverse = new Quaternionf(hipTurn).conjugate();
        put(out, "right_leg", new Quaternionf(hipInverse).mul(gecko(model.rightLeg)));
        put(out, "left_leg", new Quaternionf(hipInverse).mul(gecko(model.leftLeg)));
        // elbows fold the forearm forward, knees fold the shin back (JumpKnees keeps an arm's bend as minus the fold)
        out.rotations.put("right_forearm", new Vector3f(-JumpKnees.bend(model.rightArm), 0, 0));
        out.rotations.put("left_forearm", new Vector3f(-JumpKnees.bend(model.leftArm), 0, 0));
        out.rotations.put("right_shin", new Vector3f(-JumpKnees.bend(model.rightLeg), 0, 0));
        out.rotations.put("left_shin", new Vector3f(-JumpKnees.bend(model.leftLeg), 0, 0));
        if (hair != null) hair(out, hair, player, bodyYaw, partial, new KaguyaHair.Body(gecko(model.head), -model.head.yRot, torso));
        out.lift = hips == null ? 0 : -hips.lift();
        if (restore != null) restore.run();
        return out;
    }

    /** Kaguya's long hair, rooted on the head (its bones are the head's children) and hanging from there (KaguyaHair). */
    private static void hair(Pose out, KaguyaHair hair, AbstractClientPlayer player, float bodyYaw, float partial, KaguyaHair.Body body) {
        float px = 16 / SCALE[org.narutoshinobinations.mod.KinshikiForm.KAGUYA], yaw = bodyYaw * Mth.DEG_TO_RAD;
        double dx = player.getX() - player.xo, dz = player.getZ() - player.zo;
        // facing (-sin, cos): forward is -z in her frame, her right (-cos, -sin) is +x
        Vector3f move = new Vector3f((float) (-dx * Mth.cos(yaw) - dz * Mth.sin(yaw)) * px, (float) (player.getY() - player.yo) * px,
                (float) (dx * Mth.sin(yaw) - dz * Mth.cos(yaw)) * px);
        hair.tick(player.tickCount, bodyYaw, move, body);
        chain(out, "mane_", KaguyaHair.turns(hair.mane, partial, body, 0), body);
        chain(out, "lock_r", KaguyaHair.turns(hair.right, partial, body, 1), body);
        chain(out, "lock_l", KaguyaHair.turns(hair.left, partial, body, -1), body);
    }

    private static void chain(Pose out, String bones, Quaternionf[] turns, KaguyaHair.Body body) {
        Quaternionf parent = body.head();
        for (int i = 0; i < turns.length; i++) {
            put(out, bones + i, new Quaternionf(parent).conjugate().mul(turns[i]));
            parent = turns[i];
        }
    }

    /** A vanilla part's rotation in GeckoLib's frame: the vanilla model is drawn turned 180 degrees about z (y down). */
    private static Quaternionf gecko(ModelPart part) {
        return gecko(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot));
    }

    private static Quaternionf gecko(Quaternionf vanilla) {
        return new Quaternionf(-vanilla.x, -vanilla.y, vanilla.z, vanilla.w);
    }

    /** Euler angles that GeckoLib's z-then-y-then-x bone rotation turns back into this rotation. */
    private static void put(Pose pose, String bone, Quaternionf rotation) {
        pose.rotations.put(bone, ShinobiJumpPose.eulerZYX(rotation, new Vector3f()));
    }

    private static GeoObjectRenderer<Body> renderer(int kind) {
        if (RENDERERS[kind] != null) return RENDERERS[kind];
        ResourceLocation geo = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "geo/entity/" + MODEL[kind] + ".geo.json");
        ResourceLocation texture = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/entity/" + MODEL[kind] + ".png");
        GeoObjectRenderer<Body> renderer = new GeoObjectRenderer<>(new GeoModel<Body>() {
            @Override public ResourceLocation getModelResource(Body body) { return geo; }
            @Override public ResourceLocation getTextureResource(Body body) { return texture; }
            @Override public ResourceLocation getAnimationResource(Body body) { return ANIMATION; }
        }) {
            @Override
            public RenderType getRenderType(Body body, ResourceLocation texture, MultiBufferSource source, float partial) {
                return RenderType.entityCutoutNoCull(texture);
            }

            @Override
            public void renderRecursively(PoseStack stack, Body body, GeoBone bone, RenderType type, MultiBufferSource buffers,
                                          VertexConsumer consumer, boolean reRender, float partial, int light, int overlay,
                                          float red, float green, float blue, float alpha) {
                Vector3f rotation = body.pose.rotations.get(bone.getName());
                if (rotation != null) {
                    bone.setRotX(rotation.x);
                    bone.setRotY(rotation.y);
                    bone.setRotZ(rotation.z);
                }
                if (bone.getName().equals("root")) bone.setPosY(body.pose.lift);
                if (bone.getName().equals("right_item") || bone.getName().equals("left_item")) {   // where the hands are: remembered for the weapons
                    stack.pushPose();
                    RenderUtils.prepMatrixForBone(stack, bone);
                    RenderUtils.translateToPivotPoint(stack, bone);
                    if (bone.getName().equals("right_item")) {
                        body.pose.hand = new Matrix4f(stack.last().pose());
                        body.pose.handNormal = new Matrix3f(stack.last().normal());
                    } else {
                        body.pose.leftHand = new Matrix4f(stack.last().pose());
                        body.pose.leftHandNormal = new Matrix3f(stack.last().normal());
                    }
                    stack.popPose();
                }
                super.renderRecursively(stack, body, bone, type, buffers, consumer, reRender, partial, light, overlay, red, green, blue, alpha);
            }
        };
        RENDERERS[kind] = renderer;
        return renderer;
    }
}
