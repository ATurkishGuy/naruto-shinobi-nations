package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Legacy Gate_Of_* textures rendered on the animated vanilla player UV layout. */
public final class EightGatesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LEGACY_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "eight_gates_legacy"), "main");
    private static final String[] TEXTURES = {
            "", "gate_of_opening.png", "gate_of_healing.png", "gate_of_life.png", "gate_of_pain.png",
            "gate_of_limit.png", "gate_of_view.png", "gate_of_wonder.png", "gate_of_death.png"
    };

    private final HumanoidModel<AbstractClientPlayer> legacyModel;

    public EightGatesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                           net.minecraft.client.model.geom.EntityModelSet models) {
        super(parent);
        legacyModel = new HumanoidModel<>(models.bakeLayer(LEGACY_LAYER));
    }

    public static LayerDefinition createLegacyLayer() {
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.001F), 0.0F), 64, 32);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        int stage = ClientEightGatesData.get(player.getUUID());
        if (stage <= 0 || player.isInvisible()) return;
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,
                "textures/entity/taijutsu/gates/" + TEXTURES[stage]);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(texture));
        getParentModel().copyPropertiesTo(legacyModel);
        legacyModel.prepareMobModel(player, limbSwing, limbSwingAmount, partialTick);
        legacyModel.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        legacyModel.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, 1.0F);
    }
}
