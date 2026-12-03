package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.*;
import com.mojang.math.Axis;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Black opaque double-sided geometry; shell holes use the same rule as server damage. */
public final class JuubiOrbRenderer extends EntityRenderer<JuubiOrbEntity> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(
            NarutoShinobiNationsMod.MOD_ID,"textures/entity/bijuu/bijuu_bomb_core.png");
    public JuubiOrbRenderer(EntityRendererProvider.Context context) { super(context); shadowRadius=0; }
    @Override public boolean shouldRender(JuubiOrbEntity o,net.minecraft.client.renderer.culling.Frustum f,double x,double y,double z) {
        return true;
    }
    @Override public void render(JuubiOrbEntity o,float yaw,float partial,PoseStack pose,MultiBufferSource buffer,int light) {
        var mc=Minecraft.getInstance();
        var owner=o.ownerId()==null?null:o.level().getPlayerByUUID(o.ownerId());
        float bodyYaw=owner==null?o.getYRot():net.minecraft.util.Mth.rotLerp(partial,owner.yBodyRotO,owner.yBodyRot);
        if(o.state()==JuubiOrbEntity.HAND || o.state()==JuubiOrbEntity.SHIELD) return;
        boolean attached=o.state()>=JuubiOrbEntity.BACK && o.state()<=JuubiOrbEntity.PLATFORM;
        if(attached && owner==null) return;
        pose.pushPose();
        if(attached) {
            var anchor=JuubiOrbAttachment.position(net.minecraft.util.Mth.lerp(partial,owner.xo,owner.getX()),
                    net.minecraft.util.Mth.lerp(partial,owner.yo,owner.getY()),
                    net.minecraft.util.Mth.lerp(partial,owner.zo,owner.getZ()),o.index(),o.state(),bodyYaw);
            pose.translate(anchor.x()-net.minecraft.util.Mth.lerp(partial,o.xo,o.getX()),
                    anchor.y()-net.minecraft.util.Mth.lerp(partial,o.yo,o.getY()),
                    anchor.z()-net.minecraft.util.Mth.lerp(partial,o.zo,o.getZ()));
        }
        if(o.state()==JuubiOrbEntity.DEFENSE) {
            // All defense bodies share a center. Only the lowest participating index draws the shell.
            for(var entity:mc.level.entitiesForRendering())
                if(entity instanceof JuubiOrbEntity other && o.ownerId().equals(other.ownerId())
                        && other.state()==JuubiOrbEntity.DEFENSE && other.index()<o.index()) {
                    pose.popPose(); return;
                }
            pose.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
            pose.scale(1.05f,1.45f,1.05f); sphere(pose,buffer,o.defenseCount());
        } else if(o.state()==JuubiOrbEntity.PLATFORM) {
            pose.scale(.65f,.06f,.65f); sphere(pose,buffer,6);
        } else if(o.state()==JuubiOrbEntity.BACK) {
            pose.scale(.18f,.18f,.18f); sphere(pose,buffer,6);
        } else if(o.state()==JuubiOrbEntity.SHIELD) {
            pose.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
            drawEquipment(pose,buffer,true,false);
        } else if(o.state()==JuubiOrbEntity.HAND) {
            drawEquipment(pose,buffer,false,false);
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(o.getYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(o.getXRot()));
            box(pose,buffer,-.055f,-.055f,-.8f,.055f,.055f,.8f);
        }
        pose.popPose();
    }
    public static void drawEquipment(PoseStack pose,MultiBufferSource buffer,boolean shield,boolean blocking) {
        if(shield) {
            if(blocking) pose.translate(-.15,.12,0);
            box(pose,buffer,-.32f,-.55f,-.045f,.32f,.55f,.045f);
        } else box(pose,buffer,-.045f,-.65f,-.045f,.045f,.9f,.045f);
    }
    private static VertexConsumer consumer(MultiBufferSource buffer) { return buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)); }
    private static void sphere(PoseStack pose,MultiBufferSource buffer,int count) {
        var c=consumer(buffer);
        for(int lat=0;lat<24;lat++) for(int lon=0;lon<48;lon++) {
            double a0=Math.PI*(lat/24.0-.5),a1=Math.PI*((lat+1)/24.0-.5);
            double b0=2*Math.PI*lon/48.0,b1=2*Math.PI*(lon+1)/48.0;
            double a=(a0+a1)/2,b=(b0+b1)/2;
            if(!JuubiOrbRules.covered(count,Math.cos(a)*Math.sin(b),Math.sin(a),Math.cos(a)*Math.cos(b))) continue;
            point(c,pose.last(),a0,b0); point(c,pose.last(),a0,b1); point(c,pose.last(),a1,b1); point(c,pose.last(),a1,b0);
        }
    }
    private static void point(VertexConsumer c,PoseStack.Pose pose,double a,double b) {
        vertex(c,pose,(float)(Math.cos(a)*Math.sin(b)),(float)Math.sin(a),(float)(Math.cos(a)*Math.cos(b)));
    }
    private static void vertex(VertexConsumer c,PoseStack.Pose pose,float x,float y,float z) {
        c.vertex(pose.pose(),x,y,z).color(0,0,0,255).uv(.5f,.5f)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(),0,1,0).endVertex();
    }
    private static void face(VertexConsumer c,PoseStack.Pose p,float[][] v) { for(var xyz:v) vertex(c,p,xyz[0],xyz[1],xyz[2]); }
    private static void box(PoseStack pose,MultiBufferSource buffer,float x,float y,float z,float X,float Y,float Z) {
        var c=consumer(buffer); var p=pose.last();
        face(c,p,new float[][]{{x,y,z},{X,y,z},{X,Y,z},{x,Y,z}});
        face(c,p,new float[][]{{x,y,Z},{x,Y,Z},{X,Y,Z},{X,y,Z}});
        face(c,p,new float[][]{{x,y,z},{x,Y,z},{x,Y,Z},{x,y,Z}});
        face(c,p,new float[][]{{X,y,z},{X,y,Z},{X,Y,Z},{X,Y,z}});
        face(c,p,new float[][]{{x,y,z},{x,y,Z},{X,y,Z},{X,y,z}});
        face(c,p,new float[][]{{x,Y,z},{X,Y,z},{X,Y,Z},{x,Y,Z}});
    }
    @Override public ResourceLocation getTextureLocation(JuubiOrbEntity o) { return TEXTURE; }
}
