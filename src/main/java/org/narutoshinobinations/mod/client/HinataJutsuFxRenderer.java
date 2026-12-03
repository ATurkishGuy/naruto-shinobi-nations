package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.HinataJutsuFxEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class HinataJutsuFxRenderer extends EntityRenderer<HinataJutsuFxEntity> {
    private static final ResourceLocation TWIN_LIONS = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/hinata_fx/hinata_twin_lions_fx16.png");

    public HinataJutsuFxRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(HinataJutsuFxEntity effect, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        int frame = Math.floorMod(effect.tickCount, 16);
        poseStack.pushPose();
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        drawFrame(poseStack, buffer, frame, 2.35F);
        poseStack.popPose();
        super.render(effect, yaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void drawFrame(PoseStack poseStack, MultiBufferSource buffer, int frame, float size) {
        int column = frame & 3;
        int row = frame >> 2;
        float inset = 0.5F / 1024.0F;
        float u0 = column * 0.25F + inset;
        float u1 = (column + 1) * 0.25F - inset;
        float v0 = row * 0.25F + inset;
        float v1 = (row + 1) * 0.25F - inset;
        float half = size * 0.5F;
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TWIN_LIONS));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        vertex(consumer, matrix, normal, -half, half, u0, v0);
        vertex(consumer, matrix, normal, -half, -half, u0, v1);
        vertex(consumer, matrix, normal, half, -half, u1, v1);
        vertex(consumer, matrix, normal, half, half, u1, v0);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                               float x, float y, float u, float v) {
        consumer.vertex(matrix, x, y, 0.0F)
                .color(255, 255, 255, 245)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(HinataJutsuFxEntity effect) {
        return TWIN_LIONS;
    }
}
