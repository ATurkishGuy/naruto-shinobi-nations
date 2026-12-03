package org.narutoshinobinations.sewishparodyaddon;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.narutoshinobinations.mod.ShinobiAddonRegistry;
import org.narutoshinobinations.mod.ShinobiClan;
import org.narutoshinobinations.mod.JutsuType;

@Mod(SewishParodyAddon.MOD_ID)
public final class SewishParodyAddon {
    public static final String MOD_ID = "sewish_parody_addon";
    public static final String COUNCIL_ACTION = MOD_ID + ":council_genjutsu";
    public static final String PROMISED_LAND_ACTION = MOD_ID + ":promised_land_genjutsu";

    public SewishParodyAddon(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        AddonItems.ITEMS.register(modBus);
        AddonCreativeTabs.TABS.register(modBus);
        modBus.addListener(this::commonSetup);

        ShinobiAddonRegistry.registerClan(ShinobiClan.SEWISH_PARODY, ClanSelectionManager::beginChoice);
        ShinobiAddonRegistry.registerSlotAction(COUNCIL_ACTION,
                "jutsu.sewish_parody_addon.council_genjutsu", AddonJutsuManager::castCouncil);
        ShinobiAddonRegistry.registerSlotAction(PROMISED_LAND_ACTION,
                "jutsu.sewish_parody_addon.promised_land_genjutsu", AddonJutsuManager::castPromisedLand);
        ShinobiAddonRegistry.registerJutsu(JutsuType.SEWISH_COUNCIL_SESSION, AddonJutsuManager::castCouncil);
        ShinobiAddonRegistry.registerJutsu(JutsuType.SEWISH_PROMISED_LAND, AddonJutsuManager::castPromisedLand);
        ShinobiAddonRegistry.registerJutsuItem(JutsuType.SEWISH_COUNCIL_SESSION, AddonItems.COUNCIL_SEAL);
        ShinobiAddonRegistry.registerJutsuItem(JutsuType.SEWISH_PROMISED_LAND, AddonItems.PROMISED_LAND_SEAL);
        MinecraftForge.EVENT_BUS.register(AddonEvents.class);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(AddonNetworking::register);
    }
}
