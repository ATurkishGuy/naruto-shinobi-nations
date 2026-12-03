package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PolarBearModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.MorozBearEntity;

/** Uses Minecraft's full polar-bear UV and living quadruped animation rig. */
public final class MorozBearRenderer extends MobRenderer<MorozBearEntity, PolarBearModel<MorozBearEntity>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/bear/polarbear.png");

    public MorozBearRenderer(EntityRendererProvider.Context context) {
        super(context, new PolarBearModel<>(context.bakeLayer(ModelLayers.POLAR_BEAR)), 0.9F);
    }

    @Override protected void scale(MorozBearEntity entity, PoseStack pose, float partialTick) {
        pose.scale(1.35F, 1.35F, 1.35F);
    }

    @Override public ResourceLocation getTextureLocation(MorozBearEntity entity) { return TEXTURE; }
}
