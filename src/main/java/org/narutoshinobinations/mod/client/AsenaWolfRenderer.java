package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.AsenaWolfEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Asena, the she-wolf of the legend, in the player's place (assets-source/nations/turk.py). */
public final class AsenaWolfRenderer extends GeoEntityRenderer<AsenaWolfEntity> {
    private static final float SCALE = 0.45F;   // 3.9 blocks to the ears

    public AsenaWolfRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            private ResourceLocation at(String path) {
                return new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, path);
            }

            @Override
            public ResourceLocation getModelResource(AsenaWolfEntity e) {
                return at("geo/entity/turk_asena.geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(AsenaWolfEntity e) {
                return at("textures/entity/turk_asena.png");
            }

            @Override
            public ResourceLocation getAnimationResource(AsenaWolfEntity e) {
                return at("animations/entity/turk_asena.animation.json");
            }
        });
        shadowRadius = 1.7F;
    }

    @Override
    public void render(AsenaWolfEntity wolf, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.options.getCameraType().isFirstPerson() && wolf.isOwnedBy(minecraft.player)) return;
        pose.pushPose();
        pose.scale(SCALE, SCALE, SCALE);
        super.render(wolf, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }

    @Override
    public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        if (!BakedCubes.draw(pose, bone, buffer, light, overlay, red, green, blue, alpha)) super.renderCubesOfBone(pose, bone, buffer, light, overlay, red, green, blue, alpha);
    }
}
