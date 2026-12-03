package org.narutoshinobinations.mod.mixin;

import com.mojang.serialization.Lifecycle;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla marks every world with more than the three vanilla dimensions as "experimental",
 * which is why each load showed the experimental-settings warning (Kamui, Shinobi World and
 * Tsukuyomi are extra dimensions). Our own dimensions are shipped and tested with the mod, so
 * they do not make the world experimental; any other non-vanilla dimension still does.
 */
@Mixin(WorldDimensions.Complete.class)
public abstract class WorldDimensionsCompleteMixin {
    @Inject(method = "lifecycle", at = @At("RETURN"), cancellable = true)
    private void narutoShinobiNations$ownDimensionsAreStable(CallbackInfoReturnable<Lifecycle> callback) {
        if (callback.getReturnValue() == Lifecycle.stable()) return;
        WorldDimensions.Complete self = (WorldDimensions.Complete) (Object) this;
        for (var entry : self.dimensions().entrySet()) {
            if (entry.getKey().location().getNamespace().equals(NarutoShinobiNationsMod.MOD_ID)) continue;
            if (WorldDimensionsAccess.narutoShinobiNations$checkStability(entry.getKey(), entry.getValue()) != Lifecycle.stable()) return;
        }
        callback.setReturnValue(Lifecycle.stable());
    }
}
