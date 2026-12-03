package org.narutoshinobinations.mod.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.WhiteHartEntity;

public final class WhiteHartRenderer extends MobRenderer<WhiteHartEntity,WhiteHartModel>{
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,"textures/entity/heritage/white_hart.png");
    public WhiteHartRenderer(EntityRendererProvider.Context c){super(c,new WhiteHartModel(c.bakeLayer(WhiteHartModel.LAYER)),.8F);}
    @Override public ResourceLocation getTextureLocation(WhiteHartEntity entity){return TEXTURE;}
}
