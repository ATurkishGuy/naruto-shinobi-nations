package org.narutoshinobinations.mod.mixin.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import org.narutoshinobinations.mod.client.HandSealArmGeometry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces draw entries only; never hides the logical arms used by held items. */
@Mixin({HumanoidModel.class, PlayerModel.class})
public abstract class HandSealArmRenderMixin {
    @Inject(method = "bodyParts", at = @At("RETURN"), cancellable = true)
    private void narutoShinobiNations$shortArms(CallbackInfoReturnable<Iterable<ModelPart>> callback) {
        callback.setReturnValue(HandSealArmGeometry.bodyParts((HumanoidModel<?>) (Object) this,
                callback.getReturnValue()));
    }
}
