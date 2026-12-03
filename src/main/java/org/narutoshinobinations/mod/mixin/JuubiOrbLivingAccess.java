package org.narutoshinobinations.mod.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Preserve the pre-existing hurt-immunity threshold around an extraction cost. */
@Mixin(LivingEntity.class)
public interface JuubiOrbLivingAccess {
    @Accessor("lastHurt") float juubiOrbLastHurt();
    @Accessor("lastHurt") void juubiOrbLastHurt(float value);
}
