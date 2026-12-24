package org.narutoshinobinations.mod;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import software.bernie.geckolib.GeckoLib;

@Mod(NarutoShinobiNationsMod.MOD_ID)
public class NarutoShinobiNationsMod {
    public static final String MOD_ID = "naruto_shinobi_nations";
    public static final Logger LOGGER = LogUtils.getLogger();

    public NarutoShinobiNationsMod(FMLJavaModLoadingContext context) {
        GeckoLib.initialize();
        IEventBus modEventBus = context.getModEventBus();
        modEventBus.addListener(this::commonSetup);
        ModBlocks.BLOCKS.register(modEventBus);
        HyotonChill.EFFECTS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        SageRealm.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ModClientConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ModCommonConfig.SPEC);
        MinecraftForge.EVENT_BUS.register(this);
        AlchemyRules.init();
    }

    public static final double MAX_HEALTH_CEILING = 100_000.0D;

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // Medical Jutsu can give far more than vanilla's 1024 maximum health (up to ~9,000 with every Bijuu)
            ((org.narutoshinobinations.mod.mixin.RangedAttributeAccess)net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                    .narutoShinobiNations$setMaxValue(MAX_HEALTH_CEILING);
            ModNetworking.register();
            KinshikiFormItem.registerSlotActions();
            NarutoNpcCatalogCombat.validateProfiles();
        });
        LOGGER.info("Naruto: Shinobi Nations loaded.");
    }
}
