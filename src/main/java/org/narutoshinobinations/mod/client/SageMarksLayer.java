package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.SageExtras;

/**
 * The sage marks on the face while Sage Mode is open (PLAN_SENJUTSU.md 4e): red lines for the imperfect toad, orange
 * pigment for the perfect one, violet shadow for the snakes, pale blue lines for the slugs, orange and gold for the Six
 * Paths Sage. Skin-sized overlays (assets-source/sage/make_sage_assets.py), drawn full bright. A texture, no particles.
 */
public final class SageMarksLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public SageMarksLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    static ResourceLocation texture(int path, int stage) {
        if (path == 9) return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "textures/entity/sage/curse" + stage + ".png");
        String name = stage >= 3 ? "six_paths" : switch (path) {
            case 2 -> "snake";
            case 3 -> "slug";
            default -> stage >= 2 ? "toad_perfect" : "toad_imperfect";
        };
        return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "textures/entity/sage/" + name + ".png");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float headYaw, float headPitch) {
        int[] look = SageExtras.LOOKS.get(player.getUUID());
        if (look == null || player.isInvisible()) return;
        getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(texture(look[0], look[1]))),
                0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
