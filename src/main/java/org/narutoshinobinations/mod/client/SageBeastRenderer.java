package org.narutoshinobinations.mod.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.SageBeastEntity;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** A sage beast: geo/summon/[kind].geo.json at the kind's scale, with its family's animations. */
public final class SageBeastRenderer extends GeoEntityRenderer<SageBeastEntity> {
    public SageBeastRenderer(EntityRendererProvider.Context context, SageBeastEntity.Kind kind) {
        super(context, new GeoModel<>() {
            private final ResourceLocation model = id("geo/summon/" + kind.key() + ".geo.json");
            private final ResourceLocation texture = id("textures/entity/summon/" + kind.key() + ".png");
            private final ResourceLocation animations = id("animations/summon/" + kind.family().name().toLowerCase(java.util.Locale.ROOT) + ".animation.json");

            @Override public ResourceLocation getModelResource(SageBeastEntity beast) { return model; }
            @Override public ResourceLocation getTextureResource(SageBeastEntity beast) { return texture; }
            @Override public ResourceLocation getAnimationResource(SageBeastEntity beast) { return animations; }
        });
        withScale(kind.scale());
        shadowRadius = kind.width() * 0.45F;
    }

    /** A Katsuyu piece riding the viewer's own head would cover their sight in first person: only others see it. */
    @Override
    public boolean shouldRender(SageBeastEntity beast, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        boolean rides = beast.kind() == SageBeastEntity.Kind.KATSUYU_SMALL || beast.kind() == SageBeastEntity.Kind.FUKASAKU || beast.kind() == SageBeastEntity.Kind.SHIMA;   // on the shoulders they would fill the top of the view
        if (mc.player != null && mc.options.getCameraType().isFirstPerson() && rides
                && (beast.getVehicle() == mc.player || beast.distanceToSqr(mc.player.getEyePosition()) < 4.0D)) return false;
        return super.shouldRender(beast, frustum, x, y, z);
    }

    /** The kind's own scale times the beast's growth (Gamakichi grows with the bond). */
    @Override
    public void scaleModelForRender(float widthScale, float heightScale, com.mojang.blaze3d.vertex.PoseStack poseStack, SageBeastEntity animatable,
                                    software.bernie.geckolib.cache.object.BakedGeoModel model, boolean isReRender, float partialTick, int packedLight, int packedOverlay) {
        float g = animatable.growth();
        super.scaleModelForRender(widthScale * g, heightScale * g, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, path);
    }
}
