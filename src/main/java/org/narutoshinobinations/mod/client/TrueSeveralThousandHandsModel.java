package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

import static org.narutoshinobinations.mod.client.TrueSeveralThousandHandsUv.*;

/**
 * Renderable geometry for Sage Art: Wood Release - True Several Thousand Hands.
 *
 * <p>The near model has six depth-separated rings and exactly 210 articulated arms.
 * Each arm is a shoulder/upper-arm/elbow/forearm/wrist/hand hierarchy. Four final
 * atlases share the approved UV islands with the transparent authoring templates.</p>
 */
public final class TrueSeveralThousandHandsModel {
    public static final float DEFAULT_WORLD_SCALE = 5.0F;
    public static final float APPROXIMATE_WIDTH_BLOCKS = 500.0F;
    public static final float APPROXIMATE_UPWARD_RADIUS_BLOCKS = 250.0F;

    public static final double NEAR_DISTANCE_SQR = 512.0D * 512.0D;
    public static final double MEDIUM_DISTANCE_SQR = 1100.0D * 1100.0D;

    private static final int[] NEAR_RING_COUNTS = {20, 26, 32, 38, 44, 50};
    private static final int[] MEDIUM_RING_COUNTS = {6, 8, 10, 12, 14, 16};
    private static final float[] RING_DEPTHS = {-25.0F, -15.0F, -5.0F, 5.0F, 15.0F, 25.0F};
    private static final float[] INNER_RADII = {150.0F, 162.0F, 174.0F, 186.0F, 198.0F, 210.0F};
    private static final float[] BEND_DEGREES = {10.0F, 12.0F, 14.0F, 16.0F, 18.0F, 20.0F, 22.0F, 25.0F};
    private static final float FAN_CENTER_Y = -260.0F;

    public static final ModelLayerLocation CENTRAL_LAYER = layer("central_statue");
    public static final ModelLayerLocation ARMS_NEAR_LAYER = layer("thousand_arms_near");
    public static final ModelLayerLocation ARMS_MEDIUM_LAYER = layer("thousand_arms_medium");
    public static final ModelLayerLocation HALO_BASE_LAYER = layer("halo_and_base");
    public static final ModelLayerLocation DISTANT_LAYER = layer("distant_lod");

    public static final ResourceLocation CENTRAL_TEXTURE = finalTexture("central_statue_texture.png");
    public static final ResourceLocation ARMS_TEXTURE = finalTexture("thousand_arms_texture.png");
    public static final ResourceLocation HALO_BASE_TEXTURE = finalTexture("halo_and_base_texture.png");
    public static final ResourceLocation DISTANT_TEXTURE = finalTexture("distant_lod_texture.png");

    private TrueSeveralThousandHandsModel() {
    }

    public static LayerDefinition createCentralLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        cube(root, "large_head", LARGE_HEAD, -65.0F, -290.0F, -52.0F, 130.0F, 88.0F, 104.0F, PartPose.ZERO);
        cube(root, "crown", CROWN, -78.0F, -318.0F, -56.0F, 156.0F, 34.0F, 112.0F, PartPose.ZERO);
        cube(root, "brow_ridge", BROW_RIDGE, -55.0F, -262.0F, 50.0F, 110.0F, 14.0F, 16.0F, PartPose.ZERO);
        cube(root, "nose", NOSE, -12.0F, -250.0F, 51.0F, 24.0F, 36.0F, 28.0F, PartPose.ZERO);
        cube(root, "chin", CHIN, -42.0F, -214.0F, 48.0F, 84.0F, 18.0F, 20.0F, PartPose.ZERO);
        cube(root, "wide_torso", WIDE_TORSO, -90.0F, -200.0F, -45.0F, 180.0F, 118.0F, 90.0F, PartPose.ZERO);
        cube(root, "shoulder_mantle", SHOULDER_MANTLE, -105.0F, -205.0F, -50.0F, 210.0F, 26.0F, 100.0F, PartPose.ZERO);
        cube(root, "meditation_sash", MEDITATION_SASH, -95.0F, -106.0F, 43.0F, 190.0F, 24.0F, 18.0F, PartPose.ZERO);

