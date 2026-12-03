package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.SusanooEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class SusanooAvatarRenderer extends GeoEntityRenderer<SusanooEntity> {
    public SusanooAvatarRenderer(EntityRendererProvider.Context context){super(context,new AvatarGeoModel<>());shadowRadius=0;}
    @Override public boolean shouldRender(SusanooEntity entity,Frustum f,double x,double y,double z){return entity.distanceToSqr(x,y,z)<384d*384;}
    @Override public void render(SusanooEntity e,float yaw,float partial,PoseStack pose,MultiBufferSource buffer,int light){
        var m=Minecraft.getInstance();var owner=e.owner();if(owner==null)return;
        // Stage 1 has no arms to show in first person; the rib cage would only block the view.
        if(e.visualStage()<2&&m.player==owner&&m.options.getCameraType().isFirstPerson())return;
        pose.pushPose();
        // Undo the independent entity interpolation: draw in this frame's owner coordinate system.
        pose.translate(Mth.lerp(partial,owner.xOld,owner.getX())-Mth.lerp(partial,e.xOld,e.getX()),
                Mth.lerp(partial,owner.yOld,owner.getY())-Mth.lerp(partial,e.yOld,e.getY()),
                Mth.lerp(partial,owner.zOld,owner.getZ())-Mth.lerp(partial,e.zOld,e.getZ()));
        float scale=e.getBbHeight()/8;pose.scale(scale,scale,scale);
        super.render(e,Mth.rotLerp(partial,owner.yRotO,owner.getYRot()),partial,pose,buffer,LightTexture.FULL_BRIGHT);pose.popPose();
    }
    /** GeckoLib passes yaw 0 for non-living entities; face the owner's view like a Bijuu form. */
    @Override protected void applyRotations(SusanooEntity e,PoseStack pose,float age,float yaw,float partial){
        var owner=e.owner();super.applyRotations(e,pose,age,owner!=null?Mth.rotLerp(partial,owner.yRotO,owner.getYRot()):Mth.rotLerp(partial,e.yRotO,e.getYRot()),partial);
    }
}
