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
import org.narutoshinobinations.mod.JiraiyaJutsuFxEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class JiraiyaJutsuFxRenderer extends EntityRenderer<JiraiyaJutsuFxEntity> {
    private static final ResourceLocation TOAD_FLAME = texture("jiraiya_toad_flame_fx16.png");
    private static final ResourceLocation GIANT_RASENGAN = texture("jiraiya_giant_rasengan_fx16.png");
    private static final ResourceLocation HAIR_NEEDLES = texture("jiraiya_hair_needles_fx16.png");

    public JiraiyaJutsuFxRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(JiraiyaJutsuFxEntity effect, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        int frame = switch (effect.kind()) {
            case JiraiyaJutsuFxEntity.TOAD_FLAME_PROJECTILE -> Math.floorMod(effect.tickCount, 12);
            case JiraiyaJutsuFxEntity.HAIR_NEEDLE_PROJECTILE -> 1 + Math.floorMod(effect.tickCount, 10);
            default -> 2 + Math.floorMod(effect.tickCount, 8);
        };
        float size = switch (effect.kind()) {
            case JiraiyaJutsuFxEntity.TOAD_FLAME_PROJECTILE -> 5.0F;
            case JiraiyaJutsuFxEntity.GIANT_RASENGAN_HAND -> 2.8F;
            default -> 3.6F;
        };
        poseStack.pushPose();
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        if (effect.kind() != JiraiyaJutsuFxEntity.GIANT_RASENGAN_HAND) {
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
                NarutoShinobiNationsMod.MOD_ID, "textures/entity/jiraiya_fx/" + file);
    }

    @Override
    public ResourceLocation getTextureLocation(JiraiyaJutsuFxEntity effect) {
        return switch (effect.kind()) {
            case JiraiyaJutsuFxEntity.TOAD_FLAME_PROJECTILE -> TOAD_FLAME;
            case JiraiyaJutsuFxEntity.GIANT_RASENGAN_HAND -> GIANT_RASENGAN;
            default -> HAIR_NEEDLES;
        };
    }
}
