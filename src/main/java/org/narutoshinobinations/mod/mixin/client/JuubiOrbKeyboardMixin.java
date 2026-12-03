package org.narutoshinobinations.mod.mixin.client;
import net.minecraft.client.KeyboardHandler;
import org.narutoshinobinations.mod.client.ClientJuubiOrbs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Consume orb chords before vanilla queues hotbar clicks or Forge emits squad keys. */
@Mixin(KeyboardHandler.class)
public abstract class JuubiOrbKeyboardMixin {
    @Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
    private void juubiOrbKey(long window,int key,int scanCode,int action,int modifiers,CallbackInfo ci) {
        if(window==net.minecraft.client.Minecraft.getInstance().getWindow().getWindow()
                && ClientJuubiOrbs.key(key,action,modifiers)) ci.cancel();
    }
}
