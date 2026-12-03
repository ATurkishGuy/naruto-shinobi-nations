package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.narutoshinobinations.mod.CuttingWoodProjectileEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class CuttingWoodProjectileRenderer extends EntityRenderer<CuttingWoodProjectileEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, "textures/entity/cutting_wood.png");

    public CuttingWoodProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(
            CuttingWoodProjectileEntity projectile,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {
        Vec3 projectilePosition = projectile.getPosition(partialTick);
        Entity owner = projectile.getVisualOwner();
        Vec3 armPosition;

        if (owner != null) {
            float ownerYaw = Mth.lerp(partialTick, owner.yRotO, owner.getYRot()) * Mth.DEG_TO_RAD;
            Vec3 look = new Vec3(-Mth.sin(ownerYaw), 0.0D, Mth.cos(ownerYaw));
            Vec3 right = new Vec3(-Mth.cos(ownerYaw), 0.0D, -Mth.sin(ownerYaw));
            armPosition = owner.getPosition(partialTick)
                    .add(0.0D, owner.getBbHeight() * 0.72D, 0.0D)
                    .add(right.scale(0.34D))
                    .add(look.scale(0.22D));
        } else {
            Vec3 motion = projectile.getDeltaMovement();
            Vec3 backwards = motion.lengthSqr() < 0.0001D ? new Vec3(0.0D, 0.0D, -1.0D) : motion.normalize().scale(-1.4D);
            armPosition = projectilePosition.add(backwards);
        }

        Vec3 relativeStart = armPosition.subtract(projectilePosition);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        double animation = (projectile.tickCount + partialTick) * 0.42D;

        for (int i = 0; i < 6; i++) {
            double angle = animation + i * (Math.PI * 2.0D / 6.0D);
            double radius = 0.055D + (i % 2) * 0.025D;
            Vec3 startOffset = new Vec3(
                    Math.cos(angle) * radius,
                    Math.sin(angle) * radius,
                    Math.sin(angle * 0.7D) * radius
            );
            Vec3 endOffset = new Vec3(
                    Math.cos(angle + 0.8D) * radius * 1.8D,
                    Math.sin(angle + 0.8D) * radius * 1.8D,
                    Math.cos(angle * 0.6D) * radius
            );
            drawRod(
                    poseStack,
                    consumer,
                    relativeStart.add(startOffset),
                    endOffset,
                    0.045F + (i % 3) * 0.012F,
                    packedLight
            );
        }

        super.render(projectile, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void drawRod(
            PoseStack poseStack,
            VertexConsumer consumer,
            Vec3 start,
            Vec3 end,
            float halfWidth,
            int packedLight
    ) {
        Vec3 direction = end.subtract(start);
        double length = direction.length();

        if (length < 0.01D) {
            return;
        }

        double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        float yaw = (float)(Math.atan2(direction.x, direction.z) * 180.0D / Math.PI);
        float pitch = (float)(-Math.atan2(direction.y, horizontal) * 180.0D / Math.PI);

        poseStack.pushPose();
        poseStack.translate(start.x, start.y, start.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));

        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        float w = halfWidth;
        float l = (float)length;

        quad(consumer, matrix, normal, -w, -w, 0, w, -w, 0, w, w, 0, -w, w, 0, 0, 0, -1, packedLight);
        quad(consumer, matrix, normal, w, -w, l, -w, -w, l, -w, w, l, w, w, l, 0, 0, 1, packedLight);
        quad(consumer, matrix, normal, -w, -w, l, -w, -w, 0, -w, w, 0, -w, w, l, -1, 0, 0, packedLight);
        quad(consumer, matrix, normal, w, -w, 0, w, -w, l, w, w, l, w, w, 0, 1, 0, 0, packedLight);
        quad(consumer, matrix, normal, -w, w, 0, w, w, 0, w, w, l, -w, w, l, 0, 1, 0, packedLight);
        quad(consumer, matrix, normal, -w, -w, l, w, -w, l, w, -w, 0, -w, -w, 0, 0, -1, 0, packedLight);
        poseStack.popPose();
    }

    private static void quad(
            VertexConsumer consumer,
            Matrix4f matrix,
            Matrix3f normal,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            float nx, float ny, float nz,
            int packedLight
    ) {
        vertex(consumer, matrix, normal, x1, y1, z1, 0.0F, 1.0F, nx, ny, nz, packedLight);
        vertex(consumer, matrix, normal, x2, y2, z2, 1.0F, 1.0F, nx, ny, nz, packedLight);
        vertex(consumer, matrix, normal, x3, y3, z3, 1.0F, 0.0F, nx, ny, nz, packedLight);
        vertex(consumer, matrix, normal, x4, y4, z4, 0.0F, 0.0F, nx, ny, nz, packedLight);
    }

    private static void vertex(
            VertexConsumer consumer,
            Matrix4f matrix,
            Matrix3f normal,
            float x,
            float y,
            float z,
            float u,
            float v,
            float nx,
            float ny,
            float nz,
            int packedLight
    ) {
        consumer.vertex(matrix, x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(packedLight)
                .normal(normal, nx, ny, nz)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(CuttingWoodProjectileEntity entity) {
        return TEXTURE;
    }
}
