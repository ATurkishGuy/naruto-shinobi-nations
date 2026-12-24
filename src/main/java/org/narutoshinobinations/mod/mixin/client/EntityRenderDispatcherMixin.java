package org.narutoshinobinations.mod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.narutoshinobinations.mod.client.BlackFlames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Who burns with Amaterasu shows its black flames, not the orange ones. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Inject(method = "renderFlame", at = @At("HEAD"), cancellable = true)
    private void narutoShinobiNations$blackFlames(PoseStack pose, MultiBufferSource buffers, Entity entity, CallbackInfo info) {
        if (BlackFlames.on(entity)) info.cancel();
    }
}
