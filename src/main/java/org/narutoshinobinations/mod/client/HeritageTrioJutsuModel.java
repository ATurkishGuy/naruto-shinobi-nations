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

/** Shared low-poly, code-animated rig for the German, Russian and Spanish heritage schools. */
public final class HeritageTrioJutsuModel extends EntityModel<RosterJutsuFxEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "heritage_trio_jutsu"), "main");
    private final ModelPart root;
    private final ModelPart amber, node, bell, foundry, rime, frame, loom, lens, prism, court;

    public HeritageTrioJutsuModel(ModelPart root) {
        this.root=root; amber=root.getChild("amber"); node=root.getChild("node"); bell=root.getChild("bell");
        foundry=root.getChild("foundry"); rime=root.getChild("rime"); frame=root.getChild("frame");
        loom=root.getChild("loom"); lens=root.getChild("lens"); prism=root.getChild("prism"); court=root.getChild("court");
    }

    public static boolean supports(int effect) {
        return effect >= RosterJutsuFxEntity.GERMANY_AMBER_SHARD
                && effect <= RosterJutsuFxEntity.SPAIN_TWELVE_BEAT_COURT;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh=new MeshDefinition(); PartDefinition r=mesh.getRoot();
        PartDefinition amber=r.addOrReplaceChild("amber",CubeListBuilder.create(),PartPose.ZERO);
        amber.addOrReplaceChild("core",CubeListBuilder.create().texOffs(0,0).addBox(-4,-7,-3,8,14,6),PartPose.ZERO);
        amber.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(30,0).addBox(-2,-5,-2,4,10,4),PartPose.offsetAndRotation(0,-9,0,0,0,.78F));
        PartDefinition node=r.addOrReplaceChild("node",CubeListBuilder.create().texOffs(48,0).addBox(-4,-4,-4,8,8,8),PartPose.offset(0,8,0));
        for(int i=0;i<3;i++)node.addOrReplaceChild("fork"+i,CubeListBuilder.create().texOffs(80+i*10,0).addBox(-1,-13,-1,2,14,2),PartPose.offsetAndRotation(0,-2,0,0,i*2.094F,.45F));
        PartDefinition bell=r.addOrReplaceChild("bell",CubeListBuilder.create(),PartPose.offset(0,4,0));
        bell.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,24).addBox(-6,-8,-6,12,14,12),PartPose.ZERO);
        bell.addOrReplaceChild("mouth",CubeListBuilder.create().texOffs(48,24).addBox(-8,-2,-8,16,4,16),PartPose.offset(0,7,0));
        bell.addOrReplaceChild("clapper",CubeListBuilder.create().texOffs(104,24).addBox(-2,0,-2,4,8,4),PartPose.ZERO);
        PartDefinition foundry=r.addOrReplaceChild("foundry",CubeListBuilder.create(),PartPose.ZERO);
        for(int ring=0;ring<3;ring++)for(int i=0;i<12;i++){double a=i*Math.PI*2/12;foundry.addOrReplaceChild("r"+ring+"_"+i,CubeListBuilder.create().texOffs((ring*32+i*6)%224,52).addBox(-2,-1,-1,4,2,2),PartPose.offsetAndRotation((float)Math.cos(a)*(8+ring*4),ring*5,(float)Math.sin(a)*(8+ring*4),0,(float)-a,0));}
        PartDefinition rime=r.addOrReplaceChild("rime",CubeListBuilder.create(),PartPose.ZERO);
        for(int i=0;i<6;i++){double a=i*Math.PI*2/6;rime.addOrReplaceChild("shard"+i,CubeListBuilder.create().texOffs(i*18,72).addBox(-2,-12,-2,4,24,4),PartPose.offsetAndRotation((float)Math.cos(a)*6,0,(float)Math.sin(a)*6,.18F,(float)a,.16F));}
        PartDefinition frame=r.addOrReplaceChild("frame",CubeListBuilder.create(),PartPose.ZERO);
        for(int i=0;i<12;i++){double a=i*Math.PI*2/12;frame.addOrReplaceChild("ice"+i,CubeListBuilder.create().texOffs((i*16)%224,104).addBox(-2,-4,-2,4,8,4),PartPose.offset((float)Math.cos(a)*11,(float)Math.sin(a)*16,(float)Math.cos(a)*2));}
        PartDefinition loom=r.addOrReplaceChild("loom",CubeListBuilder.create(),PartPose.offset(0,-18,0));
        for(int i=0;i<16;i++){double a=i*Math.PI*2/16;loom.addOrReplaceChild("thread"+i,CubeListBuilder.create().texOffs((i*14)%224,126).addBox(-1,-1,-1,2,2,18),PartPose.offsetAndRotation((float)Math.cos(a)*15,(float)Math.sin(a*2)*3,(float)Math.sin(a)*15,0,(float)-a,0));}
        PartDefinition lens=r.addOrReplaceChild("lens",CubeListBuilder.create(),PartPose.ZERO);
        for(int i=0;i<12;i++){double a=i*Math.PI*2/12;lens.addOrReplaceChild("petal"+i,CubeListBuilder.create().texOffs((i*18)%224,150).addBox(-3,-1,-1,6,2,3),PartPose.offsetAndRotation((float)Math.cos(a)*7,(float)Math.sin(a)*7,0,0,0,(float)a));}
        PartDefinition prism=r.addOrReplaceChild("prism",CubeListBuilder.create().texOffs(0,178).addBox(-6,-10,-6,12,20,12),PartPose.ZERO);
        prism.addOrReplaceChild("cap",CubeListBuilder.create().texOffs(52,178).addBox(-9,-2,-9,18,4,18),PartPose.ZERO);
        PartDefinition court=r.addOrReplaceChild("court",CubeListBuilder.create(),PartPose.offset(0,22,0));
        for(int i=0;i<12;i++){double a=i*Math.PI*2/12;court.addOrReplaceChild("tile"+i,CubeListBuilder.create().texOffs((i*20)%224,214).addBox(-3,-1,-8,6,2,16),PartPose.offsetAndRotation((float)Math.cos(a)*10,0,(float)Math.sin(a)*10,0,(float)-a,0));}
        return LayerDefinition.create(mesh,256,256);
    }

    @Override public void setupAnim(RosterJutsuFxEntity e,float a,float b,float age,float yaw,float pitch){
        amber.visible=node.visible=bell.visible=foundry.visible=rime.visible=frame.visible=loom.visible=lens.visible=prism.visible=court.visible=false;
        bell.yScale=1.0F;
        int kind=e.effect();float wave=Mth.sin(age*.18F);
        if(kind==RosterJutsuFxEntity.GERMANY_AMBER_SHARD){amber.visible=true;amber.yRot=age*.05F;}
        else if(kind==RosterJutsuFxEntity.GERMANY_HARMONIC_NODE){node.visible=true;node.yRot=age*.035F;}
        else if(kind==RosterJutsuFxEntity.GERMANY_BELL){bell.visible=true;bell.zRot=wave*.08F;bell.getChild("clapper").zRot=wave*.3F;}
        else if(kind==RosterJutsuFxEntity.GERMANY_FOUNDRY){foundry.visible=true;foundry.yRot=age*.04F;}
        else if(kind==RosterJutsuFxEntity.RUSSIA_RIMEGLASS){rime.visible=true;rime.yRot=age*.025F;}
        else if(kind==RosterJutsuFxEntity.RUSSIA_DEEP_BELL){bell.visible=true;bell.yScale=1.3F;bell.zRot=wave*.06F;}
        else if(kind==RosterJutsuFxEntity.RUSSIA_FROZEN_FRAME){frame.visible=true;frame.yRot=age*.012F;}
        else if(kind==RosterJutsuFxEntity.RUSSIA_SKY_LOOM){loom.visible=true;loom.yRot=age*.018F;}
        else if(kind==RosterJutsuFxEntity.SPAIN_ROSE_LENS){lens.visible=true;lens.zRot=age*.025F;}
        else if(kind==RosterJutsuFxEntity.SPAIN_MIRADOR_PRISM){prism.visible=true;prism.yRot=age*.035F;}
        else if(kind==RosterJutsuFxEntity.SPAIN_TWELVE_BEAT_COURT){court.visible=true;court.yRot=age*.012F;}
    }

    @Override public void renderToBuffer(PoseStack pose,VertexConsumer consumer,int light,int overlay,float r,float g,float b,float alpha){root.render(pose,consumer,light,overlay,r,g,b,alpha);}
}
