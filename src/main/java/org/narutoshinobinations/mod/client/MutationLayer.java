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
import org.narutoshinobinations.mod.AlchemyMutations;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * A player's Black Mutations drawn over their skin (PLAN_SIMYA_FAZ4.md part 12): grey stone patches, glowing crimson
 * veins, blue cracks in the palms, yellow snake eyes, bone spurs at the elbows, a pale grey cast. Each is a skin-sized
 * overlay (assets-source/alchemy/make_legend_assets.py), fainter at stage 1, solid at stage 3. A texture, no particles.
 */
public final class MutationLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[AlchemyMutations.Mutation.values().length];

    static {
        for (AlchemyMutations.Mutation m : AlchemyMutations.Mutation.values()) {
            TEXTURES[m.ordinal()] = ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "textures/entity/mutation/" + m.key + ".png");
        }
    }

    public MutationLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float headYaw, float headPitch) {
        int[] stages = AlchemyMutations.CLIENT.get(player.getUUID());
        if (stages == null || player.isInvisible()) return;
        for (int i = 0; i < stages.length && i < TEXTURES.length; i++) {
            if (stages[i] <= 0) continue;
            float alpha = Math.min(1.0F, 0.45F + 0.275F * (stages[i] - 1));
            boolean glows = i == AlchemyMutations.Mutation.CRIMSON_VEINS.ordinal() || i == AlchemyMutations.Mutation.UNSTABLE_CHAKRA.ordinal()
                    || i == AlchemyMutations.Mutation.SNAKE_EYE.ordinal();
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(TEXTURES[i])),
                    glows ? 0xF000F0 : light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha);
        }
    }
}
