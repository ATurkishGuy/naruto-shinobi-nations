package org.narutoshinobinations.mod;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class HyotonChill extends MobEffect {
    static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, NarutoShinobiNationsMod.MOD_ID);
    static final RegistryObject<MobEffect> CHILL = EFFECTS.register("hyoton_chill", HyotonChill::new);

    private HyotonChill() {
        super(MobEffectCategory.HARMFUL, 0xa0e6ff);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "e66e136e-1b3b-4c02-8814-21fd26a260e2",
                -0.60, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void reduceJump(LivingEvent.LivingJumpEvent event) {
        var entity = event.getEntity();
        var movement = entity.getDeltaMovement();
        if (entity.hasEffect(CHILL.get()) && movement.y > 0) {
            entity.setDeltaMovement(movement.x, chilledVelocity(movement.y), movement.z);
        }
    }

    static double chilledVelocity(double launchVelocity) {
        return velocityForHeight(launchVelocity, 0.4);
    }

    static double velocityForHeight(double launchVelocity, double heightFactor) {
        // Sum the upward steps under vanilla gravity and drag, then invert that height.
        double targetHeight = jumpHeight(launchVelocity) * heightFactor;
        double low = 0;
        double high = launchVelocity * Math.max(1, heightFactor);
        for (int step = 0; step < 12; step++) {
            double middle = (low + high) * 0.5;
            if (jumpHeight(middle) > targetHeight) {
                high = middle;
            } else {
                low = middle;
            }
        }
        return (low + high) * 0.5;
    }

    private static double jumpHeight(double velocity) {
        double height = 0;
        while (velocity > 0) {
            height += velocity;
            velocity = (velocity - 0.08) * 0.98;
        }
        return height;
    }
}
