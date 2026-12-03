package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.narutoshinobinations.mod.FireNovaShardEntity;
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

public class FireNovaShardRenderer extends EntityRenderer<FireNovaShardEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, "textures/entity/fire_nova_shard.png");

    public FireNovaShardRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(FireNovaShardEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        float pulse = 1.0F + (float) Math.sin((entity.tickCount + partialTick) * 0.45F) * 0.12F;
        float halfWidth = 2.0F * pulse;
        float halfHeight = 0.9F * pulse;
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        int light = LightTexture.FULL_BRIGHT;

        vertex(consumer, matrix, normal, -halfWidth, halfHeight, 0.0F, 0.0F, light);
        vertex(consumer, matrix, normal, -halfWidth, -halfHeight, 0.0F, 1.0F, light);
        vertex(consumer, matrix, normal, halfWidth, -halfHeight, 1.0F, 1.0F, light);
        vertex(consumer, matrix, normal, halfWidth, halfHeight, 1.0F, 0.0F, light);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(FireNovaShardEntity entity) {
        return TEXTURE;
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal, float x, float y, float u, float v, int light) {
        consumer.vertex(matrix, x, y, 0.0F)
                .color(255, 255, 255, 235)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }
}
