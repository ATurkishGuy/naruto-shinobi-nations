package org.narutoshinobinations.mod;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class PlayerJutsuUnlockData {
    public static final List<JutsuType> FIRE_RELEASE_JUTSUS = List.of(
            JutsuType.FIRE_BURNING_FIELD,
            JutsuType.FIRE_SEEKING_EMBERS,
            JutsuType.FIRE_DRAGON_FLAME_BULLET,
            JutsuType.FIRE_BLAZING_NOVA
    );
    public static final List<JutsuType> WATER_RELEASE_JUTSUS = List.of(
            JutsuType.WATER_BLADE,
            JutsuType.WATER_WALL_LEVEL_1,
            JutsuType.HEALING_MIST,
            JutsuType.WATER_WALL_LEVEL_2,
            JutsuType.WATER_PRISON,
            JutsuType.WATER_WALL_LEVEL_3
    );
    public static final List<JutsuType> EARTH_RELEASE_JUTSUS = List.of(
            JutsuType.EARTH_ARMOR,
            JutsuType.EARTH_WALL_LEVEL_1,
            JutsuType.STONE_PILLAR,
            JutsuType.BOULDER_SHOT,
            JutsuType.EARTH_WALL_LEVEL_2,
            JutsuType.EARTH_SPIKE,
            JutsuType.EARTH_WALL_LEVEL_3
    );
    public static final List<JutsuType> WIND_RELEASE_JUTSUS = List.of(
            JutsuType.WIND_JUMP,
            JutsuType.WIND_SLASH,
            JutsuType.WIND_FEATHERFALL,
            JutsuType.TORNADO_FIELD,
            JutsuType.RASENGAN
    );
    public static final List<JutsuType> LIGHTNING_RELEASE_JUTSUS = List.of(
            JutsuType.SHOCK_TOUCH,
            JutsuType.LIGHTNING_STRIKE,
            JutsuType.THUNDER_AURA,
            JutsuType.CHIDORI
    );
    public static final List<JutsuType> KAGE_BUNSHIN_JUTSUS = List.of(
            JutsuType.KAGE_BUNSHIN_LEVEL_1,
            JutsuType.KAGE_BUNSHIN_LEVEL_2,
            JutsuType.KAGE_BUNSHIN_LEVEL_3,
            JutsuType.KAGE_BUNSHIN_LEVEL_4
    );
    public static final List<JutsuType> HYOTON_JUTSUS = List.of(
            JutsuType.HYOTON_ICE_SENBON,
            JutsuType.HYOTON_ICE_SPEARS,
            JutsuType.HYOTON_ICE_PRISON,
            JutsuType.HYOTON_BLACK_EAGLE_WINGS,
            JutsuType.HYOTON_DEMONIC_ICE_MIRRORS,
            JutsuType.HYOTON_ENDLESS_WINTER
    );

    public static final List<JutsuType> MOKUTON_JUTSUS = List.of(
            JutsuType.WOOD_WORLD_OF_TREES_WALL,
            JutsuType.WOOD_CLONE,
            JutsuType.WOOD_TALL_TREES,
            JutsuType.WOOD_TREE_BIND,
            JutsuType.WOOD_CUTTING_TECHNIQUE,
            JutsuType.WOOD_FOUR_PILLAR_PRISON,
            JutsuType.WOOD_WALK,
            JutsuType.WOOD_DRAGON,
            JutsuType.WOOD_NATIVITY_WORLD_TREES,
            JutsuType.WOOD_HUMAN,
            JutsuType.WOOD_TRUE_SEVERAL_THOUSAND_HANDS
    );
    public static final List<JutsuType> RINNEGAN_JUTSUS = List.of(
            JutsuType.RINNEGAN_CHIBAKU_TENSEI,
            JutsuType.RINNEGAN_SHINRA_TENSEI,
            JutsuType.RINNEGAN_BANSHO_TENIN,
            JutsuType.RINNEGAN_SHINRA_TENSEI_2,
            JutsuType.RINNEGAN_CHIBAKU_TENSEI_2,
            JutsuType.RINNEGAN_BANSHO_TENIN_2,
            JutsuType.RINNEGAN_UNIVERSAL_SHINRA_TENSEI,
            JutsuType.RINNEGAN_UNIVERSAL_CHIBAKU_TENSEI
    );
    public static final List<JutsuType> SASUKE_RINNEGAN_JUTSUS = List.of(
            JutsuType.RINNEGAN_AMENOTEJIKARA,
            JutsuType.RINNEGAN_DIMENSION_GATE,
            JutsuType.RINNEGAN_CHIBAKU_TENSEI,
            JutsuType.RINNEGAN_BANSHO_TENIN,
            JutsuType.RINNEGAN_CHIBAKU_TENSEI_2,
            JutsuType.RINNEGAN_BANSHO_TENIN_2,
            JutsuType.RINNEGAN_UNIVERSAL_CHIBAKU_TENSEI,
            JutsuType.RINNEGAN_UNIVERSAL_SHINRA_TENSEI
    );
    public static final List<JutsuType> MADARA_RINNEGAN_JUTSUS = List.of(
            JutsuType.RINNEGAN_CHIBAKU_TENSEI,
            JutsuType.RINNEGAN_SHINRA_TENSEI,
            JutsuType.RINNEGAN_BANSHO_TENIN,
            JutsuType.RINNEGAN_SHINRA_TENSEI_2,
            JutsuType.RINNEGAN_CHIBAKU_TENSEI_2,
            JutsuType.RINNEGAN_BANSHO_TENIN_2,
            JutsuType.RINNEGAN_UNIVERSAL_SHINRA_TENSEI,
            JutsuType.RINNEGAN_UNIVERSAL_CHIBAKU_TENSEI
    );
    /** Every eye's jutsu (which eye has which: MangekyouType). */
    public static final List<JutsuType> MANGEKYOU_JUTSUS = Arrays.stream(MangekyouType.values())
            .flatMap(type -> type.mangekyouJutsus().stream()).distinct().toList();
    public static final List<String> SUSANOO_STAGE_KEYS = List.of(
            "susanoo_stage_1",
            "susanoo_stage_2",
            "susanoo_stage_3",
            "susanoo_stage_4",
            "susanoo_stage_5",
            "susanoo_stage_6"
    );
    private static final int[] SUSANOO_STAGE_COSTS = {900, 1200, 1600, 2200, 3000, 4000};
    public static final List<JutsuType> KURAMA_CLAN_JUTSUS = List.of(
            JutsuType.KURAMA_RED_MIST,
            JutsuType.KURAMA_PHANTOM_PAIN,
            JutsuType.KURAMA_DREAM_BIND,
            JutsuType.KURAMA_FALSE_REALITY,
            JutsuType.KURAMA_MIND_PUPPET,
            JutsuType.KURAMA_PHANTOM_INVASION,
            JutsuType.KURAMA_NIGHTMARE_STAGE
    );
    public static final List<JutsuType> HYUGA_CLAN_JUTSUS = List.of(
            JutsuType.HYUGA_BYAKUGAN,
            JutsuType.HYUGA_TENKETSU_STRIKE,
            JutsuType.HYUGA_AIR_PALM,
            JutsuType.HYUGA_KAITEN,
            JutsuType.HYUGA_32_PALMS,
            JutsuType.HYUGA_BYAKUGAN_2,
            JutsuType.HYUGA_BYAKUGAN_3,
            JutsuType.HYUGA_64_PALMS_DOMAIN
    );
    public static final List<JutsuType> UCHIHA_CLAN_JUTSUS = List.of(
            JutsuType.UCHIHA_SHARINGAN,
            JutsuType.UCHIHA_SHARINGAN_2_TOMOE,
            JutsuType.UCHIHA_SHARINGAN_3_TOMOE,
            JutsuType.UCHIHA_SHURIKEN_PREDICTION,
            JutsuType.UCHIHA_EYE_CONTACT_GENJUTSU,
            JutsuType.UCHIHA_GREAT_FIREBALL,
            JutsuType.UCHIHA_COPY_JUTSU,
            JutsuType.UCHIHA_IZANAGI
    );
    public static final List<JutsuType> UZUMAKI_CLAN_JUTSUS = List.of(
            JutsuType.UZUMAKI_CHAKRA_CHAIN,
            JutsuType.UZUMAKI_SEAL_TRAP,
            JutsuType.UZUMAKI_LIFE_FORCE_HEAL,
            JutsuType.UZUMAKI_ADAMANTINE_BARRIER,
            JutsuType.UZUMAKI_CHAKRA_SUPPRESSION_SEAL,
            JutsuType.UZUMAKI_FOUR_SYMBOL_SPIRAL_SEAL,
            JutsuType.UZUMAKI_ADAMANTINE_CHAIN_PRISON
    );
    public static final List<JutsuType> PALESTINE_CLAN_JUTSUS = List.of(
            JutsuType.PALESTINE_OLIVE_LEAF_CUTTING_WIND,
            JutsuType.PALESTINE_STONE_TERRACE_FORMATION,
            JutsuType.PALESTINE_OLIVE_ROOT_BINDING,
            JutsuType.PALESTINE_DESERT_MIRAGE,
            JutsuType.PALESTINE_GUARDIAN_OLIVE_GROVE,
            JutsuType.PALESTINE_SEVEN_ARCHED_SANCTUARY,
            JutsuType.PALESTINE_OLIVE_COVENANT_HEALING_MESSENGERS,
            JutsuType.PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY,
            JutsuType.PALESTINE_SUPREME_HEALING_SANCTUARY
    );
    public static final List<JutsuType> CHINA_CLAN_JUTSUS = List.of(
            JutsuType.CHINA_QI_BURST_PALM,
            JutsuType.CHINA_JADE_MERIDIAN_NEEDLES,
            JutsuType.CHINA_EIGHT_DIRECTION_STEP,
            JutsuType.CHINA_CLOUD_SERPENT_COIL,
            JutsuType.CHINA_WHITE_TIGER_ROAR,
            JutsuType.CHINA_AZURE_DRAGON_DESCENT,
            JutsuType.CHINA_FOUR_SYMBOLS_FORMATION,
            JutsuType.CHINA_CELESTIAL_DRAGON_TRANSFORMATION
    );
    public static final List<JutsuType> TURK_CLAN_JUTSUS = List.of(
            JutsuType.TURK_STEPPE_WIND_FANG,
            JutsuType.TURK_NAZAR_SEAL,
            JutsuType.TURK_TULPAR_STEP,
            JutsuType.TURK_SPIRIT_WOLVES_HUNTING_PACK,
            JutsuType.TURK_ERGENEKON_IRONBREAKING_CHARGE,
            JutsuType.TURK_HEAVEN_THUNDER_STANDARD,
            JutsuType.TURK_ASENA_CELESTIAL_WOLF
    );
    public static final List<JutsuType> ENGLISH_CLAN_JUTSUS = List.of(
            JutsuType.ENGLISH_GREYWIND_MIST_NEEDLES,
            JutsuType.ENGLISH_WHITE_HART_STEP,
            JutsuType.ENGLISH_OAKGUARD_COUNTER,
            JutsuType.ENGLISH_AVALON_MIST_VEIL,
            JutsuType.ENGLISH_MISTWOOD_LONGBOW_PIERCING_GALE,
            JutsuType.ENGLISH_CROWNLESS_KNIGHT_FORMATION,
            JutsuType.ENGLISH_ANCIENT_ART_AVALON_MIST_CITADEL
    );
    public static final List<JutsuType> GERMANY_CLAN_JUTSUS = List.of(
            JutsuType.GERMANY_RESONANCE_ART_GROUNDNOTE,
            JutsuType.GERMANY_AMBER_RECALL,
            JutsuType.GERMANY_HARMONIC_LATTICE,
            JutsuType.GERMANY_PHASE_INVERSION,
            JutsuType.GERMANY_CLOCKHEART_SEQUENCE,
            JutsuType.GERMANY_BLACK_FOREST_BELL_ARRAY,
            JutsuType.GERMANY_GRAND_ART_HARMONIC_FOUNDRY
    );
    public static final List<JutsuType> RUSSIA_CLAN_JUTSUS = List.of(
            JutsuType.RUSSIA_MOROZ_NEEDLE,
            JutsuType.RUSSIA_SNOW_VEIL,
            JutsuType.RUSSIA_RIMEGLASS_SHARDFALL,
            JutsuType.RUSSIA_SIBERIAN_STORM,
            JutsuType.RUSSIA_SIBERIAN_BEAST,
            JutsuType.RUSSIA_ETERNAL_WINTER,
            JutsuType.RUSSIA_BIRCH_BARK_SECOND_SKIN,
            JutsuType.RUSSIA_TSAR_MOROZ
    );
    public static final List<JutsuType> NARA_CLAN_JUTSUS = List.of(
            JutsuType.NARA_KAGE_MANE,
            JutsuType.NARA_KAGE_NUI,
            JutsuType.NARA_SHADOW_THREADS_10,
            JutsuType.NARA_KAGE_KUBI_SHIBARI,
            JutsuType.NARA_SHADOW_THREADS_15,
            JutsuType.NARA_SHADOW_REALM,
            JutsuType.NARA_SHADOW_THREADS_20,
            JutsuType.NARA_SHADOW_THREADS_50
    );
    public static final List<JutsuType> DEIDARA_CLAN_JUTSUS = List.of(
            JutsuType.DEIDARA_KNEAD_CLAY,
            JutsuType.DEIDARA_C1,
            JutsuType.DEIDARA_KATSU,
            JutsuType.DEIDARA_LANDMINES,
            JutsuType.DEIDARA_CLAY_OWL,
            JutsuType.DEIDARA_CLAY_CLONE,
            JutsuType.DEIDARA_C2,
            JutsuType.DEIDARA_BOMB_RAIN,
            JutsuType.DEIDARA_C3,
            JutsuType.DEIDARA_C4,
            JutsuType.DEIDARA_C0
    );
    public static final List<JutsuType> YAMANAKA_CLAN_JUTSUS = List.of(
            JutsuType.YAMANAKA_SHINTENSHIN,
            JutsuType.YAMANAKA_TELEPATHY,
            JutsuType.YAMANAKA_SHINRANSHIN
    );
    public static final List<JutsuType> ABURAME_CLAN_JUTSUS = List.of(
            JutsuType.ABURAME_INSECT_DOME,
            JutsuType.ABURAME_INSECT_WAVE,
            JutsuType.ABURAME_INSECT_RAM,
            JutsuType.ABURAME_MEDICAL_INSECTS
    );
    public static final List<JutsuType> EGYPT_CLAN_JUTSUS = List.of(
            JutsuType.EGYPT_NILE_FLOOD,
            JutsuType.EGYPT_SAND_SARCOPHAGUS,
            JutsuType.EGYPT_SPHINX_RIDDLE,
            JutsuType.EGYPT_HEART_WEIGHING,
            JutsuType.EGYPT_SUN_BARQUE,
            JutsuType.EGYPT_GREAT_PYRAMID
    );
    public static final List<JutsuType> IRAN_CLAN_JUTSUS = List.of(
            JutsuType.IRAN_ARASH_ARROW,
            JutsuType.IRAN_SHOULDER_SNAKES,
            JutsuType.IRAN_JAMSHID_CUP,
            JutsuType.IRAN_SIMURGH_FEATHER,
            JutsuType.IRAN_DAMAVAND_CHAINS,
            JutsuType.IRAN_ROSTAM_SEVEN_LABOURS
    );
    public static final List<JutsuType> MEXICO_CLAN_JUTSUS = List.of(
            JutsuType.MEXICO_OBSIDIAN_BLADE,
            JutsuType.MEXICO_NOPAL,
            JutsuType.MEXICO_JAGUAR_SKIN,
            JutsuType.MEXICO_EAGLE_AND_SERPENT,
            JutsuType.MEXICO_SMOKING_MIRROR,
            JutsuType.MEXICO_QUETZALCOATL,
            JutsuType.MEXICO_FIFTH_SUN
    );
    public static final List<JutsuType> GREECE_CLAN_JUTSUS = List.of(
            JutsuType.GREECE_TWELVE_LABOURS,
            JutsuType.GREECE_ICARUS_WINGS,
            JutsuType.GREECE_MEDUSA_GAZE,
            JutsuType.GREECE_THREE_HUNDRED,
            JutsuType.GREECE_TROJAN_HORSE,
            JutsuType.GREECE_LABYRINTH,
            JutsuType.GREECE_ZEUS_BOLT
    );
    public static final List<JutsuType> KOREA_CLAN_JUTSUS = List.of(
            JutsuType.KOREA_GOBLIN_CLUB,
            JutsuType.KOREA_GOBLIN_HAT,
            JutsuType.KOREA_SSIREUM,
            JutsuType.KOREA_HAETAE,
            JutsuType.KOREA_GUMIHO,
            JutsuType.KOREA_TURTLE_SHIP
    );
    public static final List<JutsuType> IRAQ_CLAN_JUTSUS = List.of(
            JutsuType.IRAQ_ENKIDU,
            JutsuType.IRAQ_LAW_TABLET,
            JutsuType.IRAQ_LAMASSU_GATE,
            JutsuType.IRAQ_BULL_OF_HEAVEN,
            JutsuType.IRAQ_TIAMAT,
            JutsuType.IRAQ_ZIGGURAT
    );
    public static final List<JutsuType> FINLAND_CLAN_JUTSUS = List.of(
            JutsuType.FINLAND_KANTELE,
            JutsuType.FINLAND_SWAMP_SONG,
            JutsuType.FINLAND_SAUNA,
            JutsuType.FINLAND_SAMPO,
            JutsuType.FINLAND_FIRE_FOX,
            JutsuType.FINLAND_VAINAMOINEN
    );
    public static final List<JutsuType> GHANA_CLAN_JUTSUS = List.of(
            JutsuType.GHANA_ANANSI_WEB,
            JutsuType.GHANA_EIGHT_LIMBS,
            JutsuType.GHANA_TALKING_DRUM,
            JutsuType.GHANA_SASABONSAM,
            JutsuType.GHANA_GOLDEN_STOOL,
            JutsuType.GHANA_BOX_OF_STORIES
    );
    public static final List<JutsuType> SPAIN_CLAN_JUTSUS = List.of(
            JutsuType.SPAIN_AZULEJO_ART_FAULT_LINE,
            JutsuType.SPAIN_COMPAS_GUARD,
            JutsuType.SPAIN_LEVANTE_SIDEWIND,
            JutsuType.SPAIN_ROSE_WINDOW_REFRACTION,
            JutsuType.SPAIN_MIRADOR_PRISM,
            JutsuType.SPAIN_MASTER_ART_TWELVE_BEAT_COURT,
            JutsuType.SPAIN_DUENDE_SEQUENCE,
            JutsuType.SPAIN_AZULEJO_ART_FAULT_LINE_2
    );
    public static final List<JutsuType> SEWISH_PARODY_CLAN_JUTSUS = List.of(
            JutsuType.SEWISH_COUNCIL_SESSION,
            JutsuType.SEWISH_PROMISED_LAND
    );
    public static final List<JutsuType> MEDICAL_JUTSUS = List.of(
            JutsuType.MEDICAL_DELICATE_EXTRACTION,
            JutsuType.MEDICAL_NOURISHMENT,
            JutsuType.MEDICAL_MYSTICAL_PALM,
            JutsuType.MEDICAL_CHAKRA_SCALPEL,
            JutsuType.MEDICAL_BODY_PATHWAY_DERANGEMENT,
            JutsuType.MEDICAL_YIN_HEALING_WOUND_DESTRUCTION,
            JutsuType.MEDICAL_STRENGTH_OF_A_HUNDRED_SEAL,
            JutsuType.MEDICAL_CREATION_REBIRTH,
            JutsuType.MEDICAL_NINJA_ART_CREATION_REBIRTH
    );
    public static final List<JutsuType> LEE_TAIJUTSU_JUTSUS = List.of(
            JutsuType.LEE_ONE_THOUSAND_METRE_PUNCH,
            JutsuType.LEE_EIGHT_GATES,
            JutsuType.LEE_STRONG_FIST,
            JutsuType.LEE_EIGHT_GATES_3_4,
            JutsuType.LEE_DYNAMIC_ENTRY,
            JutsuType.LEE_EIGHT_GATES_5_6,
            JutsuType.LEE_LEAF_HURRICANE,
            JutsuType.LEE_EIGHT_GATES_7_8,
            JutsuType.LEE_FRONT_LOTUS,
            JutsuType.LEE_NIGHT_PHOENIX,
            JutsuType.LEE_REVERSE_LOTUS,
            JutsuType.LEE_EVENING_ELEPHANT,
            JutsuType.LEE_DAYTIME_TIGER,
            JutsuType.LEE_LEAF_DRAGON_GOD,
            JutsuType.LEE_NIGHT_GUY,
            JutsuType.LEE_NIGHT_GUY_CRIMSON_DRAGON_ASSAULT
    );
    private static final String ROOT_KEY = "NarutoShinobiNationsUnlockedJutsus";
    private static final String JUTSUS_KEY = "jutsus";
    private static final String DATA_VERSION_KEY = "data_version";
    private static final int CURRENT_DATA_VERSION = 3;
    private static final List<JutsuType> LEGACY_RUSSIA_JUTSUS = List.of(
            JutsuType.RUSSIA_DEEP_BELL_INTERVAL,
            JutsuType.RUSSIA_AURORA_RAIL,
            JutsuType.RUSSIA_WHITE_SILENCE,
            JutsuType.RUSSIA_FROZEN_RIVER_MEMORY,
            JutsuType.RUSSIA_FORBIDDEN_ART_NORTHERN_SKY_LOOM
    );
    public static final int MANGEKYOU_UNLOCK_COST = 1800;
    public static final int RINNEGAN_EYE_UNLOCK_COST = 3500;
    private static final Map<JutsuType, Integer> UNLOCK_COSTS = createUnlockCosts();
    private static final Map<ServerPlayer, UnlockCache> UNLOCK_CACHE = new WeakHashMap<>();

    private PlayerJutsuUnlockData() {
    }

    public static boolean hasUnlocked(ServerPlayer player, JutsuType jutsuType) {
        return AdminContentPolicy.jutsuAllowed(player,jutsuType.key()) && hasUnlockedKey(player, jutsuType.key());
    }

    public static boolean hasUnlockedKey(ServerPlayer player, String unlockKey) {
        ListTag list = getOrCreateData(player).getList(JUTSUS_KEY, Tag.TAG_STRING);
        UnlockCache cache = UNLOCK_CACHE.get(player);

        if (cache == null || cache.list != list || cache.size != list.size()) {
            Set<String> keys = new HashSet<>(Math.max(8, list.size() * 2));

            for (int i = 0; i < list.size(); i++) {
                keys.add(list.getString(i));
            }

            cache = new UnlockCache(list, list.size(), keys);
            UNLOCK_CACHE.put(player, cache);
        }

        return cache.keys.contains(unlockKey);
    }

    public static boolean unlock(ServerPlayer player, JutsuType jutsuType) {
        return unlockKey(player, jutsuType.key());
    }

    public static boolean unlockKey(ServerPlayer player, String unlockKey) {
        if (SUSANOO_STAGE_KEYS.contains(unlockKey)
                && (!AdminContentPolicy.get(player.serverLevel()).canAcquire("jutsu",JutsuType.UCHIHA_SUSANOO.key())
                || !AdminContentPolicy.jutsuAllowed(player,JutsuType.UCHIHA_SUSANOO.key()))) return false;
        if (!AdminContentPolicy.get(player.serverLevel()).canAcquire("jutsu",unlockKey)
                || !AdminContentPolicy.checkJutsu(player,unlockKey,true)) return false;
        if (hasUnlockedKey(player, unlockKey)) {
            return false;
        }

        CompoundTag data = getOrCreateData(player);
        ListTag list = data.getList(JUTSUS_KEY, Tag.TAG_STRING);
        list.add(StringTag.valueOf(unlockKey));
        data.put(JUTSUS_KEY, list);
        ModNetworking.syncSkills(player);
        return true;
    }

    public static int unlockCost(JutsuType jutsuType) {
        return UNLOCK_COSTS.getOrDefault(jutsuType, 50);
    }

    static void removeForPolicy(ServerPlayer player,String key) {
        CompoundTag data = getOrCreateData(player);
        ListTag list = data.getList(JUTSUS_KEY,Tag.TAG_STRING);
        boolean removed=false;
        boolean susanoo=JutsuType.UCHIHA_SUSANOO.key().equals(key);
        for (int i=list.size()-1;i>=0;i--) if (list.getString(i).equals(key)
                || susanoo && SUSANOO_STAGE_KEYS.contains(list.getString(i))) { list.remove(i); removed=true; }
        if (!removed) return;
        UNLOCK_CACHE.remove(player);
        CompoundTag paid=data.getCompound("admin_paid_costs");
        int refund=Math.max(0,paid.getInt(key));
        if (susanoo) for (String stage:SUSANOO_STAGE_KEYS) {
            refund+=Math.max(0,paid.getInt(stage)); paid.remove(stage);
        }
        paid.remove(key); data.put("admin_paid_costs",paid);
        if (refund>0) PlayerShinobiData.addJutsuPoints(player,refund);
        ModNetworking.syncSkills(player);
    }

    public static boolean unlockForCost(ServerPlayer player, JutsuType jutsuType) {
        if (!AdminContentPolicy.get(player.serverLevel()).canAcquire("jutsu",jutsuType.key())
                || !AdminContentPolicy.checkJutsu(player,jutsuType.key(),true)) return false;
        if (hasUnlocked(player, jutsuType)) {
            return false;
        }

        int cost = unlockCost(jutsuType);

        if (!PlayerShinobiData.spendJutsuPoints(player, cost)) {
            player.displayClientMessage(ModText.text(
                    "message.jutsu_points_required_have", cost, PlayerShinobiData.getJutsuPoints(player)
            ), true);
            return false;
        }

        if (!unlock(player, jutsuType)) {
            PlayerShinobiData.addJutsuPoints(player, cost);
            return false;
        }

        CompoundTag data=getOrCreateData(player);
        CompoundTag paid=data.getCompound("admin_paid_costs");
        paid.putInt(jutsuType.key(),cost);
        data.put("admin_paid_costs",paid);
        return true;
    }

    public static int getUnlockedSusanooStage(ServerPlayer player) {
        if (!AdminContentPolicy.jutsuAllowed(player,JutsuType.UCHIHA_SUSANOO.key())) return 0;
        int stage = 0;
        for (int i = 0; i < SUSANOO_STAGE_KEYS.size(); i++) {
            if (!hasUnlockedKey(player, SUSANOO_STAGE_KEYS.get(i))) {
                break;
            }
            stage = i + 1;
        }
        return stage;
    }

    public static int getUnlockedEightGatesStage(ServerPlayer player) {
        if (hasUnlocked(player, JutsuType.LEE_EIGHT_GATES_7_8)) return 8;
        if (hasUnlocked(player, JutsuType.LEE_EIGHT_GATES_5_6)) return 6;
        if (hasUnlocked(player, JutsuType.LEE_EIGHT_GATES_3_4)) return 4;
        return hasUnlocked(player, JutsuType.LEE_EIGHT_GATES) ? 2 : 0;
    }

    public static int susanooStageCost(int stage) {
        int index = Math.max(1, Math.min(SUSANOO_STAGE_COSTS.length, stage)) - 1;
        return SUSANOO_STAGE_COSTS[index];
    }

    public static boolean unlockNextSusanooStage(ServerPlayer player) {
        if (!AdminContentPolicy.get(player.serverLevel()).canAcquire("jutsu",JutsuType.UCHIHA_SUSANOO.key())
                || !AdminContentPolicy.checkJutsu(player,JutsuType.UCHIHA_SUSANOO.key(),true)) return false;
        int nextStage = getUnlockedSusanooStage(player) + 1;
        if (nextStage > SUSANOO_STAGE_KEYS.size()) {
            return false;
        }

        int cost = susanooStageCost(nextStage);
        if (!PlayerShinobiData.spendJutsuPoints(player, cost)) {
            player.displayClientMessage(ModText.text(
                    "message.jutsu_points_required_have", cost, PlayerShinobiData.getJutsuPoints(player)
            ), true);
            return false;
        }

        if (!unlockKey(player, SUSANOO_STAGE_KEYS.get(nextStage - 1))) {
            PlayerShinobiData.addJutsuPoints(player, cost);
            return false;
        }
        CompoundTag data=getOrCreateData(player);
        CompoundTag paid=data.getCompound("admin_paid_costs");
        paid.putInt(SUSANOO_STAGE_KEYS.get(nextStage-1),cost); data.put("admin_paid_costs",paid);
        return true;
    }

    public static List<JutsuType> getUnlocked(ServerPlayer player) {
        ListTag list = getOrCreateData(player).getList(JUTSUS_KEY, Tag.TAG_STRING);
        java.util.ArrayList<JutsuType> jutsus = new java.util.ArrayList<>();

        for (int i = 0; i < list.size(); i++) {
            JutsuType jutsuType = JutsuType.fromKey(list.getString(i));

            if (jutsuType != null) {
                jutsus.add(jutsuType);
            }
        }

        return jutsus;
    }

    /** Takes keys out of the save as they are written (also ones no jutsu has any more); returns those that were there. */
    static java.util.List<String> removeRawKeys(ServerPlayer player, java.util.Set<String> keys) {
        ListTag list = getOrCreateData(player).getList(JUTSUS_KEY, Tag.TAG_STRING);
        java.util.List<String> removed = new java.util.ArrayList<>();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (keys.contains(list.getString(i))) removed.add(list.remove(i).getAsString());
        }
        return removed;
    }

    public static JutsuType nextLocked(ServerPlayer player, List<JutsuType> jutsus) {
        for (JutsuType jutsuType : jutsus) {
            if (!hasUnlocked(player, jutsuType)) {
                return jutsuType;
            }
        }

        return null;
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        newPlayer.getPersistentData().put(ROOT_KEY, getOrCreateData(oldPlayer).copy());
    }

    private static CompoundTag getOrCreateData(ServerPlayer player) {
        CompoundTag persistentData = player.getPersistentData();

        if (!persistentData.contains(ROOT_KEY)) {
            CompoundTag data = new CompoundTag();
            data.put(JUTSUS_KEY, new ListTag());
            data.putInt(DATA_VERSION_KEY, CURRENT_DATA_VERSION);
            persistentData.put(ROOT_KEY, data);
        }

        CompoundTag data = persistentData.getCompound(ROOT_KEY);

        if (data.getInt(DATA_VERSION_KEY) < CURRENT_DATA_VERSION) {
            if (!data.contains(JUTSUS_KEY, Tag.TAG_LIST)) {
                data.put(JUTSUS_KEY, new ListTag());
            }

            ListTag list = data.getList(JUTSUS_KEY, Tag.TAG_STRING);
            String legacySusanooKey = JutsuType.UCHIHA_SUSANOO.key();
            if (contains(list, legacySusanooKey) && !contains(list, SUSANOO_STAGE_KEYS.get(0))) {
                list.add(StringTag.valueOf(SUSANOO_STAGE_KEYS.get(0)));
                data.put(JUTSUS_KEY, list);
            }

            int legacyRussiaStages = 0;
            for (JutsuType legacy : LEGACY_RUSSIA_JUTSUS) {
                if (contains(list, legacy.key())) legacyRussiaStages++;
            }
            if (legacyRussiaStages > 0) {
                for (int i = 0; i < Math.min(legacyRussiaStages, RUSSIA_CLAN_JUTSUS.size()); i++) {
                    String replacement = RUSSIA_CLAN_JUTSUS.get(i).key();
                    if (!contains(list, replacement)) list.add(StringTag.valueOf(replacement));
                }
                for (int i = list.size() - 1; i >= 0; i--) {
                    String key = list.getString(i);
                    if (LEGACY_RUSSIA_JUTSUS.stream().anyMatch(legacy -> legacy.key().equals(key))) list.remove(i);
                }
                data.put(JUTSUS_KEY, list);
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    ItemStack stack = player.getInventory().getItem(slot);
                    if (LEGACY_RUSSIA_JUTSUS.stream().anyMatch(legacy -> stack.is(ModItems.itemFor(legacy)))) {
                        player.getInventory().setItem(slot, ItemStack.EMPTY);
                    }
                }
                for (int i = 0; i < Math.min(legacyRussiaStages, RUSSIA_CLAN_JUTSUS.size()); i++) {
                    ItemStack replacementItem = new ItemStack(ModItems.itemFor(RUSSIA_CLAN_JUTSUS.get(i)));
                    if (!player.getInventory().contains(replacementItem)
                            && !player.getMainHandItem().is(replacementItem.getItem())
                            && !player.getOffhandItem().is(replacementItem.getItem())
                            && !player.getInventory().add(replacementItem)) {
                        player.drop(replacementItem, false);
                    }
                }
            }

            data.putInt(DATA_VERSION_KEY, CURRENT_DATA_VERSION);
            UNLOCK_CACHE.remove(player);
        }

        return data;
    }

    private static boolean contains(ListTag list, String key) {
        for (int i = 0; i < list.size(); i++) {
            if (key.equals(list.getString(i))) {
                return true;
            }
        }
        return false;
    }

    private record UnlockCache(ListTag list, int size, Set<String> keys) {
    }

    private static Map<JutsuType, Integer> createUnlockCosts() {
        EnumMap<JutsuType, Integer> costs = new EnumMap<>(JutsuType.class);
        putCosts(costs, FIRE_RELEASE_JUTSUS, 25, 60, 120, 220);
        putCosts(costs, WATER_RELEASE_JUTSUS, 25, 55, 90, 140, 220, 320);
        putCosts(costs, EARTH_RELEASE_JUTSUS, 25, 55, 90, 140, 220, 320, 450);
        putCosts(costs, WIND_RELEASE_JUTSUS, 25, 75, 130, 220, 400);
        putCosts(costs, LIGHTNING_RELEASE_JUTSUS, 25, 90, 200, 450);
        putCosts(costs, KAGE_BUNSHIN_JUTSUS, 40, 140, 450, 1200);
        putCosts(costs, HYOTON_JUTSUS, 50, 100, 225, 325, 800, 1100);
        putCosts(costs, kekkeiJutsus(KekkeiGenkai.YOTON), 50, 150, 400, 900);
        putCosts(costs, kekkeiJutsus(KekkeiGenkai.FUTTON), 75, 300, 650);
        putCosts(costs, kekkeiJutsus(KekkeiGenkai.RANTON), 75, 400, 750);
        putCosts(costs, kekkeiJutsus(KekkeiGenkai.BAKUTON), 60, 300, 700);
        putCosts(costs, kekkeiJutsus(KekkeiGenkai.SHAKUTON), 120, 400, 900);
        putCosts(costs, kekkeiJutsus(KekkeiGenkai.JITON), 75, 250, 450, 950);
        putCosts(costs, kekkeiJutsus(KekkeiGenkai.SHOTON), 60, 300, 550, 850);
        putCosts(costs, kekkeiJutsus(KekkeiGenkai.JINTON), 800, 1400, 2500);
        putCosts(costs, kekkeiJutsus(KekkeiGenkai.SWIFT), 120, 350, 750);
        putCosts(costs, kekkeiJutsus(KekkeiGenkai.KOTON), 120, 400, 900);
        putCosts(costs, MOKUTON_JUTSUS, 50, 100, 150, 225, 325, 450, 600, 800, 1100, 3000, 5000);
        putCosts(costs, RINNEGAN_JUTSUS, 400, 600, 900, 1400, 2000, 2800, 5000, 7500);
        costs.put(JutsuType.RINNEGAN_AMENOTEJIKARA, 2200);
        costs.put(JutsuType.RINNEGAN_DIMENSION_GATE, 3000);
        costs.put(JutsuType.UCHIHA_AMATERASU_GROUND, 800);
        costs.put(JutsuType.UCHIHA_AMATERASU_TARGET, 1300);
        costs.put(JutsuType.UCHIHA_KAMUI_TOUCH, 800);
        costs.put(JutsuType.UCHIHA_KAMUI_INTANGIBILITY, 1300);
        costs.put(JutsuType.UCHIHA_KAMUI_LONG_RANGE, 2000);
        costs.put(JutsuType.UCHIHA_TSUKUYOMI, 1800);
        costs.put(JutsuType.UCHIHA_KOTOAMATSUKAMI, 2400);
        costs.put(JutsuType.UCHIHA_HINOKAGUTSUCHI, 2000);
        costs.put(JutsuType.UCHIHA_KAGUTSUCHI, 1600);
        costs.put(JutsuType.UCHIHA_YASAKA_MAGATAMA, 2000);
        costs.put(JutsuType.UCHIHA_MARKED_WEAPONS, 1500);
        costs.put(JutsuType.UCHIHA_GRAVITY_ORBS, 1800);
        costs.put(JutsuType.UCHIHA_BROTHERS_BOND, 1500);
        costs.put(JutsuType.UCHIHA_SUPPRESSION, 1800);
        costs.put(JutsuType.UCHIHA_IZANAMI, 2200);
        costs.put(JutsuType.UCHIHA_FORESIGHT, 1800);
        costs.put(JutsuType.UCHIHA_EYE_LIGHTNING, 2400);
        costs.put(JutsuType.UCHIHA_BLOOD_WRATH, 1800);
        costs.put(JutsuType.UCHIHA_QUELL, 2200);
        putCosts(costs, KURAMA_CLAN_JUTSUS, 30, 65, 110, 170, 250, 360, 520);
        putCosts(costs, HYUGA_CLAN_JUTSUS, 30, 70, 120, 180, 260, 400, 600, 850);
        putCosts(costs, UCHIHA_CLAN_JUTSUS, 30, 75, 140, 150, 225, 300, 400, 1800);
        putCosts(costs, UZUMAKI_CLAN_JUTSUS, 30, 70, 120, 180, 270, 400, 600);
        OtsutsukiLineage.putCosts(costs);
        putCosts(costs, PALESTINE_CLAN_JUTSUS, 5, 10, 20, 40, 80, 160, 320, 640, 1280);
        putCosts(costs, CHINA_CLAN_JUTSUS, 5, 10, 20, 40, 80, 160, 320, 640);
        putCosts(costs, TURK_CLAN_JUTSUS, 5, 10, 20, 40, 80, 160, 320);
        putCosts(costs, ENGLISH_CLAN_JUTSUS, 5, 20, 30, 40, 80, 160, 320);
        putCosts(costs, GERMANY_CLAN_JUTSUS, 5, 10, 20, 40, 80, 160, 320);
        putCosts(costs, RUSSIA_CLAN_JUTSUS, 5, 20, 40, 60, 160, 320, 480, 640);
        putCosts(costs, SPAIN_CLAN_JUTSUS, 5, 10, 20, 40, 160, 320, 640, 1000);
        putCosts(costs, EGYPT_CLAN_JUTSUS, 5, 20, 60, 160, 320, 640);
        putCosts(costs, IRAN_CLAN_JUTSUS, 5, 20, 60, 160, 320, 640);
        putCosts(costs, MEXICO_CLAN_JUTSUS, 5, 20, 40, 80, 160, 320, 640);
        putCosts(costs, GREECE_CLAN_JUTSUS, 5, 20, 40, 80, 160, 320, 640);
        putCosts(costs, KOREA_CLAN_JUTSUS, 5, 20, 60, 160, 320, 640);
        putCosts(costs, IRAQ_CLAN_JUTSUS, 5, 20, 60, 160, 320, 640);
        putCosts(costs, FINLAND_CLAN_JUTSUS, 5, 20, 60, 160, 320, 640);
        putCosts(costs, GHANA_CLAN_JUTSUS, 5, 20, 60, 160, 320, 640);
        putCosts(costs, NARA_CLAN_JUTSUS, 5, 40, 80, 160, 300, 600, 900, 1500);
        putCosts(costs, ABURAME_CLAN_JUTSUS, 5, 40, 120, 160);
        putCosts(costs, YAMANAKA_CLAN_JUTSUS, 5, 40, 600);
        putCosts(costs, DEIDARA_CLAN_JUTSUS, 5, 20, 20, 40, 60, 120, 160, 200, 300, 450, 600);
        putCosts(costs, SEWISH_PARODY_CLAN_JUTSUS, 300, 600);
        putCosts(costs, MEDICAL_JUTSUS, 5, 7, 10, 15, 20, 30, 40, 40, 50);
        putCosts(costs, LEE_TAIJUTSU_JUTSUS,
                10, 25, 50, 75, 100, 125, 150, 200, 225, 250, 275, 300, 400, 500, 750, 1000);
        return Map.copyOf(costs);
    }

    /** All its jutsu, in the order they are learned. */
    static List<JutsuType> kekkeiJutsus(KekkeiGenkai kekkei) {
        return Arrays.stream(JutsuType.values()).filter(j -> j.requiredKekkeiGenkai() == kekkei).toList();
    }

    private static void putCosts(Map<JutsuType, Integer> costs, List<JutsuType> jutsus, int... values) {
        if (jutsus.size() != values.length) {
            throw new IllegalStateException("Unlock cost count does not match jutsu progression.");
        }

        for (int i = 0; i < jutsus.size(); i++) {
            costs.put(jutsus.get(i), values[i]);
        }
    }
}
