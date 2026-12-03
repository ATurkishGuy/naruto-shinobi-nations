package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.WoodDragonProjectileEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class WoodDragonRenderer extends EntityRenderer<WoodDragonProjectileEntity> {
    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, "wood_dragon"),
                    "main"
            );
    public static final net.minecraft.client.model.geom.ModelLayerLocation HAND_LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, "wood_hand"),
                    "main"
            );
    private static final ResourceLocation TEXTURE =
            ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, "textures/entity/wood_dragon.png");
    private static final ResourceLocation HAND_TEXTURE =
            ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, "textures/entity/wood_hand.png");
    private final WoodDragonModel model;
    private final WoodHandModel handModel;

    public WoodDragonRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new WoodDragonModel(context.bakeLayer(LAYER));
        handModel = new WoodHandModel(context.bakeLayer(HAND_LAYER));
        shadowRadius = 0.0F;
    }

    @Override
    public void render(
            WoodDragonProjectileEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {
        Vec3 motion = entity.getDeltaMovement();
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        float yaw = (float)(Math.atan2(motion.x, motion.z) * 180.0D / Math.PI);
        float pitch = (float)(Math.atan2(motion.y, horizontal) * 180.0D / Math.PI);

        poseStack.pushPose();
        poseStack.translate(0.0D, 0.55D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
        boolean hand = entity.isHand();
        if (hand) {
            // left and right hands alternate across the volley
            poseStack.scale((entity.getId() & 1) == 0 ? 3.0F : -3.0F, 3.0F, 3.0F);
        } else {
            poseStack.scale(2.5F, 2.5F, 2.5F);
        }
        (hand ? handModel : model).renderToBuffer(
                poseStack,
                buffer.getBuffer(RenderType.entityCutoutNoCull(hand ? HAND_TEXTURE : TEXTURE)),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                1.0F,
                1.0F,
                1.0F,
                1.0F
        );
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(WoodDragonProjectileEntity entity) {
        return entity.isHand() ? HAND_TEXTURE : TEXTURE;
    }
}
