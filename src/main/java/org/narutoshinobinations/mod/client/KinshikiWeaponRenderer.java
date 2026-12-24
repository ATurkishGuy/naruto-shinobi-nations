package org.narutoshinobinations.mod.client;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** Kinshiki's chakra weapons: lit from within (full bright), their glowing edges see-through. */
public class KinshikiWeaponRenderer<T extends net.minecraft.world.item.Item & software.bernie.geckolib.animatable.GeoItem> extends GeoItemRenderer<T> {
    public KinshikiWeaponRenderer(String id) {
        super(new DefaultedItemGeoModel<>(new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, id)));
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    public void renderByItem(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.ItemDisplayContext context,
                             com.mojang.blaze3d.vertex.PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super.renderByItem(stack, context, pose, buffers, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, overlay);
    }
}
