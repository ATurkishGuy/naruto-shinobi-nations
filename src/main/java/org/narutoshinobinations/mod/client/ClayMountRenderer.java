package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.ClayMountEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Deidara's clay owl and C2 dragon, drawn big under their rider and tipped with his climb or dive. */
public class ClayMountRenderer extends GeoEntityRenderer<ClayMountEntity> {
    public ClayMountRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            private ResourceLocation at(String path) {
                return new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, path);
            }

            @Override
            public ResourceLocation getModelResource(ClayMountEntity e) {
                return at("geo/entity/" + e.kind() + ".geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(ClayMountEntity e) {
                return at("textures/entity/" + e.kind() + ".png");
            }

            @Override
            public ResourceLocation getAnimationResource(ClayMountEntity e) {
                return at("animations/entity/" + e.kind() + ".animation.json");
            }
        });
        shadowRadius = 1.2F;
    }

    @Override
    public void render(ClayMountEntity e, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        float scale = e.modelScale();
        pose.scale(scale, scale, scale);
        super.render(e, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }

    @Override
    protected void applyRotations(ClayMountEntity e, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick) {
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, e.yRotO, e.getYRot())));
        pose.translate(0.0D, 0.6D, 0.0D);   // tip about its middle, not its feet
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, e.xRotO, e.getXRot())));
        pose.translate(0.0D, -0.6D, 0.0D);
    }
}
