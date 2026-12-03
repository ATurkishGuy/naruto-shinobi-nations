package org.narutoshinobinations.mod.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import org.narutoshinobinations.mod.*;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.core.animation.AnimationState;

public final class AvatarGeoModel<T extends Entity & AvatarVisual> extends GeoModel<T> {
    private ResourceLocation resource(String path){return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,path);}
    private String name(T entity){return entity instanceof SusanooEntity s?"susanoo_"+s.visualStage():"wood_human";}
    @Override public ResourceLocation getModelResource(T entity){return resource("geo/avatars/"+name(entity)+".geo.json");}
    @Override public ResourceLocation getTextureResource(T entity){return resource("textures/entity/avatars/"+(entity instanceof SusanooEntity s?name(entity)+"_"+s.variant():"wood_human")+".png");}
    @Override public ResourceLocation getAnimationResource(T entity){return resource("animations/avatars/"+name(entity)+".animation.json");}
    @Override public RenderType getRenderType(T entity,ResourceLocation texture){return entity instanceof SusanooEntity?RenderType.entityTranslucent(texture):RenderType.entityCutoutNoCull(texture);}
    @Override public void setCustomAnimations(T entity,long instanceId,AnimationState<T> state){
        super.setCustomAnimations(entity,instanceId,state);AvatarAnimationState.align(entity,this,state.getPartialTick());
        var minecraft=net.minecraft.client.Minecraft.getInstance();
        boolean own=entity instanceof WoodHumanEntity wood?wood.isOwnedBy(minecraft.player):entity instanceof SusanooEntity s&&s.isOwnedBy(minecraft.player);
        boolean first=own&&minecraft.options.getCameraType().isFirstPerson();
        for(var bone:getAnimationProcessor().getRegisteredBones()){
            String boneName=bone.getName();
            // First person keeps only arms, hands and the swords they grip; torso/head would cover the view.
            bone.setHidden(first&&!boneName.contains("arm_")&&!boneName.contains("hand_")&&!boneName.startsWith("sword_"));
            // The shoulder dragon leaves the Wood Human while it flies to / coils around a target.
            boolean dragonAway=entity instanceof WoodHumanEntity wood&&wood.dragonOut()&&boneName.equals("shoulder_dragon");
            if(dragonAway)bone.setHidden(true);
            bone.setChildrenHidden(dragonAway);
        }
    }
}
