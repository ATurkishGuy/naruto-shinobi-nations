package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.AsenaWolfEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

public final class AsenaWolfRenderer extends MobRenderer<AsenaWolfEntity, StableAsenaWolfModel> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,
                    "textures/entity/heritage/asena_celestial_wolf.png");

    public AsenaWolfRenderer(EntityRendererProvider.Context context) {
        super(context, new StableAsenaWolfModel(context.bakeLayer(ModelLayers.WOLF)), 1.7F);
    }

    @Override
    public void render(AsenaWolfEntity wolf, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.options.getCameraType().isFirstPerson()
                && wolf.isOwnedBy(minecraft.player)) return;
        poseStack.pushPose();
        poseStack.scale(4.0F, 4.0F, 4.0F);
        super.render(wolf, yaw, partialTick, poseStack, buffer, packedLight);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(AsenaWolfEntity wolf) {
        return TEXTURE;
    }
}
