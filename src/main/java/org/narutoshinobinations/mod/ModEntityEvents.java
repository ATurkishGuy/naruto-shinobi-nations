package org.narutoshinobinations.mod;

import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntityEvents {
    private ModEntityEvents() {
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.BIJUU.get(), BijuuEntity.createAttributes().build());
        event.put(ModEntities.WOOD_CLONE.get(), WoodCloneEntity.createAttributes().build());
        event.put(ModEntities.NARUTO_NPC.get(), NarutoNpcEntity.createAttributes().build());
        event.put(ModEntities.SHINOBI_CIVILIAN.get(), ShinobiCivilianEntity.createAttributes().build());
        event.put(ModEntities.ASENA_WOLF.get(), AsenaWolfEntity.createAttributes().build());
        event.put(ModEntities.WHITE_HART.get(), WhiteHartEntity.createAttributes().build());
        ModEntities.SAGE_BEASTS.forEach((kind, type) -> event.put(type.get(), SageBeastEntity.createAttributes(kind).build()));
        event.put(ModEntities.MOROZ_BEAR.get(), MorozBearEntity.createAttributes().build());
        event.put(ModEntities.ENKIDU.get(), EnkiduEntity.createAttributes().build());
        event.put(ModEntities.CHINA_CELESTIAL_DRAGON.get(), ChinaCelestialDragonEntity.createAttributes().build());
    }
}
