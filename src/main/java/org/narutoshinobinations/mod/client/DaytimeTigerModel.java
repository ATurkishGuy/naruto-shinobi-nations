package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.narutoshinobinations.mod.DaytimeTigerEntity;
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

public final class DaytimeTigerModel extends EntityModel<DaytimeTigerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "daytime_tiger"), "main");
    private final ModelPart root;

    public DaytimeTigerModel(ModelPart root) { this.root = root; }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().mirror().texOffs(0, 0)
                .addBox(-3, -3, -2, 6, 6, 4), PartPose.offset(-1, 13.5F, -7));
        root.addOrReplaceChild("mane", CubeListBuilder.create().mirror().texOffs(21, 0)
                .addBox(-4, -3, -3, 10, 4, 9), PartPose.offsetAndRotation(-2, 15, -3, 1.570796F, 0, 0));
        root.addOrReplaceChild("ear1", CubeListBuilder.create().mirror().texOffs(18, 14)
                .addBox(-3, -5, 0, 2, 2, 1), PartPose.offset(-1, 13.5F, -7));
        root.addOrReplaceChild("ear2", CubeListBuilder.create().mirror().texOffs(18, 14)
                .addBox(1, -5, 0, 2, 2, 1), PartPose.offset(-1, 13.5F, -7));
        root.addOrReplaceChild("nose", CubeListBuilder.create().mirror().texOffs(0, 10)
                .addBox(-2, 0, -5, 5, 2, 4), PartPose.offsetAndRotation(-1.5F, 14.5F, -7, 0.2745985F, 0, 0));
        root.addOrReplaceChild("nose_top", CubeListBuilder.create().mirror().texOffs(0, 18)
                .addBox(-2, 0, -5, 5, 2, 4), PartPose.offsetAndRotation(-1.5F, 11.5F, -7, -0.1796526F, 0, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override public void setupAnim(DaytimeTigerEntity e, float a, float b, float c, float d, float f) { }
    @Override public void renderToBuffer(PoseStack p, VertexConsumer v, int l, int o, float r, float g, float b, float a) {
        root.render(p, v, l, o, r, g, b, a);
    }
}
