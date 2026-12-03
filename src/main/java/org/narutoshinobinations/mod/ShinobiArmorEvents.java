package org.narutoshinobinations.mod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Armor set gifts that answer a blow (Gaara's sand shield). */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ShinobiArmorEvents {
    private ShinobiArmorEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getAmount() <= 0.0F) return;
        if (event.getEntity() instanceof ServerPlayer player && ShinobiArmorSet.sandShield(player, event.getAmount())) {
            event.setCanceled(true);
            return;
        }
        float factor = ShinobiArmorSet.damageFactor(event.getEntity());
        if (factor < 1.0F) event.setAmount(event.getAmount() * factor);
    }
}
