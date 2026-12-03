package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.ChibakuCoreEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Chibaku's black sphere: an opaque, matte, unlit black ball (the Bijuu Bomb mesh tinted to black). */
public final class ChibakuCoreRenderer extends EntityRenderer<ChibakuCoreEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/bijuu/bijuu_bomb_core.png");

    public ChibakuCoreRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(ChibakuCoreEntity orb, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = orb.tickCount + partial;
        float radius = orb.radius() * (1.0F + (float)Math.sin(time * 0.2F) * 0.03F);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(time * 3.0F));
        pose.scale(radius, radius, radius);
        BijuuBombRenderer.sphere(buffers.getBuffer(RenderType.entitySolid(TEXTURE)), pose.last(), 24, 36, 6, 5, 8, 255);
        pose.popPose();
        super.render(orb, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ChibakuCoreEntity orb) {
        return TEXTURE;
    }
}
