package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.narutoshinobinations.mod.FireDragonProjectileEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class FireDragonProjectileRenderer extends EntityRenderer<FireDragonProjectileEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, "textures/entity/fireball.png");
    private static final float BASE_SIZE = 3.2F;

    public FireDragonProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(
            FireDragonProjectileEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {
        poseStack.pushPose();
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        float pulse = 1.0F + (float) Math.sin((entity.tickCount + partialTick) * 0.28F) * 0.08F;
        float halfSize = BASE_SIZE * pulse * 0.5F;
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        int light = LightTexture.FULL_BRIGHT;

        vertex(consumer, matrix, normal, -halfSize, halfSize, 0.0F, 0.0F, light);
        vertex(consumer, matrix, normal, -halfSize, -halfSize, 0.0F, 1.0F, light);
        vertex(consumer, matrix, normal, halfSize, -halfSize, 1.0F, 1.0F, light);
        vertex(consumer, matrix, normal, halfSize, halfSize, 1.0F, 0.0F, light);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(FireDragonProjectileEntity entity) {
        return TEXTURE;
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal, float x, float y, float u, float v, int light) {
        consumer.vertex(matrix, x, y, 0.0F)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }
}
