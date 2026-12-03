package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ShinobiCivilianEntity;

/** A civilian on the player model: wide arms for men and children, slim for women; children drawn smaller. */
public class ShinobiCivilianRenderer extends HumanoidMobRenderer<ShinobiCivilianEntity, PlayerModel<ShinobiCivilianEntity>> {
    private final PlayerModel<ShinobiCivilianEntity> wide;
    private final PlayerModel<ShinobiCivilianEntity> slim;

    public ShinobiCivilianRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        wide = model;
        slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public void render(ShinobiCivilianEntity civilian, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        model = civilian.kind() == ShinobiCivilianEntity.Kind.WOMAN ? slim : wide;
        shadowRadius = civilian.isChild() ? 0.3F : 0.5F;
        super.render(civilian, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected void scale(ShinobiCivilianEntity civilian, PoseStack pose, float partialTick) {
        if (civilian.isChild()) pose.scale(0.6F, 0.6F, 0.6F);
    }

    @Override
    public ResourceLocation getTextureLocation(ShinobiCivilianEntity civilian) {
        return new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/entity/civilian/" + civilian.village().key() + "_"
                + civilian.kind().name().toLowerCase(Locale.ROOT) + "_" + civilian.skin() + ".png");
    }
}
