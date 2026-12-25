package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.narutoshinobinations.mod.ChinaCelestialDragonEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The nation clans' beasts: the white hart, the Siberian bear and the celestial dragon (assets-source/nations). */
public final class NationBeastRenderer<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T> {
    private final float scale;

    public NationBeastRenderer(EntityRendererProvider.Context context, String model, float scale, float shadow) {
        super(context, new GeoModel<>() {
            private ResourceLocation at(String path) {
                return new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, path);
            }

            @Override
            public ResourceLocation getModelResource(T e) {
                return at("geo/entity/" + model + ".geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(T e) {
                return at("textures/entity/" + model + ".png");
            }

            @Override
            public ResourceLocation getAnimationResource(T e) {
                return at("animations/entity/" + model + ".animation.json");
            }
        });
        this.scale = scale;
        shadowRadius = shadow;
    }

    @Override
    public void render(T beast, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.options.getCameraType().isFirstPerson()
                && beast instanceof ChinaCelestialDragonEntity dragon && dragon.isOwnedBy(minecraft.player)) return;
        pose.pushPose();
        pose.scale(scale, scale, scale);
        super.render(beast, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }

    @Override
    public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        if (!BakedCubes.draw(pose, bone, buffer, light, overlay, red, green, blue, alpha)) super.renderCubesOfBone(pose, bone, buffer, light, overlay, red, green, blue, alpha);
    }
}
