package org.narutoshinobinations.mod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.narutoshinobinations.mod.client.JumpKnees;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class JumpKneeArmorMixin {
    @Inject(method = "renderArmorPiece", at = @At("HEAD"))
    private void narutoShinobiNations$inheritKnees(PoseStack stack, MultiBufferSource buffers, LivingEntity entity,
                                                 EquipmentSlot slot, int light, HumanoidModel<?> armor, CallbackInfo ci) {
        var layer = (HumanoidArmorLayer<?, ?, ?>) (Object) this;
        JumpKnees.copyToArmor(layer.getParentModel(), armor);
    }

    @Inject(method = "renderArmorPiece", at = @At("RETURN"))
    private void narutoShinobiNations$clearKnees(PoseStack stack, MultiBufferSource buffers, LivingEntity entity,
                                               EquipmentSlot slot, int light, HumanoidModel<?> armor, CallbackInfo ci) {
        JumpKnees.clearArmor(armor);
    }
}
