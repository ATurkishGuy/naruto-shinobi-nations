package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import org.narutoshinobinations.mod.MirageCloneEntity;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** Renders the current owner skin, armor, and held item at a harmless mirage proxy. */
public final class MirageCloneRenderer extends EntityRenderer<MirageCloneEntity> {
    private static final ResourceLocation FALLBACK = ResourceLocation.fromNamespaceAndPath(
            "minecraft", "textures/entity/player/wide/steve.png");

    public MirageCloneRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void render(MirageCloneEntity mirage, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int light) {
        Entity owner = mirage.level().getEntity(mirage.ownerId());
        if (owner instanceof AbstractClientPlayer player) {
            poseStack.pushPose();
            poseStack.scale(0.985F, 0.985F, 0.985F);
            EntityRenderer renderer = entityRenderDispatcher.getRenderer(player);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.5F);
            try {
                renderer.render(player, player.getYRot(), partialTick, poseStack, buffers, light);
            } finally {
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.disableBlend();
            }
            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(MirageCloneEntity mirage) {
        Entity owner = mirage.level().getEntity(mirage.ownerId());
        return owner instanceof AbstractClientPlayer player ? player.getSkinTextureLocation() : FALLBACK;
    }
}
