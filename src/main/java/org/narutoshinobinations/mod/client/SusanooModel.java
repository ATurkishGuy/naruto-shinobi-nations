package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.SusanooEntity;

/** Six cumulative Susanoo forms built around a ground-level model origin. */
public final class SusanooModel extends EntityModel<SusanooEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "susanoo"), "main");

    private final ModelPart root;
    private final ModelPart ribCage;
    private final ModelPart upperSkeleton;
    private final ModelPart fullSkeleton;
    private final ModelPart chakraBody;
    private final ModelPart armor;
    private final ModelPart perfect;
    private final ModelPart leftWing;
    private final ModelPart rightWing;

    public SusanooModel(ModelPart root) {
        this.root = root;
        ribCage = root.getChild("stage1_rib_cage");
        upperSkeleton = root.getChild("stage2_upper_skeleton");
        fullSkeleton = root.getChild("stage3_full_skeleton");
        chakraBody = root.getChild("stage4_chakra_body");
        armor = root.getChild("stage5_armor");
        perfect = root.getChild("stage6_perfect");
        leftWing = perfect.getChild("left_wing");
        rightWing = perfect.getChild("right_wing");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition stage1 = root.addOrReplaceChild("stage1_rib_cage", CubeListBuilder.create(), PartPose.ZERO);
        addSpine(stage1);
        addRibCage(stage1);

        PartDefinition stage2 = root.addOrReplaceChild("stage2_upper_skeleton", CubeListBuilder.create(), PartPose.ZERO);
        addSkull(stage2);
        addSkeletonArm(stage2, "left", 1.0F);
        addSkeletonArm(stage2, "right", -1.0F);

        PartDefinition stage3 = root.addOrReplaceChild("stage3_full_skeleton", CubeListBuilder.create(), PartPose.ZERO);
        addPelvis(stage3);
        addSkeletonLeg(stage3, "left", 1.0F);
        addSkeletonLeg(stage3, "right", -1.0F);

        PartDefinition stage4 = root.addOrReplaceChild("stage4_chakra_body", CubeListBuilder.create(), PartPose.ZERO);
        addChakraBody(stage4);

        PartDefinition stage5 = root.addOrReplaceChild("stage5_armor", CubeListBuilder.create(), PartPose.ZERO);
        addArmoredForm(stage5);

        PartDefinition stage6 = root.addOrReplaceChild("stage6_perfect", CubeListBuilder.create(), PartPose.ZERO);
        addPerfectForm(stage6);

        return LayerDefinition.create(mesh, 1024, 1024);
    }

    private static void addSpine(PartDefinition parent) {
        for (int i = 0; i < 8; i++) {
            parent.addOrReplaceChild("spine_" + i, tex(0 + i * 12, 0)
                    .addBox(-2.5F, -4.0F, -1.5F, 5.0F, 6.0F, 5.0F),
                    PartPose.offset(0.0F, -17.0F - i * 5.2F, 4.0F));
        }
        parent.addOrReplaceChild("sternum", tex(0, 48)
                .addBox(-3.0F, -35.0F, -10.5F, 6.0F, 28.0F, 5.0F), PartPose.ZERO);
        parent.addOrReplaceChild("left_clavicle", tex(48, 48)
                .addBox(0.0F, -2.0F, -2.0F, 22.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(1.0F, -48.0F, -7.5F, 0.08F, -0.10F, -0.18F));
        parent.addOrReplaceChild("right_clavicle", tex(48, 62)
                .addBox(-22.0F, -2.0F, -2.0F, 22.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(-1.0F, -48.0F, -7.5F, 0.08F, 0.10F, 0.18F));
    }

    private static void addRibCage(PartDefinition parent) {
        for (int i = 0; i < 6; i++) {
            float y = -43.0F + i * 5.2F;
            float width = 18.0F + i * 1.45F;
            addRib(parent, "left_rib_" + i, 1.0F, y, width, i);
            addRib(parent, "right_rib_" + i, -1.0F, y, width, i);
        }
    }

    private static void addRib(PartDefinition parent, String name, float side, float y, float width, int index) {
        PartDefinition rib = parent.addOrReplaceChild(name, CubeListBuilder.create(),
                PartPose.offsetAndRotation(side * 1.5F, y, 3.5F, 0.0F, 0.0F, side * (0.10F + index * 0.018F)));
        rib.addOrReplaceChild("back", tex(0, 96 + index * 12)
                .addBox(side > 0 ? 0.0F : -width * 0.52F, -1.25F, -2.0F,
                        width * 0.52F, 2.5F, 4.0F), PartPose.rotation(0.0F, side * -0.16F, 0.0F));
        rib.addOrReplaceChild("side", tex(96, 96 + index * 12)
                .addBox(side > 0 ? 0.0F : -width * 0.50F, -1.25F, -2.0F,
                        width * 0.50F, 2.5F, 4.0F),
                PartPose.offsetAndRotation(side * width * 0.44F, 0.0F, -1.6F, 0.0F, side * -0.42F, 0.0F));
        rib.addOrReplaceChild("front", tex(176, 96 + index * 12)
                .addBox(side > 0 ? 0.0F : -width * 0.35F, -1.25F, -2.0F,
                        width * 0.35F, 2.5F, 4.0F),
                PartPose.offsetAndRotation(side * width * 0.76F, 0.0F, -6.8F, 0.0F, side * -0.78F, 0.0F));
    }

    private static void addSkull(PartDefinition parent) {
        parent.addOrReplaceChild("neck", tex(256, 0)
                .addBox(-4.0F, -9.0F, -4.0F, 8.0F, 12.0F, 8.0F), PartPose.offset(0.0F, -51.0F, 0.0F));
        parent.addOrReplaceChild("skull", tex(288, 0)
                .addBox(-10.0F, -16.0F, -8.0F, 20.0F, 17.0F, 16.0F), PartPose.offset(0.0F, -63.0F, 0.0F));
        parent.addOrReplaceChild("jaw", tex(368, 0)
                .addBox(-8.0F, -1.0F, -9.5F, 16.0F, 7.0F, 12.0F), PartPose.offset(0.0F, -62.0F, 0.0F));
        parent.addOrReplaceChild("left_eye", tex(416, 0)
                .addBox(2.0F, -8.0F, -10.0F, 5.0F, 3.0F, 1.0F), PartPose.offset(0.0F, -63.0F, 0.0F));
        parent.addOrReplaceChild("right_eye", tex(432, 0)
                .addBox(-7.0F, -8.0F, -10.0F, 5.0F, 3.0F, 1.0F), PartPose.offset(0.0F, -63.0F, 0.0F));
    }

    private static void addSkeletonArm(PartDefinition parent, String name, float side) {
        PartDefinition shoulder = parent.addOrReplaceChild(name + "_shoulder", tex(256, 64)
                .addBox(-5.0F, -5.0F, -5.0F, 10.0F, 10.0F, 10.0F),
                PartPose.offset(side * 23.0F, -52.0F, 0.0F));
        PartDefinition upper = shoulder.addOrReplaceChild(name + "_upper_arm", tex(304, 64)
                .addBox(-3.5F, -2.0F, -3.5F, 7.0F, 25.0F, 7.0F),
                PartPose.offsetAndRotation(side * 2.5F, 3.0F, 0.0F, -0.08F, 0.0F, side * -0.20F));
        PartDefinition elbow = upper.addOrReplaceChild(name + "_elbow", tex(344, 64)
                .addBox(-4.5F, -4.0F, -4.5F, 9.0F, 8.0F, 9.0F), PartPose.offset(0.0F, 23.0F, 0.0F));
        PartDefinition forearm = elbow.addOrReplaceChild(name + "_forearm", tex(384, 64)
                .addBox(-3.0F, 0.0F, -3.0F, 6.0F, 23.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, -0.12F, 0.0F, side * 0.12F));
        PartDefinition wrist = forearm.addOrReplaceChild(name + "_wrist", tex(416, 64)
                .addBox(-3.8F, -2.0F, -3.8F, 7.6F, 5.0F, 7.6F), PartPose.offset(0.0F, 22.0F, 0.0F));
        addHand(wrist, name + "_hand", side);
    }

    private static void addHand(PartDefinition parent, String name, float side) {
        PartDefinition hand = parent.addOrReplaceChild(name, tex(448, 64)
                .addBox(-5.0F, 0.0F, -4.0F, 10.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 2.0F, 0.0F));
        for (int i = 0; i < 4; i++) {
            hand.addOrReplaceChild("finger_" + i, tex(448 + i * 12, 96)
                    .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                    PartPose.offset(-3.3F + i * 2.2F, 7.0F, -1.0F));
        }
        hand.addOrReplaceChild("thumb", tex(496, 96)
                .addBox(side > 0 ? -1.0F : -4.0F, 0.0F, -1.2F, 5.0F, 2.5F, 2.5F),
                PartPose.offsetAndRotation(side * 4.0F, 3.0F, -0.5F, 0.0F, 0.0F, side * 0.50F));
    }

    private static void addPelvis(PartDefinition parent) {
        parent.addOrReplaceChild("sacrum", tex(256, 160)
                .addBox(-5.0F, -10.0F, -4.0F, 10.0F, 14.0F, 8.0F), PartPose.offset(0.0F, -15.0F, 2.0F));
        parent.addOrReplaceChild("left_hip", tex(304, 160)
                .addBox(0.0F, -5.0F, -5.0F, 14.0F, 10.0F, 10.0F), PartPose.offset(0.0F, -15.0F, 1.0F));
        parent.addOrReplaceChild("right_hip", tex(360, 160)
                .addBox(-14.0F, -5.0F, -5.0F, 14.0F, 10.0F, 10.0F), PartPose.offset(0.0F, -15.0F, 1.0F));
    }

    private static void addSkeletonLeg(PartDefinition parent, String name, float side) {
        PartDefinition thigh = parent.addOrReplaceChild(name + "_thigh", tex(256, 208)
                .addBox(-4.0F, 0.0F, -4.0F, 8.0F, 17.0F, 8.0F),
                PartPose.offsetAndRotation(side * 8.0F, -32.0F, 1.0F, 0.03F, 0.0F, side * -0.04F));
        PartDefinition knee = thigh.addOrReplaceChild(name + "_knee", tex(296, 208)
                .addBox(-5.0F, -4.0F, -5.0F, 10.0F, 9.0F, 10.0F), PartPose.offset(0.0F, 17.0F, 0.0F));
        PartDefinition shin = knee.addOrReplaceChild(name + "_shin", tex(344, 208)
                .addBox(-3.5F, 0.0F, -3.5F, 7.0F, 12.0F, 7.0F), PartPose.offset(0.0F, 3.0F, 0.0F));
        shin.addOrReplaceChild(name + "_foot", tex(384, 208)
                .addBox(-5.0F, 0.0F, -12.0F, 10.0F, 4.0F, 16.0F), PartPose.offset(0.0F, 8.0F, -1.0F));
    }

    private static void addChakraBody(PartDefinition parent) {
        parent.addOrReplaceChild("head_shell", tex(512, 0)
                .addBox(-12.0F, -82.0F, -10.0F, 24.0F, 22.0F, 20.0F), PartPose.ZERO);
        parent.addOrReplaceChild("torso_shell", tex(608, 0)
                .addBox(-23.0F, -59.0F, -11.0F, 46.0F, 39.0F, 22.0F), PartPose.ZERO);
        parent.addOrReplaceChild("abdomen_shell", tex(512, 96)
                .addBox(-17.0F, -25.0F, -9.0F, 34.0F, 17.0F, 18.0F), PartPose.ZERO);
        addBodyLimb(parent, "left_arm_shell", 1.0F, false);
        addBodyLimb(parent, "right_arm_shell", -1.0F, false);
        addBodyLimb(parent, "left_leg_shell", 1.0F, true);
        addBodyLimb(parent, "right_leg_shell", -1.0F, true);
    }

    private static void addBodyLimb(PartDefinition parent, String name, float side, boolean leg) {
        if (leg) {
            parent.addOrReplaceChild(name, tex(608, 112)
                    .addBox(-6.0F, 0.0F, -6.0F, 12.0F, 37.0F, 12.0F),
                    PartPose.offset(side * 10.0F, -35.0F, 1.0F));
        } else {
            parent.addOrReplaceChild(name, tex(672, 112)
                    .addBox(-6.0F, 0.0F, -6.0F, 12.0F, 39.0F, 12.0F),
                    PartPose.offsetAndRotation(side * 27.0F, -55.0F, 0.0F, -0.05F, 0.0F, side * -0.10F));
        }
    }

    private static void addArmoredForm(PartDefinition parent) {
        parent.addOrReplaceChild("helmet", tex(0, 320)
                .addBox(-15.0F, -87.0F, -13.0F, 30.0F, 16.0F, 25.0F), PartPose.ZERO);
        parent.addOrReplaceChild("mask", tex(120, 320)
                .addBox(-11.0F, -76.0F, -14.0F, 22.0F, 14.0F, 5.0F), PartPose.ZERO);
        parent.addOrReplaceChild("central_crest", tex(208, 320)
                .addBox(-3.0F, -102.0F, -5.0F, 6.0F, 20.0F, 8.0F), PartPose.rotation(0.18F, 0.0F, 0.0F));
        addHorn(parent, "left_horn", 1.0F, 244);
        addHorn(parent, "right_horn", -1.0F, 288);

        parent.addOrReplaceChild("chest_plate", tex(0, 392)
                .addBox(-28.0F, -63.0F, -15.0F, 56.0F, 26.0F, 12.0F), PartPose.ZERO);
        parent.addOrReplaceChild("chest_keystone", tex(176, 392)
                .addBox(-6.0F, -59.0F, -17.0F, 12.0F, 18.0F, 4.0F), PartPose.rotation(0.0F, 0.0F, 0.78F));
        addPauldron(parent, "left_pauldron", 1.0F, 240);
        addPauldron(parent, "right_pauldron", -1.0F, 336);
        addArmArmor(parent, "left_arm_armor", 1.0F, 448);
        addArmArmor(parent, "right_arm_armor", -1.0F, 520);
        addWaistArmor(parent);
        addLegArmor(parent, "left_leg_armor", 1.0F, 640);
        addLegArmor(parent, "right_leg_armor", -1.0F, 736);
    }

    private static void addHorn(PartDefinition parent, String name, float side, int u) {
        parent.addOrReplaceChild(name, tex(u, 320)
                .addBox(side > 0 ? 0.0F : -5.0F, -17.0F, -3.0F, 5.0F, 20.0F, 6.0F),
                PartPose.offsetAndRotation(side * 10.0F, -84.0F, 0.0F, 0.0F, 0.0F, side * -0.48F));
    }

    private static void addPauldron(PartDefinition parent, String name, float side, int u) {
        PartDefinition pauldron = parent.addOrReplaceChild(name, tex(u, 392)
                .addBox(side > 0 ? -2.0F : -20.0F, -5.0F, -11.0F, 22.0F, 12.0F, 22.0F),
                PartPose.offsetAndRotation(side * 25.0F, -55.0F, 0.0F, 0.0F, 0.0F, side * -0.10F));
        pauldron.addOrReplaceChild("layer_2", tex(u, 438)
                .addBox(side > 0 ? 1.0F : -19.0F, 5.0F, -10.0F, 18.0F, 9.0F, 20.0F), PartPose.ZERO);
        pauldron.addOrReplaceChild("layer_3", tex(u, 476)
                .addBox(side > 0 ? 4.0F : -18.0F, 12.0F, -9.0F, 14.0F, 8.0F, 18.0F), PartPose.ZERO);
    }

    private static void addArmArmor(PartDefinition parent, String name, float side, int u) {
        parent.addOrReplaceChild(name + "_upper", tex(u, 392)
                .addBox(-7.0F, 0.0F, -7.0F, 14.0F, 22.0F, 14.0F),
                PartPose.offsetAndRotation(side * 30.0F, -47.0F, 0.0F, -0.04F, 0.0F, side * -0.08F));
        parent.addOrReplaceChild(name + "_gauntlet", tex(u, 448)
                .addBox(-7.5F, 0.0F, -7.5F, 15.0F, 25.0F, 15.0F),
                PartPose.offset(side * 33.0F, -26.0F, -1.0F));
    }

    private static void addWaistArmor(PartDefinition parent) {
        parent.addOrReplaceChild("waist_belt", tex(512, 320)
                .addBox(-23.0F, -29.0F, -12.0F, 46.0F, 10.0F, 24.0F), PartPose.ZERO);
        for (int i = -2; i <= 2; i++) {
            parent.addOrReplaceChild("skirt_panel_" + (i + 2), tex(512 + (i + 2) * 64, 376)
                    .addBox(-6.0F, 0.0F, -3.0F, 12.0F, 24.0F, 6.0F),
                    PartPose.offsetAndRotation(i * 9.0F, -21.0F, i == 0 ? -10.0F : -2.0F,
                            -0.08F, i * 0.04F, i * 0.08F));
        }
    }

    private static void addLegArmor(PartDefinition parent, String name, float side, int u) {
        parent.addOrReplaceChild(name + "_greave", tex(u, 448)
                .addBox(-7.0F, 0.0F, -7.0F, 14.0F, 27.0F, 14.0F),
                PartPose.offset(side * 10.0F, -31.0F, 1.0F));
        parent.addOrReplaceChild(name + "_boot", tex(u, 512)
                .addBox(-8.0F, -10.0F, -17.0F, 16.0F, 10.0F, 22.0F),
                PartPose.offset(side * 10.0F, 0.0F, -1.0F));
    }

    private static void addPerfectForm(PartDefinition parent) {
        parent.addOrReplaceChild("outer_helmet", tex(0, 640)
                .addBox(-18.0F, -92.0F, -16.0F, 36.0F, 24.0F, 30.0F), PartPose.ZERO);
        parent.addOrReplaceChild("face_guard", tex(144, 640)
                .addBox(-13.0F, -78.0F, -18.0F, 26.0F, 18.0F, 6.0F), PartPose.ZERO);
        parent.addOrReplaceChild("crown", tex(256, 640)
                .addBox(-5.0F, -112.0F, -5.0F, 10.0F, 28.0F, 10.0F), PartPose.rotation(0.15F, 0.0F, 0.0F));
        addPerfectHorn(parent, "left_outer_horn", 1.0F, 320);
        addPerfectHorn(parent, "right_outer_horn", -1.0F, 384);
        parent.addOrReplaceChild("outer_chest", tex(0, 736)
                .addBox(-34.0F, -68.0F, -18.0F, 68.0F, 32.0F, 15.0F), PartPose.ZERO);
        parent.addOrReplaceChild("outer_keystone", tex(216, 736)
                .addBox(-8.0F, -62.0F, -20.0F, 16.0F, 22.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.78F));
        parent.addOrReplaceChild("left_weapon_socket", tex(288, 736)
                .addBox(-5.0F, -5.0F, -5.0F, 10.0F, 10.0F, 10.0F), PartPose.offset(42.0F, -44.0F, 1.0F));
        parent.addOrReplaceChild("right_weapon_socket", tex(336, 736)
                .addBox(-5.0F, -5.0F, -5.0F, 10.0F, 10.0F, 10.0F), PartPose.offset(-42.0F, -44.0F, 1.0F));

        PartDefinition left = parent.addOrReplaceChild("left_wing", CubeListBuilder.create(),
                PartPose.offsetAndRotation(18.0F, -58.0F, 9.0F, 0.0F, 0.18F, -0.08F));
        PartDefinition right = parent.addOrReplaceChild("right_wing", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-18.0F, -58.0F, 9.0F, 0.0F, -0.18F, 0.08F));
        addWing(left, 1.0F, 512);
        addWing(right, -1.0F, 736);
    }

    private static void addPerfectHorn(PartDefinition parent, String name, float side, int u) {
        PartDefinition horn = parent.addOrReplaceChild(name, tex(u, 640)
                .addBox(side > 0 ? 0.0F : -6.0F, -28.0F, -4.0F, 6.0F, 32.0F, 8.0F),
                PartPose.offsetAndRotation(side * 13.0F, -87.0F, 0.0F, 0.0F, 0.0F, side * -0.55F));
        horn.addOrReplaceChild("tip", tex(u + 32, 640)
                .addBox(side > 0 ? 0.0F : -4.0F, -18.0F, -3.0F, 4.0F, 20.0F, 6.0F),
                PartPose.offsetAndRotation(side * 1.0F, -26.0F, 0.0F, 0.0F, 0.0F, side * -0.25F));
    }

    private static void addWing(PartDefinition parent, float side, int u) {
        PartDefinition shoulder = parent.addOrReplaceChild("shoulder", tex(u, 640)
                .addBox(side > 0 ? 0.0F : -25.0F, -4.0F, -3.0F, 25.0F, 8.0F, 6.0F),
                PartPose.rotation(0.0F, side * 0.10F, side * -0.30F));
        for (int i = 0; i < 5; i++) {
            float length = 42.0F + i * 9.0F;
            shoulder.addOrReplaceChild("feather_" + i, tex(u, 688 + i * 48)
                    .addBox(side > 0 ? 0.0F : -length, -3.0F, -2.0F, length, 7.0F, 4.0F),
                    PartPose.offsetAndRotation(side * 18.0F, i * 6.0F, i * 1.5F,
                            0.0F, side * (0.12F + i * 0.025F), side * (0.18F + i * 0.08F)));
        }
    }

    private static CubeListBuilder tex(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v);
    }

    @Override
    public void setupAnim(SusanooEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        int stage = entity.visualStage();
        ribCage.visible = stage >= 1;
        upperSkeleton.visible = stage >= 2;
        fullSkeleton.visible = stage >= 3;
        chakraBody.visible = stage >= 4;
        armor.visible = stage >= 5;
        perfect.visible = stage >= 6;

        float wingPulse = (float) Math.sin(ageInTicks * 0.075F) * 0.055F;
        leftWing.zRot = -0.08F + wingPulse;
        rightWing.zRot = 0.08F - wingPulse;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        root.render(poseStack, consumer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
