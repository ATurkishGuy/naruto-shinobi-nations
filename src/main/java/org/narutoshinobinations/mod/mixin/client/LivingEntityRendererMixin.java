package org.narutoshinobinations.mod.mixin.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.narutoshinobinations.mod.client.ClientKamuiIntangibilityData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Unique
    private static final float narutoShinobiNations$KAMUI_ALPHA = 0.65F; // 35% transparent
    @Unique
    private T narutoShinobiNations$renderedEntity;

    @Inject(method = "render", at = @At("HEAD"))
    private void narutoShinobiNations$captureEntity(
            T entity, float yaw, float partialTick,
            com.mojang.blaze3d.vertex.PoseStack poseStack,
            net.minecraft.client.renderer.MultiBufferSource buffer,
            int packedLight, CallbackInfo callback
    ) {
        narutoShinobiNations$renderedEntity = entity;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void narutoShinobiNations$clearEntity(
            T entity, float yaw, float partialTick,
            com.mojang.blaze3d.vertex.PoseStack poseStack,
            net.minecraft.client.renderer.MultiBufferSource buffer,
            int packedLight, CallbackInfo callback
    ) {
        narutoShinobiNations$renderedEntity = null;
    }

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void narutoShinobiNations$kamuiRenderType(
            T entity, boolean bodyVisible, boolean translucent, boolean glowing,
            CallbackInfoReturnable<RenderType> callback
    ) {
        if (entity instanceof AbstractClientPlayer player
                && ClientKamuiIntangibilityData.isActive(player.getUUID())) {
            callback.setReturnValue(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        }
    }

    @ModifyArg(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"
            ),
            index = 7
    )
    private float narutoShinobiNations$kamuiOpacity(float originalAlpha) {
        T entity = narutoShinobiNations$renderedEntity;
        return entity instanceof AbstractClientPlayer
                && ClientKamuiIntangibilityData.isActive(entity.getUUID())
                ? narutoShinobiNations$KAMUI_ALPHA
                : originalAlpha;
    }
}
