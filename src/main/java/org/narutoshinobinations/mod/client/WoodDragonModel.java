package org.narutoshinobinations.mod.client;

import org.narutoshinobinations.mod.WoodDragonProjectileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class WoodDragonModel extends EntityModel<WoodDragonProjectileEntity> {
    private final ModelPart root;

    public WoodDragonModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        part(root, "body", 0, 0, 0, 0, 0, 4, 4, 46, -5.0F, 2.0F, 0.0F, 0, 0, 0);
        part(root, "upper_jaw", 11, 25, 0, 0, -1, 4, 2, 5, -5.0F, 1.5F, -3.0F, -0.1570796F, 0, 0);
        part(root, "lower_jaw", 11, 33, 0, 0, -1, 4, 2, 5, -5.0F, 4.5F, -3.0F, 0.1745329F, 0, 0);
        part(root, "snout", 11, 25, 0, 0, 0, 2, 2, 5, -4.0F, 0.9333333F, -6.466667F, -0.1570796F, 0, 0);
        part(root, "nose", 0, 0, 0, 0, 0, 2, 2, 1, -4.0F, 2.233333F, -6.7F, 0, 0, 0);
        part(root, "left_horn", 0, 25, 0, 0, 0, 2, 4, 1, -1.7F, -1.266667F, 2.8F, -0.7504916F, 0, 0.3676827F);
        part(root, "right_horn", 0, 25, 0, 0, 0, 2, 5, 1, -6.0F, -1.0F, 3.0F, -0.7504916F, 0, -0.3490659F);
        part(root, "left_whisker", 0, 4, 0, 0, 0, 2, 1, 1, -1.4F, 1.2F, 0.0F, -0.6981317F, 3.141593F, 0.3141593F);
        part(root, "right_whisker", 0, 0, 0, 0, 0, 2, 1, 1, -4.6F, 1.2F, 0.0F, -0.6981317F, 0, 0.3141593F);
        part(root, "left_fin", 0, 25, 0, 0, 0, 2, 4, 1, 1.866667F, 1.4F, 1.466667F, -0.7504916F, 0.3548836F, 1.099557F);
        part(root, "right_fin", 0, 25, 0, 0, 0, 2, 4, 1, -8.533334F, 2.8F, 0.6F, -0.713313F, -0.334938F, -1.041001F);

        float[] finZ = {5.0F, 9.666667F, 13.6F, 18.6F, 24.46667F, 29.46667F, 34.53333F, 39.46667F, 43.73333F};

        for (int i = 0; i < finZ.length; i++) {
            part(root, "back_fin_" + i, 0, 0, 0, 0, 0, 2, 3, 1, -4.0F, 0.0F, finZ[i], -0.4107342F, 0, 0);
        }

        return LayerDefinition.create(mesh, 128, 64);
    }

    private static void part(
            PartDefinition root,
            String name,
            int textureX,
            int textureY,
            float boxX,
            float boxY,
            float boxZ,
            float width,
            float height,
            float depth,
            float pivotX,
            float pivotY,
            float pivotZ,
            float rotationX,
            float rotationY,
            float rotationZ
    ) {
        root.addOrReplaceChild(
                name,
                CubeListBuilder.create()
                        .texOffs(textureX, textureY)
                        .mirror()
                        .addBox(boxX, boxY, boxZ, width, height, depth),
                PartPose.offsetAndRotation(pivotX, pivotY, pivotZ, rotationX, rotationY, rotationZ)
        );
    }

    @Override
    public void setupAnim(WoodDragonProjectileEntity entity, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
    }

    @Override
    public void renderToBuffer(
            PoseStack poseStack,
            VertexConsumer consumer,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha
    ) {
        root.render(poseStack, consumer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
