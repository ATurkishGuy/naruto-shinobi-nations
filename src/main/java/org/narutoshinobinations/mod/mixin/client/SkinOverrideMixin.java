package org.narutoshinobinations.mod.mixin.client;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.narutoshinobinations.mod.client.SkinOverrides;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player wears the face an add-on gave them ({@link SkinOverrides}) instead of their own skin. */
@Mixin(AbstractClientPlayer.class)
public abstract class SkinOverrideMixin {
    @Inject(method = "getSkinTextureLocation", at = @At("HEAD"), cancellable = true)
    private void narutoShinobiNations$overrideSkin(CallbackInfoReturnable<ResourceLocation> callback) {
        ResourceLocation skin = SkinOverrides.SKINS.get(((AbstractClientPlayer) (Object) this).getId());
        if (skin != null) callback.setReturnValue(skin);
    }

    @Inject(method = "getModelName", at = @At("HEAD"), cancellable = true)
    private void narutoShinobiNations$overrideModel(CallbackInfoReturnable<String> callback) {
        if (SkinOverrides.SKINS.containsKey(((AbstractClientPlayer) (Object) this).getId())) callback.setReturnValue("default");
    }
}
