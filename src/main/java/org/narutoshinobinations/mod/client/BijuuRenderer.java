package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.narutoshinobinations.mod.BijuuEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class BijuuRenderer extends GeoEntityRenderer<BijuuEntity> {
    public BijuuRenderer(EntityRendererProvider.Context context) {
        super(context, new BijuuGeoModel());
        shadowRadius = 3.0F;
    }

    @Override
    public boolean shouldRender(BijuuEntity entity, Frustum frustum,
                                double cameraX, double cameraY, double cameraZ) {
        if (entity.isAvatar()) {
            double dx = entity.getX() - cameraX;
            double dy = entity.getY() - cameraY;
            double dz = entity.getZ() - cameraZ;
            // Avatar collision deliberately stays at 0.01 blocks because the transformed
            // player owns the only real hitbox. Vanilla otherwise derives render culling
            // from that tiny shell and drops the large GeckoLib model from third person.
            return dx * dx + dy * dy + dz * dz < 65_536.0D;
        }
        return super.shouldRender(entity, frustum, cameraX, cameraY, cameraZ);
    }

    @Override public void render(BijuuEntity entity, float yaw, float partialTick, PoseStack pose,
                                 MultiBufferSource buffer, int light) {
        Minecraft minecraft = Minecraft.getInstance();
        if (entity.isAvatar() && !entity.isClientRenderProxy()
                && minecraft.player != null
                && minecraft.options.getCameraType().isFirstPerson()
                && (entity.isOwnedBy(minecraft.player)
                    || entity.distanceToSqr(minecraft.player) < 4.0D)) {
            return;
        }
        pose.pushPose();
        float scale = entity.usesPartialForm()
                ? (entity.formStage() == 1 ? 0.72F : 0.94F) : entity.bijuuType().renderScale();
        pose.scale(scale, scale, scale);
        super.render(entity, yaw, partialTick, pose, buffer, light);
        pose.popPose();
    }

    @Override
    public void renderCubesOfBone(PoseStack pose, software.bernie.geckolib.cache.object.GeoBone bone, com.mojang.blaze3d.vertex.VertexConsumer buffer,
                                  int light, int overlay, float red, float green, float blue, float alpha) {
        if (!BakedCubes.draw(pose, bone, buffer, light, overlay, red, green, blue, alpha)) super.renderCubesOfBone(pose, bone, buffer, light, overlay, red, green, blue, alpha);
    }
}
