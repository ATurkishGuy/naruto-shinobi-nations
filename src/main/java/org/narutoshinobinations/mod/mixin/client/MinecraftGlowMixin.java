package org.narutoshinobinations.mod.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.narutoshinobinations.mod.client.ClientEyeSightData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dojutsu sight outlines exist only on the eye user's client, never as a shared Glowing effect. */
@Mixin(Minecraft.class)
public abstract class MinecraftGlowMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void narutoShinobiNations$eyeSight(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        if (ClientEyeSightData.glows(entity) || org.narutoshinobinations.mod.Senjutsu.pinged(entity.getId())) callback.setReturnValue(true);
    }
}
