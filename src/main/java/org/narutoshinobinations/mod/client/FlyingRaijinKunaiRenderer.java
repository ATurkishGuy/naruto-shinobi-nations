package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.narutoshinobinations.mod.FlyingRaijinKunaiEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** A compact crossed-plane model using the purpose-built full kunai texture. */
public final class FlyingRaijinKunaiRenderer extends EntityRenderer<FlyingRaijinKunaiEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.tryBuild(
            NarutoShinobiNationsMod.MOD_ID,
            "textures/entity/flying_raijin_kunai_generated.png"
    );
    private static final float HALF_LENGTH = 0.68F;
    private static final float HALF_HEIGHT = 0.265F;

    public FlyingRaijinKunaiRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(FlyingRaijinKunaiEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float renderYaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float renderPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(renderYaw - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(renderPitch));

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        drawPlane(poseStack.last(), consumer, packedLight);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        drawPlane(poseStack.last(), consumer, packedLight);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void drawPlane(PoseStack.Pose pose, VertexConsumer consumer, int light) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        vertex(consumer, matrix, normal, -HALF_LENGTH, -HALF_HEIGHT, 0.0F, 0.0F, 1.0F, light);
        vertex(consumer, matrix, normal, HALF_LENGTH, -HALF_HEIGHT, 0.0F, 1.0F, 1.0F, light);
        vertex(consumer, matrix, normal, HALF_LENGTH, HALF_HEIGHT, 0.0F, 1.0F, 0.0F, light);
        vertex(consumer, matrix, normal, -HALF_LENGTH, HALF_HEIGHT, 0.0F, 0.0F, 0.0F, light);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                               float x, float y, float z, float u, float v, int light) {
        consumer.vertex(matrix, x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal, 0.0F, 0.0F, 1.0F)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(FlyingRaijinKunaiEntity entity) {
        return TEXTURE;
    }
}
