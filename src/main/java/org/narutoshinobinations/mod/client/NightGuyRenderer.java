package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.NightGuyEntity;

public final class NightGuyRenderer extends EntityRenderer<NightGuyEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/taijutsu/night_guy.png");
    private final NightGuyModel model;

    public NightGuyRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new NightGuyModel(context.bakeLayer(NightGuyModel.LAYER));
        shadowRadius = 0.0F;
    }

    @Override
    public void render(NightGuyEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int light) {
        pose.pushPose();
        float stableYaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - stableYaw));
        // Legacy renderer scale (0.6) multiplied by NightGuyModel.modelScale (1 / 2).
        // The negative X/Y axes and model-origin offset are the same transform RenderLiving used in 1.7.10.
        pose.scale(-0.3F, -0.3F, 0.3F);
        pose.translate(0.0D, -1.501D, 0.0D);
        model.renderToBuffer(pose, buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 0.78F);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(NightGuyEntity entity) {
        return TEXTURE;
    }
}
