package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.narutoshinobinations.mod.FireDragonProjectileEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

public class FlameDragonProjectileModel extends EntityModel<FireDragonProjectileEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, "flame_dragon_projectile"),
            "main"
    );

    private final ModelPart root;

    public FlameDragonProjectileModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild(
                "hydra5",
                CubeListBuilder.create()
                        .mirror()
                        .texOffs(0, 25)
                        .addBox(0.0F, 0.0F, 0.0F, 2.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(-1.7F, -1.266667F, 2.8F, -0.7504916F, 0.0F, 0.3676827F)
        );
        root.addOrReplaceChild(
                "hydra6",
                CubeListBuilder.create()
                        .mirror()
                        .texOffs(0, 25)
                        .addBox(0.0F, 0.0F, 0.0F, 2.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(-6.0F, -1.0F, 3.0F, -0.7504916F, 0.0F, -0.3490659F)
        );
        root.addOrReplaceChild(
                "hydra2",
                CubeListBuilder.create()
                        .mirror()
                        .texOffs(11, 25)
                        .addBox(0.0F, 0.0F, -1.0F, 4.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(-5.0F, 1.5F, -3.0F, -0.1570796F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
                "hydra4",
                CubeListBuilder.create()
                        .mirror()
                        .texOffs(0, 4)
                        .addBox(0.0F, 0.0F, 0.0F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-1.4F, 1.2F, 0.0F, -0.6981317F, 3.141593F, 0.3141593F)
        );
        root.addOrReplaceChild(
                "hydra3",
                CubeListBuilder.create()
                        .mirror()
                        .texOffs(0, 0)
                        .addBox(0.0F, 0.0F, 0.0F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-4.6F, 1.2F, 0.0F, -0.6981317F, 0.0F, 0.3141593F)
        );
        root.addOrReplaceChild(
                "hydra1",
                CubeListBuilder.create()
                        .mirror()
                        .texOffs(11, 33)
                        .addBox(0.0F, 0.0F, -1.0F, 4.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(-5.0F, 4.5F, -3.0F, 0.1745329F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
                "hydra56",
                CubeListBuilder.create()
                        .mirror()
                        .texOffs(0, 25)
                        .addBox(0.0F, 0.0F, 0.0F, 2.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(1.866667F, 1.4F, 1.466667F, -0.7504916F, 0.3548836F, 1.099557F)
        );
        root.addOrReplaceChild(
                "hydra55",
                CubeListBuilder.create()
                        .mirror()
                        .texOffs(0, 25)
                        .addBox(0.0F, 0.0F, 0.0F, 2.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(-8.533334F, 2.8F, 0.6F, -0.713313F, -0.334938F, -1.041001F)
        );
        root.addOrReplaceChild(
                "shape1",
                CubeListBuilder.create()
                        .mirror()
                        .texOffs(0, 0)
                        .addBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(-5.0F, 3.0F, -4.0F)
        );
        root.addOrReplaceChild(
                "shape2",
                CubeListBuilder.create()
                        .mirror()
                        .texOffs(0, 0)
                        .addBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(-2.0F, 3.0F, -4.0F)
        );

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(
            FireDragonProjectileEntity entity,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
    }

    @Override
    public void renderToBuffer(
            PoseStack poseStack,
            VertexConsumer vertexConsumer,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha
    ) {
        root.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
