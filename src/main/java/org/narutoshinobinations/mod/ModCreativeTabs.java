package org.narutoshinobinations.mod;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NarutoShinobiNationsMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> JUTSU_TAB = CREATIVE_MODE_TABS.register(
            "naruto_shinobi_nations_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.naruto_shinobi_nations.main"))
                    .icon(() -> ModItems.SHINOBI_ORIGIN_SCROLL.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.SHINOBI_ORIGIN_SCROLL.get());
                        output.accept(ModItems.KAGE_BUNSHIN_SCROLL.get());
                        output.accept(ModItems.TRANSFORMATION_TECHNIQUE_JUTSU.get());
                        output.accept(ModItems.RASENGAN_JUTSU.get());
                        output.accept(ModItems.CHIDORI_JUTSU.get());
                        output.accept(ModItems.KAGE_BUNSHIN_LEVEL_1_JUTSU.get());
                        output.accept(ModItems.KAGE_BUNSHIN_LEVEL_2_JUTSU.get());
                        output.accept(ModItems.KAGE_BUNSHIN_LEVEL_3_JUTSU.get());
                        output.accept(ModItems.KAGE_BUNSHIN_LEVEL_4_JUTSU.get());
                        output.accept(ModItems.FIRE_RELEASE_SCROLL.get());
                        output.accept(ModItems.WATER_RELEASE_SCROLL.get());
                        output.accept(ModItems.EARTH_RELEASE_SCROLL.get());
                        output.accept(ModItems.WIND_RELEASE_SCROLL.get());
                        output.accept(ModItems.LIGHTNING_RELEASE_SCROLL.get());
                        output.accept(ModItems.MANGEKYOU_SHARINGAN_SCROLL.get());
                        output.accept(ModItems.OPEN_ETERNAL.get());
                        output.accept(ModItems.KAMUI_DIMENSION.get());
                        output.accept(ModItems.RINNEGAN_SCROLL.get());
                        output.accept(ModItems.MOKUTON_SCROLL.get());
                        output.accept(ModItems.HYOTON_SCROLL.get());
                        ModItems.RELEASE_SCROLLS.values().forEach(item -> output.accept(item.get()));
                        output.accept(ModItems.KURAMA_CLAN_SCROLL.get());
                        output.accept(ModItems.HYUGA_CLAN_SCROLL.get());
                        output.accept(ModItems.UCHIHA_CLAN_SCROLL.get());
                        output.accept(ModItems.UZUMAKI_CLAN_SCROLL.get());
                        output.accept(ModItems.OTSUTSUKI_CLAN_SCROLL.get());
                        // cheapest first, as OtsutsukiArts lists them
                        output.accept(ModItems.KARMA.get());
                        output.accept(ModItems.KAGUYA_HAIR_BIND.get());
                        output.accept(ModItems.KAGUYA_ASH_BONES.get());
                        output.accept(ModItems.KINSHIKI_FORM.get());
                        output.accept(ModItems.OTSUTSUKI_PORTAL.get());
                        output.accept(ModItems.KAGUYA_FORM.get());
                        output.accept(ModItems.KAGUYA_DIMENSION_SEAL.get());
                        ModItems.OTSUTSUKI.values().forEach(item -> output.accept(item.get()));
                        output.accept(ModItems.PALESTINE_CLAN_SCROLL.get());
                        output.accept(ModItems.CHINA_CLAN_SCROLL.get());
                        output.accept(ModItems.TURK_CLAN_SCROLL.get());
                        output.accept(ModItems.ENGLISH_CLAN_SCROLL.get());
                        output.accept(ModItems.GERMANY_CLAN_SCROLL.get());
                        output.accept(ModItems.RUSSIA_CLAN_SCROLL.get());
                        output.accept(ModItems.SPAIN_CLAN_SCROLL.get());
                        output.accept(ModItems.EGYPT_CLAN_SCROLL.get());
                        output.accept(ModItems.IRAN_CLAN_SCROLL.get());
                        output.accept(ModItems.MEXICO_CLAN_SCROLL.get());
                        output.accept(ModItems.GREECE_CLAN_SCROLL.get());
                        output.accept(ModItems.KOREA_CLAN_SCROLL.get());
                        output.accept(ModItems.IRAQ_CLAN_SCROLL.get());
                        output.accept(ModItems.FINLAND_CLAN_SCROLL.get());
                        output.accept(ModItems.GHANA_CLAN_SCROLL.get());
                        output.accept(ModItems.NARA_CLAN_SCROLL.get());
                        output.accept(ModItems.ABURAME_CLAN_SCROLL.get());
                        output.accept(ModItems.YAMANAKA_CLAN_SCROLL.get());
                        output.accept(ModItems.DEIDARA_CLAN_SCROLL.get());
                        output.accept(ModItems.LEE_TAIJUTSU_MANUAL.get());
                        output.accept(ModItems.EIGHT_GATES_INCREASE.get());
                        output.accept(ModItems.EIGHT_GATES_DECREASE.get());
                        output.accept(ModItems.MEDICAL_JUTSU_SCROLL.get());
                        output.accept(ModItems.NAMIKAZE_CLAN_SCROLL.get());
                        output.accept(ModItems.HYOTON_ICE_SENBON_JUTSU.get());
                        output.accept(ModItems.HYOTON_ICE_SPEARS_JUTSU.get());
                        output.accept(ModItems.HYOTON_ICE_PRISON_JUTSU.get());
                        output.accept(ModItems.HYOTON_BLACK_EAGLE_WINGS_JUTSU.get());
                        output.accept(ModItems.HYOTON_DEMONIC_ICE_MIRRORS_JUTSU.get());
                        output.accept(ModItems.HYOTON_ENDLESS_WINTER_JUTSU.get());
                        ModItems.RELEASE_JUTSUS.values().forEach(item -> output.accept(item.get()));
                        output.accept(ModItems.WOOD_WORLD_OF_TREES_WALL_JUTSU.get());
                        output.accept(ModItems.WOOD_NATIVITY_WORLD_TREES_JUTSU.get());
                        output.accept(ModItems.WOOD_TREE_BIND_JUTSU.get());
                        output.accept(ModItems.WOOD_CLONE_JUTSU.get());
                        output.accept(ModItems.WOOD_TALL_TREES_JUTSU.get());
                        output.accept(ModItems.WOOD_CUTTING_TECHNIQUE_JUTSU.get());
                        output.accept(ModItems.WOOD_FOUR_PILLAR_PRISON_JUTSU.get());
                        output.accept(ModItems.WOOD_DRAGON_JUTSU.get());
                        output.accept(ModItems.WOOD_WALK_JUTSU.get());
                        output.accept(ModItems.WOOD_HUMAN_JUTSU.get());
                        output.accept(ModItems.WOOD_TRUE_SEVERAL_THOUSAND_HANDS_JUTSU.get());
                        ModItems.CLAN_JUTSU_ITEMS.entrySet().stream()
                                .filter(entry -> !entry.getKey().isEyeAbility())
                                .filter(entry -> entry.getKey() != JutsuType.ENGLISH_MISTWOOD_LONGBOW_PIERCING_GALE)
                                .filter(entry -> !HeritageClanJutsuManager.isRemovedLegacyJutsu(entry.getKey()))
                                .forEach(entry -> output.accept(entry.getValue().get()));
                        output.accept(ModItems.FIRE_BURNING_FIELD_JUTSU.get());
                        output.accept(ModItems.FIRE_SEEKING_EMBERS_JUTSU.get());
                        output.accept(ModItems.FIRE_DRAGON_FLAME_BULLET_JUTSU.get());
                        output.accept(ModItems.FIRE_BLAZING_NOVA_JUTSU.get());
                        output.accept(ModItems.WATER_WALL_LEVEL_1_JUTSU.get());
                        output.accept(ModItems.WATER_WALL_LEVEL_2_JUTSU.get());
                        output.accept(ModItems.WATER_WALL_LEVEL_3_JUTSU.get());
                        output.accept(ModItems.WATER_BLADE_JUTSU.get());
                        output.accept(ModItems.HEALING_MIST_JUTSU.get());
                        output.accept(ModItems.WATER_PRISON_JUTSU.get());
                        output.accept(ModItems.EARTH_WALL_LEVEL_1_JUTSU.get());
                        output.accept(ModItems.EARTH_WALL_LEVEL_2_JUTSU.get());
                        output.accept(ModItems.EARTH_WALL_LEVEL_3_JUTSU.get());
                        output.accept(ModItems.EARTH_ARMOR_JUTSU.get());
                        output.accept(ModItems.STONE_PILLAR_JUTSU.get());
                        output.accept(ModItems.BOULDER_SHOT_JUTSU.get());
                        output.accept(ModItems.EARTH_SPIKE_JUTSU.get());
                        output.accept(ModItems.WIND_JUMP_JUTSU.get());
                        output.accept(ModItems.WIND_FEATHERFALL_JUTSU.get());
                        output.accept(ModItems.WIND_SLASH_JUTSU.get());
                        output.accept(ModItems.TORNADO_FIELD_JUTSU.get());
                        output.accept(ModItems.SHOCK_TOUCH_JUTSU.get());
                        output.accept(ModItems.LIGHTNING_STRIKE_JUTSU.get());
                        output.accept(ModItems.THUNDER_AURA_JUTSU.get());
                        output.accept(ModItems.RINNEGAN_CHIBAKU_TENSEI_JUTSU.get());
                        output.accept(ModItems.RINNEGAN_CHIBAKU_TENSEI_2_JUTSU.get());
                        output.accept(ModItems.RINNEGAN_SHINRA_TENSEI_JUTSU.get());
                        output.accept(ModItems.RINNEGAN_SHINRA_TENSEI_2_JUTSU.get());
                        output.accept(ModItems.RINNEGAN_BANSHO_TENIN_JUTSU.get());
                        output.accept(ModItems.RINNEGAN_BANSHO_TENIN_2_JUTSU.get());
                        output.accept(ModItems.RINNEGAN_UNIVERSAL_SHINRA_TENSEI_JUTSU.get());
                        output.accept(ModItems.RINNEGAN_UNIVERSAL_CHIBAKU_TENSEI_JUTSU.get());
                        output.accept(ModItems.RINNEGAN_AMENOTEJIKARA_JUTSU.get());
                        output.accept(ModItems.RINNEGAN_DIMENSION_GATE_JUTSU.get());
                    })
                    .build()
    );

    public static final RegistryObject<CreativeModeTab> WEAPONS_TAB = CREATIVE_MODE_TABS.register(
            "naruto_shinobi_nations_weapons",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.naruto_shinobi_nations.weapons"))
                    .withTabsBefore(JUTSU_TAB.getKey())
                    .icon(() -> ModItems.SAMEHADA.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.KUNAI.get());
                        output.accept(ModItems.EXPLOSIVE_KUNAI.get());
                        output.accept(ModItems.FLYING_RAIJIN_KUNAI.get());
                        output.accept(ModItems.MISTWOOD_LONGBOW.get());
                        output.accept(ModItems.SAMEHADA.get());
                        output.accept(ModItems.KINSHIKI_AXE.get());   // the Otsutsuki arts are in the jutsu tab (user, 19 Dec 2026)
                        output.accept(ModItems.KUBIKIRIBOCHO.get());
                        output.accept(ModItems.KIBA_BLADES.get());
                        output.accept(ModItems.HIRAMEKAREI.get());
                        output.accept(ModItems.KABUTOWARI.get());
                        output.accept(ModItems.NUIBARI.get());
                        output.accept(ModItems.SHIBUKI.get());
                    })
                    .build()
    );

    public static final RegistryObject<CreativeModeTab> BIJUU_TAB = CREATIVE_MODE_TABS.register(
            "naruto_shinobi_nations_bijuu",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.naruto_shinobi_nations.bijuu"))
                    .withTabsBefore(WEAPONS_TAB.getKey())
                    .icon(() -> ModItems.KURAMA_TOKEN.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.BIJUU_LOCATOR_CHART.get());
                        for (BijuuType type : BijuuType.values()) {
                            output.accept(ModItems.bijuuTransformation(type));
                        }
                        output.accept(ModItems.SHUKAKU_TOKEN.get());
                        output.accept(ModItems.MATATABI_TOKEN.get());
                        output.accept(ModItems.ISOBU_TOKEN.get());
                        output.accept(ModItems.SON_GOKU_TOKEN.get());
                        output.accept(ModItems.KOKUO_TOKEN.get());
                        output.accept(ModItems.SAIKEN_TOKEN.get());
                        output.accept(ModItems.CHOMEI_TOKEN.get());
                        output.accept(ModItems.GYUKI_TOKEN.get());
                        output.accept(ModItems.KURAMA_TOKEN.get());
                        output.accept(ModItems.JUUBI_TOKEN.get());
                    })
                    .build()
    );

    public static final RegistryObject<CreativeModeTab> VILLAGE_TAB = CREATIVE_MODE_TABS.register(
            "naruto_shinobi_nations_village",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.naruto_shinobi_nations.village"))
                    .withTabsBefore(BIJUU_TAB.getKey())
                    .icon(() -> ModItems.VILLAGE_DEPOT.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.VILLAGE_SELECTION_SCROLL.get());
                        output.accept(ModItems.RYO.get());
                        output.accept(ModItems.SHINOBI_WORKER_CONTRACT.get());
                        output.accept(ModItems.VILLAGE_DEPOT.get());
                        output.accept(ModItems.WORK_WAND.get());
                        output.accept(ModItems.UNTOUCHABLE_WAND.get());
                        output.accept(ModItems.BUNK_BED.get());
                        output.accept(ModItems.BED_SCROLL.get());
                        ModItems.WORK_SITES.values().forEach(site -> output.accept(site.get()));
                        output.accept(ModItems.FUIN_GATE.get());
                        output.accept(ModItems.FUIN_SEAL.get());
                    })
                    .build()
    );

    public static final RegistryObject<CreativeModeTab> NPCS_TAB = CREATIVE_MODE_TABS.register(
            "naruto_shinobi_nations_npcs",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.naruto_shinobi_nations.npcs"))
                    .withTabsBefore(VILLAGE_TAB.getKey())
                    .icon(() -> ModItems.SHINOBI_WORKER_CONTRACT.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        ModItems.NARUTO_NPC_SPAWN_EGGS.entrySet().stream()
                                .filter(entry -> entry.getKey() != NarutoNpcVariant.MISSION_BROKER)
                                .forEach(entry -> output.accept(entry.getValue().get().getDefaultInstance()));
                    })
                    .build()
    );

    public static final RegistryObject<CreativeModeTab> ARMOR_TAB = CREATIVE_MODE_TABS.register(
            "naruto_shinobi_nations_armor",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.naruto_shinobi_nations.armor"))
                    .withTabsBefore(NPCS_TAB.getKey())
                    .icon(() -> ShinobiArmorSet.AKATSUKI.item(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE).getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        for (ShinobiArmorSet set : ShinobiArmorSet.values()) {
                            for (net.minecraft.world.item.ArmorItem.Type type : ShinobiArmorSet.TYPES) output.accept(set.item(type));
                        }
                        for (ShinobiArmorSet set : ShinobiArmorSet.values()) {
                            if (set.tier() != ShinobiArmorSet.Tier.LEGENDARY) output.accept(ArmorClothItem.of(set, 1));
                        }
                    })
                    .build()
    );

    public static final RegistryObject<CreativeModeTab> SUMMONS_TAB = CREATIVE_MODE_TABS.register(
            "naruto_shinobi_nations_summons",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.naruto_shinobi_nations.summons"))
                    .withTabsBefore(ARMOR_TAB.getKey())
                    .icon(() -> ModItems.SAGE_BEAST_EGGS.get(SageBeastEntity.Kind.GAMABUNTA).get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        ModItems.SAGE_BEAST_EGGS.values().forEach(egg -> output.accept(egg.get()));
                        SageRealm.BLOCK_ITEM.values().forEach(item -> output.accept(item.get()));   // the Sage Realm's blocks
                        output.accept(SageRealm.SNAKE_SKIN.get());
                        output.accept(SageRealm.SLUG_PEARL.get());
                        output.accept(SageRealm.TOAD_OIL.get());
                        output.accept(SageRealm.TOAD_CONTRACT.get());
                        output.accept(SageRealm.SNAKE_CONTRACT.get());
                        output.accept(SageRealm.EARTH_RIP.get());
                        output.accept(SageRealm.CURSE_SEAL.get());
                        output.accept(SageRealm.SLUG_CONTRACT.get());
                        output.accept(SageRealm.KATSUYU_SPLIT.get());
                    })
                    .build()
    );

    public static final RegistryObject<CreativeModeTab> ALCHEMY_TAB = CREATIVE_MODE_TABS.register(
            "naruto_shinobi_nations_alchemy",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.naruto_shinobi_nations.alchemy"))
                    .withTabsBefore(SUMMONS_TAB.getKey())
                    .icon(() -> ModItems.DNA_SERUM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.ALCHEMY_CODEX.get());
                        output.accept(ModItems.ALCHEMY_NOTEBOOK.get());
                        output.accept(ModItems.ALCHEMY_SCROLL.get());
                        output.accept(ModItems.WANDERER_NOTES.get());
                        output.accept(ModItems.FORBIDDEN_SCROLL.get());
                        output.accept(ModItems.ALCHEMY_TABLE.get());
                        output.accept(ModItems.EMPTY_SYRINGE.get());
                        output.accept(ModItems.SEPARATING_SALT.get());
                        output.accept(ModItems.CHAKRA_CATALYST.get());
                        for (AlchemyLab.Module module : AlchemyLab.Module.values()) output.accept(ModItems.LAB.get(module).get());
                        output.accept(ModItems.ALCHEMY_BOARD.get());
                        for (AlchemyLegends.Legend legend : AlchemyLegends.Legend.values()) {
                            output.accept(ModItems.LEGENDS.get(legend).get());
                            for (int part = 1; part <= AlchemyLegends.PARTS; part++) output.accept(AlchemyLegends.fragment(legend, part));
                        }
                        output.accept(ModItems.ALCHEMIST_ROBE.get());
                        output.accept(ModItems.STRANGE_ESSENCE.get());
                        output.accept(ModItems.MUTAGEN.get());
                        output.accept(ModItems.ALCHEMY_SOIL.get());
                        output.accept(ModItems.MYSTERY_BOTTLE.get());
                        for (AlchemyHerbs.Herb herb : AlchemyHerbs.Herb.values()) output.accept(ModItems.HERBS.get(herb).get());
                        for (AlchemyPills.Kind kind : AlchemyPills.Kind.values()) {
                            output.accept(kind.stack(75));
                            output.accept(kind.stack(97));
                        }
                        for (ShinobiClan clan : ShinobiClan.values()) output.accept(AlchemyItems.BloodSampleItem.of(clan, "?"));
                        for (ShinobiClan clan : ShinobiClan.values()) output.accept(AlchemyItems.DnaEssenceItem.of(clan, 95));
                        for (ShinobiClan clan : ShinobiClan.values()) output.accept(AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.CLAN, clan, 95));
                    })
                    .build()
    );
}
