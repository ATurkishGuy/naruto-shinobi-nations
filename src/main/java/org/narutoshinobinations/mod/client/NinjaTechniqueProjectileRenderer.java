package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.NinjaTechniqueProjectileEntity;
import org.narutoshinobinations.mod.NpcJutsuVisualCatalog;

/** Renders every NPC technique projectile as real six-faced 3D geometry. */
public final class NinjaTechniqueProjectileRenderer extends EntityRenderer<NinjaTechniqueProjectileEntity> {
    public NinjaTechniqueProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(NinjaTechniqueProjectileEntity projectile, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (projectile.flowPicture()) return;   // its 3D model (JutsuModelEntity) rides on it
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        if (minecraft.player != null && minecraft.options.getCameraType().isFirstPerson()
                && projectile.targetEntityId() == minecraft.player.getId()) {
            return;
        }
        VolumetricNpcJutsuRenderer.renderProjectile(projectile, partialTick, poseStack, buffer, packedLight);
        super.render(projectile, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(NinjaTechniqueProjectileEntity projectile) {
        int effect = NpcJutsuVisualCatalog.supports(projectile.visualEffect())
                ? projectile.visualEffect() : NpcJutsuVisualCatalog.BASE_EFFECT;
        return NpcJutsuVisualCatalog.profile(effect).texture();
    }
}
