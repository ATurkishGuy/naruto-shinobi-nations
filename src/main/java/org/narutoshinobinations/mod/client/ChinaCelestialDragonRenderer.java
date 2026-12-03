package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.ChinaCelestialDragonEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

public final class ChinaCelestialDragonRenderer extends MobRenderer<ChinaCelestialDragonEntity, ChinaCelestialDragonModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID, "textures/entity/heritage/china_celestial_dragon.png");

    public ChinaCelestialDragonRenderer(EntityRendererProvider.Context context) {
        super(context, new ChinaCelestialDragonModel(context.bakeLayer(ChinaCelestialDragonModel.LAYER)), 3.0F);
    }

    @Override
    public void render(ChinaCelestialDragonEntity dragon, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.options.getCameraType().isFirstPerson()
                && dragon.isOwnedBy(minecraft.player)) return;
        poseStack.pushPose();
        poseStack.scale(2.25F, 2.25F, 2.25F);
        super.render(dragon, yaw, partialTick, poseStack, buffer, light);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(ChinaCelestialDragonEntity dragon) {
        return TEXTURE;
    }
}
