package org.narutoshinobinations.mod.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.ChinaCelestialDragonEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

public final class ChinaCelestialDragonModel extends EntityModel<ChinaCelestialDragonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "china_celestial_dragon"), "main");
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftWing;
    private final ModelPart rightWing;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;

    public ChinaCelestialDragonModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        leftWing = root.getChild("left_wing");
        rightWing = root.getChild("right_wing");
        tail1 = root.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
        tail3 = tail2.getChild("tail_3");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 56)
                .addBox(-5.0F, -4.5F, -13.0F, 10.0F, 9.0F, 26.0F), PartPose.offset(0, 14, 0));
        root.addOrReplaceChild("belly", CubeListBuilder.create().texOffs(68, 0)
                .addBox(-3.8F, 2.2F, -12.5F, 7.6F, 2.8F, 25.0F), PartPose.offset(0, 14, 0));
        root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(0, 56)
                .addBox(-4.2F, -4.0F, -10.0F, 8.4F, 8.0F, 12.0F),
                PartPose.offsetAndRotation(0, 13, -12, -0.10F, 0, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 56)
                .addBox(-5.0F, -4.5F, -8.0F, 10.0F, 9.0F, 10.0F)
                .texOffs(0, 56).addBox(-3.5F, -0.5F, -14.0F, 7.0F, 4.5F, 7.0F),
                PartPose.offset(0, 11.5F, -21));
        head.addOrReplaceChild("brow_left", CubeListBuilder.create().texOffs(192, 96)
                .addBox(-2.0F, -1.0F, -1.0F, 3.5F, 2.0F, 2.0F), PartPose.offset(2.8F, -1.0F, -8.2F));
        head.addOrReplaceChild("brow_right", CubeListBuilder.create().texOffs(192, 96).mirror()
                .addBox(-1.5F, -1.0F, -1.0F, 3.5F, 2.0F, 2.0F), PartPose.offset(-2.8F, -1.0F, -8.2F));
        head.addOrReplaceChild("horn_left", CubeListBuilder.create().texOffs(68, 0)
                .addBox(-1.0F, -10.0F, -1.0F, 2.0F, 11.0F, 2.0F), PartPose.offsetAndRotation(3.2F, -3.2F, -1, -0.48F, 0, 0.26F));
        head.addOrReplaceChild("horn_right", CubeListBuilder.create().texOffs(68, 0).mirror()
                .addBox(-1.0F, -10.0F, -1.0F, 2.0F, 11.0F, 2.0F), PartPose.offsetAndRotation(-3.2F, -3.2F, -1, -0.48F, 0, -0.26F));
        head.addOrReplaceChild("whisker_left", CubeListBuilder.create().texOffs(208, 104)
                .addBox(0, -0.5F, -0.5F, 15, 1, 1), PartPose.offsetAndRotation(3, 1.2F, -11, 0, -0.32F, 0.16F));
        head.addOrReplaceChild("whisker_right", CubeListBuilder.create().texOffs(208, 104).mirror()
                .addBox(-15, -0.5F, -0.5F, 15, 1, 1), PartPose.offsetAndRotation(-3, 1.2F, -11, 0, 0.32F, -0.16F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(120, 0)
                .addBox(0, -1, -5, 30, 1, 22), PartPose.offsetAndRotation(4.5F, 10.5F, -4, 0, -0.08F, -0.18F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(120, 0).mirror()
                .addBox(-30, -1, -5, 30, 1, 22), PartPose.offsetAndRotation(-4.5F, 10.5F, -4, 0, 0.08F, 0.18F));
        for (int side : new int[]{-1, 1}) {
            String prefix = side < 0 ? "left" : "right";
            root.addOrReplaceChild(prefix + "_front_leg", CubeListBuilder.create().texOffs(176, 76)
                    .addBox(-1.7F, 0, -1.7F, 3.4F, 7, 3.4F), PartPose.offsetAndRotation(side * 4.2F, 16, -8, -0.28F, 0, side * 0.18F));
            root.addOrReplaceChild(prefix + "_rear_leg", CubeListBuilder.create().texOffs(176, 76)
                    .addBox(-1.8F, 0, -1.8F, 3.6F, 8, 3.6F), PartPose.offsetAndRotation(side * 4.2F, 16, 8, 0.22F, 0, side * 0.16F));
        }
        PartDefinition tail1 = root.addOrReplaceChild("tail_1", CubeListBuilder.create().texOffs(0, 56)
                .addBox(-4.0F, -3.5F, 0, 8, 7, 15), PartPose.offset(0, 14, 11));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail_2", CubeListBuilder.create().texOffs(0, 56)
                .addBox(-3.1F, -2.8F, 0, 6.2F, 5.6F, 15), PartPose.offset(0, 0, 14));
        tail2.addOrReplaceChild("tail_3", CubeListBuilder.create().texOffs(0, 56)
                .addBox(-2.2F, -2.1F, 0, 4.4F, 4.2F, 17), PartPose.offset(0, 0, 14));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(ChinaCelestialDragonEntity dragon, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.45F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.35F;
        float flight = dragon.onGround() ? 0.32F : 0.62F;
        float flap = Mth.sin(ageInTicks * flight) * 0.58F;
        leftWing.zRot = -0.25F - flap;
        rightWing.zRot = 0.25F + flap;
        tail1.yRot = Mth.sin(ageInTicks * 0.10F) * 0.16F;
        tail2.yRot = Mth.sin(ageInTicks * 0.10F - 0.7F) * 0.20F;
        tail3.yRot = Mth.sin(ageInTicks * 0.10F - 1.4F) * 0.24F;
    }

    @Override
    public void renderToBuffer(com.mojang.blaze3d.vertex.PoseStack poseStack,
                               com.mojang.blaze3d.vertex.VertexConsumer consumer, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        root.render(poseStack, consumer, light, overlay, red, green, blue, alpha);
    }
}
