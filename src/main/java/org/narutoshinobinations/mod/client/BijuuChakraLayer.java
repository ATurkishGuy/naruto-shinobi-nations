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

/** Stage-one chakra cloak for the nine Bijuu. Juubi forms use dedicated 3D models. */
public final class BijuuChakraLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "bijuu_chakra_layer"), "main");
    public static final ModelLayerLocation JUUBI_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "juubi_jinchuriki_layer"), "main");
    private final HumanoidModel<AbstractClientPlayer> cloakModel;
    private final HumanoidModel<AbstractClientPlayer> juubiModel;

    public BijuuChakraLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                            net.minecraft.client.model.geom.EntityModelSet models) {
        super(parent);
        cloakModel = new HumanoidModel<>(models.bakeLayer(LAYER));
        juubiModel = new HumanoidModel<>(models.bakeLayer(JUUBI_LAYER));
    }
    public static LayerDefinition createLayer() {
        // The animated legacy cloak frames are 128x64. Baking this as 64x32 made
        // stage one sample the wrong UV quadrants and visibly tear the skin.
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.025F), 0.0F), 128, 64);
    }
    public static LayerDefinition createJuubiLayer() {
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.026F), 0.0F), 64, 64);
    }
    @Override public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                                 float limbSwing, float limbAmount, float partial, float age, float headYaw, float headPitch) {
        ClientBijuuData.State state = ClientBijuuData.get(player.getId());
        if (state == null || state.type() == org.narutoshinobinations.mod.BijuuType.JUUBI
                || state.activeStage() != 1 || player.isInvisible()) return;
        String texture = "bijuu_form_" + (((int)(age / 2.0F)) & 15) + ".png";
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,
                "textures/entity/bijuu/forms/" + texture);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(location));
        HumanoidModel<AbstractClientPlayer> model = cloakModel;
        getParentModel().copyPropertiesTo(model);
        model.prepareMobModel(player, limbSwing, limbAmount, partial);
        model.setupAnim(player, limbSwing, limbAmount, age, headYaw, headPitch);
        float alpha = 0.78F;
        // The legacy cloak frames contain pale grey/blue highlight bands. Tint only
        // Stage 1 so those highlights remain animated but become chakra-red instead
        // of appearing as white strips on the arms and torso.
        float green = 0.18F;
        float blue = 0.14F;
        model.renderToBuffer(pose, consumer, light, OverlayTexture.NO_OVERLAY, 1.0F, green, blue, alpha);
    }
}
