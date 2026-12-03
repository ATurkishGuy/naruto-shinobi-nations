package org.narutoshinobinations.story;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.RegistryObject;
import org.narutoshinobinations.mod.ModCreativeTabs;
import org.narutoshinobinations.mod.NarutoNpcPopulationManager;
import org.narutoshinobinations.mod.PlayerNinjaProgressData;
import org.slf4j.Logger;

/** Naruto Shinobi Nations Story: the story "Unutulan Shinobi" as an add-on to Naruto: Shinobi Nations. */
@Mod(StoryMod.MOD_ID)
public final class StoryMod {
    public static final String MOD_ID = "naruto_shinobi_nations_story";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MOD_ID);
    /** The armband: asks "story or free play", then is the story's journal. */
    public static final RegistryObject<Item> SEALED_ARMBAND = ITEMS.register("sealed_armband", () -> new StoryManager.SealedArmbandItem(new Item.Properties()));
    /** Hana's map: the shinobi world with the places the story waits for the player marked. */
    public static final RegistryObject<Item> STORY_MAP = ITEMS.register("story_map", () -> new StoryManager.StoryMapItem(new Item.Properties()));
    /** Eight different flowers tied together (StoryRomance): a gift every heroine is glad of. */
    public static final RegistryObject<Item> FLOWER_BOUQUET = ITEMS.register("flower_bouquet", () -> new Item(new Item.Properties().stacksTo(16)));

    static {   // our own music (assets-source/music/make_story_music.py)
        for (String name : new String[]{"cave", "explore", "tension", "memory", "whisper", "heartbeat", "bell", "tick", "home", "grief", "war", "stealth", "hero", "echo", "crack"}) {
            SOUNDS.register("story." + name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MOD_ID, "story." + name)));
        }
    }

    public StoryMod(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        ITEMS.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(StoryNetworking::register));
        modBus.addListener(StoryMod::tab);
        PlayerNinjaProgressData.startItemsHeld = StoryManager::holdsStartItems;
        NarutoNpcPopulationManager.uniqueRespawn = (level, variant) -> !StoryManager.World.get(level.getServer()).permadeath
                && !StoryRomance.slain(level.getServer(), variant);
        MinecraftForge.EVENT_BUS.addListener(StoryMod::copyStory);
        MinecraftForge.EVENT_BUS.addListener(StoryMod::remap);
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == ModCreativeTabs.ALCHEMY_TAB.getKey()) {
            event.accept(SEALED_ARMBAND);
            event.accept(STORY_MAP);
            event.accept(FLOWER_BOUQUET);
        }
    }

    private static void copyStory(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer oldPlayer && event.getEntity() instanceof ServerPlayer newPlayer) {
            StoryManager.copy(oldPlayer, newPlayer);
        }
    }

    /** Worlds from before the add-on: the armband and the map were the main mod's items. */
    private static void remap(MissingMappingsEvent event) {
        for (MissingMappingsEvent.Mapping<Item> mapping : event.getMappings(Registries.ITEM, "naruto_shinobi_nations")) {
            switch (mapping.getKey().getPath()) {
                case "sealed_armband" -> mapping.remap(SEALED_ARMBAND.get());
                case "story_map" -> mapping.remap(STORY_MAP.get());
                default -> { }
            }
        }
    }
}
