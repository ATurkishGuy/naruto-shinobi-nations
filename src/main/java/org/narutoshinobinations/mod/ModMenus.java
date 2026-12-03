package org.narutoshinobinations.mod;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(
            ForgeRegistries.MENU_TYPES, NarutoShinobiNationsMod.MOD_ID);

    public static final RegistryObject<MenuType<VillageStorageMenu>> VILLAGE_STORAGE = MENUS.register(
            "village_storage", () -> IForgeMenuType.create(VillageStorageMenu::clientMenu));

    public static final RegistryObject<MenuType<NpcInventoryMenu>> NPC_INVENTORY = MENUS.register(
            "npc_inventory", () -> IForgeMenuType.create(NpcInventoryMenu::clientMenu));

    public static final RegistryObject<MenuType<VillageDepotMenu>> VILLAGE_DEPOT = MENUS.register(
            "village_depot", () -> IForgeMenuType.create(VillageDepotMenu::clientMenu));

    public static final RegistryObject<MenuType<AlchemyTableBlock.Menu>> ALCHEMY_TABLE = MENUS.register(
            "alchemy_table", () -> IForgeMenuType.create(AlchemyTableBlock.Menu::clientMenu));

    private ModMenus() { }
}
