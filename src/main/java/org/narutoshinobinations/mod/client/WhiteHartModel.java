package org.narutoshinobinations.mod.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.WhiteHartEntity;

public final class WhiteHartModel extends HierarchicalModel<WhiteHartEntity> {
    public static final ModelLayerLocation LAYER=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,"white_hart"),"main");
    private final ModelPart root,head,tail; private final ModelPart[] legs=new ModelPart[4];
    public WhiteHartModel(ModelPart root){this.root=root;head=root.getChild("head");tail=root.getChild("tail");for(int i=0;i<4;i++)legs[i]=root.getChild("leg"+i);}
    public static LayerDefinition createBodyLayer(){MeshDefinition mesh=new MeshDefinition();PartDefinition r=mesh.getRoot();
        r.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,0).addBox(-6,-8,-11,12,14,22,new CubeDeformation(.15F)),PartPose.offset(0,10,2));
        PartDefinition head=r.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,37).addBox(-4,-7,-5,8,9,8).texOffs(32,38).addBox(-2,-3,-10,4,4,7),PartPose.offset(0,3,-10));
        head.addOrReplaceChild("earL",CubeListBuilder.create().texOffs(48,38).addBox(0,-2,-1,5,3,2),PartPose.offset(3,-5,-1));head.addOrReplaceChild("earR",CubeListBuilder.create().texOffs(48,38).mirror().addBox(-5,-2,-1,5,3,2),PartPose.offset(-3,-5,-1));
        for(int side=-1;side<=1;side+=2){PartDefinition antler=head.addOrReplaceChild("antler"+side,CubeListBuilder.create().texOffs(52,0).addBox(-1,-12,-1,2,13,2),PartPose.offsetAndRotation(side*2.5F,-6,-1,-.18F,0,side*.28F));antler.addOrReplaceChild("branch",CubeListBuilder.create().texOffs(44,0).addBox(-1,-7,-1,2,8,2),PartPose.offsetAndRotation(side*1.5F,-6,0,0,0,side*.62F));}
        for(int i=0;i<4;i++)r.addOrReplaceChild("leg"+i,CubeListBuilder.create().texOffs(0,54).addBox(-2,0,-2,4,14,4),PartPose.offset(i%2==0?-4:4,14,i<2?-6:9));
        r.addOrReplaceChild("tail",CubeListBuilder.create().texOffs(18,55).addBox(-2,-2,0,4,4,9),PartPose.offsetAndRotation(0,8,12,-.7F,0,0));return LayerDefinition.create(mesh,128,64);}
    @Override public ModelPart root(){return root;}
    @Override public void setupAnim(WhiteHartEntity e,float limbSwing,float limbAmount,float age,float yaw,float pitch){head.yRot=yaw*Mth.DEG_TO_RAD;head.xRot=pitch*Mth.DEG_TO_RAD*.45F;for(int i=0;i<4;i++)legs[i].xRot=Mth.cos(limbSwing*.6662F+(i%2)*Mth.PI)*1.2F*limbAmount;tail.yRot=Mth.sin(age*.18F)*.16F;}
}
