package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.WoodHumanEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class WoodHumanRenderer extends GeoEntityRenderer<WoodHumanEntity> {
    public WoodHumanRenderer(EntityRendererProvider.Context context){super(context,new AvatarGeoModel<>());shadowRadius=5;}
    @Override public void render(WoodHumanEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffer,int light){
        pose.pushPose();pose.scale(29f/8,29f/8,29f/8);super.render(entity,yaw,partial,pose,buffer,light);pose.popPose();
    }
    /** GeckoLib passes yaw 0 for non-living entities; the rider steers, so face the rider's view. */
    @Override protected void applyRotations(WoodHumanEntity e,PoseStack pose,float age,float yaw,float partial){
        var owner=e.owner();super.applyRotations(e,pose,age,owner!=null?Mth.rotLerp(partial,owner.yRotO,owner.getYRot()):Mth.rotLerp(partial,e.yRotO,e.getYRot()),partial);
    }
}
