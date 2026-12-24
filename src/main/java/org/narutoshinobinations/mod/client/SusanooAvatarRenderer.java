package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.*;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class SusanooAvatarRenderer extends GeoEntityRenderer<SusanooEntity> {
    public SusanooAvatarRenderer(EntityRendererProvider.Context context){super(context,new AvatarGeoModel<>());shadowRadius=0;}
    @Override public boolean shouldRender(SusanooEntity entity,Frustum f,double x,double y,double z){return entity.distanceToSqr(x,y,z)<384d*384;}
    @Override public void render(SusanooEntity e,float yaw,float partial,PoseStack pose,MultiBufferSource buffer,int light){
        var owner=e.owner();if(owner==null)return;
        pose.pushPose();
        // Undo the independent entity interpolation: draw in this frame's owner coordinate system.
        pose.translate(Mth.lerp(partial,owner.xOld,owner.getX())-Mth.lerp(partial,e.xOld,e.getX()),
                Mth.lerp(partial,owner.yOld,owner.getY())-Mth.lerp(partial,e.yOld,e.getY()),
                Mth.lerp(partial,owner.zOld,owner.getZ())-Mth.lerp(partial,e.zOld,e.getZ()));
        if(e.visualStage()>2&&AvatarGeoModel.throughHisEyes(e)){   // hands and hilts ahead of his eyes, not in them
            float ahead=e.getBbHeight()*.2F,yRot=Mth.rotLerp(partial,owner.yRotO,owner.getYRot())*Mth.DEG_TO_RAD;pose.translate(-Mth.sin(yRot)*ahead,0,Mth.cos(yRot)*ahead);
        }
        float scale=e.getBbHeight()/8;pose.scale(scale,scale,scale);
        pose.last().normal().transform(up.set(0,1,0)).normalize();
        blade=arrow=null;
        super.render(e,Mth.rotLerp(partial,owner.yRotO,owner.getYRot()),partial,pose,buffer,LightTexture.FULL_BRIGHT);
        if(e.burning())flames(e,partial,pose,buffer);
        pose.scale(1/scale,1/scale,1/scale);
        if(owner instanceof LivingEntity living){trail(e,living,partial,pose,buffer);string(e,living,partial,pose,buffer);}
        pose.popPose();
    }
    /** Where this frame drew the blade and the nocked arrow. */
    private org.joml.Matrix4f blade,arrow;
    /** Amaterasu on both: tongues rising all along them, and others lying along the steel. */
    private void flames(SusanooEntity e,float partial,PoseStack pose,MultiBufferSource buffer){
        int stage=e.visualStage();String weapon=SusanooLook.weapon(e.variant(),stage,false);
        if(blade!=null)wreathe(blade,point(AvatarRigMetrics.blade(stage,weapon,false,false)),point(AvatarRigMetrics.blade(stage,weapon,false,true)),1.05,14,e.tickCount+partial,pose,buffer);
        if(arrow!=null)wreathe(arrow,nock,nock.add(0,0,-94/16D),.8,10,e.tickCount+partial,pose,buffer);
    }
    private Vec3 nock=Vec3.ZERO;
    private static Vec3 point(double[] at){return new Vec3(at[0]/16,at[1]/16,at[2]/16);}
    private void wreathe(org.joml.Matrix4f at,Vec3 from,Vec3 to,double tall,int n,float time,PoseStack pose,MultiBufferSource buffer){
        var own=new PoseStack();own.last().pose().set(at);own.last().normal().set(pose.last().normal());
        var pen=new OtsutsukiFx.Pen(own.last(),buffer,time,0,0,LightTexture.FULL_BRIGHT);Vec3 eye=BlackFlames.eye(own.last()),along=to.subtract(from);
        Vec3 rise=new Vec3(new org.joml.Matrix4f(at).invert().transformDirection(new org.joml.Vector3f(up))).normalize();
        for(int i=0;i<n;i++){
            double f=(i+.4)/n,size=tall*(.75+.5*OtsutsukiFx.h(i*17+3))*(i>n-3?.75:1);
            BlackFlames.flame(pen,eye,from.lerp(to,f).subtract(rise.scale(size*.28)),rise.scale(size),size*.95,i);
            if(i%2==0)BlackFlames.flame(pen,eye,from.lerp(to,f),along.normalize().scale(size*1.2).add(rise.scale(size*.25)),size*.8,i+50);
        }
    }
    /** The sheet of light each blade leaves behind it in a blow. */
    private static void trail(SusanooEntity e,LivingEntity owner,float partial,PoseStack pose,MultiBufferSource buffer){
        int action=e.avatarAction();if(action<6||action>11)return;int blow=action==11?0:action-5;var grip=SusanooLook.of(e.variant()).grip();if(blow>0&&grip.shape(blow)==SusanooLook.Shape.THRUST)return;
        double t=e.level().getGameTime()+partial-e.avatarActionStart(),from=blow==0?14:AvatarCombatRules.slashFrom(blow)-.4,to=blow==0?20:AvatarCombatRules.slashTo(blow),head=Math.min(t,to);
        if(t<=from||t>to+3)return;
        float fade=(float)Math.min(1,(to+3-t)/3);String clip=AvatarAction.clip(action);int[] ramp=SusanooLook.of(e.variant()).ramp();
        var pen=new OtsutsukiFx.Pen(pose.last(),buffer,0,0,0,LightTexture.FULL_BRIGHT);int n=14;
        for(int hand=0;hand<2;hand++)if(grip.cuts(blow,hand==1)){Vec3[] last=null;for(int i=0;i<=n;i++){
            double at=Math.max(from,head-2.6*(1-i/(double)n));
            Vec3[] edge=AvatarKinematics.blade(e,owner,hand==1,clip,at);
            edge=new Vec3[]{edge[0].lerp(edge[1],.35).subtract(e.position()),edge[1].subtract(e.position())};
            float a0=fade*(i-1)/n,a1=fade*i/n;
            if(last!=null&&e.burning()){   // black, torn off in tongues
                var vc=buffer.getBuffer(OtsutsukiFx.CORE);
                pen.v(vc,last[0],0,0,0x08040C,a0*.3F);pen.v(vc,last[1],0,1,0x2A0A3C,a0*.95F);pen.v(vc,edge[1],1,1,0x2A0A3C,a1*.95F);pen.v(vc,edge[0],1,0,0x08040C,a1*.5F);
                if(i%2==0){double size=e.getBbHeight()*.15*fade*(.4+.6*i/n);Vec3 back=last[1].subtract(edge[1]),lick=back.lengthSqr()<1e-6?new Vec3(0,size,0):back.normalize().scale(size*1.3).add(0,size*.5,0);
                    for(int k=0;k<3;k++)BlackFlames.flame(new OtsutsukiFx.Pen(pose.last(),buffer,e.tickCount+partial,0,0,LightTexture.FULL_BRIGHT),BlackFlames.eye(pose.last()),edge[0].lerp(edge[1],k*.5),lick,size,i+k*5);}
            }else if(last!=null){
                var vc=buffer.getBuffer(OtsutsukiFx.CORE);
                pen.v(vc,last[0],0,0,ramp[3],0);pen.v(vc,last[1],0,1,ramp[4],a0*.8F);pen.v(vc,edge[1],1,1,ramp[4],a1*.8F);pen.v(vc,edge[0],1,0,ramp[3],a1*.15F);
            }
            last=edge;
        }}
    }
    private static void string(SusanooEntity e,LivingEntity owner,float partial,PoseStack pose,MultiBufferSource buffer){
        double t=e.level().getGameTime()+partial-e.avatarActionStart();if(!AvatarGeoModel.drawn(AvatarAction.Kind.values()[e.avatarAction()],t))return;
        Vec3[] at=AvatarKinematics.string(e,owner,t);var pen=new OtsutsukiFx.Pen(pose.last(),buffer,0,0,0,LightTexture.FULL_BRIGHT);float w=e.getBbHeight()*.004F;
        for(int i=0;i<2;i++)pen.bar(OtsutsukiFx.CORE,at[i].subtract(e.position()),at[2].subtract(e.position()),w,w,0,1,SusanooLook.of(e.variant()).ramp()[4],1);
    }
    /** An arrow or a shuriken in flight ("ots_shot_arrow_5_sasuke"): the same bone the giant held, by itself. */
    static void shot(org.narutoshinobinations.mod.JutsuModelEntity e,float partial,PoseStack pose,MultiBufferSource buffer){
        String[] what=e.kind().split("_",5);int stage=Integer.parseInt(what[3]);boolean burning=what[2].equals("firearrow"),arrow=burning||what[2].equals("arrow");
        var model=software.bernie.geckolib.cache.GeckoLibCache.getBakedModels().get(new net.minecraft.resources.ResourceLocation(NarutoShinobiNationsMod.MOD_ID,"geo/avatars/susanoo_"+stage+".geo.json"));
        var bone=model==null?null:model.getBone(arrow?"w_arrow_right":"w_shuriken_left_disc").orElse(null);if(bone==null)return;
        if(burning){   // streaming back from the head to well behind it
            var pen=new OtsutsukiFx.Pen(pose.last(),buffer,e.tickCount+partial,0,0,LightTexture.FULL_BRIGHT);Vec3 eye=BlackFlames.eye(pose.last()),look=Vec3.directionFromRotation(e.getViewXRot(partial),e.getViewYRot(partial)),a=OtsutsukiFx.side(look),b=look.cross(a);
            double length=e.scale()*94/16;
            for(int i=0;i<22;i++){double turn=i*2.4,size=length*(.24+.12*OtsutsukiFx.h(i));BlackFlames.flame(pen,eye,look.scale(length*(1-i/16D)),look.scale(-size).add(a.scale(Math.cos(turn)*size*.32)).add(b.scale(Math.sin(turn)*size*.32)),size*.75,i);}
        }
        pose.pushPose();pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180-e.getViewYRot(partial)));pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-e.getViewXRot(partial)));
        float spin=(e.tickCount+partial)*(arrow?.5F:1.1F);
        if(arrow)pose.mulPose(com.mojang.math.Axis.ZP.rotation(spin));else{pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(68));pose.mulPose(com.mojang.math.Axis.XP.rotation(spin));}   // lying nearly flat, one edge up
        pose.scale(e.scale(),e.scale(),e.scale());software.bernie.geckolib.util.RenderUtils.translateAwayFromPivotPoint(pose,bone);
        boolean was=bone.isHidden();bone.setHidden(false);   // the giant's own pose may have hidden it
        BakedCubes.draw(pose,bone,buffer.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucentEmissive(SusanooColours.texture(stage,what[4]))),LightTexture.FULL_BRIGHT,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,1,1,1,1);
        bone.setHidden(was);pose.popPose();
    }
    private final org.joml.Vector3f up=new org.joml.Vector3f();
    /** Blades are light themselves: their sides are lit nearly like their top, or they turn a dull brown away from the sun. */
    private final class Glow extends net.minecraftforge.client.model.pipeline.VertexConsumerWrapper {
        private Glow(com.mojang.blaze3d.vertex.VertexConsumer to){super(to);}
        @Override public com.mojang.blaze3d.vertex.VertexConsumer normal(float x,float y,float z){
            float nx=up.x+x*.3F,ny=up.y+y*.3F,nz=up.z+z*.3F,l=Mth.sqrt(nx*nx+ny*ny+nz*nz);parent.normal(nx/l,ny/l,nz/l);return this;
        }
    }
    @Override public void renderCubesOfBone(PoseStack pose,software.bernie.geckolib.cache.object.GeoBone bone,com.mojang.blaze3d.vertex.VertexConsumer buffer,int light,int overlay,float red,float green,float blue,float alpha){
        if(bone.getName().startsWith("w_"))buffer=new Glow(buffer);
        if(animatable.burning()&&!bone.isHidden()){
            if(bone.getName().equals("w_"+SusanooLook.weapon(animatable.variant(),animatable.visualStage(),false)+"_right"))blade=new org.joml.Matrix4f(pose.last().pose());
            if(bone.getName().equals("w_arrow_right")){arrow=new org.joml.Matrix4f(pose.last().pose());nock=new Vec3(bone.getPivotX()/16,bone.getPivotY()/16,bone.getPivotZ()/16);}
        }
        if(!BakedCubes.draw(pose,bone,buffer,light,overlay,red,green,blue,alpha))super.renderCubesOfBone(pose,bone,buffer,light,overlay,red,green,blue,alpha);
    }
    /** GeckoLib passes yaw 0 for non-living entities; face the owner's view like a Bijuu form. */
    @Override protected void applyRotations(SusanooEntity e,PoseStack pose,float age,float yaw,float partial){
        var owner=e.owner();super.applyRotations(e,pose,age,owner!=null?Mth.rotLerp(partial,owner.yRotO,owner.getYRot()):Mth.rotLerp(partial,e.yRotO,e.getYRot()),partial);
    }
}
