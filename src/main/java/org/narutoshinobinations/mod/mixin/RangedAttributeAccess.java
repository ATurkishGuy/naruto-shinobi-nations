package org.narutoshinobinations.mod.mixin;

import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the mod raise vanilla's 1024 ceiling on maximum health, which cut Medical Jutsu's health bonus short. */
@Mixin(RangedAttribute.class)
public interface RangedAttributeAccess {
    @Mutable
    @Accessor("maxValue")
    void narutoShinobiNations$setMaxValue(double value);
}