        PartDefinition leftArm = cube(
                root, "left_prayer_arm", PRAYER_ARM,
                -18.0F, -70.0F, -15.0F, 36.0F, 70.0F, 30.0F,
                PartPose.offsetAndRotation(-90.0F, -170.0F, 55.0F, 0.0F, 0.0F, 2.15F)
        );
        PartDefinition rightArm = cube(
                root, "right_prayer_arm", PRAYER_ARM,
                -18.0F, -70.0F, -15.0F, 36.0F, 70.0F, 30.0F,
                PartPose.offsetAndRotation(90.0F, -170.0F, 55.0F, 0.0F, 0.0F, -2.15F)
        );
        PartDefinition leftForearm = cube(
                leftArm, "forearm", PRAYER_FOREARM,
                -16.0F, -52.0F, -13.0F, 32.0F, 52.0F, 26.0F,
                PartPose.offsetAndRotation(0.0F, -70.0F, 0.0F, 0.0F, 0.0F, -1.465F)
        );
        PartDefinition rightForearm = cube(
                rightArm, "forearm", PRAYER_FOREARM,
                -16.0F, -52.0F, -13.0F, 32.0F, 52.0F, 26.0F,
                PartPose.offsetAndRotation(0.0F, -70.0F, 0.0F, 0.0F, 0.0F, 1.465F)
        );
        PartDefinition leftHand = empty(
                leftForearm, "hand",
                PartPose.offsetAndRotation(0.0F, -52.0F, 0.0F, 0.0F, 0.0F, -0.685F)
        );
        PartDefinition rightHand = empty(
                rightForearm, "hand",
                PartPose.offsetAndRotation(0.0F, -52.0F, 0.0F, 0.0F, 0.0F, 0.685F)
        );
        addHand(leftHand, 3, true);
        addHand(rightHand, 3, true);

        cube(
                root, "crossed_left_leg", CROSSED_LEG,
                -108.0F, -28.0F, -34.0F, 148.0F, 56.0F, 68.0F,
                PartPose.offsetAndRotation(-18.0F, -78.0F, -10.0F, 0.0F, -0.10F, -0.34F)
        );
        cube(
                root, "crossed_right_leg", CROSSED_LEG,
                -40.0F, -28.0F, -34.0F, 148.0F, 56.0F, 68.0F,
                PartPose.offsetAndRotation(18.0F, -78.0F, 10.0F, 0.0F, 0.10F, 0.34F)
        );

        PartDefinition lotus = cube(
                root, "lotus_base", LOTUS_BASE,
                -150.0F, -40.0F, -80.0F, 300.0F, 40.0F, 160.0F,
                PartPose.ZERO
        );
        for (int index = 0; index < 10; index++) {
            float angle = radians(index * 36.0F);
            cube(
                    lotus, String.format("petal_%02d", index + 1), LOTUS_PETAL,
                    -70.0F, -18.0F, -32.0F, 140.0F, 36.0F, 64.0F,
                    PartPose.offsetAndRotation(
                            (float) Math.sin(angle) * 112.0F,
                            -24.0F,
                            (float) Math.cos(angle) * 62.0F,
                            0.0F, angle, 0.0F
                    )
            );
        }

