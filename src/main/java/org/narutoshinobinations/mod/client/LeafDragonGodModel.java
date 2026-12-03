package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.narutoshinobinations.mod.LeafDragonGodEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

public final class LeafDragonGodModel extends EntityModel<LeafDragonGodEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "leaf_dragon_god"), "main");
    private final ModelPart root;
    public LeafDragonGodModel(ModelPart root) { this.root = root; }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        part(root,"horn1",0,25,0,0,0,2,4,1,-1.7F,-1.266667F,2.8F,-.7504916F,0,.3676827F);
        part(root,"horn2",0,25,0,0,0,2,5,1,-6,-1,3,-.7504916F,0,-.3490659F);
        part(root,"jaw1",11,25,0,0,-1,4,2,5,-5,1.5F,-3,-.1570796F,0,0);
        part(root,"fang1",0,4,0,0,0,2,1,1,-1.4F,1.2F,0,-.6981317F,3.141593F,.3141593F);
        part(root,"fang2",0,0,0,0,0,2,1,1,-4.6F,1.2F,0,-.6981317F,0,.3141593F);
        part(root,"jaw2",11,33,0,0,-1,4,2,5,-5,4.5F,-3,.1745329F,0,0);
        part(root,"body",0,0,0,0,0,4,4,46,-5,2,0,0,0,0);
        part(root,"horn3",0,25,0,0,0,2,4,1,1.866667F,1.4F,1.466667F,-.7504916F,.3548836F,1.099557F);
        part(root,"horn4",0,25,0,0,0,2,4,1,-8.533334F,2.8F,.6F,-.713313F,-.334938F,-1.041001F);
        return LayerDefinition.create(mesh,128,64);
    }
    private static void part(PartDefinition root,String n,int u,int v,float x,float y,float z,float sx,float sy,float sz,
                             float px,float py,float pz,float rx,float ry,float rz) {
        root.addOrReplaceChild(n,CubeListBuilder.create().mirror().texOffs(u,v).addBox(x,y,z,sx,sy,sz),
                PartPose.offsetAndRotation(px,py,pz,rx,ry,rz));
    }
    @Override public void setupAnim(LeafDragonGodEntity e,float a,float b,float c,float d,float f) { }
    @Override public void renderToBuffer(PoseStack p, VertexConsumer v,int l,int o,float r,float g,float b,float a) {
        root.render(p,v,l,o,r,g,b,a);
    }
}
