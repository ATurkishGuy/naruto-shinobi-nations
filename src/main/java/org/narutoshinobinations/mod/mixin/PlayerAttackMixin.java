package org.narutoshinobinations.mod.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.narutoshinobinations.mod.NinjutsuPower;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells a swing of the hand from a jutsu: many jutsu hurt with the same damage source. */
@Mixin(Player.class)
abstract class PlayerAttackMixin {
    @Inject(method = "attack", at = @At("HEAD"))
    private void nsn$swing(Entity target, CallbackInfo ci) {
        NinjutsuPower.swing((Player) (Object) this, true);
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void nsn$swung(Entity target, CallbackInfo ci) {
        NinjutsuPower.swing((Player) (Object) this, false);
    }
}
