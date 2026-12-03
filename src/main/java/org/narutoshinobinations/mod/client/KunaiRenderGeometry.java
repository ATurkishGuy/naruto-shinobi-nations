package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

final class KunaiRenderGeometry {
    private KunaiRenderGeometry() {
    }

    static void render(Entity entity, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, ResourceLocation texture) {
        render(
                Mth.lerp(partialTick, entity.yRotO, entity.getYRot()),
                Mth.lerp(partialTick, entity.xRotO, entity.getXRot()),
                poseStack,
                buffer,
                packedLight,
                texture
        );
    }

    static void render(float renderYaw, float renderPitch, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, ResourceLocation texture) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(renderYaw - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(renderPitch));
        poseStack.mulPose(Axis.XP.rotationDegrees(45.0F));
        // Exact 1.7.10 FlyingThunderKunaiRender transform and dimensions.
        poseStack.scale(0.05625F, 0.05625F, 0.05625F);
        poseStack.translate(-4.0F, 0.0F, 0.0F);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose pose = poseStack.last();

        // Four crossed faces keep the kunai visible from every camera angle.
        for (int side = 0; side < 4; side++) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            drawBody(consumer, pose.pose(), pose.normal(), packedLight);
        }
        drawCap(consumer, pose.pose(), pose.normal(), packedLight, false);
        drawCap(consumer, pose.pose(), pose.normal(), packedLight, true);
        poseStack.popPose();
    }

    private static void drawBody(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal, int light) {
        vertex(consumer, matrix, normal, -8.0F, -2.0F, 0.0F, 0.0F, 0.0F, light, 0.0F, 0.0F, 1.0F);
        vertex(consumer, matrix, normal, 8.0F, -2.0F, 0.0F, 0.5F, 0.0F, light, 0.0F, 0.0F, 1.0F);
        vertex(consumer, matrix, normal, 8.0F, 2.0F, 0.0F, 0.5F, 0.15625F, light, 0.0F, 0.0F, 1.0F);
        vertex(consumer, matrix, normal, -8.0F, 2.0F, 0.0F, 0.0F, 0.15625F, light, 0.0F, 0.0F, 1.0F);
    }

    private static void drawCap(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                                int light, boolean reverse) {
        float x = -7.0F;
        float nx = reverse ? -1.0F : 1.0F;
        if (!reverse) {
            vertex(consumer, matrix, normal, x, -2.0F, -2.0F, 0.0F, 0.15625F, light, nx, 0.0F, 0.0F);
            vertex(consumer, matrix, normal, x, -2.0F, 2.0F, 0.15625F, 0.15625F, light, nx, 0.0F, 0.0F);
            vertex(consumer, matrix, normal, x, 2.0F, 2.0F, 0.15625F, 0.3125F, light, nx, 0.0F, 0.0F);
            vertex(consumer, matrix, normal, x, 2.0F, -2.0F, 0.0F, 0.3125F, light, nx, 0.0F, 0.0F);
        } else {
            vertex(consumer, matrix, normal, x, 2.0F, -2.0F, 0.0F, 0.15625F, light, nx, 0.0F, 0.0F);
            vertex(consumer, matrix, normal, x, 2.0F, 2.0F, 0.15625F, 0.15625F, light, nx, 0.0F, 0.0F);
            vertex(consumer, matrix, normal, x, -2.0F, 2.0F, 0.15625F, 0.3125F, light, nx, 0.0F, 0.0F);
            vertex(consumer, matrix, normal, x, -2.0F, -2.0F, 0.0F, 0.3125F, light, nx, 0.0F, 0.0F);
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                               float x, float y, float z, float u, float v, int light,
                               float normalX, float normalY, float normalZ) {
        consumer.vertex(matrix, x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal, normalX, normalY, normalZ)
                .endVertex();
    }
}
