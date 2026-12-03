package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.ModClientConfig;

public class DojutsuEyesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final float LEFT_EYE_LEFT = -2.9F / 16.0F;
    private static final float LEFT_EYE_RIGHT = -1.1F / 16.0F;
    private static final float RIGHT_EYE_LEFT = 1.1F / 16.0F;
    private static final float RIGHT_EYE_RIGHT = 2.9F / 16.0F;
    private static final float TOP = -5.65F / 16.0F;
    private static final float BOTTOM = -3.65F / 16.0F;
    private static final float FRONT = -4.03F / 16.0F;

    public DojutsuEyesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ResourceLocation texture = ClientEyeStateData.texture(player.getUUID());

        if (texture == null || player.isInvisible()) {
            return;
        }

        poseStack.pushPose();
        getParentModel().head.translateAndRotate(poseStack);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose pose = poseStack.last();
        boolean local = net.minecraft.client.Minecraft.getInstance().player == player;
        ClientEyeAppearanceData.Appearance appearance = ClientEyeAppearanceData.get(player.getUUID());
        int xSteps = local ? ModClientConfig.EYE_OFFSET_X.get() : appearance.x();
        int ySteps = local ? ModClientConfig.EYE_OFFSET_Y.get() : appearance.y();
        int sizeSteps = local ? ModClientConfig.EYE_SIZE_STEPS.get() : appearance.size();
        float xOffset = xSteps * 0.25F / 16.0F;
        float yOffset = ySteps * 0.25F / 16.0F;
        float halfSizeAdjustment = sizeSteps * 0.125F / 16.0F;
        eyeQuad(consumer, pose,
                LEFT_EYE_LEFT + xOffset - halfSizeAdjustment,
                LEFT_EYE_RIGHT + xOffset + halfSizeAdjustment,
                TOP + yOffset - halfSizeAdjustment,
                BOTTOM + yOffset + halfSizeAdjustment,
                0.0F, 0.5F, packedLight);
        eyeQuad(consumer, pose,
                RIGHT_EYE_LEFT + xOffset - halfSizeAdjustment,
                RIGHT_EYE_RIGHT + xOffset + halfSizeAdjustment,
                TOP + yOffset - halfSizeAdjustment,
                BOTTOM + yOffset + halfSizeAdjustment,
                0.5F, 1.0F, packedLight);
        poseStack.popPose();
    }

    private static void eyeQuad(VertexConsumer consumer, PoseStack.Pose pose,
                                float left, float right, float top, float bottom,
                                float minU, float maxU, int packedLight) {
        eyeVertex(consumer, pose, left, bottom, minU, 1.0F, packedLight);
        eyeVertex(consumer, pose, right, bottom, maxU, 1.0F, packedLight);
        eyeVertex(consumer, pose, right, top, maxU, 0.0F, packedLight);
        eyeVertex(consumer, pose, left, top, minU, 0.0F, packedLight);
    }

    private static void eyeVertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y,
                                  float u, float v, int packedLight) {
        consumer.vertex(pose.pose(), x, y, FRONT)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(packedLight)
                .normal(pose.normal(), 0.0F, 0.0F, -1.0F)
                .endVertex();
    }
}