        return LayerDefinition.create(mesh, 2048, 2048);
    }

    public static LayerDefinition createNearArmsLayer() {
        return createArmsLayer(NEAR_RING_COUNTS, "near");
    }

    public static LayerDefinition createMediumArmsLayer() {
        return createArmsLayer(MEDIUM_RING_COUNTS, "medium");
    }

    private static LayerDefinition createArmsLayer(int[] ringCounts, String prefix) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        for (int ring = 0; ring < ringCounts.length; ring++) {
            int count = ringCounts[ring];
            for (int index = 0; index < count; index++) {
                float angle = radians(-102.0F + index * (204.0F / Math.max(1, count - 1)));
                int variant = (index + ring * 3) % 8;
                float bend = radians(BEND_DEGREES[variant]);
                float bendSign = (index + ring) % 2 == 0 ? 1.0F : -1.0F;
                float upperLength = 258.0F + (variant % 3) * 2.0F;
                float forearmLength = 262.0F - (variant % 3) * 2.0F;
                float innerRadius = INNER_RADII[ring];
                float upperAngle = angle + bendSign * bend / 2.0F;
                float depthBulge = (float) Math.cos(angle) * 96.0F;
                String name = prefix + "_r" + (ring + 1) + "_a" + String.format("%02d", index + 1);

                PartDefinition shoulder = cube(
                        root, name + "_shoulder", SHOULDER,
                        -22.0F, -22.0F, -12.0F, 44.0F, 44.0F, 24.0F,
                        PartPose.offsetAndRotation(
                                (float) Math.sin(angle) * innerRadius,
                                FAN_CENTER_Y - (float) Math.cos(angle) * innerRadius,
                                RING_DEPTHS[ring] + depthBulge,
                                0.0F, 0.0F, upperAngle
                        )
                );
                cube(
                        shoulder, "upper_arm", upperArmUv(variant),
                        -16.0F, -upperLength, -8.0F, 32.0F, upperLength, 16.0F,
                        PartPose.ZERO
                );
                PartDefinition elbow = cube(
                        shoulder, "elbow", ELBOW,
                        -20.0F, -20.0F, -11.0F, 40.0F, 40.0F, 22.0F,
                        PartPose.offsetAndRotation(
                                0.0F, -upperLength, 0.0F,
                                0.0F, 0.0F, -bendSign * bend
                        )
                );
                cube(
                        elbow, "forearm", forearmUv(variant),
                        -14.0F, -forearmLength, -7.0F, 28.0F, forearmLength, 14.0F,
                        PartPose.ZERO
                );
                PartDefinition wrist = cube(
                        elbow, "wrist", WRIST,
                        -16.0F, -16.0F, -9.0F, 32.0F, 32.0F, 18.0F,
                        PartPose.offsetAndRotation(
                                0.0F, -forearmLength, 0.0F,
                                0.0F, 0.0F, bendSign * bend / 2.0F
                        )
                );
                PartDefinition hand = empty(wrist, "hand", PartPose.ZERO);
                addHand(hand, variant, false);
            }
        }

        return LayerDefinition.create(mesh, 1024, 1024);
    }

    private static void addHand(PartDefinition hand, int variant, boolean centralPrayerHand) {
        int handType = variant % 4;
        float palmWidth;
        float palmLength;
        float palmDepth;
        float fingerWidth;
        float fingerLength;
        float fingerDepth;
        float fingerRotation;
        float thumbSide;
        TrueSeveralThousandHandsUv.Offset palmUv;
        TrueSeveralThousandHandsUv.Offset fingerUv;
        TrueSeveralThousandHandsUv.Offset thumbUv;

        if (centralPrayerHand) {
            palmWidth = 36.0F;
            palmLength = 40.0F;
            palmDepth = 16.0F;
            fingerWidth = 34.0F;
            fingerLength = 34.0F;
            fingerDepth = 14.0F;
            fingerRotation = 0.0F;
            thumbSide = -1.0F;
            palmUv = PRAYER_HAND_PALM;
            fingerUv = PRAYER_HAND_FINGER;
            thumbUv = PRAYER_HAND_THUMB;
        } else if (handType == 0) {
            palmWidth = 48.0F;
            palmLength = 38.0F;
            palmDepth = 18.0F;
            fingerWidth = 60.0F;
            fingerLength = 34.0F;
            fingerDepth = 16.0F;
            fingerRotation = 0.0F;
            thumbSide = 1.0F;
            palmUv = OPEN_HAND_PALM;
            fingerUv = OPEN_HAND_FINGER;
            thumbUv = OPEN_HAND_THUMB;
        } else if (handType == 1) {
            palmWidth = 48.0F;
            palmLength = 38.0F;
            palmDepth = 18.0F;
            fingerWidth = 50.0F;
            fingerLength = 30.0F;
            fingerDepth = 16.0F;
            fingerRotation = 0.34F;
            thumbSide = -1.0F;
            palmUv = BENT_HAND_PALM;
            fingerUv = BENT_HAND_FINGER;
            thumbUv = BENT_HAND_THUMB;
        } else if (handType == 2) {
            palmWidth = 50.0F;
            palmLength = 36.0F;
            palmDepth = 24.0F;
            fingerWidth = 50.0F;
            fingerLength = 28.0F;
            fingerDepth = 28.0F;
            fingerRotation = -0.18F;
            thumbSide = 1.0F;
            palmUv = FIST_HAND_PALM;
            fingerUv = FIST_HAND_FINGER;
            thumbUv = FIST_HAND_THUMB;
        } else {
            palmWidth = 36.0F;
            palmLength = 40.0F;
            palmDepth = 16.0F;
            fingerWidth = 34.0F;
            fingerLength = 34.0F;
            fingerDepth = 14.0F;
            fingerRotation = 0.0F;
            thumbSide = -1.0F;
            palmUv = BACKGROUND_PRAYER_HAND_PALM;
            fingerUv = BACKGROUND_PRAYER_HAND_FINGER;
            thumbUv = BACKGROUND_PRAYER_HAND_THUMB;
        }

        cube(
                hand, "palm", palmUv,
                -palmWidth / 2.0F, -palmLength, -palmDepth / 2.0F,
                palmWidth, palmLength, palmDepth,
                PartPose.ZERO
        );
        cube(
                hand, "finger_block", fingerUv,
                -fingerWidth / 2.0F, -fingerLength, -fingerDepth / 2.0F,
                fingerWidth, fingerLength, fingerDepth,
                PartPose.offsetAndRotation(0.0F, -palmLength, 0.0F, fingerRotation, 0.0F, 0.0F)
        );
        cube(
                hand, "thumb", thumbUv,
                -7.0F, -26.0F, -7.0F, 14.0F, 26.0F, 14.0F,
                PartPose.offsetAndRotation(
                        thumbSide * (palmWidth / 2.0F - 4.0F),
                        -palmLength * 0.55F,
                        0.0F,
                        0.0F, 0.0F, thumbSide * 0.52F
                )
        );
    }

    private static TrueSeveralThousandHandsUv.Offset upperArmUv(int variant) {
        return switch (variant % 3) {
            case 0 -> UPPER_ARM_0;
            case 1 -> UPPER_ARM_1;
            default -> UPPER_ARM_2;
        };
    }

    private static TrueSeveralThousandHandsUv.Offset forearmUv(int variant) {
        return switch (variant % 3) {
            case 0 -> FOREARM_0;
            case 1 -> FOREARM_1;
            default -> FOREARM_2;
        };
    }

    public static LayerDefinition createHaloBaseLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        int[] counts = {32, 30};
        float[] radii = {610.0F, 562.0F};
        float[] widths = {86.0F, 80.0F};
        float[] depths = {-62.0F, -55.0F};
        for (int row = 0; row < counts.length; row++) {
            for (int index = 0; index < counts[row]; index++) {
                float angle = radians(-108.0F + index * (216.0F / (counts[row] - 1)));
                cube(
                        root,
                        "inner_arch_r" + (row + 1) + "_" + String.format("%02d", index + 1),
                        row == 0 ? INNER_ARCH_OUTER : INNER_ARCH_INNER,
                        -widths[row] / 2.0F, -20.0F, -28.0F,
                        widths[row], 40.0F, 56.0F,
                        PartPose.offsetAndRotation(
                                (float) Math.sin(angle) * radii[row],
                                FAN_CENTER_Y - (float) Math.cos(angle) * radii[row],
                                depths[row],
                                0.0F, 0.0F, angle
                        )
                );
            }
        }

        for (int index = 0; index < 12; index++) {
            float angle = radians(index * 30.0F);
            cube(
                    root, "base_support_" + String.format("%02d", index + 1), BASE_SUPPORT,
                    -62.0F, -18.0F, -38.0F, 124.0F, 36.0F, 76.0F,
                    PartPose.offsetAndRotation(
                            (float) Math.sin(angle) * 160.0F,
                            -18.0F,
                            (float) Math.cos(angle) * 88.0F,
                            0.0F, angle, 0.0F
                    )
            );
        }

        return LayerDefinition.create(mesh, 1024, 1024);
    }

    public static LayerDefinition createDistantLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        cube(root, "large_head", DISTANT_HEAD, -50.0F, -290.0F, -30.0F, 100.0F, 80.0F, 60.0F, PartPose.ZERO);
        cube(root, "seated_statue", DISTANT_STATUE, -75.0F, -210.0F, -30.0F, 150.0F, 190.0F, 60.0F, PartPose.ZERO);
        for (int index = 0; index < 18; index++) {
            float angle = radians(-102.0F + index * 12.0F);
            cube(
                    root, "semicircle_panel_" + String.format("%02d", index + 1), DISTANT_PANEL,
                    -40.0F, -75.0F, -12.0F, 80.0F, 150.0F, 24.0F,
                    PartPose.offsetAndRotation(
                            (float) Math.sin(angle) * 760.0F,
                            FAN_CENTER_Y - (float) Math.cos(angle) * 760.0F,
                            0.0F,
                            0.0F, 0.0F, angle
                    )
            );
        }
        cube(root, "distant_base", DISTANT_BASE, -80.0F, -32.0F, -40.0F, 160.0F, 32.0F, 80.0F, PartPose.ZERO);

        return LayerDefinition.create(mesh, 1024, 1024);
    }

    private static PartDefinition cube(
            PartDefinition parent,
            String name,
            TrueSeveralThousandHandsUv.Offset uv,
            float x,
            float y,
            float z,
            float width,
            float height,
            float depth,
            PartPose pose
    ) {
        return parent.addOrReplaceChild(
                name,
                CubeListBuilder.create().texOffs(uv.u(), uv.v()).addBox(x, y, z, width, height, depth),
                pose
        );
    }

    private static PartDefinition empty(PartDefinition parent, String name, PartPose pose) {
        return parent.addOrReplaceChild(name, CubeListBuilder.create(), pose);
    }

    private static ModelLayerLocation layer(String path) {
        return new ModelLayerLocation(
                new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "true_several_thousand_hands/" + path),
                "main"
        );
    }

    private static ResourceLocation texture(String fileName) {
        return new ResourceLocation(
                NarutoShinobiNationsMod.MOD_ID,
                "textures/entity/true_several_thousand_hands/test/" + fileName
        );
    }

    private static float radians(float degrees) {
        return degrees * ((float) Math.PI / 180.0F);
    }

    public enum DetailLevel {
        NEAR,
        MEDIUM,
        DISTANT
    }

    /** Baked model set intended to be owned by a block-entity, entity, or jutsu renderer. */
    public static final class Baked {
        private final ModelPart central;
        private final ModelPart nearArms;
        private final ModelPart mediumArms;
        private final ModelPart haloAndBase;
        private final ModelPart distant;

        public Baked(EntityModelSet modelSet) {
            this.central = modelSet.bakeLayer(CENTRAL_LAYER);
            this.nearArms = modelSet.bakeLayer(ARMS_NEAR_LAYER);
            this.mediumArms = modelSet.bakeLayer(ARMS_MEDIUM_LAYER);
            this.haloAndBase = modelSet.bakeLayer(HALO_BASE_LAYER);
            this.distant = modelSet.bakeLayer(DISTANT_LAYER);
        }

        public DetailLevel detailForDistance(double cameraDistanceSqr) {
            if (cameraDistanceSqr <= NEAR_DISTANCE_SQR) {
                return DetailLevel.NEAR;
            }
            if (cameraDistanceSqr <= MEDIUM_DISTANCE_SQR) {
                return DetailLevel.MEDIUM;
            }
            return DetailLevel.DISTANT;
        }

        public void render(
                PoseStack poseStack,
                MultiBufferSource buffers,
                int packedLight,
                double cameraDistanceSqr
        ) {
            render(poseStack, buffers, packedLight, detailForDistance(cameraDistanceSqr), 1.0F);
        }

        public void render(
                PoseStack poseStack,
                MultiBufferSource buffers,
                int packedLight,
                DetailLevel detailLevel,
                float scaleMultiplier
        ) {
            float scale = DEFAULT_WORLD_SCALE * scaleMultiplier;
            poseStack.pushPose();
            poseStack.scale(scale, -scale, scale);

            if (detailLevel == DetailLevel.DISTANT) {
                renderPart(distant, DISTANT_TEXTURE, poseStack, buffers, packedLight);
            } else {
                renderPart(central, CENTRAL_TEXTURE, poseStack, buffers, packedLight);
                renderPart(haloAndBase, HALO_BASE_TEXTURE, poseStack, buffers, packedLight);
                renderPart(
                        detailLevel == DetailLevel.NEAR ? nearArms : mediumArms,
                        ARMS_TEXTURE,
                        poseStack,
                        buffers,
                        packedLight
                );
            }

            poseStack.popPose();
        }

        private static void renderPart(
                ModelPart part,
                ResourceLocation texture,
                PoseStack poseStack,
                MultiBufferSource buffers,
                int packedLight
        ) {
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            part.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        }
    }

    private static ResourceLocation finalTexture(String fileName) {
        return ResourceLocation.fromNamespaceAndPath(
                NarutoShinobiNationsMod.MOD_ID,
                "textures/entity/true_several_thousand_hands/final/" + fileName
        );
    }
}
