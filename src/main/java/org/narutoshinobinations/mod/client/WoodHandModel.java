package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import org.narutoshinobinations.mod.WoodDragonProjectileEntity;

/**
 * A True Several Thousand Hands volley hand: an open wooden palm thrust forward with the fingers up,
 * the wrist and a short forearm trailing behind. Model space: +Z is the flight direction, -Y is up
 * (the renderer applies the usual 180 degree flips). Every cube samples the tiling bark sheet.
 */
public class WoodHandModel extends EntityModel<WoodDragonProjectileEntity> {
    private final ModelPart root;

    public WoodHandModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // a long wooden arm trails behind the palm: forearm, elbow knot, upper arm tapering back
        box(root, "forearm", -5, -4, -52, 10, 11, 44, 0, 1, 0, 0.08F, 0, 0);
        box(root, "elbow", -6, -5, -58, 12, 12, 8, 0, 4, 0, 0.08F, 0, 0);
        box(root, "upper_arm", -4.5F, -4, -106, 9, 10, 50, 0, 8, 0, 0.16F, 0, 0);
        box(root, "wrist", -7, -5, -9, 14, 12, 6, 0, 2, 0, 0, 0, 0);
        box(root, "palm", -9, -11, -4, 18, 20, 7, 0, 0, 0, 0, 0, 0);
        box(root, "heel_ridge", -8, 5, 2, 16, 4, 3, 0, 0, 0, 0, 0, 0);
        box(root, "knuckles", -9, -12, -4, 18, 3, 6, 0, 0, 0, 0, 0, 0);

        // index .. little finger: x centre, length, splay
        float[][] fingers = {{-6.75F, 13, -0.10F}, {-2.25F, 15, -0.03F}, {2.25F, 14, 0.04F}, {6.75F, 11, 0.12F}};
        for (int i = 0; i < fingers.length; i++) {
            float x = fingers[i][0], length = fingers[i][1], splay = fingers[i][2];
            float proximal = length * 0.55F, distal = length - proximal;
            PartDefinition finger = box(root, "finger_" + i, -2, -proximal, -2, 4, proximal, 4,
                    x, -11, -0.5F, -0.08F, 0, splay);
            // slight curl of the tip toward the palm side (+Z)
            box(finger, "tip_" + i, -1.75F, -distal, -1.75F, 3.5F, distal, 3.5F, 0, -proximal, 0, -0.22F, 0, 0);
        }
        PartDefinition thumb = box(root, "thumb", -2.5F, -9, -2.5F, 5, 9, 5, 9, -1, 0.5F, -0.15F, 0, 0.75F);
        box(thumb, "thumb_tip", -2, -6, -2, 4, 6, 4, 0, -9, 0, -0.25F, 0, -0.25F);
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static PartDefinition box(PartDefinition parent, String name, float x, float y, float z,
                                      float w, float h, float d, float px, float py, float pz,
                                      float rx, float ry, float rz) {
        return parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d),
                PartPose.offsetAndRotation(px, py, pz, rx, ry, rz));
    }

    @Override
    public void setupAnim(WoodDragonProjectileEntity entity, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        root.render(poseStack, consumer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
