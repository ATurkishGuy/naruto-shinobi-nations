package org.narutoshinobinations.mod.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import org.narutoshinobinations.mod.client.ByakuganXrayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public abstract class EmbeddiumWorldRendererMixin {
    @Inject(method = "drawChunkLayer", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void freePalestine$prepareByakuganLayer(
            RenderType renderType,
            PoseStack poseStack,
            double cameraX,
            double cameraY,
            double cameraZ,
            CallbackInfo callback
    ) {
        int transparency = ByakuganXrayRenderer.transparencyLevel();
        if (transparency == 3) {
            callback.cancel();
        } else if (transparency == 2) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(false);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.5F);
        }
    }

    @Inject(method = "drawChunkLayer", at = @At("RETURN"), require = 0, remap = false)
    private void freePalestine$restoreByakuganLayer(
            RenderType renderType,
            PoseStack poseStack,
            double cameraX,
            double cameraY,
            double cameraZ,
            CallbackInfo callback
    ) {
        if (ByakuganXrayRenderer.transparencyLevel() == 2) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }
    }
}
