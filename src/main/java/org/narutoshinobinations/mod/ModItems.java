package org.narutoshinobinations.mod;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, NarutoShinobiNationsMod.MOD_ID);

    public static final RegistryObject<Item> ADMIN_CLAN_REPLACEMENT = ITEMS.register(
            "admin_clan_replacement", AdminClanReplacementItem::new);

    public static final RegistryObject<Item> JUUBI_ORB_ROD = ITEMS.register(
            "juubi_orb_rod", () -> new JuubiOrbItem(false));
    public static final RegistryObject<Item> JUUBI_ORB_SHIELD = ITEMS.register(
            "juubi_orb_shield", () -> new JuubiOrbItem(true));

    public static final RegistryObject<Item> CHAKRA_TEST_ITEM = ITEMS.register(
            "chakra_test_item",
            () -> new RemovedLegacyItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> RYO = ITEMS.register(
            "ryo",
            () -> new Item(new Item.Properties().stacksTo(64))
    );

    public static final RegistryObject<Item> KAGE_BUNSHIN_SCROLL = ITEMS.register(
            "kage_bunshin_scroll",
            () -> new KageBunshinScrollItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> SHURIKEN = ITEMS.register(
            "shuriken",
            () -> new RemovedLegacyItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> KUNAI = ITEMS.register(
            "kunai",
            () -> new ThrownNinjaToolItem(ThrownNinjaToolItem.ToolType.KUNAI, new Item.Properties().stacksTo(32))
    );

    public static final RegistryObject<Item> EXPLOSIVE_KUNAI = ITEMS.register(
            "explosive_kunai",
            () -> new ThrownNinjaToolItem(ThrownNinjaToolItem.ToolType.EXPLOSIVE_KUNAI, new Item.Properties().stacksTo(16))
    );

    public static final RegistryObject<Item> FLYING_RAIJIN_KUNAI = ITEMS.register(
            "flying_raijin_kunai",
            () -> new FlyingRaijinKunaiItem(new Item.Properties().stacksTo(10))
    );

    public static final RegistryObject<Item> MISTWOOD_LONGBOW = ITEMS.register(
            "mistwood_longbow",
            () -> new MistwoodLongbowItem(new Item.Properties().stacksTo(1).durability(1180))
    );

    public static final RegistryObject<Item> RASENGAN_JUTSU = ITEMS.register(
            "rasengan_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.RASENGAN)
    );

    public static final RegistryObject<Item> CHIDORI_JUTSU = ITEMS.register(
            "chidori_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.CHIDORI)
    );

    public static final RegistryObject<Item> TRANSFORMATION_TECHNIQUE_JUTSU = ITEMS.register(
            "transformation_technique_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.TRANSFORMATION_TECHNIQUE)
    );

    public static final RegistryObject<Item> KAGE_BUNSHIN_LEVEL_1_JUTSU = ITEMS.register(
            "kage_bunshin_level_1_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.KAGE_BUNSHIN_LEVEL_1)
    );

    public static final RegistryObject<Item> KAGE_BUNSHIN_LEVEL_2_JUTSU = ITEMS.register(
            "kage_bunshin_level_2_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.KAGE_BUNSHIN_LEVEL_2)
    );

    public static final RegistryObject<Item> KAGE_BUNSHIN_LEVEL_3_JUTSU = ITEMS.register(
            "kage_bunshin_level_3_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.KAGE_BUNSHIN_LEVEL_3)
    );

    public static final RegistryObject<Item> KAGE_BUNSHIN_LEVEL_4_JUTSU = ITEMS.register(
            "kage_bunshin_level_4_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.KAGE_BUNSHIN_LEVEL_4)
    );

    public static final RegistryObject<Item> ARMOR_CLOTH = ITEMS.register("armor_cloth", ArmorClothItem::new);

    /** Every piece of every shinobi armor set: armor_[set]_[helmet|chest|legs|boots]. */
    public static final java.util.Map<ShinobiArmorSet, java.util.Map<net.minecraft.world.item.ArmorItem.Type, RegistryObject<Item>>> ARMOR =
            new java.util.EnumMap<>(ShinobiArmorSet.class);

    static {
        for (ShinobiArmorSet set : ShinobiArmorSet.values()) {
            java.util.Map<net.minecraft.world.item.ArmorItem.Type, RegistryObject<Item>> pieces =
                    new java.util.EnumMap<>(net.minecraft.world.item.ArmorItem.Type.class);
            for (net.minecraft.world.item.ArmorItem.Type type : ShinobiArmorSet.TYPES) {
                pieces.put(type, ITEMS.register("armor_" + set.key() + "_" + ShinobiArmorSet.pieceName(type), () -> new ShinobiArmorItem(set, type)));
            }
            ARMOR.put(set, pieces);
        }
    }

    public static final RegistryObject<Item> KINSHIKI_AXE = ITEMS.register("kinshiki_axe", () -> new KinshikiWeaponItem(KinshikiWeaponItem.Form.AXE));
    public static final RegistryObject<Item> KINSHIKI_KANABO = ITEMS.register("kinshiki_kanabo", () -> new KinshikiWeaponItem(KinshikiWeaponItem.Form.KANABO));
    public static final RegistryObject<Item> KINSHIKI_TRIDENT = ITEMS.register("kinshiki_trident", () -> new KinshikiWeaponItem(KinshikiWeaponItem.Form.TRIDENT));
    public static final RegistryObject<Item> KINSHIKI_FORM = ITEMS.register("kinshiki_form", () -> new KinshikiFormItem(KinshikiForm.KINSHIKI));
    public static final RegistryObject<Item> KAGUYA_FORM = ITEMS.register("kaguya_form", () -> new KinshikiFormItem(KinshikiForm.KAGUYA));
    /** The eight later lines' forms and their arts, by item name (OtsutsukiTechniques). */
    public static final java.util.Map<String, RegistryObject<Item>> OTSUTSUKI = new java.util.LinkedHashMap<>();
    static {
        for (int kind = KinshikiForm.MOMOSHIKI; kind <= KinshikiForm.ASURA; kind++) {
            int form = kind;
            String id = KinshikiForm.line(kind).key() + "_form";
            OTSUTSUKI.put(id, ITEMS.register(id, () -> new KinshikiFormItem(form)));
            for (OtsutsukiTechniques.Art art : OtsutsukiTechniques.Art.values())
                if (art.line == KinshikiForm.line(kind)) OTSUTSUKI.put(art.id(), ITEMS.register(art.id(), () -> new OtsutsukiArtItem(art)));
        }
        for (OtsutsukiTechniques.Art art : OtsutsukiTechniques.Art.values())   // Kinshiki's and Kaguya's
            OTSUTSUKI.computeIfAbsent(art.id(), id -> ITEMS.register(id, () -> new OtsutsukiArtItem(art)));
    }
    public static final RegistryObject<Item> KARMA = ITEMS.register("karma", Karma.MarkItem::new);
    public static final RegistryObject<Item> KAGUYA_ASH_BONES = ITEMS.register("kaguya_ash_bones", KaguyaAshBones::new);
    public static final RegistryObject<Item> KAGUYA_DIMENSION_SEAL = ITEMS.register("kaguya_dimension_seal", KaguyaDimensionSeal::new);
    public static final RegistryObject<Item> OTSUTSUKI_PORTAL = ITEMS.register("otsutsuki_portal", OtsutsukiPortal::new);
    public static final RegistryObject<Item> KAGUYA_HAIR_BIND = ITEMS.register("kaguya_hair_bind", () -> new KaguyaTechnique(KaguyaTechnique.Art.HAIR));
    public static final RegistryObject<Item> KINSHIKI_SHIELD = ITEMS.register("kinshiki_shield", KinshikiShieldItem::new);
    public static final RegistryObject<Item> KINSHIKI_ODACHI = ITEMS.register("kinshiki_odachi", () -> new KinshikiWeaponItem(KinshikiWeaponItem.Form.ODACHI));

    public static final RegistryObject<Item> SAMEHADA = ITEMS.register(
            "samehada",
            () -> new LegendaryMistSwordItem(LegendaryMistSwordItem.Sword.SAMEHADA)
    );

    public static final RegistryObject<Item> KUBIKIRIBOCHO = ITEMS.register(
            "kubikiribocho",
            () -> new LegendaryMistSwordItem(LegendaryMistSwordItem.Sword.KUBIKIRIBOCHO)
    );

    public static final RegistryObject<Item> KIBA_BLADES = ITEMS.register(
            "kiba_blades",
            () -> new LegendaryMistSwordItem(LegendaryMistSwordItem.Sword.KIBA)
    );

    public static final RegistryObject<Item> HIRAMEKAREI = ITEMS.register(
            "hiramekarei",
            () -> new LegendaryMistSwordItem(LegendaryMistSwordItem.Sword.HIRAMEKAREI)
    );

    public static final RegistryObject<Item> KABUTOWARI = ITEMS.register(
            "kabutowari",
            () -> new LegendaryMistSwordItem(LegendaryMistSwordItem.Sword.KABUTOWARI)
    );

    public static final RegistryObject<Item> NUIBARI = ITEMS.register(
            "nuibari",
            () -> new LegendaryMistSwordItem(LegendaryMistSwordItem.Sword.NUIBARI)
    );

    public static final RegistryObject<Item> SHIBUKI = ITEMS.register(
            "shibuki",
            () -> new LegendaryMistSwordItem(LegendaryMistSwordItem.Sword.SHIBUKI)
    );

    public static final RegistryObject<Item> SHINOBI_ORIGIN_SCROLL = ITEMS.register(
            "shinobi_origin_scroll",
            () -> new ShinobiOriginScrollItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> VILLAGE_SELECTION_SCROLL = ITEMS.register(
            "village_selection_scroll",
            () -> new VillageSelectionScrollItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> FIRE_RELEASE_SCROLL = ITEMS.register(
            "fire_release_scroll",
            () -> new FireReleaseScrollItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> WATER_RELEASE_SCROLL = ITEMS.register(
            "water_release_scroll",
            () -> new WaterReleaseScrollItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> EARTH_RELEASE_SCROLL = ITEMS.register(
            "earth_release_scroll",
            () -> new EarthReleaseScrollItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> WIND_RELEASE_SCROLL = ITEMS.register(
            "wind_release_scroll",
            () -> new WindReleaseScrollItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> LIGHTNING_RELEASE_SCROLL = ITEMS.register(
            "lightning_release_scroll",
            () -> new LightningReleaseScrollItem(new Item.Properties().stacksTo(1))
    );

    // Registry compatibility only. It is hidden, never granted, and purged from inventories.
    public static final RegistryObject<Item> SHARINGAN_SCROLL = ITEMS.register(
            "sharingan_scroll",
            () -> new RemovedLegacyItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> MANGEKYOU_SHARINGAN_SCROLL = ITEMS.register(
            "mangekyou_sharingan_scroll",
            () -> new MangekyouSharinganScrollItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> OPEN_ETERNAL = ITEMS.register(
            "open_eternal",
            () -> new OpenEternalItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC))
    );

    public static final RegistryObject<Item> KAMUI_DIMENSION = ITEMS.register(
            "kamui_dimension",
            () -> new KamuiDimensionItem(new Item.Properties().stacksTo(1).fireResistant())
    );

    public static final RegistryObject<Item> RINNEGAN_SCROLL = ITEMS.register(
            "rinnegan_scroll",
            () -> new RinneganScrollItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> HYOTON_SCROLL = ITEMS.register(
            "hyoton_scroll",
            () -> new KekkeiScrollItem(KekkeiGenkai.HYOTON)
    );
    /** The other blended natures (ReleaseManager): a scroll each and an item for every jutsu. */
    public static final Map<KekkeiGenkai, RegistryObject<Item>> RELEASE_SCROLLS = new EnumMap<>(KekkeiGenkai.class);
    public static final Map<JutsuType, RegistryObject<Item>> RELEASE_JUTSUS = new EnumMap<>(JutsuType.class);
    static {
        for (KekkeiGenkai kekkei : KekkeiGenkai.values()) {
            if (!kekkei.isRelease()) continue;
            RELEASE_SCROLLS.put(kekkei, ITEMS.register(kekkei.key() + "_scroll", () -> new KekkeiScrollItem(kekkei)));
            for (JutsuType jutsu : JutsuType.values()) if (jutsu.requiredKekkeiGenkai() == kekkei)
                RELEASE_JUTSUS.put(jutsu, ITEMS.register(jutsu.key() + "_jutsu", () -> new FireJutsuItem(new Item.Properties().stacksTo(1), jutsu)));
        }
    }

    public static final RegistryObject<Item> MOKUTON_SCROLL = ITEMS.register(
            "mokuton_scroll",
            () -> new MokutonScrollItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> KURAMA_CLAN_SCROLL = ITEMS.register(
            "kurama_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.KURAMA, PlayerJutsuUnlockData.KURAMA_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> HYUGA_CLAN_SCROLL = ITEMS.register(
            "hyuga_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.HYUGA, PlayerJutsuUnlockData.HYUGA_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> UCHIHA_CLAN_SCROLL = ITEMS.register(
            "uchiha_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.UCHIHA, PlayerJutsuUnlockData.UCHIHA_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> UZUMAKI_CLAN_SCROLL = ITEMS.register(
            "uzumaki_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.UZUMAKI, PlayerJutsuUnlockData.UZUMAKI_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> OTSUTSUKI_CLAN_SCROLL = ITEMS.register(
            "otsutsuki_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.OUTSUSUKI, java.util.List.of())   // the line decides (ClanJutsuScrollItem)
    );
    public static final RegistryObject<Item> PALESTINE_CLAN_SCROLL = ITEMS.register(
            "palestine_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.PALESTINE, PlayerJutsuUnlockData.PALESTINE_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> CHINA_CLAN_SCROLL = ITEMS.register(
            "china_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.CHINA, PlayerJutsuUnlockData.CHINA_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> TURK_CLAN_SCROLL = ITEMS.register(
            "turk_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.TURK, PlayerJutsuUnlockData.TURK_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> ENGLISH_CLAN_SCROLL = ITEMS.register(
            "english_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.ENGLISH, PlayerJutsuUnlockData.ENGLISH_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> GERMANY_CLAN_SCROLL = ITEMS.register(
            "germany_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.GERMANY, PlayerJutsuUnlockData.GERMANY_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> RUSSIA_CLAN_SCROLL = ITEMS.register(
            "russia_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.RUSSIA, PlayerJutsuUnlockData.RUSSIA_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> DEIDARA_CLAN_SCROLL = ITEMS.register(
            "deidara_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.DEIDARA, PlayerJutsuUnlockData.DEIDARA_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> NARA_CLAN_SCROLL = ITEMS.register(
            "nara_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.NARA, PlayerJutsuUnlockData.NARA_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> ABURAME_CLAN_SCROLL = ITEMS.register(
            "aburame_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.ABURAME, PlayerJutsuUnlockData.ABURAME_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> YAMANAKA_CLAN_SCROLL = ITEMS.register(
            "yamanaka_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.YAMANAKA, PlayerJutsuUnlockData.YAMANAKA_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> SPAIN_CLAN_SCROLL = ITEMS.register(
            "spain_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.SPAIN, PlayerJutsuUnlockData.SPAIN_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> EGYPT_CLAN_SCROLL = ITEMS.register(
            "egypt_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.EGYPT, PlayerJutsuUnlockData.EGYPT_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> IRAN_CLAN_SCROLL = ITEMS.register(
            "iran_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.IRAN, PlayerJutsuUnlockData.IRAN_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> MEXICO_CLAN_SCROLL = ITEMS.register(
            "mexico_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.MEXICO, PlayerJutsuUnlockData.MEXICO_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> GREECE_CLAN_SCROLL = ITEMS.register(
            "greece_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.GREECE, PlayerJutsuUnlockData.GREECE_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> KOREA_CLAN_SCROLL = ITEMS.register(
            "korea_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.KOREA, PlayerJutsuUnlockData.KOREA_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> IRAQ_CLAN_SCROLL = ITEMS.register(
            "iraq_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.IRAQ, PlayerJutsuUnlockData.IRAQ_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> FINLAND_CLAN_SCROLL = ITEMS.register(
            "finland_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.FINLAND, PlayerJutsuUnlockData.FINLAND_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> GHANA_CLAN_SCROLL = ITEMS.register(
            "ghana_clan_scroll",
            () -> new ClanJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.GHANA, PlayerJutsuUnlockData.GHANA_CLAN_JUTSUS)
    );
    public static final RegistryObject<Item> LEE_TAIJUTSU_MANUAL = ITEMS.register(
            "lee_taijutsu_manual",
            () -> new SkillJutsuScrollItem(new Item.Properties().stacksTo(1), ShinobiClan.LEE,
                    PlayerJutsuUnlockData.LEE_TAIJUTSU_JUTSUS, "taijutsu")
    );
    public static final RegistryObject<Item> EIGHT_GATES_INCREASE = ITEMS.register(
            "eight_gates_increase",
            () -> new EightGatesControlItem(new Item.Properties().stacksTo(1).fireResistant(),
                    EightGatesControlItem.Direction.INCREASE)
    );
    public static final RegistryObject<Item> EIGHT_GATES_DECREASE = ITEMS.register(
            "eight_gates_decrease",
            () -> new EightGatesControlItem(new Item.Properties().stacksTo(1).fireResistant(),
                    EightGatesControlItem.Direction.DECREASE)
    );
    /** Bread + water bucket + iron pickaxe: calls a shinobi worker. */
    public static final RegistryObject<Item> SHINOBI_WORKER_CONTRACT = ITEMS.register(
            "shinobi_worker_contract", () -> new ShinobiWorkerContractItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> VILLAGE_DEPOT = ITEMS.register(
            "village_depot", () -> new net.minecraft.world.item.BlockItem(ModBlocks.VILLAGE_DEPOT.get(), new Item.Properties()));
    // ---- alchemy (PLAN_SIMYA_DNA.md)
    public static final RegistryObject<Item> ALCHEMY_TABLE = ITEMS.register(
            "alchemy_table", () -> new net.minecraft.world.item.BlockItem(ModBlocks.ALCHEMY_TABLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> EMPTY_SYRINGE = ITEMS.register(
            "empty_syringe", () -> new AlchemyItems.EmptySyringeItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> BLOOD_SAMPLE = ITEMS.register(
            "blood_sample", () -> new AlchemyItems.BloodSampleItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> DNA_ESSENCE = ITEMS.register(
            "dna_essence", () -> new AlchemyItems.DnaEssenceItem(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final RegistryObject<Item> DNA_SERUM = ITEMS.register(
            "dna_serum", () -> new AlchemyItems.DnaSerumItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> SEPARATING_SALT = ITEMS.register("separating_salt", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CHAKRA_CATALYST = ITEMS.register("chakra_catalyst", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ALCHEMY_NOTEBOOK = ITEMS.register(
            "alchemy_notebook", () -> new AlchemyItems.AlchemyBookItem(new Item.Properties(), false));
    /** Teaches a recipe or a catalyst: from Kabuto and Orochimaru, sometimes other enemy shinobi. */
    public static final RegistryObject<Item> ALCHEMY_SCROLL = ITEMS.register(
            "alchemy_scroll", () -> new AlchemyItems.AlchemyScrollItem(new Item.Properties().stacksTo(16)));
    /** The way into alchemy without a mentor: merchants and temple chests (PLAN_CIRAKLIK_KIRALAMA_ANLASMA.md). */
    public static final RegistryObject<Item> WANDERER_NOTES = ITEMS.register(
            "wanderer_notes", () -> new AlchemyItems.WandererNotesItem(new Item.Properties().stacksTo(16)));
    /** The master exam's: Kabuto and Orochimaru, now and then a temple chest. */
    public static final RegistryObject<Item> FORBIDDEN_SCROLL = ITEMS.register(
            "forbidden_scroll", () -> new AlchemyItems.ForbiddenScrollItem(new Item.Properties().stacksTo(16)));
    /** Every recipe: creative only (no crafting recipe, no loot). */
    public static final RegistryObject<Item> ALCHEMY_CODEX = ITEMS.register(
            "alchemy_codex", () -> new AlchemyItems.AlchemyBookItem(new Item.Properties(), true));
    /** Marks work boxes, an output chest, and copies depot chest settings. */
    public static final RegistryObject<Item> BUNK_BED = ITEMS.register(
            "bunk_bed", () -> new net.minecraft.world.item.BedItem(ModBlocks.BUNK_BED.get(), new Item.Properties().stacksTo(1)));
    /** The work blocks' items, one a job. */
    public static final RegistryObject<Item> FUIN_GATE = ITEMS.register(
            "fuin_gate", () -> new net.minecraft.world.item.BlockItem(ModBlocks.FUIN_GATE.get(), new Item.Properties()));
    public static final RegistryObject<Item> FUIN_SEAL = ITEMS.register(
            "fuin_seal", () -> new net.minecraft.world.item.BlockItem(ModBlocks.FUIN_SEAL.get(), new Item.Properties()));
    public static final java.util.Map<WorkZoneData.Job, RegistryObject<Item>> WORK_SITES = new java.util.EnumMap<>(WorkZoneData.Job.class);

    static {
        for (WorkZoneData.Job job : WorkZoneData.Job.values()) {
            WORK_SITES.put(job, ITEMS.register("work_site_" + job.key(),
                    () -> new net.minecraft.world.item.BlockItem(ModBlocks.WORK_SITES.get(job).get(), new Item.Properties())));
        }
    }

    /** Gives a bed to a shinobi, or closes a bed. */
    public static final RegistryObject<Item> BED_SCROLL = ITEMS.register(
            "bed_scroll", () -> new BedScrollItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WORK_WAND = ITEMS.register(
            "work_wand", () -> new WorkWandItem(new Item.Properties().stacksTo(1)));
    public static final java.util.Map<SageBeastEntity.Kind, RegistryObject<Item>> SAGE_BEAST_EGGS = new java.util.EnumMap<>(SageBeastEntity.Kind.class);

    static {
        for (SageBeastEntity.Kind kind : SageBeastEntity.Kind.values()) {
            SAGE_BEAST_EGGS.put(kind, ITEMS.register(kind.key() + "_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    ModEntities.SAGE_BEASTS.get(kind), kind.eggBase(), kind.eggSpots(), new Item.Properties())));
        }
    }

    // ---- the Herb Way's pills (PLAN_SIMYA_FAZ4.md) and the nature sigils the notebook draws for them
    public static final java.util.Map<AlchemyPills.Kind, RegistryObject<Item>> PILLS = new java.util.EnumMap<>(AlchemyPills.Kind.class);
    public static final java.util.Map<AlchemyTraits.Nature, RegistryObject<Item>> NATURE_SIGILS = new java.util.EnumMap<>(AlchemyTraits.Nature.class);

    static {
        for (AlchemyPills.Kind kind : AlchemyPills.Kind.values()) {
            PILLS.put(kind, ITEMS.register(kind.key, () -> new AlchemyPills.PillItem(kind, new Item.Properties().stacksTo(16))));
        }
        for (AlchemyTraits.Nature nature : AlchemyTraits.Nature.values()) {
            NATURE_SIGILS.put(nature, ITEMS.register("nature_sigil_" + nature.key, () -> new Item(new Item.Properties())));
        }
    }

    public static final RegistryObject<Item> ALCHEMY_SOIL = ITEMS.register(
            "alchemy_soil", () -> new net.minecraft.world.item.BlockItem(ModBlocks.ALCHEMY_SOIL.get(), new Item.Properties()));
    /** A pill nobody knows: drink it and see, or identify it alone at an Alchemy Table. */
    public static final RegistryObject<Item> MYSTERY_BOTTLE = ITEMS.register(
            "mystery_bottle", () -> new AlchemyPills.MysteryBottleItem(new Item.Properties().stacksTo(16)));
    public static final java.util.Map<AlchemyHerbs.Herb, RegistryObject<Item>> HERBS = new java.util.EnumMap<>(AlchemyHerbs.Herb.class);

    static {
        for (AlchemyHerbs.Herb herb : AlchemyHerbs.Herb.values()) {
            HERBS.put(herb, ITEMS.register(herb.key, () -> new net.minecraft.world.item.BlockItem(ModBlocks.HERBS.get(herb).get(), new Item.Properties())));
        }
    }

    public static final RegistryObject<Item> ALCHEMY_BOARD = ITEMS.register(
            "alchemy_board", () -> new net.minecraft.world.item.BlockItem(ModBlocks.ALCHEMY_BOARD.get(), new Item.Properties()));
    public static final RegistryObject<Item> LOST_RECIPE_FRAGMENT = ITEMS.register(
            "lost_recipe_fragment", () -> new AlchemyLegends.FragmentItem(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> ALCHEMIST_ROBE = ITEMS.register(
            "alchemist_robe", () -> new AlchemyLegends.RobeItem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> STRANGE_ESSENCE = ITEMS.register(
            "strange_essence", () -> new Item(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final RegistryObject<Item> MUTAGEN = ITEMS.register(
            "mutagen", () -> new AlchemyMutations.MutagenItem(new Item.Properties().stacksTo(4).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final java.util.Map<AlchemyLegends.Legend, RegistryObject<Item>> LEGENDS = new java.util.EnumMap<>(AlchemyLegends.Legend.class);

    static {
        LEGENDS.put(AlchemyLegends.Legend.REBIRTH, ITEMS.register("rebirth_pill",
                () -> new AlchemyLegends.LegendItem(AlchemyLegends.Legend.REBIRTH, new Item.Properties().stacksTo(4).rarity(net.minecraft.world.item.Rarity.EPIC))));
        LEGENDS.put(AlchemyLegends.Legend.FORGETTING, ITEMS.register("forgetting_water",
                () -> new AlchemyLegends.LegendItem(AlchemyLegends.Legend.FORGETTING, new Item.Properties().stacksTo(4).rarity(net.minecraft.world.item.Rarity.EPIC))));
        LEGENDS.put(AlchemyLegends.Legend.SIX_PATHS, ITEMS.register("six_paths_essence",
                () -> new AlchemyLegends.LegendItem(AlchemyLegends.Legend.SIX_PATHS, new Item.Properties().stacksTo(4).rarity(net.minecraft.world.item.Rarity.EPIC))));
        LEGENDS.put(AlchemyLegends.Legend.LIFE_TREE, ITEMS.register("life_tree_seed",
                () -> new net.minecraft.world.item.BlockItem(ModBlocks.LIFE_TREE.get(), new Item.Properties().stacksTo(4).rarity(net.minecraft.world.item.Rarity.EPIC))));
        LEGENDS.put(AlchemyLegends.Legend.STABILITY, ITEMS.register("stability_seal",
                () -> new AlchemyLegends.LegendItem(AlchemyLegends.Legend.STABILITY, new Item.Properties().stacksTo(4).rarity(net.minecraft.world.item.Rarity.EPIC))));
    }

    public static final java.util.Map<AlchemyLab.Module, RegistryObject<Item>> LAB = new java.util.EnumMap<>(AlchemyLab.Module.class);

    static {
        for (AlchemyLab.Module module : AlchemyLab.Module.values()) {
            LAB.put(module, ITEMS.register(module.key, () -> new net.minecraft.world.item.BlockItem(ModBlocks.LAB.get(module).get(), new Item.Properties())));
        }
    }

    public static final RegistryObject<Item> UNTOUCHABLE_WAND = ITEMS.register(
            "untouchable_wand", () -> new LandWandItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MEDICAL_JUTSU_SCROLL = ITEMS.register(
            "medical_jutsu_scroll",
            () -> new SkillJutsuScrollItem(new Item.Properties().stacksTo(1), null,
                    PlayerJutsuUnlockData.MEDICAL_JUTSUS, "medical")
    );
    public static final RegistryObject<Item> NAMIKAZE_CLAN_SCROLL = ITEMS.register(
            "namikaze_clan_scroll",
            () -> new Item(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> HYOTON_ICE_SENBON_JUTSU = ITEMS.register(
            "hyoton_ice_senbon_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.HYOTON_ICE_SENBON)
    );

    public static final RegistryObject<Item> HYOTON_ICE_SPEARS_JUTSU = ITEMS.register(
            "hyoton_ice_spears_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.HYOTON_ICE_SPEARS)
    );

    public static final RegistryObject<Item> HYOTON_ICE_PRISON_JUTSU = ITEMS.register(
            "hyoton_ice_prison_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.HYOTON_ICE_PRISON)
    );

    public static final RegistryObject<Item> HYOTON_BLACK_EAGLE_WINGS_JUTSU = ITEMS.register(
            "hyoton_black_eagle_wings_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.HYOTON_BLACK_EAGLE_WINGS)
    );

    public static final RegistryObject<Item> HYOTON_DEMONIC_ICE_MIRRORS_JUTSU = ITEMS.register(
            "hyoton_demonic_ice_mirrors_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.HYOTON_DEMONIC_ICE_MIRRORS)
    );

    public static final RegistryObject<Item> HYOTON_ENDLESS_WINTER_JUTSU = ITEMS.register(
            "hyoton_endless_winter_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.HYOTON_ENDLESS_WINTER)
    );

    public static final RegistryObject<Item> WOOD_WORLD_OF_TREES_WALL_JUTSU = ITEMS.register(
            "wood_world_of_trees_wall_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WOOD_WORLD_OF_TREES_WALL)
    );

    public static final RegistryObject<Item> WOOD_NATIVITY_WORLD_TREES_JUTSU = ITEMS.register(
            "wood_nativity_world_trees_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WOOD_NATIVITY_WORLD_TREES)
    );

    public static final RegistryObject<Item> WOOD_TREE_BIND_JUTSU = ITEMS.register(
            "wood_tree_bind_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WOOD_TREE_BIND)
    );

    public static final RegistryObject<Item> WOOD_CLONE_JUTSU = ITEMS.register(
            "wood_clone_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WOOD_CLONE)
    );

    public static final RegistryObject<Item> WOOD_TALL_TREES_JUTSU = ITEMS.register(
            "wood_tall_trees_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WOOD_TALL_TREES)
    );

    public static final RegistryObject<Item> WOOD_CUTTING_TECHNIQUE_JUTSU = ITEMS.register(
            "wood_cutting_technique_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WOOD_CUTTING_TECHNIQUE)
    );

    public static final RegistryObject<Item> WOOD_FOUR_PILLAR_PRISON_JUTSU = ITEMS.register(
            "wood_four_pillar_prison_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WOOD_FOUR_PILLAR_PRISON)
    );

    public static final RegistryObject<Item> WOOD_DRAGON_JUTSU = ITEMS.register(
            "wood_dragon_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WOOD_DRAGON)
    );

    public static final RegistryObject<Item> WOOD_WALK_JUTSU = ITEMS.register(
            "wood_walk_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WOOD_WALK)
    );

    public static final RegistryObject<Item> WOOD_HUMAN_JUTSU = ITEMS.register("wood_human_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1),JutsuType.WOOD_HUMAN));

    public static final RegistryObject<Item> WOOD_TRUE_SEVERAL_THOUSAND_HANDS_JUTSU = ITEMS.register(
            "wood_true_several_thousand_hands_jutsu",
            () -> new FireJutsuItem(
                    new Item.Properties().stacksTo(1),
                    JutsuType.WOOD_TRUE_SEVERAL_THOUSAND_HANDS
            )
    );

    public static final RegistryObject<Item> FIRE_BURNING_FIELD_JUTSU = ITEMS.register(
            "fire_burning_field_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.FIRE_BURNING_FIELD)
    );

    public static final RegistryObject<Item> FIRE_SEEKING_EMBERS_JUTSU = ITEMS.register(
            "fire_seeking_embers_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.FIRE_SEEKING_EMBERS)
    );

    public static final RegistryObject<Item> FIRE_DRAGON_FLAME_BULLET_JUTSU = ITEMS.register(
            "fire_dragon_flame_bullet_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.FIRE_DRAGON_FLAME_BULLET)
    );

    public static final RegistryObject<Item> FIRE_BLAZING_NOVA_JUTSU = ITEMS.register(
            "fire_blazing_nova_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.FIRE_BLAZING_NOVA)
    );

    public static final RegistryObject<Item> WATER_WALL_LEVEL_1_JUTSU = ITEMS.register(
            "water_wall_level_1_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WATER_WALL_LEVEL_1)
    );

    public static final RegistryObject<Item> WATER_WALL_LEVEL_2_JUTSU = ITEMS.register(
            "water_wall_level_2_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WATER_WALL_LEVEL_2)
    );

    public static final RegistryObject<Item> WATER_WALL_LEVEL_3_JUTSU = ITEMS.register(
            "water_wall_level_3_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WATER_WALL_LEVEL_3)
    );

    public static final RegistryObject<Item> WATER_BLADE_JUTSU = ITEMS.register(
            "water_blade_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WATER_BLADE)
    );

    public static final RegistryObject<Item> HEALING_MIST_JUTSU = ITEMS.register(
            "healing_mist_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.HEALING_MIST)
    );

    public static final RegistryObject<Item> WATER_PRISON_JUTSU = ITEMS.register(
            "water_prison_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WATER_PRISON)
    );

    public static final RegistryObject<Item> EARTH_WALL_LEVEL_1_JUTSU = ITEMS.register(
            "earth_wall_level_1_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.EARTH_WALL_LEVEL_1)
    );

    public static final RegistryObject<Item> EARTH_WALL_LEVEL_2_JUTSU = ITEMS.register(
            "earth_wall_level_2_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.EARTH_WALL_LEVEL_2)
    );

    public static final RegistryObject<Item> EARTH_WALL_LEVEL_3_JUTSU = ITEMS.register(
            "earth_wall_level_3_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.EARTH_WALL_LEVEL_3)
    );

    public static final RegistryObject<Item> EARTH_ARMOR_JUTSU = ITEMS.register(
            "earth_armor_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.EARTH_ARMOR)
    );

    public static final RegistryObject<Item> STONE_PILLAR_JUTSU = ITEMS.register(
            "stone_pillar_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.STONE_PILLAR)
    );

    public static final RegistryObject<Item> BOULDER_SHOT_JUTSU = ITEMS.register(
            "boulder_shot_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.BOULDER_SHOT)
    );

    public static final RegistryObject<Item> EARTH_SPIKE_JUTSU = ITEMS.register(
            "earth_spike_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.EARTH_SPIKE)
    );

    public static final RegistryObject<Item> WIND_JUMP_JUTSU = ITEMS.register(
            "wind_jump_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WIND_JUMP)
    );

    public static final RegistryObject<Item> WIND_FEATHERFALL_JUTSU = ITEMS.register(
            "wind_featherfall_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WIND_FEATHERFALL)
    );

    public static final RegistryObject<Item> WIND_SLASH_JUTSU = ITEMS.register(
            "wind_slash_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.WIND_SLASH)
    );

    public static final RegistryObject<Item> TORNADO_FIELD_JUTSU = ITEMS.register(
            "tornado_field_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.TORNADO_FIELD)
    );

    public static final RegistryObject<Item> SHOCK_TOUCH_JUTSU = ITEMS.register(
            "shock_touch_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.SHOCK_TOUCH)
    );

    public static final RegistryObject<Item> LIGHTNING_STRIKE_JUTSU = ITEMS.register(
            "lightning_strike_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.LIGHTNING_STRIKE)
    );

    public static final RegistryObject<Item> THUNDER_AURA_JUTSU = ITEMS.register(
            "thunder_aura_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.THUNDER_AURA)
    );

    public static final RegistryObject<Item> RINNEGAN_CHIBAKU_TENSEI_JUTSU = ITEMS.register(
            "rinnegan_chibaku_tensei_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.RINNEGAN_CHIBAKU_TENSEI)
    );

    public static final RegistryObject<Item> RINNEGAN_CHIBAKU_TENSEI_2_JUTSU = ITEMS.register(
            "rinnegan_chibaku_tensei_2_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.RINNEGAN_CHIBAKU_TENSEI_2)
    );

    public static final RegistryObject<Item> RINNEGAN_SHINRA_TENSEI_JUTSU = ITEMS.register(
            "rinnegan_shinra_tensei_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.RINNEGAN_SHINRA_TENSEI)
    );

    public static final RegistryObject<Item> RINNEGAN_SHINRA_TENSEI_2_JUTSU = ITEMS.register(
            "rinnegan_shinra_tensei_2_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.RINNEGAN_SHINRA_TENSEI_2)
    );

    public static final RegistryObject<Item> RINNEGAN_BANSHO_TENIN_JUTSU = ITEMS.register(
            "rinnegan_bansho_tenin_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.RINNEGAN_BANSHO_TENIN)
    );

    public static final RegistryObject<Item> RINNEGAN_BANSHO_TENIN_2_JUTSU = ITEMS.register(
            "rinnegan_bansho_tenin_2_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.RINNEGAN_BANSHO_TENIN_2)
    );

    public static final RegistryObject<Item> RINNEGAN_UNIVERSAL_CHIBAKU_TENSEI_JUTSU = ITEMS.register(
            "rinnegan_universal_chibaku_tensei_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.RINNEGAN_UNIVERSAL_CHIBAKU_TENSEI)
    );

    public static final RegistryObject<Item> RINNEGAN_UNIVERSAL_SHINRA_TENSEI_JUTSU = ITEMS.register(
            "rinnegan_universal_shinra_tensei_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.RINNEGAN_UNIVERSAL_SHINRA_TENSEI)
    );

    public static final RegistryObject<Item> RINNEGAN_AMENOTEJIKARA_JUTSU = ITEMS.register(
            "rinnegan_amenotejikara_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.RINNEGAN_AMENOTEJIKARA)
    );

    public static final RegistryObject<Item> RINNEGAN_DIMENSION_GATE_JUTSU = ITEMS.register(
            "rinnegan_dimension_gate_jutsu",
            () -> new FireJutsuItem(new Item.Properties().stacksTo(1), JutsuType.RINNEGAN_DIMENSION_GATE)
    );

    public static final RegistryObject<Item> BIJUU_LOCATOR_CHART = ITEMS.register("bijuu_locator_chart",
            () -> new BijuuLocatorChartItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> BIJUU_TRANSFORMATION_SEAL = ITEMS.register("bijuu_transformation_seal",
            () -> new BijuuTransformationItem(new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> BIJUU_TRAINING_SCROLL = ITEMS.register("bijuu_training_scroll",
            () -> new BijuuTrainingScrollItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final Map<BijuuType, RegistryObject<Item>> BIJUU_TRANSFORMATION_ITEMS = registerBijuuTransformationItems();
    public static final Map<BijuuType, RegistryObject<Item>> BIJUU_TRAINING_SCROLLS = registerBijuuTrainingScrolls();
    public static final RegistryObject<Item> SHUKAKU_TOKEN = bijuuToken("shukaku", BijuuType.SHUKAKU);
    public static final RegistryObject<Item> MATATABI_TOKEN = bijuuToken("matatabi", BijuuType.MATATABI);
    public static final RegistryObject<Item> ISOBU_TOKEN = bijuuToken("isobu", BijuuType.ISOBU);
    public static final RegistryObject<Item> SON_GOKU_TOKEN = bijuuToken("son_goku", BijuuType.SON_GOKU);
    public static final RegistryObject<Item> KOKUO_TOKEN = bijuuToken("kokuo", BijuuType.KOKUO);
    public static final RegistryObject<Item> SAIKEN_TOKEN = bijuuToken("saiken", BijuuType.SAIKEN);
    public static final RegistryObject<Item> CHOMEI_TOKEN = bijuuToken("chomei", BijuuType.CHOMEI);
    public static final RegistryObject<Item> GYUKI_TOKEN = bijuuToken("gyuki", BijuuType.GYUKI);
    public static final RegistryObject<Item> KURAMA_TOKEN = bijuuToken("kurama", BijuuType.KURAMA);
    public static final RegistryObject<Item> JUUBI_TOKEN = bijuuToken("juubi", BijuuType.JUUBI);

    public static final Map<NarutoNpcVariant, RegistryObject<Item>> NARUTO_NPC_SPAWN_EGGS;
    public static final Map<JutsuType, RegistryObject<Item>> CLAN_JUTSU_ITEMS;

    static {
        EnumMap<NarutoNpcVariant, RegistryObject<Item>> spawnEggs = new EnumMap<>(NarutoNpcVariant.class);
        for (NarutoNpcVariant variant : NarutoNpcVariant.values()) {
            spawnEggs.put(variant, ITEMS.register(
                    variant.key() + "_spawn_egg",
                    () -> new NarutoNpcSpawnEggItem(variant, new Item.Properties())
            ));
        }
        NARUTO_NPC_SPAWN_EGGS = Collections.unmodifiableMap(spawnEggs);

        EnumMap<JutsuType, RegistryObject<Item>> items = new EnumMap<>(JutsuType.class);

        for (JutsuType jutsuType : JutsuType.values()) {
            // Keep legacy eye item ids registered so existing worlds load cleanly,
            // but do not create item forms for newly added eye stages.
            if ((jutsuType.isClanJutsu() || LegacySkillJutsuManager.isCastableSkillJutsu(jutsuType))
                    && jutsuType != JutsuType.HYUGA_BYAKUGAN_2
                    && jutsuType != JutsuType.HYUGA_BYAKUGAN_3
                    && jutsuType != JutsuType.UCHIHA_SUSANOO
                    && !jutsuType.key().startsWith("sewish_")) {
                items.put(jutsuType, ITEMS.register(
                        jutsuType.key() + "_jutsu",
                        () -> new FireJutsuItem(new Item.Properties().stacksTo(1), jutsuType)
                ));
            }
        }

        CLAN_JUTSU_ITEMS = Collections.unmodifiableMap(items);
    }

    public static Item scrollFor(NatureRelease release) {
        return switch (release) {
            case FIRE -> FIRE_RELEASE_SCROLL.get();
            case WATER -> WATER_RELEASE_SCROLL.get();
            case EARTH -> EARTH_RELEASE_SCROLL.get();
            case WIND -> WIND_RELEASE_SCROLL.get();
            case LIGHTNING -> LIGHTNING_RELEASE_SCROLL.get();
        };
    }

    private static RegistryObject<Item> bijuuToken(String key, BijuuType type) {
        return ITEMS.register(key + "_defeat_token",
                () -> new BijuuDefeatTokenItem(type, new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));
    }

    private static Map<BijuuType, RegistryObject<Item>> registerBijuuTransformationItems() {
        EnumMap<BijuuType, RegistryObject<Item>> items = new EnumMap<>(BijuuType.class);
        for (BijuuType type : BijuuType.values()) {
            items.put(type, ITEMS.register(type.key() + "_transformation_seal",
                    () -> new BijuuTransformationItem(type, new Item.Properties().stacksTo(1)
                            .fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC))));
        }
        return Collections.unmodifiableMap(items);
    }

    private static Map<BijuuType, RegistryObject<Item>> registerBijuuTrainingScrolls() {
        EnumMap<BijuuType, RegistryObject<Item>> items = new EnumMap<>(BijuuType.class);
        for (BijuuType type : BijuuType.values()) {
            items.put(type, ITEMS.register(type.key() + "_training_scroll",
                    () -> new BijuuTrainingScrollItem(type, new Item.Properties().stacksTo(1)
                            .rarity(net.minecraft.world.item.Rarity.EPIC))));
        }
        return Collections.unmodifiableMap(items);
    }

    public static Item bijuuTransformation(BijuuType type) {
        return BIJUU_TRANSFORMATION_ITEMS.get(type).get();
    }

    public static Item bijuuTraining(BijuuType type) {
        return BIJUU_TRAINING_SCROLLS.get(type).get();
    }

    public static Item bijuuToken(BijuuType type) {
        return switch (type) {
            case SHUKAKU -> SHUKAKU_TOKEN.get(); case MATATABI -> MATATABI_TOKEN.get();
            case ISOBU -> ISOBU_TOKEN.get(); case SON_GOKU -> SON_GOKU_TOKEN.get();
            case KOKUO -> KOKUO_TOKEN.get(); case SAIKEN -> SAIKEN_TOKEN.get();
            case CHOMEI -> CHOMEI_TOKEN.get(); case GYUKI -> GYUKI_TOKEN.get(); case KURAMA -> KURAMA_TOKEN.get();
            case JUUBI -> JUUBI_TOKEN.get();
        };
    }

    public static Item scrollFor(KekkeiGenkai kekkeiGenkai) {
        return switch (kekkeiGenkai) {
            case SHARINGAN -> UCHIHA_CLAN_SCROLL.get();
            case MANGEKYOU_SHARINGAN -> MANGEKYOU_SHARINGAN_SCROLL.get();
            case RINNEGAN -> RINNEGAN_SCROLL.get();
            case MOKUTON -> MOKUTON_SCROLL.get();
            case HYOTON -> HYOTON_SCROLL.get();
            default -> RELEASE_SCROLLS.get(kekkeiGenkai).get();
        };
    }

    public static Item scrollFor(ShinobiClan clan) {
        return switch (clan) {
            case KURAMA -> KURAMA_CLAN_SCROLL.get();
            case HYUGA -> HYUGA_CLAN_SCROLL.get();
            case UCHIHA -> UCHIHA_CLAN_SCROLL.get();
            case UZUMAKI -> UZUMAKI_CLAN_SCROLL.get();
            case OUTSUSUKI -> OTSUTSUKI_CLAN_SCROLL.get();
            case SENJU -> MOKUTON_SCROLL.get();
            case LEE -> LEE_TAIJUTSU_MANUAL.get();
            case NAMIKAZE -> NAMIKAZE_CLAN_SCROLL.get();
            case PALESTINE -> PALESTINE_CLAN_SCROLL.get();
            case CHINA -> CHINA_CLAN_SCROLL.get();
            case TURK -> TURK_CLAN_SCROLL.get();
            case ENGLISH -> ENGLISH_CLAN_SCROLL.get();
            case GERMANY -> GERMANY_CLAN_SCROLL.get();
            case RUSSIA -> RUSSIA_CLAN_SCROLL.get();
            case SPAIN -> SPAIN_CLAN_SCROLL.get();
            case EGYPT -> EGYPT_CLAN_SCROLL.get();
            case IRAN -> IRAN_CLAN_SCROLL.get();
            case MEXICO -> MEXICO_CLAN_SCROLL.get();
            case GREECE -> GREECE_CLAN_SCROLL.get();
            case KOREA -> KOREA_CLAN_SCROLL.get();
            case IRAQ -> IRAQ_CLAN_SCROLL.get();
            case FINLAND -> FINLAND_CLAN_SCROLL.get();
            case GHANA -> GHANA_CLAN_SCROLL.get();
            case NARA -> NARA_CLAN_SCROLL.get();
            case ABURAME -> ABURAME_CLAN_SCROLL.get();
            case YAMANAKA -> YAMANAKA_CLAN_SCROLL.get();
            case DEIDARA -> DEIDARA_CLAN_SCROLL.get();
            case SEWISH_PARODY -> Items.AIR;
        };
    }

    public static Item itemFor(JutsuType jutsuType) {
        if (RELEASE_JUTSUS.containsKey(jutsuType)) return RELEASE_JUTSUS.get(jutsuType).get();
        return switch (jutsuType) {
            case FIRE_BURNING_FIELD -> FIRE_BURNING_FIELD_JUTSU.get();
            case FIRE_SEEKING_EMBERS -> FIRE_SEEKING_EMBERS_JUTSU.get();
            case FIRE_DRAGON_FLAME_BULLET -> FIRE_DRAGON_FLAME_BULLET_JUTSU.get();
            case FIRE_BLAZING_NOVA -> FIRE_BLAZING_NOVA_JUTSU.get();
            case WATER_WALL_LEVEL_1 -> WATER_WALL_LEVEL_1_JUTSU.get();
            case WATER_WALL_LEVEL_2 -> WATER_WALL_LEVEL_2_JUTSU.get();
            case WATER_WALL_LEVEL_3 -> WATER_WALL_LEVEL_3_JUTSU.get();
            case WATER_BLADE -> WATER_BLADE_JUTSU.get();
            case HEALING_MIST -> HEALING_MIST_JUTSU.get();
            case WATER_PRISON -> WATER_PRISON_JUTSU.get();
            case EARTH_WALL_LEVEL_1 -> EARTH_WALL_LEVEL_1_JUTSU.get();
            case EARTH_WALL_LEVEL_2 -> EARTH_WALL_LEVEL_2_JUTSU.get();
            case EARTH_WALL_LEVEL_3 -> EARTH_WALL_LEVEL_3_JUTSU.get();
            case EARTH_ARMOR -> EARTH_ARMOR_JUTSU.get();
            case STONE_PILLAR -> STONE_PILLAR_JUTSU.get();
            case BOULDER_SHOT -> BOULDER_SHOT_JUTSU.get();
            case EARTH_SPIKE -> EARTH_SPIKE_JUTSU.get();
            case WIND_JUMP -> WIND_JUMP_JUTSU.get();
            case WIND_FEATHERFALL -> WIND_FEATHERFALL_JUTSU.get();
            case WIND_SLASH -> WIND_SLASH_JUTSU.get();
            case TORNADO_FIELD -> TORNADO_FIELD_JUTSU.get();
            case SHOCK_TOUCH -> SHOCK_TOUCH_JUTSU.get();
            case LIGHTNING_STRIKE -> LIGHTNING_STRIKE_JUTSU.get();
            case THUNDER_AURA -> THUNDER_AURA_JUTSU.get();
            case RASENGAN -> RASENGAN_JUTSU.get();
            case CHIDORI -> CHIDORI_JUTSU.get();
            case TRANSFORMATION_TECHNIQUE -> TRANSFORMATION_TECHNIQUE_JUTSU.get();
            case KAGE_BUNSHIN_LEVEL_1 -> KAGE_BUNSHIN_LEVEL_1_JUTSU.get();
            case KAGE_BUNSHIN_LEVEL_2 -> KAGE_BUNSHIN_LEVEL_2_JUTSU.get();
            case KAGE_BUNSHIN_LEVEL_3 -> KAGE_BUNSHIN_LEVEL_3_JUTSU.get();
            case KAGE_BUNSHIN_LEVEL_4 -> KAGE_BUNSHIN_LEVEL_4_JUTSU.get();
            case HYOTON_ICE_SENBON -> HYOTON_ICE_SENBON_JUTSU.get();
            case HYOTON_ICE_SPEARS -> HYOTON_ICE_SPEARS_JUTSU.get();
            case HYOTON_ICE_PRISON -> HYOTON_ICE_PRISON_JUTSU.get();
            case HYOTON_BLACK_EAGLE_WINGS -> HYOTON_BLACK_EAGLE_WINGS_JUTSU.get();
            case HYOTON_DEMONIC_ICE_MIRRORS -> HYOTON_DEMONIC_ICE_MIRRORS_JUTSU.get();
            case HYOTON_ENDLESS_WINTER -> HYOTON_ENDLESS_WINTER_JUTSU.get();
            case WOOD_WORLD_OF_TREES_WALL -> WOOD_WORLD_OF_TREES_WALL_JUTSU.get();
            case WOOD_NATIVITY_WORLD_TREES -> WOOD_NATIVITY_WORLD_TREES_JUTSU.get();
            case WOOD_TREE_BIND -> WOOD_TREE_BIND_JUTSU.get();
            case WOOD_CLONE -> WOOD_CLONE_JUTSU.get();
            case WOOD_TALL_TREES -> WOOD_TALL_TREES_JUTSU.get();
            case WOOD_CUTTING_TECHNIQUE -> WOOD_CUTTING_TECHNIQUE_JUTSU.get();
            case WOOD_FOUR_PILLAR_PRISON -> WOOD_FOUR_PILLAR_PRISON_JUTSU.get();
            case WOOD_DRAGON -> WOOD_DRAGON_JUTSU.get();
            case WOOD_WALK -> WOOD_WALK_JUTSU.get();
            case WOOD_HUMAN -> WOOD_HUMAN_JUTSU.get();
            case WOOD_TRUE_SEVERAL_THOUSAND_HANDS -> WOOD_TRUE_SEVERAL_THOUSAND_HANDS_JUTSU.get();
            case RINNEGAN_CHIBAKU_TENSEI -> RINNEGAN_CHIBAKU_TENSEI_JUTSU.get();
            case RINNEGAN_CHIBAKU_TENSEI_2 -> RINNEGAN_CHIBAKU_TENSEI_2_JUTSU.get();
            case RINNEGAN_SHINRA_TENSEI -> RINNEGAN_SHINRA_TENSEI_JUTSU.get();
            case RINNEGAN_SHINRA_TENSEI_2 -> RINNEGAN_SHINRA_TENSEI_2_JUTSU.get();
            case RINNEGAN_BANSHO_TENIN -> RINNEGAN_BANSHO_TENIN_JUTSU.get();
            case RINNEGAN_BANSHO_TENIN_2 -> RINNEGAN_BANSHO_TENIN_2_JUTSU.get();
            case RINNEGAN_UNIVERSAL_CHIBAKU_TENSEI -> RINNEGAN_UNIVERSAL_CHIBAKU_TENSEI_JUTSU.get();
            case RINNEGAN_UNIVERSAL_SHINRA_TENSEI -> RINNEGAN_UNIVERSAL_SHINRA_TENSEI_JUTSU.get();
            case RINNEGAN_AMENOTEJIKARA -> RINNEGAN_AMENOTEJIKARA_JUTSU.get();
            case RINNEGAN_DIMENSION_GATE -> RINNEGAN_DIMENSION_GATE_JUTSU.get();
            case KAMUI_DIMENSION_TRAVEL -> KAMUI_DIMENSION.get();
            case CHAKRA_TEST -> CHAKRA_TEST_ITEM.get();
            default -> {
                RegistryObject<Item> item = CLAN_JUTSU_ITEMS.get(jutsuType);

                if (item == null) {
                    Item addonItem = ShinobiAddonRegistry.jutsuItem(jutsuType);
                    if (addonItem != null) yield addonItem;
                    throw new IllegalArgumentException("No item registered for jutsu " + jutsuType);
                }

                yield item.get();
            }
        };
    }
}
