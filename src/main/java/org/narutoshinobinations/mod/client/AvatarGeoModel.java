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
    @Override public ResourceLocation getTextureResource(T entity){return entity instanceof SusanooEntity s?SusanooColours.texture(s.visualStage(),s.variant()):resource("textures/entity/avatars/"+name(entity)+".png");}
    @Override public ResourceLocation getAnimationResource(T entity){return resource("animations/avatars/"+name(entity)+(entity instanceof SusanooEntity s&&s.visualStage()>2?SusanooLook.of(s.variant()).grip().suffix:"")+".animation.json");}
    @Override public RenderType getRenderType(T entity,ResourceLocation texture){return entity instanceof SusanooEntity?RenderType.entityTranslucent(texture):RenderType.entityCutoutNoCull(texture);}
    /** The string is in his fingers: SusanooAvatarRenderer draws it bent. */
    static boolean drawn(AvatarAction.Kind kind,double t){return kind==AvatarAction.Kind.BOW&&t>=AvatarCombatRules.BOW_NOCK&&t<AvatarCombatRules.BOW_RELEASE;}
    static boolean throughHisEyes(Entity entity){
        var minecraft=net.minecraft.client.Minecraft.getInstance();
        boolean own=entity instanceof WoodHumanEntity wood?wood.isOwnedBy(minecraft.player):entity instanceof SusanooEntity s&&s.isOwnedBy(minecraft.player);
        return own&&minecraft.options.getCameraType().isFirstPerson()&&minecraft.getCameraEntity()==minecraft.player;
    }
    @Override public void setCustomAnimations(T entity,long instanceId,AnimationState<T> state){
        super.setCustomAnimations(entity,instanceId,state);AvatarAnimationState.align(entity,this,state.getPartialTick());
        boolean first=throughHisEyes(entity),shield=first&&entity.avatarAction()>5&&entity.avatarAction()<12&&entity instanceof SusanooEntity s&&s.visualStage()>2&&SusanooLook.of(s.variant()).grip()==SusanooLook.Grip.ITEM;
        var kind=AvatarAction.Kind.values()[entity.avatarAction()];double t=entity.level().getGameTime()+state.getPartialTick()-entity.avatarActionStart();
        boolean bow=kind==AvatarAction.Kind.BOW,thrown=kind==AvatarAction.Kind.THROW&&t>=AvatarCombatRules.THROW_RELEASE&&t<AvatarCombatRules.THROW_BACK;
        for(var bone:getAnimationProcessor().getRegisteredBones()){
            String boneName=bone.getName();
            // First person keeps only what strikes: torso and head would cover the view, and so do a Susanoo's arms (a bone fist keeps its forearm).
            boolean arm=entity instanceof SusanooEntity s?s.visualStage()<3&&boneName.startsWith("forearm_"):boneName.contains("arm_");
            bone.setHidden(first&&!arm&&!boneName.contains("hand_")&&!boneName.startsWith("sword_")&&!boneName.startsWith("w_")
                    ||shield&&(boneName.equals("hand_left")||boneName.contains("_left")&&boneName.startsWith("w_"))   // the mirror would sweep across his eyes in a blow
                    ||boneName.startsWith("w_")&&entity instanceof SusanooEntity s&&!SusanooLook.holds(s.variant(),s.visualStage(),boneName)
                    ||bow&&boneName.startsWith("w_")&&boneName.contains("_right")||thrown&&boneName.startsWith("w_shuriken")||boneName.equals("w_bow_left_string")&&drawn(kind,t));
            if(boneName.equals("w_arrow_right"))bone.setHidden(!bow||t>=AvatarCombatRules.BOW_RELEASE-1)   /* the flying one is there by then */;
            if(boneName.equals("w_mirror_left_disc")){float s=first&&entity instanceof SusanooEntity g&&g.visualStage()<5?.5F:1;bone.setScaleX(s);bone.setScaleY(s);bone.setScaleZ(s);}   // half a body is near his own eyes
            if(boneName.equals("w_shuriken_left_disc"))bone.setRotX(kind==AvatarAction.Kind.THROW?(float)t*.9F:0);
            // The shoulder dragon leaves the Wood Human while it flies to / coils around a target.
            boolean dragonAway=entity instanceof WoodHumanEntity wood&&wood.dragonOut()&&boneName.equals("shoulder_dragon");
            if(dragonAway)bone.setHidden(true);
            bone.setChildrenHidden(dragonAway);
        }
    }
}
