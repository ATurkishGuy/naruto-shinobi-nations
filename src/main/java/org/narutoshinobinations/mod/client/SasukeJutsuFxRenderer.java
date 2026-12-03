package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.SasukeJutsuFxEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class SasukeJutsuFxRenderer extends EntityRenderer<SasukeJutsuFxEntity> {
    private static final ResourceLocation CHIDORI = texture("sasuke_chidori_fx16.png");
    private static final ResourceLocation GREAT_FIREBALL = texture("sasuke_great_fireball_fx16.png");
    private static final ResourceLocation SUSANOO_ARROW = texture("sasuke_susanoo_arrow_fx16.png");
    private static final ResourceLocation SUSANOO_RIBCAGE = texture("sasuke_susanoo_ribcage_fx16.png");

    public SasukeJutsuFxRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(SasukeJutsuFxEntity effect, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        int frame = effect.kind() == SasukeJutsuFxEntity.SUSANOO_RIBCAGE
                ? Math.min(15, (int) (((effect.tickCount + partialTick) / Math.max(1.0F, effect.duration())) * 16.0F))
                : Math.floorMod(effect.tickCount, 16);
        float size = switch (effect.kind()) {
            case SasukeJutsuFxEntity.CHIDORI_HAND -> 0.92F;
            case SasukeJutsuFxEntity.GREAT_FIREBALL_PROJECTILE -> 4.6F;
            case SasukeJutsuFxEntity.SUSANOO_ARROW_PROJECTILE -> 3.0F;
            default -> 3.25F;
        };

        poseStack.pushPose();
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        if (effect.kind() == SasukeJutsuFxEntity.GREAT_FIREBALL_PROJECTILE
                || effect.kind() == SasukeJutsuFxEntity.SUSANOO_ARROW_PROJECTILE) {
            rotateTowardScreenMotion(effect.linkedEntity(), poseStack);
        }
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

    private void rotateTowardScreenMotion(Entity linked, PoseStack poseStack) {
        if (linked == null) return;
        Vec3 motion = linked.getDeltaMovement();
        if (motion.lengthSqr() < 0.0001D) return;
        Camera camera = entityRenderDispatcher.camera;
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        double screenRight = -(motion.x * left.x + motion.y * left.y + motion.z * left.z);
        double screenUp = motion.x * up.x + motion.y * up.y + motion.z * up.z;
        if (screenRight * screenRight + screenUp * screenUp < 0.0001D) return;
        poseStack.mulPose(Axis.ZP.rotationDegrees((float) Math.toDegrees(Math.atan2(screenUp, screenRight))));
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
                NarutoShinobiNationsMod.MOD_ID, "textures/entity/sasuke_fx/" + file);
    }

    @Override
    public ResourceLocation getTextureLocation(SasukeJutsuFxEntity effect) {
        return switch (effect.kind()) {
            case SasukeJutsuFxEntity.CHIDORI_HAND -> CHIDORI;
            case SasukeJutsuFxEntity.GREAT_FIREBALL_PROJECTILE -> GREAT_FIREBALL;
            case SasukeJutsuFxEntity.SUSANOO_ARROW_PROJECTILE -> SUSANOO_ARROW;
            default -> SUSANOO_RIBCAGE;
        };
    }
}
