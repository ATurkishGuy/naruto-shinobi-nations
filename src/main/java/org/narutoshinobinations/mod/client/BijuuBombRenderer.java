package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.narutoshinobinations.mod.BijuuBombEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Full-bright 3D sphere used for the anime-style growing Bijuu Bomb core. */
public final class BijuuBombRenderer extends EntityRenderer<BijuuBombEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/bijuu/bijuu_bomb_core.png");

    public BijuuBombRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override public void render(BijuuBombEntity entity, float yaw, float partialTick, PoseStack pose,
                                 MultiBufferSource buffer, int light) {
        pose.pushPose();
        float pulse = 1.0F + (float) Math.sin((entity.tickCount + partialTick) * 0.36F) * 0.045F;
        float radius = entity.visualRadius() * pulse;
        pose.scale(radius, radius, radius);
        pose.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 4.0F));
        pose.mulPose(Axis.XP.rotationDegrees(-8.0F));
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        sphere(consumer, pose.last(), 14, 22, 255, 255, 255, 246);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    /** Unit sphere; the vertex colour tints the texture (Chibaku reuses it nearly black). */
    static void sphere(VertexConsumer consumer, PoseStack.Pose pose,
                       int latitudeSteps, int longitudeSteps, int red, int green, int blue, int alpha) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        for (int lat = 0; lat < latitudeSteps; lat++) {
            float v0 = lat / (float) latitudeSteps;
            float v1 = (lat + 1) / (float) latitudeSteps;
            double theta0 = Math.PI * (v0 - 0.5D);
            double theta1 = Math.PI * (v1 - 0.5D);
            float y0 = (float) Math.sin(theta0);
            float y1 = (float) Math.sin(theta1);
            float ring0 = (float) Math.cos(theta0);
            float ring1 = (float) Math.cos(theta1);
            for (int lon = 0; lon < longitudeSteps; lon++) {
                float u0 = lon / (float) longitudeSteps;
                float u1 = (lon + 1) / (float) longitudeSteps;
                double phi0 = Math.PI * 2.0D * u0;
                double phi1 = Math.PI * 2.0D * u1;
                float x00 = ring0 * (float) Math.cos(phi0);
                float z00 = ring0 * (float) Math.sin(phi0);
                float x01 = ring0 * (float) Math.cos(phi1);
                float z01 = ring0 * (float) Math.sin(phi1);
                float x10 = ring1 * (float) Math.cos(phi0);
                float z10 = ring1 * (float) Math.sin(phi0);
                float x11 = ring1 * (float) Math.cos(phi1);
                float z11 = ring1 * (float) Math.sin(phi1);
                vertex(consumer, matrix, normal, x00, y0, z00, u0, 1.0F - v0, red, green, blue, alpha);
                vertex(consumer, matrix, normal, x01, y0, z01, u1, 1.0F - v0, red, green, blue, alpha);
                vertex(consumer, matrix, normal, x11, y1, z11, u1, 1.0F - v1, red, green, blue, alpha);
                vertex(consumer, matrix, normal, x10, y1, z10, u0, 1.0F - v1, red, green, blue, alpha);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                               float x, float y, float z, float u, float v, int red, int green, int blue, int alpha) {
        consumer.vertex(matrix, x, y, z).color(red, green, blue, alpha).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, x, y, z).endVertex();
    }

    @Override public ResourceLocation getTextureLocation(BijuuBombEntity entity) { return TEXTURE; }
}
