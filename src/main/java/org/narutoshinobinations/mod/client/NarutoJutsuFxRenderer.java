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
import org.narutoshinobinations.mod.NarutoJutsuFxEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class NarutoJutsuFxRenderer extends EntityRenderer<NarutoJutsuFxEntity> {
    private static final ResourceLocation SMOKE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/naruto_fx/naruto_shadow_clone_smoke_fx16.png");
    private static final ResourceLocation RASENGAN = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/naruto_fx/naruto_rasengan_fx16.png");
    private static final ResourceLocation RASENSHURIKEN = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/naruto_fx/naruto_rasenshuriken_fx16.png");

    public NarutoJutsuFxRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(NarutoJutsuFxEntity effect, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        int frame = effect.kind() == NarutoJutsuFxEntity.SHADOW_CLONE_SMOKE
                ? Math.min(15, (int) (((effect.tickCount + partialTick) / Math.max(1.0F, effect.duration())) * 16.0F))
                : Math.floorMod(effect.tickCount, 16);
        float size = switch (effect.kind()) {
            case NarutoJutsuFxEntity.RASENGAN_HAND -> 0.78F;
            case NarutoJutsuFxEntity.RASENSHURIKEN_PROJECTILE -> 2.2F;
            default -> 2.0F;
        };
        drawFrame(poseStack, buffer, getTextureLocation(effect), frame, size, 245);
        super.render(effect, yaw, partialTick, poseStack, buffer, packedLight);
    }

    private void drawFrame(PoseStack poseStack, MultiBufferSource buffer, ResourceLocation texture,
                           int frame, float size, int alpha) {
        int column = frame & 3;
        int row = frame >> 2;
        float inset = 0.5F / 1024.0F;
        float u0 = column * 0.25F + inset;
        float u1 = (column + 1) * 0.25F - inset;
        float v0 = row * 0.25F + inset;
        float v1 = (row + 1) * 0.25F - inset;
        float half = size * 0.5F;

        poseStack.pushPose();
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(texture));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        vertex(consumer, matrix, normal, -half, half, u0, v0, alpha);
        vertex(consumer, matrix, normal, -half, -half, u0, v1, alpha);
        vertex(consumer, matrix, normal, half, -half, u1, v1, alpha);
        vertex(consumer, matrix, normal, half, half, u1, v0, alpha);
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                               float x, float y, float u, float v, int alpha) {
        consumer.vertex(matrix, x, y, 0.0F)
                .color(255, 255, 255, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(NarutoJutsuFxEntity effect) {
        return switch (effect.kind()) {
            case NarutoJutsuFxEntity.RASENGAN_HAND -> RASENGAN;
            case NarutoJutsuFxEntity.RASENSHURIKEN_PROJECTILE -> RASENSHURIKEN;
            default -> SMOKE;
        };
    }
}
