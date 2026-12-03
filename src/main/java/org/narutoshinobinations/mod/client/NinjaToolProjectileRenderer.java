package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.NinjaToolProjectileEntity;

public final class NinjaToolProjectileRenderer extends EntityRenderer<NinjaToolProjectileEntity> {
    private static final ResourceLocation KUNAI = ResourceLocation.tryBuild(
            NarutoShinobiNationsMod.MOD_ID,
            "textures/entity/kunai_projectile.png"
    );
    private final ThrownItemRenderer<NinjaToolProjectileEntity> shurikenRenderer;

    public NinjaToolProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        shurikenRenderer = new ThrownItemRenderer<>(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(NinjaToolProjectileEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.toolType() == org.narutoshinobinations.mod.ThrownNinjaToolItem.ToolType.SHURIKEN) {
            shurikenRenderer.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        KunaiRenderGeometry.render(entity, partialTick, poseStack, buffer, packedLight, KUNAI);
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(NinjaToolProjectileEntity entity) {
        return KUNAI;
    }
}
