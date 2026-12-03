package org.narutoshinobinations.mod.mixin.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.narutoshinobinations.mod.client.HandSealVisuals;
import org.narutoshinobinations.mod.client.ClientAnimeJump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Parent adds client.PlayerAnimationMixin to the CLIENT mixin list only. */
@Mixin(PlayerModel.class)
public abstract class PlayerAnimationMixin {
    @Unique private Runnable narutoShinobiNations$restoreJumpPose;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void narutoShinobiNations$clearJumpPose(LivingEntity entity, float limbSwing, float limbSwingAmount,
            float ageInTicks, float headYaw, float headPitch, CallbackInfo callback) {
        if (narutoShinobiNations$restoreJumpPose != null) {
            narutoShinobiNations$restoreJumpPose.run();
            narutoShinobiNations$restoreJumpPose = null;
        }
    }
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void narutoShinobiNations$handSeals(LivingEntity entity, float limbSwing, float limbSwingAmount,
            float ageInTicks, float headYaw, float headPitch, CallbackInfo callback) {
        if (entity instanceof AbstractClientPlayer player) {
            // ageInTicks is supplied by each render caller and carries its exact partial tick,
            // including offscreen/custom renders. Do not sample a separate wall-clock timer.
            float partial = net.minecraft.util.Mth.clamp(ageInTicks - player.tickCount, 0, 1);
            HandSealVisuals.applyPose(player, (HumanoidModel<?>) (Object) this, partial);
            // ageInTicks 0 is the first-person bare arm (PlayerRenderer#renderHand): keep it out of the body pose
            if (ageInTicks != 0) {
                org.narutoshinobinations.mod.client.SwordClient.applyPose(player, (HumanoidModel<?>) (Object) this, partial);
                narutoShinobiNations$restoreJumpPose = ClientAnimeJump.pose(player, (PlayerModel<?>) (Object) this, partial);
            }
        }
    }
}
