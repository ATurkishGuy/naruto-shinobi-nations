package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.RosterJutsuFxEntity;

/** Low-poly rig for the English mistwood school. */
public final class EuropeanJutsuModel extends EntityModel<RosterJutsuFxEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "european_jutsu"), "main");
    private final ModelPart root, shield, hart, bow, knight, arch;

    public EuropeanJutsuModel(ModelPart root) {
        this.root=root;shield=root.getChild("shield");hart=root.getChild("hart");bow=root.getChild("bow");
        knight=root.getChild("knight");arch=root.getChild("arch");
    }

    public static boolean supports(int effect) {
        return effect >= RosterJutsuFxEntity.ENGLISH_OAKGUARD
                && effect <= RosterJutsuFxEntity.ENGLISH_GREAT_HART;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh=new MeshDefinition(); PartDefinition r=mesh.getRoot();
        PartDefinition shield=r.addOrReplaceChild("shield",CubeListBuilder.create(),PartPose.offset(0,5,0));
        for(int i=0;i<4;i++){float z=(i-1.5F)*0.43F;shield.addOrReplaceChild("branch_"+i,CubeListBuilder.create().texOffs(i*10,0).addBox(-2,-15,-2,4,30,4),PartPose.offsetAndRotation(0,0,0,0,0,z));}
        shield.addOrReplaceChild("core",CubeListBuilder.create().texOffs(44,0).addBox(-7,-7,-2,14,14,3),PartPose.ZERO);

        PartDefinition hart=r.addOrReplaceChild("hart",CubeListBuilder.create(),PartPose.offset(0,0,0));
        hart.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,40).addBox(-5,-7,-8,10,12,12),PartPose.offset(0,2,0));
        hart.addOrReplaceChild("muzzle",CubeListBuilder.create().texOffs(46,40).addBox(-3,-2,-8,6,5,9),PartPose.offset(0,4,-7));
        hart.addOrReplaceChild("neck",CubeListBuilder.create().texOffs(96,40).addBox(-4,-9,-4,8,16,8),PartPose.offsetAndRotation(0,8,4,-0.52F,0,0));
        hart.addOrReplaceChild("body",CubeListBuilder.create().texOffs(128,40).addBox(-6,-7,-12,12,14,24),PartPose.offset(0,17,12));
        for(int i=0;i<4;i++)hart.addOrReplaceChild("leg_"+i,CubeListBuilder.create().texOffs(200+(i%2)*8,40).addBox(-2,0,-2,4,18,4),PartPose.offset(i%2==0?-4:4,21,i<2?4:20));
        hart.addOrReplaceChild("tail",CubeListBuilder.create().texOffs(224,40).addBox(-2,-2,0,4,4,11),PartPose.offsetAndRotation(0,13,24,-0.58F,0,0));
        for(int side=-1;side<=1;side+=2){PartDefinition antler=hart.addOrReplaceChild("antler_"+side,CubeListBuilder.create().texOffs(78,40).addBox(-1,-15,-1,2,17,2),PartPose.offsetAndRotation(side*4,-5,-1,-0.15F,0,side*0.42F));antler.addOrReplaceChild("tine",CubeListBuilder.create().texOffs(88,40).addBox(-1,-8,-1,2,9,2),PartPose.offsetAndRotation(side*1,-7,0,0,0,side*0.62F));}

        PartDefinition bow=r.addOrReplaceChild("bow",CubeListBuilder.create(),PartPose.offset(0,0,0));
        bow.addOrReplaceChild("grip",CubeListBuilder.create().texOffs(104,0).addBox(-2,-5,-2,4,10,4),PartPose.ZERO);
        bow.addOrReplaceChild("upper",CubeListBuilder.create().texOffs(120,0).addBox(-2,-18,-2,4,19,4),PartPose.offsetAndRotation(0,-4,0,0,0,-0.30F));
        bow.addOrReplaceChild("lower",CubeListBuilder.create().texOffs(136,0).addBox(-2,-1,-2,4,19,4),PartPose.offsetAndRotation(0,4,0,0,0,0.30F));

        PartDefinition knight=r.addOrReplaceChild("knight",CubeListBuilder.create(),PartPose.offset(0,1,0));
        knight.addOrReplaceChild("torso",CubeListBuilder.create().texOffs(0,72).addBox(-6,-11,-3,12,18,6),PartPose.ZERO);
        knight.addOrReplaceChild("head",CubeListBuilder.create().texOffs(42,72).addBox(-4,-8,-4,8,8,8),PartPose.offset(0,-12,0));
        knight.addOrReplaceChild("skirt",CubeListBuilder.create().texOffs(76,72).addBox(-7,0,-4,14,10,8),PartPose.offset(0,6,0));
        knight.addOrReplaceChild("sword",CubeListBuilder.create().texOffs(122,64).addBox(-1,-23,-1,3,31,3),PartPose.offsetAndRotation(8,-2,-2,-0.35F,0,-0.25F));

        PartDefinition arch=r.addOrReplaceChild("arch",CubeListBuilder.create(),PartPose.offset(0,23,0));
        arch.addOrReplaceChild("left",CubeListBuilder.create().texOffs(154,0).addBox(-3,-30,-3,6,32,6),PartPose.offset(-11,0,0));
        arch.addOrReplaceChild("right",CubeListBuilder.create().texOffs(180,0).addBox(-3,-30,-3,6,32,6),PartPose.offset(11,0,0));
        arch.addOrReplaceChild("top_l",CubeListBuilder.create().texOffs(206,0).addBox(-3,-3,-3,14,6,6),PartPose.offsetAndRotation(-9,-29,0,0,0,-0.46F));
        arch.addOrReplaceChild("top_r",CubeListBuilder.create().texOffs(206,14).addBox(-11,-3,-3,14,6,6),PartPose.offsetAndRotation(9,-29,0,0,0,0.46F));
        arch.addOrReplaceChild("crest",CubeListBuilder.create().texOffs(220,30).addBox(-4,-4,-2,8,8,3),PartPose.offset(0,-36,0));

        return LayerDefinition.create(mesh,256,256);
    }

    @Override public void setupAnim(RosterJutsuFxEntity entity,float limbSwing,float limbSwingAmount,float age,float yaw,float pitch){
        shield.visible=hart.visible=bow.visible=knight.visible=arch.visible=false;
        int e=entity.effect();float wave=Mth.sin(age*0.22F);
        if(e==RosterJutsuFxEntity.ENGLISH_OAKGUARD)shield.visible=true;
        else if(e==RosterJutsuFxEntity.ENGLISH_WHITE_HART||e==RosterJutsuFxEntity.ENGLISH_GREAT_HART){hart.visible=true;hart.yRot=wave*0.08F;for(int i=0;i<4;i++)hart.getChild("leg_"+i).xRot=Mth.sin(age*0.85F+(i%2)*Mth.PI)*0.72F;hart.getChild("tail").yRot=wave*0.16F;}
        else if(e==RosterJutsuFxEntity.ENGLISH_MISTWOOD_BOW){bow.visible=true;bow.zRot=wave*0.04F;}
        else if(e==RosterJutsuFxEntity.ENGLISH_CROWNLESS_KNIGHT){knight.visible=true;knight.getChild("sword").xRot=-0.35F+wave*0.25F;}
        else if(e==RosterJutsuFxEntity.ENGLISH_AVALON_ARCH){arch.visible=true;}
    }

    @Override public void renderToBuffer(PoseStack pose,VertexConsumer consumer,int light,int overlay,float red,float green,float blue,float alpha){root.render(pose,consumer,light,overlay,red,green,blue,alpha);}
}
