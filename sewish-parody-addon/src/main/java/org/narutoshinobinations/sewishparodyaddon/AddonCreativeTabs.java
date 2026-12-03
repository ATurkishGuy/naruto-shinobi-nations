package org.narutoshinobinations.sewishparodyaddon;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class AddonCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB,
            SewishParodyAddon.MOD_ID);
    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.sewish_parody_addon.main"))
                    .icon(() -> AddonItems.CLAN_SCROLL.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(AddonItems.CLAN_SCROLL.get());
                        output.accept(AddonItems.COUNCIL_SEAL.get());
                        output.accept(AddonItems.PROMISED_LAND_SEAL.get());
                    }).build());

    private AddonCreativeTabs() {
    }
}
