package org.narutoshinobinations.mod.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntity.class)
abstract class NpcCombatLandingMixin {
    // Only the dust branch sees air, so landing damage and block callbacks still use the real surface.
    @Redirect(method = "checkFallDamage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;isAir()Z"))
    private boolean nsn$skipCombatLandingDust(BlockState state) {
        return (Object) this instanceof NarutoNpcEntity npc && npc.hasParticleFreeMoveSet() || state.isAir();
    }
}
