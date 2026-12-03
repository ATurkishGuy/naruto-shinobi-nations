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
import org.narutoshinobinations.mod.TsunadeJutsuFxEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class TsunadeJutsuFxRenderer extends EntityRenderer<TsunadeJutsuFxEntity> {
    private static final ResourceLocation HEAVEN_KICK = texture("tsunade_heaven_kick_fx16.png");
    private static final ResourceLocation CHAKRA_PUNCH = texture("tsunade_chakra_punch_fx16.png");
    private static final ResourceLocation HUNDRED_SEAL = texture("tsunade_hundred_seal_fx16.png");

    public TsunadeJutsuFxRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(TsunadeJutsuFxEntity effect, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        int frame = effect.kind() == TsunadeJutsuFxEntity.HUNDRED_SEAL
                ? 3 + Math.floorMod(effect.tickCount, 9)
                : Math.min(15, (int) (((effect.tickCount + partialTick) / Math.max(1.0F, effect.duration())) * 16.0F));
        float size = switch (effect.kind()) {
            case TsunadeJutsuFxEntity.HEAVEN_KICK -> 8.5F;
            case TsunadeJutsuFxEntity.CHAKRA_PUNCH -> 5.5F;
            default -> 3.5F;
        };
        poseStack.pushPose();
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        drawFrame(poseStack, buffer, getTextureLocation(effect), frame, size);
        poseStack.popPose();
        super.render(effect, yaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void drawFrame(PoseStack poseStack, MultiBufferSource buffer, ResourceLocation texture,
                                  int frame, float size) {
        int column = frame & 3;
        int row = frame >> 2;
        float inset = 0.5F / 1024.0F;
        float u0 = column * 0.25F + inset;
        float u1 = (column + 1) * 0.25F - inset;
        float v0 = row * 0.25F + inset;
        float v1 = (row + 1) * 0.25F - inset;
        float half = size * 0.5F;
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(texture));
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

    private static ResourceLocation texture(String file) {
        return ResourceLocation.fromNamespaceAndPath(
                NarutoShinobiNationsMod.MOD_ID, "textures/entity/tsunade_fx/" + file);
    }

    @Override
    public ResourceLocation getTextureLocation(TsunadeJutsuFxEntity effect) {
        return switch (effect.kind()) {
            case TsunadeJutsuFxEntity.HEAVEN_KICK -> HEAVEN_KICK;
            case TsunadeJutsuFxEntity.CHAKRA_PUNCH -> CHAKRA_PUNCH;
            default -> HUNDRED_SEAL;
        };
    }
}
