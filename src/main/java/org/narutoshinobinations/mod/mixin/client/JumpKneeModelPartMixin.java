package org.narutoshinobinations.mod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.narutoshinobinations.mod.client.JumpKnees;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelPart.class)
public abstract class JumpKneeModelPartMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void narutoShinobiNations$drawBentLeg(PoseStack stack, VertexConsumer sink, int light, int overlay,
                                                float red, float green, float blue, float alpha, CallbackInfo callback) {
        if (JumpKnees.render((ModelPart) (Object) this, stack, sink, light, overlay, red, green, blue, alpha)) {
            callback.cancel();
        }
    }
}
