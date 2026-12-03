package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.TrueSeveralThousandHandsEntity;

public final class TrueSeveralThousandHandsRenderer extends EntityRenderer<TrueSeveralThousandHandsEntity> {
    private static final double MAX_RENDER_DISTANCE_SQR = 2048.0D * 2048.0D;
    private final TrueSeveralThousandHandsModel.Baked model;

    public TrueSeveralThousandHandsRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new TrueSeveralThousandHandsModel.Baked(context.getModelSet());
        shadowRadius = 0.0F;
    }

    @Override
    public void render(TrueSeveralThousandHandsEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        model.render(
                poseStack,
                buffers,
                packedLight,
                entityRenderDispatcher.distanceToSqr(entity)
        );
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    @Override
    public boolean shouldRender(TrueSeveralThousandHandsEntity entity, Frustum frustum,
                                double cameraX, double cameraY, double cameraZ) {
        return entity.distanceToSqr(cameraX, cameraY, cameraZ) <= MAX_RENDER_DISTANCE_SQR;
    }

    @Override
    public ResourceLocation getTextureLocation(TrueSeveralThousandHandsEntity entity) {
        return TrueSeveralThousandHandsModel.CENTRAL_TEXTURE;
    }
}
