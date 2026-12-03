package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.SusanooEntity;

public final class SusanooRenderer extends EntityRenderer<SusanooEntity> {
    private static final ResourceLocation[] STAGE_TEXTURES = {
            stageTexture(1),
            stageTexture(2),
            stageTexture(3),
            stageTexture(4),
            stageTexture(5),
            stageTexture(6)
    };
    private final SusanooModel model;

    public SusanooRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new SusanooModel(context.bakeLayer(SusanooModel.LAYER));
        shadowRadius = 0.0F;
    }

    @Override
    public void render(SusanooEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null
                && minecraft.options.getCameraType().isFirstPerson()
                && entity.isOwnedBy(minecraft.player)) {
            return;
        }

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        float scale = switch (entity.visualStage()) {
            case 1 -> 0.90F;
            case 2 -> 1.05F;
            case 3 -> 1.18F;
            case 4 -> 1.32F;
            case 5 -> 1.52F;
            default -> 3.40F;
        };
        // Every form shares a ground-level origin, so feet never drift above or below terrain.
        poseStack.scale(-scale, -scale, scale);
        model.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTick, 0.0F, 0.0F);
        float shieldFlash = entity.shieldFlash(partialTick);
        ResourceLocation texture = textureForStage(entity.visualStage());
        model.renderToBuffer(
                poseStack,
                buffer.getBuffer(RenderType.entityTranslucent(texture)),
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                0.92F + shieldFlash * 0.08F,
                0.80F + shieldFlash * 0.20F,
                1.0F,
                0.78F + shieldFlash * 0.18F
        );
        model.renderToBuffer(
                poseStack,
                buffer.getBuffer(RenderType.entityTranslucent(texture)),
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                0.98F,
                0.88F,
                1.0F,
                0.10F + shieldFlash * 0.12F
        );
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public boolean shouldRender(SusanooEntity entity, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
        return entity.distanceToSqr(cameraX, cameraY, cameraZ) < 384.0D * 384.0D;
    }

    @Override
    public ResourceLocation getTextureLocation(SusanooEntity entity) {
        return textureForStage(entity.visualStage());
    }

    private static ResourceLocation textureForStage(int stage) {
        return STAGE_TEXTURES[Math.max(1, Math.min(6, stage)) - 1];
    }

    private static ResourceLocation stageTexture(int stage) {
        return ResourceLocation.fromNamespaceAndPath(
                NarutoShinobiNationsMod.MOD_ID,
                "textures/entity/susanoo/stages/susanoo_stage_" + stage + ".png"
        );
    }

    public static float playerVisualOffset(int stage) {
        return SusanooEntity.playerVisualOffset(stage);
    }
}
