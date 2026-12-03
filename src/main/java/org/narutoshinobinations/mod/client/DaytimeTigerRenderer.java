package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.narutoshinobinations.mod.DaytimeTigerEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class DaytimeTigerRenderer extends EntityRenderer<DaytimeTigerEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/taijutsu/daytime_tiger.png");
    private final DaytimeTigerModel model;
    public DaytimeTigerRenderer(EntityRendererProvider.Context context) {
        super(context); model = new DaytimeTigerModel(context.bakeLayer(DaytimeTigerModel.LAYER)); shadowRadius = 0;
    }
    @Override public void render(DaytimeTigerEntity e, float yaw, float pt, PoseStack pose,
                                 MultiBufferSource buffer, int light) {
        pose.pushPose();
        float stableYaw = Mth.rotLerp(pt, e.yRotO, e.getYRot());
        float stablePitch = Mth.lerp(pt, e.xRotO, e.getXRot());
        pose.translate(1.0D, 5.2D, 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees(stableYaw - 180.0F));
        pose.mulPose(Axis.XP.rotationDegrees(stablePitch));
        pose.mulPose(Axis.XP.rotationDegrees(180.0F));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.scale(7, 7, 7);
        model.renderToBuffer(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }
    @Override public ResourceLocation getTextureLocation(DaytimeTigerEntity e) { return TEXTURE; }
}
