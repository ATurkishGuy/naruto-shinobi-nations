package org.narutoshinobinations.sewishparodyaddon;

import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.narutoshinobinations.mod.JutsuType;

public final class AddonItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS,
            SewishParodyAddon.MOD_ID);

    public static final RegistryObject<Item> CLAN_SCROLL = ITEMS.register("sewish_parody_clan_scroll",
            () -> new AddonClanScrollItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> COUNCIL_SEAL = ITEMS.register("council_genjutsu_seal",
            () -> new AddonJutsuItem(new Item.Properties().stacksTo(1), JutsuType.SEWISH_COUNCIL_SESSION,
                    "tooltip.sewish_parody_addon.council"));
    public static final RegistryObject<Item> PROMISED_LAND_SEAL = ITEMS.register("promised_land_genjutsu_seal",
            () -> new AddonJutsuItem(new Item.Properties().stacksTo(1), JutsuType.SEWISH_PROMISED_LAND,
                    "tooltip.sewish_parody_addon.promised_land"));

    private AddonItems() {
    }
}
