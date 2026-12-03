package org.narutoshinobinations.mod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.narutoshinobinations.mod.client.ByakuganXrayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private <E extends BlockEntity> void freePalestine$hideBlockEntities(
            E blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffers,
            CallbackInfo callback
    ) {
        if (ByakuganXrayRenderer.transparencyLevel() == 3) {
            callback.cancel();
        }
    }
}
