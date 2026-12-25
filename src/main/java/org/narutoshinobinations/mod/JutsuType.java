package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;

public enum JutsuType {
    CHAKRA_TEST("chakra_test", "Chakra Test", "A temporary chakra movement test.", 20),
    TRANSFORMATION_TECHNIQUE(
            "transformation_technique",
            "Transformation Technique",
            "Copies the appearance of the living entity or block under the crosshair. Sneak-use clears it.",
            20, null, SkillType.NINJUTSU, 50, false
    ),
    FIRE_BURNING_FIELD(
            "fire_burning_field",
            "Fire Release: Burning Field",
            "Creates a two-minute ring of empowered fire around you while granting fire resistance.",
            35,
            NatureRelease.FIRE,
            SkillType.NINJUTSU,
            20,
            true
    ),
    FIRE_SEEKING_EMBERS(
            "fire_seeking_embers",
            "Fire Release: Heatseeker Embers",
            "Launches small homing fireballs at the mob or player you are looking at.",
            45,
            NatureRelease.FIRE,
            SkillType.NINJUTSU,
            40,
            true
    ),
    FIRE_DRAGON_FLAME_BULLET(
            "fire_dragon_flame_bullet",
            "Fire Release: Dragon Flame Bullet",
            "Launches a straight fire-dragon projectile that explodes, burns the impact area, and deals heavy collision damage.",
            200,
            NatureRelease.FIRE,
            SkillType.NINJUTSU,
            80,
            true
    ),
    FIRE_BLAZING_NOVA(
            "fire_blazing_nova",
            "Fire Release: Blazing Nova",
            "Detonates a radial fire burst from your body, burning nearby ground and enemies in every direction.",
            160,
            NatureRelease.FIRE,
            SkillType.NINJUTSU,
            120,
            true
    ),
    WATER_WALL_LEVEL_1(
            "water_wall_level_1",
            "Water Release: Water Wall I",
            "Creates a large still vanilla-water wall in the direction you are looking.",
            65,
            NatureRelease.WATER,
            SkillType.NINJUTSU,
            50,
            true
    ),
    WATER_WALL_LEVEL_2(
            "water_wall_level_2",
            "Water Release: Water Wall II",
            "Creates a massive still vanilla-water wall in the direction you are looking.",
            100,
            NatureRelease.WATER,
            SkillType.NINJUTSU,
            90,
            true
    ),
    WATER_WALL_LEVEL_3(
            "water_wall_level_3",
            "Water Release: Water Wall III",
            "Creates an enormous still vanilla-water wall in the direction you are looking.",
            140,
            NatureRelease.WATER,
            SkillType.NINJUTSU,
            130,
            true
    ),
    WATER_BLADE(
            "water_blade",
            "Water Release: Water Blade",
            "Launches a fast cutting blade of water that slows the target on hit.",
            75,
            NatureRelease.WATER,
            SkillType.NINJUTSU,
            60,
            true
    ),
    HEALING_MIST(
            "healing_mist",
            "Water Release: Healing Mist",
            "Creates a restorative mist that heals you and nearby players.",
            95,
            NatureRelease.WATER,
            SkillType.MEDICAL_JUTSU,
            40,
            true
    ),
    WATER_PRISON(
            "water_prison",
            "Water Release: Water Prison",
            "Locks the target in a temporary still-water prison.",
            130,
            NatureRelease.WATER,
            SkillType.NINJUTSU,
            120,
            true
    ),
    EARTH_WALL_LEVEL_1(
            "earth_wall_level_1",
            "Earth Release: Stone Wall I",
            "Raises a large stone wall in the direction you are looking.",
            65,
            NatureRelease.EARTH,
            SkillType.NINJUTSU,
            50,
            true
    ),
    EARTH_WALL_LEVEL_2(
            "earth_wall_level_2",
            "Earth Release: Deepslate Wall II",
            "Raises a massive deepslate wall in the direction you are looking.",
            100,
            NatureRelease.EARTH,
            SkillType.NINJUTSU,
            90,
            true
    ),
    EARTH_WALL_LEVEL_3(
            "earth_wall_level_3",
            "Earth Release: Reinforced Wall III",
            "Raises an enormous reinforced deepslate wall in the direction you are looking.",
            140,
            NatureRelease.EARTH,
            SkillType.NINJUTSU,
            130,
            true
    ),
    EARTH_ARMOR(
            "earth_armor",
            "Earth Release: Earth Armor",
            "Wraps your body in stone chakra, granting absorption and resistance.",
            80,
            NatureRelease.EARTH,
            SkillType.NINJUTSU,
            60,
            true
    ),
    STONE_PILLAR(
            "stone_pillar",
            "Earth Release: Stone Pillar",
            "Raises a temporary stone pillar at the target location.",
            100,
            NatureRelease.EARTH,
            SkillType.NINJUTSU,
            80,
            true
    ),
    BOULDER_SHOT(
            "boulder_shot",
            "Earth Release: Boulder Shot",
            "Launches a heavy boulder that damages and knocks back enemies.",
            120,
            NatureRelease.EARTH,
            SkillType.NINJUTSU,
            100,
            true
    ),
    EARTH_SPIKE(
            "earth_spike",
            "Earth Release: Earth Spike",
            "Ruptures the ground with temporary stone spikes around the target point.",
            150,
            NatureRelease.EARTH,
            SkillType.NINJUTSU,
            130,
            true
    ),
    WIND_JUMP(
            "wind_jump",
            "Wind Release: Wind Jump",
            "Bursts quickly in your movement direction, using your current WASD input.",
            55,
            NatureRelease.WIND,
            SkillType.NINJUTSU,
            40,
            true
    ),
    WIND_FEATHERFALL(
            "wind_featherfall",
            "Wind Release: Featherfall Current",
            "Toggle a wind current that grants Slow Falling while draining 5 chakra each second.",
            5,
            NatureRelease.WIND,
            SkillType.NINJUTSU,
            70,
            true
    ),
    WIND_SLASH(
            "wind_slash",
            "Wind Release: Wind Slash",
            "Fires a sharp wind blade that cuts and knocks targets away.",
            70,
            NatureRelease.WIND,
            SkillType.NINJUTSU,
            60,
            true
    ),
    TORNADO_FIELD(
            "tornado_field",
            "Wind Release: Tornado Field",
            "Creates a swirling tornado field that pulls, lifts, and damages enemies.",
            160,
            NatureRelease.WIND,
            SkillType.NINJUTSU,
            140,
            true
    ),
    SHOCK_TOUCH(
            "shock_touch",
            "Lightning Release: Shock Touch",
            "Shocks a nearby target, damaging and briefly slowing them.",
            70,
            NatureRelease.LIGHTNING,
            SkillType.NINJUTSU,
            50,
            true
    ),
    LIGHTNING_STRIKE(
            "lightning_strike",
            "Lightning Release: Lightning Strike",
            "Calls lightning down on the target you are looking at.",
            130,
            NatureRelease.LIGHTNING,
            SkillType.NINJUTSU,
            100,
            true
    ),
    THUNDER_AURA(
            "thunder_aura",
            "Lightning Release: Thunder Aura",
            "Surrounds you with an electric aura that shocks nearby enemies.",
            160,
            NatureRelease.LIGHTNING,
            SkillType.NINJUTSU,
            140,
            true
    ),
    RASENGAN(
            "rasengan",
            "Wind Release: Rasengan",
            "Forms a rotating chakra sphere and drives it into the first enemy in your path.",
            150,
            NatureRelease.WIND,
            SkillType.NINJUTSU,
            100,
            true
    ),
    CHIDORI(
            "chidori",
            "Lightning Release: Chidori",
            "Charges forward with concentrated lightning for a fast, armor-piercing strike.",
            180,
            NatureRelease.LIGHTNING,
            SkillType.NINJUTSU,
            140,
            true
    ),
    KAGE_BUNSHIN_LEVEL_1(
            "kage_bunshin_level_1",
            "Kage Bunshin no Jutsu I",
            "Replaces your shadow-clone group with 2 clones, costing 2% of maximum Chakra.",
            0,
            null,
            SkillType.NINJUTSU,
            50,
            true
    ),
    KAGE_BUNSHIN_LEVEL_2(
            "kage_bunshin_level_2",
            "Kage Bunshin no Jutsu II",
            "Replaces your shadow-clone group with 10 clones, costing 8% of maximum Chakra.",
            0,
            null,
            SkillType.NINJUTSU,
            150,
            true
    ),
    KAGE_BUNSHIN_LEVEL_3(
            "kage_bunshin_level_3",
            "Kage Bunshin no Jutsu III",
            "Replaces your shadow-clone group with 50 clones, costing 15% of maximum Chakra.",
            0,
            null,
            SkillType.NINJUTSU,
            400,
            true
    ),
    KAGE_BUNSHIN_LEVEL_4(
            "kage_bunshin_level_4",
            "Kage Bunshin no Jutsu IV",
            "Replaces your shadow-clone group with 200 clones, costing 70% of maximum Chakra.",
            0,
            null,
            SkillType.NINJUTSU,
            800,
            true
    ),
    WOOD_WORLD_OF_TREES_WALL(
            "wood_world_of_trees_wall",
            "Wood Release: World of Trees Wall",
            "Raises a dense wall of wood and leaves in front of you.",
            100,
            null,
            KekkeiGenkai.MOKUTON,
            SkillType.NINJUTSU,
            80,
            true
    ),
    WOOD_NATIVITY_WORLD_TREES(
            "wood_nativity_world_trees",
            "Wood Release: Nativity of a World of Trees",
            "Hold right-click to grow a vast forest of giant trees around you. Drains chakra every second.",
            290,
            null,
            KekkeiGenkai.MOKUTON,
            SkillType.NINJUTSU,
            140,
            true
    ),
    WOOD_TREE_BIND(
            "wood_tree_bind",
            "Wood Release: Tree Bind Flourishing Burial",
            "Grows binding trees around the target you are looking at.",
            90,
            null,
            KekkeiGenkai.MOKUTON,
            SkillType.NINJUTSU,
            90,
            true
    ),
    WOOD_CLONE(
            "wood_clone",
            "Wood Release: Wood Clone",
            "Creates a wooden helper clone that fights beside you.",
            70,
            null,
            KekkeiGenkai.MOKUTON,
            SkillType.NINJUTSU,
            60,
            true
    ),
    WOOD_TALL_TREES(
            "wood_tall_trees",
            "Wood Release: Tall Trees",
            "Rapidly grows tall wooden trees around your position.",
            85,
            null,
            KekkeiGenkai.MOKUTON,
            SkillType.NINJUTSU,
            100,
            true
    ),
    WOOD_CUTTING_TECHNIQUE(
            "wood_cutting_technique",
            "Wood Release: Cutting Technique",
            "Pierces a target with wood and grows binding branches on impact.",
            120,
            null,
            KekkeiGenkai.MOKUTON,
            SkillType.NINJUTSU,
            120,
            true
    ),
    WOOD_FOUR_PILLAR_PRISON(
            "wood_four_pillar_prison",
            "Wood Release: Four-Pillar Prison",
            "Imprisons the target in a wooden cage called up from the ground.",
            110,
            null,
            KekkeiGenkai.MOKUTON,
            SkillType.NINJUTSU,
            110,
            true
    ),
    WOOD_DRAGON(
            "wood_dragon",
            "Wood Release: Wood Dragon",
            "Sends a wood dragon surge forward to bind and crush a target.",
            180,
            null,
            KekkeiGenkai.MOKUTON,
            SkillType.NINJUTSU,
            180,
            true
    ),
    WOOD_WALK(
            "wood_walk",
            "Wood Release: Wood Walk",
            "Toggle a 3x3 oak-wood platform beneath your feet. Drains 40 chakra per second.",
            40,
            null,
            KekkeiGenkai.MOKUTON,
            SkillType.NINJUTSU,
            160,
            true
    ),
    WOOD_HUMAN("wood_human","Wood Release: Wood Human",
            "Pilot a giant wooden warrior. Alternate punches, dive with Shift+attack, and right-click to restrain Bijuu or stage 5–6 Susanoo.",
            4200,null,KekkeiGenkai.MOKUTON,SkillType.NINJUTSU,3000,true),
    WOOD_TRUE_SEVERAL_THOUSAND_HANDS(
            "wood_true_several_thousand_hands",
            "Sage Art: Wood Release - True Several Thousand Hands",
            "Become the colossal seated wooden sage, shatter obstacles, and command staggered Wood Dragon salvos. Use again to deactivate.",
            10000,
            null,
            KekkeiGenkai.MOKUTON,
            SkillType.NINJUTSU,
            5000,
            true
    ),
    KURAMA_RED_MIST(
            "kurama_red_mist",
            "Kurama: Red Mist Genjutsu",
            "Creates a red-black illusion mist that disrupts enemies and obscures players.",
            25
    ),
    KURAMA_PHANTOM_PAIN(
            "kurama_phantom_pain",
            "Kurama: Phantom Pain",
            "Marks one target with illusory pain that punishes attacking and sprinting.",
            30
    ),
    KURAMA_DREAM_BIND(
            "kurama_dream_bind",
            "Kurama: Dream Bind",
            "Binds a target in translucent illusion chains.",
            35
    ),
    KURAMA_FALSE_REALITY(
            "kurama_false_reality",
            "Kurama: False Reality Field",
            "Distorts perception in an area without changing real blocks.",
            45
    ),
    KURAMA_MIND_PUPPET(
            "kurama_mind_puppet",
            "Kurama: Mind Puppet",
            "Turns a hostile mob against its allies or surrounds players with false threats.",
            55
    ),
    KURAMA_NIGHTMARE_STAGE(
            "kurama_nightmare_stage",
            "Kurama: Nightmare Stage",
            "Creates a large nightmare domain that pressures and confuses enemies.",
            95
    ),
    KURAMA_PHANTOM_INVASION(
            "kurama_phantom_invasion",
            "Kurama: Phantom Invasion",
            "Locks onto a player and surrounds only their senses with hostile phantom creatures.",
            70
    ),
    HYUGA_BYAKUGAN(
            "hyuuga_byakugan",
            "Hyuuga: Byakugan",
            "Toggle night vision and chakra silhouettes for living entities.",
            10
    ),
    HYUGA_BYAKUGAN_2(
            "hyuuga_byakugan_2",
            "Hyuuga: Byakugan II",
            "Makes world blocks 50% transparent while retaining Byakugan entity sight.",
            20
    ),
    HYUGA_BYAKUGAN_3(
            "hyuuga_byakugan_3",
            "Hyuuga: Byakugan III",
            "Makes world blocks fully transparent while retaining Byakugan entity sight.",
            30
    ),
    HYUGA_TENKETSU_STRIKE(
            "hyuuga_tenketsu_strike",
            "Hyuuga: Tenketsu Strike",
            "A close palm strike that disrupts chakra regeneration.",
            20
    ),
    HYUGA_KAITEN(
            "hyuuga_kaiten",
            "Hyuuga: Kaiten Defense",
            "Spins a defensive chakra sphere that repels enemies and projectiles.",
            40
    ),
    HYUGA_AIR_PALM(
            "hyuuga_air_palm",
            "Hyuuga: Air Palm",
            "Fires a fast blue chakra shockwave that damages and pushes a target.",
            35
    ),
    HYUGA_32_PALMS(
            "hyuuga_32_palms",
            "Hyuuga: Thirty-Two Palms",
            "Mark a target, then land 22 barehanded strikes to drain 35% chakra and slow regeneration.",
            60
    ),
    HYUGA_64_PALMS_DOMAIN(
            "hyuuga_64_palms_domain",
            "Hyuuga: Sixty-Four Palms",
            "Mark a target, then land 64 barehanded strikes to empty chakra and stop passive regeneration.",
            90
    ),
    UCHIHA_SHARINGAN(
            "uchiha_sharingan",
            "Uchiha: One-Tomoe Sharingan",
            "Unlocks the first stage of Sharingan combat perception.",
            15
    ),
    UCHIHA_SHARINGAN_2_TOMOE(
            "uchiha_sharingan_2_tomoe",
            "Uchiha: Two-Tomoe Sharingan",
            "Unlocks the second stage of Sharingan combat perception.",
            15
    ),
    UCHIHA_SHARINGAN_3_TOMOE(
            "uchiha_sharingan_3_tomoe",
            "Uchiha: Three-Tomoe Sharingan",
            "Unlocks the complete three-tomoe Sharingan.",
            15
    ),
    UCHIHA_EYE_CONTACT_GENJUTSU(
            "uchiha_eye_contact_genjutsu",
            "Uchiha: Eye Contact Genjutsu",
            "Briefly disables a target that returns your gaze.",
            35
    ),
    UCHIHA_COPY_JUTSU(
            "uchiha_copy_jutsu",
            "Uchiha: Copy Jutsu",
            "Copies the last eligible nearby jutsu at reduced power for one use.",
            45
    ),
    UCHIHA_GREAT_FIREBALL(
            "uchiha_great_fireball",
            "Uchiha: Great Fireball",
            "Launches a massive piercing fireball that burns every target and ignites the ground along its path.",
            40
    ),
    UCHIHA_SHURIKEN_PREDICTION(
            "uchiha_shuriken_prediction",
            "Uchiha: Shuriken Prediction",
            "Throws three chakra shuriken that gain light tracking while Sharingan is active.",
            35
    ),
    UCHIHA_AMATERASU_GROUND(
            "uchiha_amaterasu_ground",
            "Mangekyou: Amaterasu",
            "After focusing for three seconds, ignites a permanent 3x3 field of black flame at your gaze. Sneak-cast to extinguish your Amaterasu.",
            350,
            null,
            KekkeiGenkai.MANGEKYOU_SHARINGAN,
            SkillType.DOJUTSU,
            500,
            true
    ),
    UCHIHA_AMATERASU_TARGET(
            "uchiha_amaterasu_target",
            "Mangekyou: Focused Amaterasu",
            "After focusing for three seconds, ignites the living target that remains beneath your gaze.",
            450,
            null,
            KekkeiGenkai.MANGEKYOU_SHARINGAN,
            SkillType.DOJUTSU,
            600,
            true
    ),
    KAMUI_DIMENSION_TRAVEL(
            "kamui_dimension_travel",
            "Kamui Dimension",
            "Travel between the current world and your last position in the Kamui Dimension.",
            0,
            null,
            KekkeiGenkai.MANGEKYOU_SHARINGAN,
            SkillType.DOJUTSU,
            500,
            false
    ),
    UCHIHA_KAMUI_TOUCH(
            "uchiha_kamui_touch",
            "Mangekyou: Kamui Touch",
            "Send the living target you are touching into the Kamui Dimension.",
            180,
            null,
            KekkeiGenkai.MANGEKYOU_SHARINGAN,
            SkillType.DOJUTSU,
            500,
            true
    ),
    UCHIHA_KAMUI_INTANGIBILITY(
            "uchiha_kamui_intangibility",
            "Mangekyou: Kamui Intangibility",
            "Become 35% translucent and phase through matter for up to five minutes. Costs 5 Chakra each second; your vulnerable body remains inside Kamui.",
            300,
            null,
            KekkeiGenkai.MANGEKYOU_SHARINGAN,
            SkillType.DOJUTSU,
            600,
            true
    ),
    UCHIHA_KAMUI_LONG_RANGE(
            "uchiha_kamui_long_range",
            "Mangekyou: Long-Range Kamui",
            "Warp a distant living target, kunai, item, or incoming jutsu into the Kamui Dimension.",
            450,
            null,
            KekkeiGenkai.MANGEKYOU_SHARINGAN,
            SkillType.DOJUTSU,
            700,
            true
    ),
    UCHIHA_IZANAGI(
            "uchiha_izanagi",
            "Uchiha: Izanagi",
            "Toggle a forbidden safeguard that consumes 100 Chakra each second and rewrites your next death.",
            0,
            null,
            KekkeiGenkai.SHARINGAN,
            SkillType.DOJUTSU,
            800,
            true
    ),
    UCHIHA_TSUKUYOMI(
            "uchiha_tsukuyomi",
            "Mangekyou: Tsukuyomi",
            "After focusing for three seconds, traps the target under your gaze inside a twenty-second red illusion.",
            600,
            null,
            KekkeiGenkai.MANGEKYOU_SHARINGAN,
            SkillType.GENJUTSU,
            800,
            true
    ),
    UCHIHA_SUSANOO(
            "uchiha_susanoo",
            "Mangekyou: Susanoo",
            "After focusing for three seconds, manifests a six-stage Susanoo avatar around you for a short defensive burst.",
            650,
            null,
            KekkeiGenkai.MANGEKYOU_SHARINGAN,
            SkillType.DOJUTSU,
            800,
            true
    ),
    UZUMAKI_CHAKRA_CHAIN(
            "uzumaki_chakra_chain",
            "Uzumaki: Chakra Chain",
            "Binds and pulls a target, or anchors it while crouching.",
            30
    ),
    UZUMAKI_SEAL_TRAP(
            "uzumaki_seal_trap",
            "Uzumaki: Seal Trap",
            "Places a temporary spiral trap that suppresses enemies.",
            35
    ),
    UZUMAKI_ADAMANTINE_BARRIER(
            "uzumaki_adamantine_barrier",
            "Uzumaki: Adamantine Barrier",
            "Raises a durable protective dome for nearby allies.",
            55
    ),
    UZUMAKI_LIFE_FORCE_HEAL(
            "uzumaki_life_force_heal",
            "Uzumaki: Life Force Transfer",
            "Channels healing life force into yourself or an ally.",
            45
    ),
    UZUMAKI_CHAKRA_SUPPRESSION_SEAL(
            "uzumaki_chakra_suppression_seal",
            "Uzumaki: Chakra Suppression Seal",
            "Launches a seal that weakens chakra regeneration and increases jutsu costs.",
            50
    ),
    UZUMAKI_FOUR_SYMBOL_SPIRAL_SEAL(
            "uzumaki_four_symbol_spiral_seal",
            "Uzumaki: Four Symbol Spiral Seal",
            "Creates a large control seal that pulls projectiles and suppresses jutsu.",
            100
    ),
    UZUMAKI_ADAMANTINE_CHAIN_PRISON(
            "uzumaki_adamantine_chain_prison",
            "Uzumaki: Adamantine Chain Prison",
            "Locks one target to the ground in visible chains for five minutes.",
            120
    ),
    MEDICAL_DELICATE_EXTRACTION(
            "medical_delicate_extraction", "Medical Jutsu: Delicate Illness Extraction",
            "Toggle continuous extraction that removes every harmful effect from the caster for 20 Chakra each second.", 20,
            null, SkillType.MEDICAL_JUTSU, 0, true
    ),
    MEDICAL_NOURISHMENT(
            "medical_nourishment", "Medical Jutsu: Nourishment",
            "Toggle perfect nourishment; remain completely fed while spending 3 chakra each second.", 0,
            null, SkillType.MEDICAL_JUTSU, 10, true
    ),
    MEDICAL_MYSTICAL_PALM(
            "medical_mystical_palm", "Medical Jutsu: Mystical Palm Technique",
            "Channel into another player within three blocks, restoring 5% of their maximum health each second.", 5,
            null, SkillType.MEDICAL_JUTSU, 20, true
    ),
    MEDICAL_CHAKRA_SCALPEL(
            "medical_chakra_scalpel", "Medical Jutsu: Chakra Scalpel",
            "Cuts chakra pathways, dealing damage and briefly crippling the target.", 15,
            null, SkillType.MEDICAL_JUTSU, 40, true
    ),
    MEDICAL_BODY_PATHWAY_DERANGEMENT(
            "medical_body_pathway_derangement", "Medical Jutsu: Body Pathway Derangement",
            "Disrupts a target's nervous system for fifteen seconds with damage, weakness, and severe slowness.", 35,
            null, SkillType.MEDICAL_JUTSU, 80, true
    ),
    MEDICAL_YIN_HEALING_WOUND_DESTRUCTION(
            "medical_yin_healing_wound_destruction", "Medical Jutsu: Yin Healing Wound Destruction",
            "Toggle predictive regeneration that consumes 10 chakra each second.", 20,
            null, SkillType.MEDICAL_JUTSU, 150, true
    ),
    MEDICAL_STRENGTH_OF_A_HUNDRED_SEAL(
            "medical_strength_of_a_hundred_seal", "Medical Jutsu: Strength of a Hundred Seal",
            "Toggle the stored seal to maintain enhanced strength for 15 chakra each second.", 20,
            null, SkillType.MEDICAL_JUTSU, 300, true
    ),
    MEDICAL_CREATION_REBIRTH(
            "medical_creation_rebirth", "Medical Jutsu: Creation Rebirth",
            "Toggle powerful regeneration with 20 chakra upkeep each second plus health conversion cost.", 20,
            null, SkillType.MEDICAL_JUTSU, 600, true
    ),
    MEDICAL_NINJA_ART_CREATION_REBIRTH(
            "medical_ninja_art_creation_rebirth", "Medical Jutsu: Ninja Art Creation Rebirth",
            "Requires Creation Rebirth to be active; perfect regeneration has 30 chakra upkeep, quarter-second healing, and protects from Gate Eight or Night Guy death.", 20,
            null, SkillType.MEDICAL_JUTSU, 1200, true
    ),
    LEE_ONE_THOUSAND_METRE_PUNCH(
            "lee_one_thousand_metre_punch", "Taijutsu: One Thousand Metre Punch",
            "A crushing punch that deals taijutsu-scaled damage and enormous knockback.", 0,
            null, SkillType.TAIJUTSU, 50, true
    ),
    LEE_EIGHT_GATES(
            "lee_eight_gates", "Taijutsu: Eight Gates I-II",
            "Unlocks the Gate of Opening and Gate of Healing plus the permanent gate controls.", 0,
            null, SkillType.TAIJUTSU, 200, true
    ),
    LEE_EIGHT_GATES_3_4(
            "lee_eight_gates_3_4", "Taijutsu: Eight Gates III-IV",
            "Unlocks the Gate of Life and Gate of Pain for the existing gate controls.", 0,
            null, SkillType.TAIJUTSU, 300, true
    ),
    LEE_STRONG_FIST(
            "lee_strong_fist", "Taijutsu: Strong Fist",
            "Toggle the Strong Fist style for sustained physical strength without consuming chakra.", 0,
            null, SkillType.TAIJUTSU, 325, true
    ),
    LEE_EIGHT_GATES_5_6(
            "lee_eight_gates_5_6", "Taijutsu: Eight Gates V-VI",
            "Unlocks the Gate of Limit and Gate of View for the existing gate controls.", 0,
            null, SkillType.TAIJUTSU, 400, true
    ),
    LEE_DYNAMIC_ENTRY(
            "lee_dynamic_entry", "Taijutsu: Dynamic Entry",
            "Launch into a fast, powerful flying kick along your line of sight.", 0,
            null, SkillType.TAIJUTSU, 425, true
    ),
    LEE_EIGHT_GATES_7_8(
            "lee_eight_gates_7_8", "Taijutsu: Eight Gates VII-VIII",
            "Unlocks the Gate of Wonder and Gate of Death for the existing gate controls.", 0,
            null, SkillType.TAIJUTSU, 500, true
    ),
    LEE_LEAF_HURRICANE(
            "lee_leaf_hurricane", "Taijutsu: Leaf Hurricane",
            "Drive forward with a heavier spinning kick that strikes everything in your path.", 0,
            null, SkillType.TAIJUTSU, 525, true
    ),
    LEE_FRONT_LOTUS(
            "lee_front_lotus", "Taijutsu: Front Lotus",
            "Requires an opened gate and overwhelms one target with a disabling lotus combo.", 0,
            null, SkillType.TAIJUTSU, 550, true
    ),
    LEE_NIGHT_PHOENIX(
            "lee_night_phoenix", "Taijutsu: Night Phoenix",
            "Burst forward as a high-speed phoenix strike that sets victims ablaze.", 0,
            null, SkillType.TAIJUTSU, 600, true
    ),
    LEE_REVERSE_LOTUS(
            "lee_reverse_lotus", "Taijutsu: Reverse Lotus",
            "Requires opened gates and launches a devastating close-range lotus assault.", 0,
            null, SkillType.TAIJUTSU, 650, true
    ),
    LEE_EVENING_ELEPHANT(
            "lee_evening_elephant", "Taijutsu: Evening Elephant",
            "Requires the Sixth Gate and blasts a target away with compressed air pressure.", 0,
            null, SkillType.TAIJUTSU, 700, true
    ),
    LEE_DAYTIME_TIGER(
            "lee_daytime_tiger", "Taijutsu: Daytime Tiger",
            "Requires the Fifth Gate and launches a long-range tiger-shaped pressure wave.", 0,
            null, SkillType.TAIJUTSU, 800, true
    ),
    LEE_LEAF_DRAGON_GOD(
            "lee_leaf_dragon_god", "Taijutsu: Leaf Dragon God",
            "Requires the Seventh Gate and releases a protective, damaging dragon current.", 0,
            null, SkillType.TAIJUTSU, 900, true
    ),
    LEE_NIGHT_GUY(
            "lee_night_guy", "Taijutsu: Night Guy",
            "Requires the Eighth Gate; awaken the crimson dragon for sixty seconds, then die.", 0,
            null, SkillType.TAIJUTSU, 1000, true
    ),
    LEE_NIGHT_GUY_CRIMSON_DRAGON_ASSAULT(
            "lee_night_guy_crimson_dragon_assault", "Taijutsu: Night Guy - Crimson Dragon Assault",
            "Usable only while Night Guy is active; launch eighteen blocks forward and shatter everything in your path.", 0,
            null, SkillType.TAIJUTSU, 1000, true
    ),
    RINNEGAN_CHIBAKU_TENSEI(
            "rinnegan_chibaku_tensei",
            "Rinnegan: Chibaku Tensei",
            "Creates a gravity core in the sky, pulling nearby blocks and living targets into a floating prison.",
            500,
            null,
            KekkeiGenkai.RINNEGAN,
            null,
            0,
            true
    ),
    RINNEGAN_CHIBAKU_TENSEI_2(
            "rinnegan_chibaku_tensei_2",
            "Rinnegan: Chibaku Tensei II",
            "Creates a much larger gravity core, pulling a massive area into a dense floating prison.",
            1000,
            null,
            KekkeiGenkai.RINNEGAN,
            null,
            0,
            true
    ),
    RINNEGAN_SHINRA_TENSEI(
            "rinnegan_shinra_tensei",
            "Rinnegan: Shinra Tensei",
            "Releases a devastating repulsive shockwave, blasting living targets and tearing apart the area around you.",
            650,
            null,
            KekkeiGenkai.RINNEGAN,
            null,
            0,
            true
    ),
    RINNEGAN_SHINRA_TENSEI_2(
            "rinnegan_shinra_tensei_2",
            "Rinnegan: Shinra Tensei II",
            "Releases an overwhelming repulsive shockwave with vastly larger range, damage, and destruction.",
            1800,
            null,
            KekkeiGenkai.RINNEGAN,
            null,
            0,
            true
    ),
    RINNEGAN_BANSHO_TENIN(
            "rinnegan_bansho_tenin",
            "Rinnegan: Bansho Tenin",
            "Pulls the living target beneath your gaze toward you with exponentially increasing force for ten seconds.",
            450,
            null,
            KekkeiGenkai.RINNEGAN,
            SkillType.DOJUTSU,
            1100,
            true
    ),
    RINNEGAN_BANSHO_TENIN_2(
            "rinnegan_bansho_tenin_2",
            "Rinnegan: Bansho Tenin II",
            "Pulls every nearby enemy toward you with exponentially increasing force for ten seconds.",
            900,
            null,
            KekkeiGenkai.RINNEGAN,
            SkillType.DOJUTSU,
            1500,
            true
    ),
    RINNEGAN_UNIVERSAL_CHIBAKU_TENSEI(
            "rinnegan_universal_chibaku_tensei",
            "Rinnegan: Universal Chibaku Tensei",
            "Builds a gravity prison with ten times the mass of Chibaku Tensei II while spreading the work over a long duration.",
            10000,
            null,
            KekkeiGenkai.RINNEGAN,
            SkillType.DOJUTSU,
            3000,
            true
    ),
    RINNEGAN_UNIVERSAL_SHINRA_TENSEI(
            "rinnegan_universal_shinra_tensei",
            "Rinnegan: Universal Shinra Tensei",
            "Unleashes a slowly expanding oval devastation field ten times larger than Shinra Tensei II without increasing entity launch distance.",
            18000,
            null,
            KekkeiGenkai.RINNEGAN,
            SkillType.DOJUTSU,
            4000,
            true
    ),
    RINNEGAN_AMENOTEJIKARA(
            "rinnegan_amenotejikara",
            "Rinnegan: Amenotejikara",
            "Instantly exchanges positions with the entity, projectile, or jutsu beneath your gaze.",
            500,
            null,
            KekkeiGenkai.RINNEGAN,
            SkillType.DOJUTSU,
            1000,
            true
    ),
    RINNEGAN_DIMENSION_GATE(
            "rinnegan_dimension_gate",
            "Rinnegan: Space-Time Portal",
            "Choose any loaded dimension and create a public, bidirectional gate for thirty seconds. Sneak-cast to close your gates.",
            800,
            null,
            KekkeiGenkai.RINNEGAN,
            SkillType.DOJUTSU,
            1200,
            true
    ),
    PALESTINE_OLIVE_LEAF_CUTTING_WIND(
            "palestine_olive_leaf_cutting_wind", "Olive Leaf: Cutting Wind",
            "Fires three swift olive leaves. A leaf that lands takes root: up to seven saplings grow for thirty seconds each, and your roots, mirage and Lotan all use them.", 15,
            null, SkillType.NINJUTSU, 10, true
    ),
    PALESTINE_STONE_TERRACE_FORMATION(
            "palestine_stone_terrace_formation", "Stone Terrace Formation",
            "Instantly raises a thick eight-block-wide stone hemisphere three blocks ahead.", 28,
            null, SkillType.NINJUTSU, 30, true
    ),
    PALESTINE_OLIVE_ROOT_BINDING(
            "palestine_olive_root_binding", "Olive Root Binding",
            "Roots burst out under a grounded enemy within sixteen blocks of you or of any of your trees, hold it for four seconds and hurt it; it can still fight back.", 40,
            null, SkillType.NINJUTSU, 60, true
    ),
    PALESTINE_DESERT_MIRAGE(
            "palestine_desert_mirage", "Desert Mirage",
            "Three harmless mirages split off from you. Cast it beside one of your trees while looking at another and you step out of that one.", 55,
            null, SkillType.NINJUTSU, 120, true
    ),
    PALESTINE_GUARDIAN_OLIVE_GROVE(
            "palestine_guardian_olive_grove", "Guardian of the Olive Grove",
            "A great olive tree shelters you and your allies for twenty seconds: less damage, less knockback, and 1 plus 3% of maximum health back every second. Enemies get nothing from it.", 85,
            null, SkillType.NINJUTSU, 200, true
    ),
    PALESTINE_SEVEN_ARCHED_SANCTUARY(
            "palestine_seven_arched_sanctuary", "Seven-Arched Sanctuary",
            "Costs 1000 Chakra to form a 700-durability sanctuary, then consumes 10 Chakra per second until its duration or Chakra runs out.", 1000,
            null, SkillType.NINJUTSU, 320, true
    ),
    PALESTINE_OLIVE_COVENANT_HEALING_MESSENGERS(
            "palestine_olive_covenant_healing_messengers", "Olive Covenant: Healing Messengers",
            "Three olive trees walk with you and heal you; from them small Anka birds fly to every ally within thirty blocks, restoring 2% of maximum health and removing harmful effects. Cast again to end it.", 40,
            null, SkillType.NINJUTSU, 500, true
    ),
    PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY(
            "palestine_grand_seven_arched_sanctuary", "Lotan, the Seven-Headed",
            "The sea serpent of old Canaan rises: three heads around you and one out of each of your trees, up to seven. Every two seconds each head bites up to three enemies and poisons them. Lasts a minute for 100 Chakra per second; cast again to send it down.", 5000,
            null, SkillType.NINJUTSU, 1000, true
    ),
    PALESTINE_SUPREME_HEALING_SANCTUARY(
            "palestine_supreme_healing_sanctuary", "Supreme Seven-Arched Healing Sanctuary",
            "The greatest sanctuary, a hundred times as wide as the first, with 560000 durability. The ancient olive tree at its heart sends Anka birds to every ally inside four times a second; each heals 5% and removes harmful effects. Costs 1000 Chakra per second.", 10000,
            null, SkillType.NINJUTSU, 1500, true
    ),
    CHINA_QI_BURST_PALM(
            "china_qi_burst_palm", "Golden-Hooped Staff",
            "The Monkey King's staff grows in your hands from two blocks to thirty while you aim. Cast again, or wait three seconds, and it comes down on everyone under it: the longer, the harder.", 12,
            null, SkillType.NINJUTSU, 10, true
    ),
    CHINA_JADE_MERIDIAN_NEEDLES(
            "china_jade_meridian_needles", "Monkey Hair Clones",
            "You pluck a tuft of hair and blow: five clones of you jump out and fight.", 60,
            null, SkillType.NINJUTSU, 30, true
    ),
    CHINA_EIGHT_DIRECTION_STEP(
            "china_eight_direction_step", "Cloud Somersault",
            "Calls the somersault cloud under your feet and flies where you look; sprint is faster. Costs 10 Chakra per second. Cast again or press Shift to jump off, without fall damage.", 40,
            null, SkillType.NINJUTSU, 60, true
    ),
    CHINA_CLOUD_SERPENT_COIL(
            "china_cloud_serpent_coil", "Seventy-Two Transformations",
            "For a minute you are something else. Look at someone to take their shape; hold Shift to be a stone that cannot move but barely takes damage; otherwise you are a fly and can fly. Striking someone or casting again ends it.", 58,
            null, SkillType.NINJUTSU, 120, true
    ),
    CHINA_WHITE_TIGER_ROAR(
            "china_white_tiger_roar", "White Tiger Roar",
            "The White Tiger of the West stands behind you and roars: enemies in front are thrown back, hurt and weakened.", 88,
            null, SkillType.NINJUTSU, 200, true
    ),
    CHINA_AZURE_DRAGON_DESCENT(
            "china_azure_dragon_descent", "Azure Dragon Descent",
            "Launches a serpentine azure dragon that explodes and chains lightning on impact.", 130,
            null, SkillType.NINJUTSU, 320, true
    ),
    CHINA_FOUR_SYMBOLS_FORMATION(
            "china_four_symbols_formation", "Heavenly Art: Four Symbols Formation",
            "The guardians of the four quarters stand behind you in turn, six seconds each: the tortoise shields, the tiger throws back, the bird burns, the dragon strikes with lightning. Then all four strike at once and your Chakra is spent.", 210,
            null, SkillType.NINJUTSU, 500, true
    ),
    CHINA_CELESTIAL_DRAGON_TRANSFORMATION(
            "china_celestial_dragon_transformation", "Forbidden Art: Celestial Azure Dragon",
            "Transforms the caster into a winged celestial dragon for 180 seconds; hold right-click to breathe fire, or shift-right-click while this jutsu is selected to return to human form.", 260,
            null, SkillType.NINJUTSU, 750, true
    ),
    TURK_STEPPE_WIND_FANG(
            "turk_steppe_wind_fang", "Whistling Arrow",
            "Mete Khan's whistling arrow: it sings as it flies, and your wolves, your ninja and nearby allies all turn on the one it hits. Half again as strong from Tulpar's back.", 14,
            null, SkillType.NINJUTSU, 10, true
    ),
    TURK_NAZAR_SEAL(
            "turk_nazar_seal", "Nazar Bead",
            "A blue bead hangs over your head for thirty seconds and takes one heavy blow for you, then cracks. An enemy you look at is marked for eight seconds: it strikes weaker and every foe around turns on it.", 28,
            null, SkillType.NINJUTSU, 30, true
    ),
    TURK_TULPAR_STEP(
            "turk_tulpar_step", "Tulpar",
            "Calls the winged horse of the legends and puts you on its back. It gallops on the ground and flies where you look; sprint is faster. Cast again or press Shift to get off; you take no fall damage.", 42,
            null, SkillType.NINJUTSU, 60, true
    ),
    TURK_SPIRIT_WOLVES_HUNTING_PACK(
            "turk_spirit_wolves_hunting_pack", "Crescent Tactic",
            "The steppe army's feigned retreat: you spring back, three wolves run round each side of the enemy, and all six close at once. They go for the one your Whistling Arrow hit first.", 58,
            null, SkillType.NINJUTSU, 120, true
    ),
    TURK_ERGENEKON_IRONBREAKING_CHARGE(
            "turk_ergenekon_ironbreaking_charge", "Ergenekon",
            "An iron mountain rises round you: for ten seconds it keeps enemies and their shots out and heals you and your allies. Then it melts and bursts, your blade stays white-hot, and the grey wolf breaks the way out for fifty blocks. Cast again to melt it early.", 82,
            null, SkillType.NINJUTSU, 200, true
    ),
    TURK_HEAVEN_THUNDER_STANDARD(
            "turk_heaven_thunder_standard", "Nine Standards",
            "Plants a horsehair war standard: you and your allies are faster around it and lightning strikes your enemies. Every enemy that falls there plants another, up to nine; the ground, the lightning and its time grow with them.", 120,
            null, SkillType.NINJUTSU, 320, true
    ),
    TURK_ASENA_CELESTIAL_WOLF(
            "turk_asena_celestial_wolf", "Forbidden Art: Asena's Celestial Wolf",
            "You become Asena, the white she-wolf with the night sky in her mane. Left-click bites, right-click spends 400 Chakra on an exploding orb; Shift + right-click with this jutsu selected turns you back.", 180,
            null, SkillType.NINJUTSU, 500, true
    ),
    ENGLISH_GREYWIND_MIST_NEEDLES(
            "english_greywind_mist_needles", "Excalibur",
            "The sword of the king floats at your shoulder for thirty seconds and every blow you strike is stronger, more with each honest one. Strike someone in the back and the oath breaks: it goes back into its stone.", 30,
            null, SkillType.NINJUTSU, 10, true
    ),
    ENGLISH_OAKGUARD_COUNTER(
            "english_oakguard_counter", "The Green Knight's Game",
            "The Green Knight stands by you for twenty seconds. He bears half of the next heavy blow; three seconds later he appears before the one who struck and gives the whole of it back twice over.", 45,
            null, SkillType.NINJUTSU, 30, true
    ),
    ENGLISH_WHITE_HART_STEP(
            "english_white_hart_step", "White Hart Step",
            "Summons a white-hart mount with four speed stages. Right-click cycles stages that drain 5, 10, 20 or 50 Chakra per second; shift-right-click dismisses it.", 40,
            null, SkillType.NINJUTSU, 60, true
    ),
    ENGLISH_AVALON_MIST_VEIL(
            "english_avalon_mist_veil", "Avalon Mist Veil",
            "Creates a dense thirty-six-block-radius Avalon mist, five blocks high, for forty seconds; enemies are blinded and slowed while caster and allies see normally.", 58,
            null, SkillType.NINJUTSU, 120, true
    ),
    ENGLISH_MISTWOOD_LONGBOW_PIERCING_GALE(
            "english_mistwood_longbow_piercing_gale", "Avalon Mistwood Longbow",
            "Unlocks a durable ammo-free Mistwood longbow whose arrows deal sixteen times base arrow damage, inflict Poison VI, and leave a two-minute poison pool.", 88,
            null, SkillType.NINJUTSU, 200, true
    ),
    ENGLISH_CROWNLESS_KNIGHT_FORMATION(
            "english_crownless_knight_formation", "The Round Table",
            "For thirty seconds the Round Table lies under you. Every ally at it, up to twelve, gives all of you 6% more damage, 4% less damage taken and a little healing.", 128,
            null, SkillType.NINJUTSU, 320, true
    ),
    ENGLISH_ANCIENT_ART_AVALON_MIST_CITADEL(
            "english_ancient_art_avalon_mist_citadel", "Forbidden Art: Morgan le Fay's Arrowfall",
            "You leave your body and scout as a spirit for three seconds; then Morgan le Fay appears above the spot and rains four layers of Poison IV arrows over a twenty-block-wide circle.", 195,
            null, SkillType.NINJUTSU, 500, true
    ),
    GERMANY_RESONANCE_ART_GROUNDNOTE(
            "germany_resonance_art_groundnote", "Dragon Blood",
            "Like Siegfried you bathe in dragon's blood: for twenty seconds you take 40% less damage from everyone. Only your back, where the linden leaf lay, is open: blows from there hurt 30% more.", 35,
            null, SkillType.NINJUTSU, 10, true
    ),
    GERMANY_AMBER_RECALL(
            "germany_amber_recall", "Amber Recall",
            "Stores one position without a time limit; recast returns safely and restores thirty percent of health lost since the snapshot.", 30,
            null, SkillType.NINJUTSU, 30, true
    ),
    GERMANY_HARMONIC_LATTICE(
            "germany_harmonic_lattice", "The Pied Piper",
            "The Pied Piper of Hamelin walks where you look for ten seconds. Every enemy who hears him forgets the fight and follows; his last note hurts and dazes those beside him.", 44,
            null, SkillType.NINJUTSU, 60, true
    ),
    GERMANY_PHASE_INVERSION(
            "germany_phase_inversion", "Tarnkappe",
            "Siegfried's cloak hides you for ten seconds and whoever hunted you loses you. Your first blow out of it does three times the damage and ends it.", 58,
            null, SkillType.NINJUTSU, 120, true
    ),
    GERMANY_CLOCKHEART_SEQUENCE(
            "germany_clockheart_sequence", "Lorelei's Whirlpool",
            "The Lorelei sings on her rock where you look, and the whirlpool under it pulls enemies in for twelve seconds; a determined one can still get out.", 86,
            null, SkillType.NINJUTSU, 200, true
    ),
    GERMANY_BLACK_FOREST_BELL_ARRAY(
            "germany_black_forest_bell_array", "Black Forest Bells",
            "Five bells ring around you for fourteen seconds. Each toll hurts enemies beside it; whoever runs, jumps or casts a jutsu in earshot is struck and gets no Chakra back for a while.", 126,
            null, SkillType.NINJUTSU, 320, true
    ),
    GERMANY_GRAND_ART_HARMONIC_FOUNDRY(
            "germany_grand_art_harmonic_foundry", "Grand Art: Wieland's Forge",
            "Wieland the Smith's forge burns and three Balmung swords circle you for eighty-four seconds: the other German techniques get three times the power and range. Costs 40 Chakra per second.", 1520,
            null, SkillType.NINJUTSU, 500, true
    ),
    RUSSIA_RIMEGLASS_SHARDFALL(
            "russia_rimeglass_shardfall", "Baba Yaga's Hut",
            "Calls Baba Yaga's hut on chicken legs and puts you on its roof: it runs where you steer and steps over walls two blocks high. Costs 10 Chakra per second. Cast again or press Shift to get off, without fall damage.", 60,
            null, SkillType.NINJUTSU, 10, true
    ),
    RUSSIA_BIRCH_BARK_SECOND_SKIN(
            "russia_birch_bark_second_skin", "Koschei's Egg",
            "Koschei the Deathless hides his death in an egg; so do you, for five minutes. Three times you rise beside it with half your health instead of dying. An enemy who breaks the egg ends it.", 400,
            null, SkillType.NINJUTSU, 30, true
    ),
    RUSSIA_DEEP_BELL_INTERVAL(
            "russia_deep_bell_interval", "Deep Bell Interval",
            "Rings three behavior checks: sprint, airborne movement, then offensive activity.", 45,
            null, SkillType.NINJUTSU, 60, true
    ),
    RUSSIA_AURORA_RAIL(
            "russia_aurora_rail", "Aurora Rail",
            "Creates a directional aurora lane that accelerates allies moving with it and drifts crossing enemies sideways.", 61,
            null, SkillType.NINJUTSU, 120, true
    ),
    RUSSIA_WHITE_SILENCE(
            "russia_white_silence", "White Silence",
            "Slows only hostile projectiles inside a quiet frost field and restores their velocity smoothly after exit.", 91,
            null, SkillType.NINJUTSU, 200, true
    ),
    RUSSIA_FROZEN_RIVER_MEMORY(
            "russia_frozen_river_memory", "Frozen River Memory",
            "Records up to twelve safe projectile paths through an observation plane and replays capped reverse echoes.", 132,
            null, SkillType.NINJUTSU, 320, true
    ),
    RUSSIA_FORBIDDEN_ART_NORTHERN_SKY_LOOM(
            "russia_forbidden_art_northern_sky_loom", "Forbidden Art: Northern Sky Loom",
            "Tracks motion, Chakra and impact behavior, then answers the dominant pattern or cuts all threads into telegraphed shards.", 200,
            null, SkillType.NINJUTSU, 500, true
    ),
    RUSSIA_MOROZ_NEEDLE(
            "russia_moroz_needle", "Morozuton: Moroz Needle",
            "Fires a fast three-dimensional ice needle that adds 15 Freeze Level to one target.", 18,
            null, SkillType.NINJUTSU, 10, true
    ),
    RUSSIA_SNOW_VEIL(
            "russia_snow_veil", "Morozuton: Snow Veil",
            "Creates a six-second frost veil at the aimed ground point; enemies near its center freeze faster.", 55,
            null, SkillType.NINJUTSU, 40, true
    ),
    RUSSIA_SIBERIAN_STORM(
            "russia_siberian_storm", "Morozuton: Siberian Storm",
            "Sends a broad moving blizzard wave forward, repeatedly damaging and freezing enemies without breaking blocks.", 90,
            null, SkillType.NINJUTSU, 100, true
    ),
    RUSSIA_SIBERIAN_BEAST(
            "russia_siberian_beast", "Morozuton: Siberian Beast",
            "Summons a three-dimensional frozen Chakra bear that hunts enemies with claws and a crushing charge.", 160,
            null, SkillType.NINJUTSU, 200, true
    ),
    RUSSIA_ETERNAL_WINTER(
            "russia_eternal_winter", "Morozuton: Eternal Winter",
            "Gradually spreads an immense winter field that freezes enemies while empowering and protecting its caster.", 240,
            null, SkillType.NINJUTSU, 350, true
    ),
    RUSSIA_TSAR_MOROZ(
            "russia_tsar_moroz", "Morozuton Ogi: Tsar Moroz",
            "Charges an expanding frost ring that freezes each visible enemy once, then shatters their ice shell for a second strike.", 400,
            null, SkillType.NINJUTSU, 500, true
    ),
    SPAIN_AZULEJO_ART_FAULT_LINE(
            "spain_azulejo_art_fault_line", "Azulejo Art: Fault Line",
            "The ground ahead turns to glazed tiles, then breaks open eighteen blocks forward in a deep fissure.", 13,
            null, SkillType.NINJUTSU, 10, true
    ),
    SPAIN_COMPAS_GUARD(
            "spain_compas_guard", "Compás",
            "Twelve seconds of flamenco. On the loud beats (12, 3, 6, 8, 10) your blows land 40% harder and theirs do 70% less; each beat you catch raises the Tempo, up to five, and your blows with it. Striking off the beat loses it.", 27,
            null, SkillType.NINJUTSU, 30, true
    ),
    SPAIN_LEVANTE_SIDEWIND(
            "spain_levante_sidewind", "Levante Sidewind",
            "Forms a stationary twelve-block-wide, four-block-deep and eight-block-high wind wall that redirects hostile projectiles and lifts living targets with reduced force.", 41,
            null, SkillType.NINJUTSU, 60, true
    ),
    SPAIN_ROSE_WINDOW_REFRACTION(
            "spain_rose_window_refraction", "Rose Window Refraction",
            "Six blue rose windows turn round you for six seconds: shots are sent back and enemies at the glass are thrown up.", 57,
            null, SkillType.NINJUTSU, 120, true
    ),
    SPAIN_DUENDE_SEQUENCE(
            "spain_duende_sequence", "El Cid's Last Ride",
            "For a minute, the blow that would kill you puts you on Babieca instead: eight seconds in which nothing can hurt you and you hit half again as hard. Bring down whoever slew you and you live; if not, you fall.", 300,
            null, SkillType.NINJUTSU, 200, true
    ),
    SPAIN_MIRADOR_PRISM(
            "spain_mirador_prism", "Santa Compaña",
            "The procession of the dead walks round you with its candles. Enemies the souls touch are hurt, slowed and lose Chakra to you. Costs 20 Chakra per second; cast again to send them home.", 123,
            null, SkillType.NINJUTSU, 320, true
    ),
    SPAIN_MASTER_ART_TWELVE_BEAT_COURT(
            "spain_master_art_twelve_beat_court", "Master Art: Twelve-Beat Court",
            "Seals the aimed living target and caster inside a temporary bedrock duel court for sixty seconds.", 185,
            null, SkillType.NINJUTSU, 500, true
    ),
    SPAIN_AZULEJO_ART_FAULT_LINE_2(
            "spain_azulejo_art_fault_line_2", "Azulejo Art: Fault Line II",
            "A fault ten times as long, wide, deep and strong. Under the first enemy it hits, the Tarasca comes up and snaps three times.", 130,
            null, SkillType.NINJUTSU, 100, true
    ),
    EGYPT_NILE_FLOOD(
            "egypt_nile_flood", "Flood of the Nile",
            "The Nile rolls thirty-six blocks ahead and carries enemies along; its crocodiles bite them up to five times.", 40,
            null, SkillType.NINJUTSU, 10, true
    ),
    EGYPT_SAND_SARCOPHAGUS(
            "egypt_sand_sarcophagus", "Coffin of the Pharaoh",
            "A golden coffin shuts on the enemy you look at for five seconds. If it dies inside, its heart counts double on your scales.", 55,
            null, SkillType.NINJUTSU, 30, true
    ),
    EGYPT_SPHINX_RIDDLE(
            "egypt_sphinx_riddle", "Riddle of the Sphinx",
            "The Sphinx lies behind you for ten seconds. While the eye between her paws glows, every enemy within fourteen blocks that moves is struck.", 80,
            null, SkillType.NINJUTSU, 80, true
    ),
    EGYPT_HEART_WEIGHING(
            "egypt_heart_weighing", "Weighing of the Heart",
            "The hearts of everyone you defeat gather on your scales, up to 42. Anubis holds the enemy you look at and drops them all on it: 8 more damage for each heart. The scales are empty afterwards, and refuse you while they are.", 100,
            null, SkillType.NINJUTSU, 160, true
    ),
    EGYPT_SUN_BARQUE(
            "egypt_sun_barque", "Barque of Ra",
            "You sail the sky on the sun's own boat. By day its sun shoots at enemies below; by night it sails the underworld, heals you and hides you from those hunting you. Costs 20 Chakra per second. Cast again or press Shift to step off.", 60,
            null, SkillType.NINJUTSU, 320, true
    ),
    EGYPT_GREAT_PYRAMID(
            "egypt_great_pyramid", "Great Pyramid of Giza",
            "The Great Pyramid falls out of the sky where you look. For fifteen seconds it buries whoever is under it, and its golden capstone shoots small suns at enemies around.", 320,
            null, SkillType.NINJUTSU, 500, true
    ),
    IRAN_ARASH_ARROW(
            "iran_arash_arrow", "Arrow of Arash",
            "The arrow that drew Iran's border flies straight for up to 240 blocks through every enemy, one more damage for each block it has flown.", 45,
            null, SkillType.NINJUTSU, 10, true
    ),
    IRAN_SHOULDER_SNAKES(
            "iran_shoulder_snakes", "Snakes of Zahhak",
            "Two snakes grow from your shoulders. The better they are fed, up to 100, the harder you hit (up to double) and the harder they bite those near you. Blows feed them a little, a kill a lot, time empties them; starving, they bite you. Cast again to send them off, but starving they take a fifth of your health.", 60,
            null, SkillType.NINJUTSU, 30, true
    ),
    IRAN_JAMSHID_CUP(
            "iran_jamshid_cup", "Cup of Jamshid",
            "The cup that shows the whole world: for twenty seconds every enemy within 64 blocks glows, and the first blow of each of them misses you.", 90,
            null, SkillType.NINJUTSU, 80, true
    ),
    IRAN_SIMURGH_FEATHER(
            "iran_simurgh_feather", "Feather of the Simurgh",
            "You burn her feather and the Simurgh comes. For six seconds you and your allies within ten blocks regain 12% of maximum health per second and lose every harmful effect.", 140,
            null, SkillType.NINJUTSU, 160, true
    ),
    IRAN_DAMAVAND_CHAINS(
            "iran_damavand_chains", "Chains of Damavand",
            "Mount Damavand rises under the enemy you look at and holds it chained on its summit for eight seconds, as Fereydun chained Zahhak. Then it erupts.", 180,
            null, SkillType.NINJUTSU, 320, true
    ),
    IRAN_ROSTAM_SEVEN_LABOURS(
            "iran_rostam_seven_labours", "Rostam's Seven Labours",
            "Rostam fights at your side: seven leaps at the nearest enemy, each blow of his ox-headed mace heavier than the last. The seventh shakes the earth.", 320,
            null, SkillType.NINJUTSU, 500, true
    ),
    MEXICO_OBSIDIAN_BLADE(
            "mexico_obsidian_blade", "Macuahuitl",
            "The obsidian sword goes twice round you and leaves bleeding wounds. Costs 8% of your health instead of Chakra; like every jutsu of the clan it hits harder the less health you have left, up to double.", 0,
            null, SkillType.NINJUTSU, 10, true
    ),
    MEXICO_NOPAL(
            "mexico_nopal", "Nopal of Tenochtitlan",
            "The cactus where the city was founded grows where you look for fourteen seconds: its thorns prick enemies within six blocks, its fruit heals you and your allies 3% per second. Costs 6% of your health.", 0,
            null, SkillType.NINJUTSU, 30, true
    ),
    MEXICO_JAGUAR_SKIN(
            "mexico_jaguar_skin", "Skin of the Jaguar",
            "Half a minute as a jaguar knight: you run and leap far, your own blows hit half again as hard and give you health back; at night all of it is double. Costs 12% of your health. Cast again to end it.", 0,
            null, SkillType.NINJUTSU, 60, true
    ),
    MEXICO_EAGLE_AND_SERPENT(
            "mexico_eagle_and_serpent", "The Eagle and the Serpent",
            "The eagle of Tenochtitlan stoops on the enemy you look at, carries it eighteen blocks up and drops it. Costs 12% of your health.", 0,
            null, SkillType.NINJUTSU, 120, true
    ),
    MEXICO_SMOKING_MIRROR(
            "mexico_smoking_mirror", "Smoking Mirror",
            "Tezcatlipoca's mirror hangs before you for seven seconds, takes 40% off every blow and remembers all of it. Then, or when you cast again, it breaks and gives the whole to every enemy within twelve blocks. Costs 15% of your health.", 0,
            null, SkillType.NINJUTSU, 200, true
    ),
    MEXICO_QUETZALCOATL(
            "mexico_quetzalcoatl", "Quetzalcoatl",
            "The Feathered Serpent coils in the sky where you look; for six seconds his wind draws enemies in and up, then he comes down on them. Costs 20% of your health.", 0,
            null, SkillType.NINJUTSU, 320, true
    ),
    MEXICO_FIFTH_SUN(
            "mexico_fifth_sun", "The Fifth Sun",
            "The Sun Stone rises behind you and the suns of the world die in turn over twenty-two blocks: jaguars, wind, rain of fire, flood, and last our own in an earthquake. Costs 30% of your health.", 0,
            null, SkillType.NINJUTSU, 500, true
    ),
    GREECE_TWELVE_LABOURS(
            "greece_twelve_labours", "Twelve Labours of Heracles",
            "Shows how far you are with the twelve labours: each one done gives half a heart for good and makes the clan's jutsus 4% stronger. For thirty seconds you wear the Nemean lion's skin: 20% less harm, and your own blows hit harder with every labour.", 15,
            null, SkillType.NINJUTSU, 10, true
    ),
    GREECE_ICARUS_WINGS(
            "greece_icarus_wings", "Wings of Icarus",
            "A minute of free flight. High above the ground under the open sun the wax melts within six seconds, and nothing breaks that fall. Cast again to land safely.", 50,
            null, SkillType.NINJUTSU, 30, true
    ),
    GREECE_MEDUSA_GAZE(
            "greece_medusa_gaze", "Gaze of Medusa",
            "You hold up Medusa's head for six seconds. Every enemy within sixteen blocks who looks your way turns to stone for five seconds and takes 40% more damage.", 90,
            null, SkillType.NINJUTSU, 60, true
    ),
    GREECE_THREE_HUNDRED(
            "greece_three_hundred", "The Three Hundred",
            "A wall of Spartan shields marches before you for fifteen seconds: it takes 70% off every blow from the front and thrusts its spears every second.", 120,
            null, SkillType.NINJUTSU, 120, true
    ),
    GREECE_TROJAN_HORSE(
            "greece_trojan_horse", "The Trojan Horse",
            "A gift on wheels rolls to where you look and draws your enemies to it. After five seconds its belly opens and the soldiers inside strike everyone within twelve blocks.", 180,
            null, SkillType.NINJUTSU, 200, true
    ),
    GREECE_LABYRINTH(
            "greece_labyrinth", "The Labyrinth",
            "The walls of Knossos rise where you look for twelve seconds. Whoever is inside cannot leave, and the Minotaur hunts them one after another.", 260,
            null, SkillType.NINJUTSU, 320, true
    ),
    GREECE_ZEUS_BOLT(
            "greece_zeus_bolt", "The Bolt of Zeus",
            "Zeus rides his cloud behind you for eight seconds and throws a bolt a second. The last one falls on every enemy within twenty-four blocks.", 420,
            null, SkillType.NINJUTSU, 500, true
    ),
    KOREA_GOBLIN_CLUB(
            "korea_goblin_club", "The Goblins' Club",
            "Every jutsu of this clan first throws four yut sticks; the way they fall decides how strong it is. The dokkaebi's club comes down where you look. On a mo it knocks out a gold ingot. On a do it lands on your own head.", 25,
            null, SkillType.NINJUTSU, 10, true
    ),
    KOREA_GOBLIN_HAT(
            "korea_goblin_hat", "The Goblins' Hat",
            "You vanish for longer the better your throw, and your first blow out of nowhere hits hard. On a do everyone sees you glow, hat and all.", 45,
            null, SkillType.NINJUTSU, 30, true
    ),
    KOREA_SSIREUM(
            "korea_ssireum", "Ssireum with a Goblin",
            "A goblin takes the enemy you look at by the belt, holds it, and throws it as high as your throw was good. On a do he throws you.", 80,
            null, SkillType.NINJUTSU, 80, true
    ),
    KOREA_HAETAE(
            "korea_haetae", "The Haetae",
            "The guardian of Gyeongbokgung stands beside you, eats every shot and every flame meant for you, and bites harder the more it has eaten. On a do it eats a tenth of your chakra and leaves.", 140,
            null, SkillType.NINJUTSU, 200, true
    ),
    KOREA_GUMIHO(
            "korea_gumiho", "The Gumiho",
            "The thousand-year fox sends one fire from each of her nine tails, and each gives you a little life. On a do she takes 15% of yours.", 240,
            null, SkillType.NINJUTSU, 320, true
    ),
    KOREA_TURTLE_SHIP(
            "korea_turtle_ship", "Yi Sun-sin's Turtle Ship",
            "The turtle ship sails before you over land and sea, fires thirteen salvoes and rams what is left. On a do its first shot goes off under your feet.", 420,
            null, SkillType.NINJUTSU, 500, true
    ),
    IRAQ_ENKIDU(
            "iraq_enkidu", "Enkidu",
            "Enkidu comes and stays at your side. Every enemy brought down while he is with you makes him stronger, up to a hundred; the bond is never lost. If he falls you rage for thirty seconds. Cast again: he attacks the enemy you look at; sneaking: he goes home.", 40,
            null, SkillType.NINJUTSU, 10, true
    ),
    IRAQ_LAW_TABLET(
            "iraq_law_tablet", "The Law of Hammurabi",
            "An eye for an eye: for twelve seconds whoever harms you suffers the same harm.", 60,
            null, SkillType.NINJUTSU, 30, true
    ),
    IRAQ_LAMASSU_GATE(
            "iraq_lamassu_gate", "The Lamassu of Nineveh",
            "Two winged bulls rise four blocks ahead for twelve seconds. No enemy and no shot passes between them.", 110,
            null, SkillType.NINJUTSU, 80, true
    ),
    IRAQ_BULL_OF_HEAVEN(
            "iraq_bull_of_heaven", "The Bull of Heaven",
            "Gugalanna gallops forty blocks ahead, tosses whoever stands in the way and splits the ground three times.", 170,
            null, SkillType.NINJUTSU, 200, true
    ),
    IRAQ_TIAMAT(
            "iraq_tiamat", "Tiamat",
            "The dragon of the salt sea rears up behind you for twelve seconds and breathes the sea three times where you look.", 270,
            null, SkillType.NINJUTSU, 320, true
    ),
    IRAQ_ZIGGURAT(
            "iraq_ziggurat", "The Ziggurat of Ur",
            "The ziggurat rises behind you for twenty seconds. Within ten blocks you and your allies take half damage and heal 3% a second; the star on top burns three enemies at a time, and at the end the earth shakes.", 420,
            null, SkillType.NINJUTSU, 500, true
    ),
    FINLAND_KANTELE(
            "finland_kantele", "The Kantele",
            "Four waves of sound from the harp made of a pike's jaw. Its syllable is soi. Every jutsu of the clan is a syllable; three in the right order sing a spell on top: soi-suo-soi puts enemies to sleep.", 20,
            null, SkillType.NINJUTSU, 10, true
    ),
    FINLAND_SWAMP_SONG(
            "finland_swamp_song", "Sung into the Swamp",
            "The ground where you look becomes a mire for eight seconds: whoever stands in it is drawn in and cannot climb out. Its syllable is suo. Löy-suo-soi sings frost.", 50,
            null, SkillType.NINJUTSU, 30, true
    ),
    FINLAND_SAUNA(
            "finland_sauna", "The Sauna",
            "Fifteen seconds of steam heal you and your allies and lift every curse. Five seconds in it give sisu: once within a minute, the blow that should kill you does not. Its syllable is löy. Suo-soi-löy heals.", 90,
            null, SkillType.NINJUTSU, 80, true
    ),
    FINLAND_SAMPO(
            "finland_sampo", "The Sampo",
            "Ilmarinen's mill grinds bread, iron and gold for half a minute, and beside it you and your allies hit 20% harder. Its syllable is sam. Soi-sam-suo hardens your skin like iron.", 150,
            null, SkillType.NINJUTSU, 200, true
    ),
    FINLAND_FIRE_FOX(
            "finland_fire_fox", "The Fire Fox",
            "The fox of the northern lights runs five rings round you, and her tail sweeps every enemy it meets with cold fire. Her syllable is tuli. Tuli-soi-suo sings fire.", 240,
            null, SkillType.NINJUTSU, 320, true
    ),
    FINLAND_VAINAMOINEN(
            "finland_vainamoinen", "Väinämöinen",
            "The eternal singer sits down behind you and sings all five spells, half as strong again. The last note strikes everyone and leaves a great swamp.", 420,
            null, SkillType.NINJUTSU, 500, true
    ),
    GHANA_ANANSI_WEB(
            "ghana_anansi_web", "Ananse's Web",
            "A web on the ground where you look, for two minutes, up to eight at once. Whoever steps in is held and then thrown to your next web within thirty blocks, each blow harder than the last.", 20,
            null, SkillType.NINJUTSU, 10, true
    ),
    GHANA_EIGHT_LIMBS(
            "ghana_eight_limbs", "Eight Limbs",
            "Eight spider's limbs grow from your back for fifteen seconds. They strike the four nearest enemies on their own and slow them.", 55,
            null, SkillType.NINJUTSU, 30, true
    ),
    GHANA_TALKING_DRUM(
            "ghana_talking_drum", "The Talking Drums",
            "For twelve seconds the drums show every enemy within eighteen blocks and take 25% off their blows, while you and your allies run faster and hit 25% harder.", 90,
            null, SkillType.NINJUTSU, 80, true
    ),
    GHANA_SASABONSAM(
            "ghana_sasabonsam", "Sasabonsam",
            "The iron-toothed one of the forest drops out of the tree over the enemy you look at, hooks it, carries it up, bites and lets go.", 150,
            null, SkillType.NINJUTSU, 200, true
    ),
    GHANA_GOLDEN_STOOL(
            "ghana_golden_stool", "The Golden Stool",
            "The soul of the Asante comes down from the sky for twenty seconds. None of your own within twelve blocks can die; each life it saves costs it five seconds. No enemy may touch it.", 280,
            null, SkillType.NINJUTSU, 320, true
    ),
    GHANA_BOX_OF_STORIES(
            "ghana_box_of_stories", "The Box of All Stories",
            "Ananse opens the box: Onini the python wraps four enemies, Mmoboro's hornets chase them and Osebo the leopard leaps from one to the next.", 420,
            null, SkillType.NINJUTSU, 500, true
    ),
    NARA_KAGE_MANE(
            "nara_kage_mane", "Shadow Imitation Technique",
            "Hold to send your shadow crawling the way you look; let go and it draws back. Whatever it touches is held completely and copies your every step, turn and jump, as high as you go. Holding costs Chakra every second by the Chakra gap: 2% of your maximum at equal Chakra, 1% at twice the target's, 4% at half, within 8x either way. It reaches up to 5x its base range, costing 2x at 1.5x range, 3x at 2x, 4x at 2.5x and so on. Cast again to let go.", 20,
            null, SkillType.FUINJUTSU, 10, true
    ),
    NARA_KAGE_NUI(
            "nara_kage_nui", "Shadow Sewing Technique",
            "Thin black shadow spikes chase up to three enemies, rising into the air after them, pierce and pin them for a time set by the Chakra gap, then fly back to the caster.", 70,
            null, SkillType.FUINJUTSU, 60, true
    ),
    NARA_KAGE_KUBI_SHIBARI(
            "nara_kage_kubi_shibari", "Shadow Neck Binding Technique",
            "A switch for while your shadows hold someone: costs Chakra for every one held to turn on, and again to turn off. While on, every entity held by any of your shadows (Imitation, threads, Circle) has a shadow climbing to its throat and is strangled each second. It turns itself off when nothing is held.", 120,
            null, SkillType.FUINJUTSU, 150, true
    ),
    NARA_SHADOW_REALM(
            "nara_shadow_realm", "Secret Art: Shadow Circle",
            "A black circle spreads from your feet (3 blocks); Shift with it selected widens it to 5 and then 10 blocks. Everything inside is held like Shadow Imitation and copies your moves; it harms no one. Each held entity costs Chakra by the Chakra gap, all added together. Cast without Shift to let go.", 80,
            null, SkillType.FUINJUTSU, 400, true
    ),
    NARA_SHADOW_THREADS_10(
            "nara_shadow_threads_10", "Shadow Imitation: Ten Threads",
            "Your shadow splits into threads that crawl over the ground, each its own way, to the 10 nearest enemies within reach and hold them like Shadow Imitation. Each hold costs Chakra by the Chakra gap. Cast again to let them all go.", 150,
            null, SkillType.FUINJUTSU, 100, true
    ),
    NARA_SHADOW_THREADS_15(
            "nara_shadow_threads_15", "Shadow Imitation: Fifteen Threads",
            "Like Ten Threads, twice the price: threads to the 15 nearest enemies within reach, each held like Shadow Imitation. Cast again to let them all go.", 300,
            null, SkillType.FUINJUTSU, 250, true
    ),
    NARA_SHADOW_THREADS_20(
            "nara_shadow_threads_20", "Shadow Imitation: Twenty Threads",
            "Like Ten Threads, three times the price: threads to the 20 nearest enemies within reach, each held like Shadow Imitation. Cast again to let them all go.", 450,
            null, SkillType.FUINJUTSU, 600, true
    ),
    NARA_SHADOW_THREADS_50(
            "nara_shadow_threads_50", "Shadow Imitation: Fifty Threads",
            "Like Ten Threads, ten times the price: threads to the 50 nearest enemies within reach, each held like Shadow Imitation. Cast again to let them all go.", 1500,
            null, SkillType.FUINJUTSU, 1000, true
    ),
    ABURAME_INSECT_DOME(
            "aburame_insect_dome", "Insect Dome",
            "Up to 5,000 of your insects pour out of your body and cover you in a dome 8 blocks across and 4 high. They take the hits coming from outside: every point of damage kills insects (fewer against explosions, far more against fire), and a torn spot closes as new insects fly out of you to fill it. Enemies are shoved out; your team and village may stand inside. Shift + cast while it is up makes it twice, then three times as big (up to five), needing four, then nine times the insects. Cast again to call them back.", 30,
            null, SkillType.NINJUTSU, 10, true
    ),
    ABURAME_INSECT_WAVE(
            "aburame_insect_wave", "Insect Wave",
            "Up to 3,000 insects rise as a half dome 9 blocks across, its top bulging away from you, where you look and follow your look until you cast again. Swept fast, the wave rams and throws aside everything it passes through. Projectiles and bombs flying into it stop there, killing insects instead of you; your body sends new ones at once to close the gaps. Shift + cast while it is up cycles three sizes (9, 13.5 and 18 blocks across), needing 1, 2.25 and 4 times the insects.", 40,
            null, SkillType.NINJUTSU, 60, true
    ),
    ABURAME_INSECT_RAM(
            "aburame_insect_ram", "Insect Battering Ram",
            "2,000 insects fly to the enemy you look at, mass into a battering ram and pound it again and again. Cast on more enemies to send a ram to each, 2,000 insects apiece. Insects crushed are replaced from your body; a ram that cannot be refilled hits softer. Shift + cast calls every ram back.", 50,
            null, SkillType.NINJUTSU, 150, true
    ),
    ABURAME_MEDICAL_INSECTS(
            "aburame_medical_insects", "Medical Insects",
            "500 insects settle on the one you look at (yourself when you look at no one): every quarter second they heal 2 hearts and cut every harmful effect's remaining time by a quarter. One swarm per patient; fewer insects heal less. Shift + cast calls them all back.", 40,
            null, SkillType.MEDICAL_JUTSU, 100, true
    ),
    DEIDARA_KNEAD_CLAY(
            "deidara_knead_clay", "Palm Mouths: Knead Clay",
            "The mouths in your palms eat clay from your bag and knead chakra into it: every clay ball gives 5 clay, up to 100 held. Every art of yours spends this clay.", 5,
            null, SkillType.NINJUTSU, 5, true
    ),
    DEIDARA_C1(
            "deidara_c1", "C1: Clay Birds",
            "1 clay. Three clay birds fly out of your hand at the enemy you look at (or where you look), chase it and burst on what they touch, 3 blocks round. Katsu! sets them off in the air.", 15,
            null, SkillType.NINJUTSU, 20, true
    ),
    DEIDARA_KATSU(
            "deidara_katsu", "Katsu!",
            "The Seal of Confrontation: detonate your clay projectiles, mounts, armed bombs and mines in a short chain.", 5,
            null, SkillType.NINJUTSU, 20, true
    ),
    DEIDARA_LANDMINES(
            "deidara_landmines", "Explosive Clay Landmines",
            "2 clay. Six small clay dolls fall around you, 3 to 6 blocks out, and arm on landing. An enemy stepping near one sets it off, 3.5 blocks round; Katsu! sets them all off. They wait five minutes.", 20,
            null, SkillType.NINJUTSU, 60, true
    ),
    DEIDARA_CLAY_OWL(
            "deidara_clay_owl", "Clay Owl",
            "3 clay. A great clay owl you sit on: hold forward to fly where you look, Shift to get off. Cast again while riding to jump clear and send the owl at what you look at, a bomb with a 20-block radius that blows up the ground too. Katsu! blows it up under you (you are thrown clear).", 30,
            null, SkillType.NINJUTSU, 120, true
    ),
    DEIDARA_CLAY_CLONE(
            "deidara_clay_clone", "Exploding Clay Clone",
            "3 clay. A clay double of you runs at the enemy you look at and bursts on him, 5 blocks round, or when Katsu! is called.", 30,
            null, SkillType.NINJUTSU, 160, true
    ),
    DEIDARA_C2(
            "deidara_c2", "C2: Clay Dragon",
            "5 clay. A great clay dragon you ride, slower than the owl and armoured. Cast again while riding: its mouth spits two small clay dragons that hunt the one you look at (1 clay). Shift to get off; Katsu! sets the dragon off with a 112-block radius, ground and all.", 50,
            null, SkillType.NINJUTSU, 200, true
    ),
    DEIDARA_C3(
            "deidara_c3", "C3",
            "6 clay. A great clay statue drops from high above where you look: a blast with a 108-block radius, the art meant to wipe out a village (it blows up the ground it lands on too).", 60,
            null, SkillType.NINJUTSU, 300, true
    ),
    DEIDARA_C4(
            "deidara_c4", "C4 Karura",
            "9 clay. A giant clay double of you, looking just like you, swells up and bursts into microscopic bombs, blowing a crater with a 192-block radius. For six seconds everyone breathing within 240 blocks of it is torn apart from inside. Lightning can not stop it once it has burst.", 80,
            null, SkillType.NINJUTSU, 450, true
    ),
    DEIDARA_C0(
            "deidara_c0", "C0: Ultimate Art",
            "Needs 6 clay. The mouth on your chest: you turn yourself into the bomb. Cast to arm it, then Shift + cast within ten seconds: a blast 20 blocks round, and you die in it.", 100,
            null, SkillType.NINJUTSU, 600, true
    ),
    DEIDARA_BOMB_RAIN(
            "deidara_bomb_rain", "Clay Bomb Rain",
            "Hold right-click to store bombs for 5 explosive clay each. Tap right-click to drop one: it scatters 20 bombs over a wide circle below. They arm on landing and Katsu! detonates them with a 4-block blast radius.", 200,
            null, SkillType.NINJUTSU, 180, true
    ),
    YAMANAKA_SHINTENSHIN(
            "yamanaka_shintenshin", "Mind Body Switch Technique",
            "Your spirit leaves your body and drifts slowly, unseen, in a straight line up to 50 blocks. The first body it reaches, player or creature, is yours: you see through its eyes and move it, and every hurt it takes hurts your real body too. A target that steps aside escapes; a missed spirit drifts back as long as it went. Your own body stands empty and still meanwhile. Cast again to let go.", 80,
            null, SkillType.GENJUTSU, 30, true
    ),
    YAMANAKA_TELEPATHY(
            "yamanaka_telepathy", "Yamanaka Telepathy",
            "While on (50 Chakra a second) you speak into minds: /telepathy message <player> <message>, and /telepathy clan <message> to the Yamanaka of your village with Telepathy on. Village mates and anyone who opened their mind to you cost nothing more; forcing your way into anyone else's mind costs 5% of your Chakra per message, times how many times more Chakra they have. Anyone can open or close their mind to you with /telepathy consent <yamanaka> open|close (one Yamanaka) or /telepathy consent everyone open|close (everyone). Cast again to turn it off.", 50,
            null, SkillType.GENJUTSU, 10, true
    ),
    YAMANAKA_SHINRANSHIN(
            "yamanaka_shinranshin", "Mind Disturbance Technique",
            "Your spirit flies to a target; only if you have five times its Chakra does it work. Then it turns on its own allies with whatever it fights with, and stops attacking you and your allies, for up to 120 seconds at 1% of your Chakra a second. A player under it watches from their body, unable to move it. Cast again to end it; it then needs 60 seconds before the next.", 400,
            null, SkillType.GENJUTSU, 500, true
    ),
    SEWISH_COUNCIL_SESSION(
            "sewish_council_session", "Council Session Genjutsu",
            "Calls a five-second council session that immobilizes nearby players while a sequence of resolutions changes nothing.", 300,
            null, SkillType.GENJUTSU, 250, true
    ),
    SEWISH_PROMISED_LAND(
            "sewish_promised_land", "Promised Genjutsu",
            "Claims a five-stage promised territory that empowers allies and warns intruders.", 0,
            null, SkillType.NINJUTSU, 500, true
    ),
    HYOTON_ICE_SENBON("hyoton_ice_senbon", "Ice Release: Ice Senbon",
            "Launches a fan of fast ice needles that briefly slow enemies.",
            130, null, KekkeiGenkai.HYOTON, SkillType.NINJUTSU, 50, true),
    HYOTON_ICE_SPEARS("hyoton_ice_spears", "Ice Release: Ice Spears",
            "Raises three fanning lines of ice spears from the ground.",
            190, null, KekkeiGenkai.HYOTON, SkillType.NINJUTSU, 100, true),
    HYOTON_ICE_PRISON("hyoton_ice_prison", "Ice Release: Ice Prison",
            "Locks the aimed target in an ice cell that lasts until it is broken; fire breaks it 2.5x faster.",
            320, null, KekkeiGenkai.HYOTON, SkillType.NINJUTSU, 225, true),
    HYOTON_BLACK_EAGLE_WINGS("hyoton_black_eagle_wings", "Ice Release: Black Eagle Wings",
            "Soar up on ice wings and glide a long way down, raining ice shards below; no fall damage.",
            420, null, KekkeiGenkai.HYOTON, SkillType.NINJUTSU, 325, true),
    HYOTON_DEMONIC_ICE_MIRRORS("hyoton_demonic_ice_mirrors", "Ice Release: Demonic Ice Mirrors",
            "Traps the target for 120 s in a great dome of rotating mirrors. Ctrl+right-click: jump to the mirror you look at; left-click: throw senbon. Broken mirrors shrink the dome.",
            2600, null, KekkeiGenkai.HYOTON, SkillType.NINJUTSU, 600, true),
    HYOTON_ENDLESS_WINTER("hyoton_endless_winter", "Ice Release: Endless Winter",
            "Turns a 512-block wide area into a snowy land of ice spikes; enemies inside lose 60% of their speed and jump and take cold damage.",
            14720, null, KekkeiGenkai.HYOTON, SkillType.NINJUTSU, 1100, true),
    YOTON_MELTING_APPARITION("yoton_melting_apparition", "Lava Release: Melting Apparition",
            "Spits a falling fan of molten lava; it burns whoever it hits and leaves burning pools that slow and scorch.",
            180, null, KekkeiGenkai.YOTON, SkillType.NINJUTSU, 50, true),
    YOTON_QUICKLIME("yoton_quicklime", "Lava Release: Quicklime Congealing",
            "A stream of quicklime sets around whoever it hits and holds them in place for six seconds.",
            320, null, KekkeiGenkai.YOTON, SkillType.NINJUTSU, 200, true),
    YOTON_SCORCHING_ROCKS("yoton_scorching_rocks", "Lava Release: Scorching Stream Rock",
            "A volley of ten molten boulders that burst where they land.",
            700, null, KekkeiGenkai.YOTON, SkillType.NINJUTSU, 450, true),
    YOTON_RASENSHURIKEN("yoton_rasenshuriken", "Lava Release: Lava Rasenshuriken",
            "A spinning shuriken of wind and lava that cuts through everyone in its way and ends in a huge eruption.",
            2600, null, KekkeiGenkai.YOTON, SkillType.NINJUTSU, 900, true),
    FUTTON_CORROSIVE_MIST("futton_corrosive_mist", "Boil Release: Skilled Mist",
            "A cloud of acid mist ahead of you: it eats armour, blinds, slows and burns for nine seconds.",
            260, null, KekkeiGenkai.FUTTON, SkillType.NINJUTSU, 100, true),
    FUTTON_STEAM_ARMOR("futton_steam_armor", "Boil Release: Steam Armour",
            "For 30 seconds steam drives your body: speed, strength and a high jump; whoever comes close or strikes you is scalded.",
            600, null, KekkeiGenkai.FUTTON, SkillType.NINJUTSU, 350, true),
    FUTTON_GEYSERS("futton_geysers", "Boil Release: Boiling Geysers",
            "The ground boils and geysers burst out under every enemy around the spot you look at.",
            1100, null, KekkeiGenkai.FUTTON, SkillType.NINJUTSU, 700, true),
    RANTON_LASER_CIRCUS("ranton_laser_circus", "Storm Release: Laser Circus",
            "Fourteen beams of light bend through the air after your enemies.",
            300, null, KekkeiGenkai.RANTON, SkillType.NINJUTSU, 100, true),
    RANTON_THUNDER_CLOUD("ranton_thunder_cloud", "Storm Release: Thunder Cloud Inner Wave",
            "A storm cloud gathers over the spot you look at and strikes whoever is under it.",
            900, null, KekkeiGenkai.RANTON, SkillType.NINJUTSU, 450, true),
    RANTON_BLACK_PANTHER("ranton_black_panther", "Storm Release: Black Panther",
            "A panther of black lightning runs your target down and bursts on it.",
            1400, null, KekkeiGenkai.RANTON, SkillType.NINJUTSU, 800, true),
    BAKUTON_LANDMINE_FIST("bakuton_landmine_fist", "Explosion Release: Landmine Fist",
            "One stride and a fist that explodes on whoever it meets.",
            200, null, KekkeiGenkai.BAKUTON, SkillType.NINJUTSU, 75, true),
    BAKUTON_GROUND_BLAST("bakuton_ground_blast", "Explosion Release: Ground Blast",
            "Explosions race away from you along the ground.",
            550, null, KekkeiGenkai.BAKUTON, SkillType.NINJUTSU, 350, true),
    BAKUTON_EXPLOSION_WAVE("bakuton_explosion_wave", "Explosion Release: Explosion Wave",
            "Three rings of explosions spread out from where you stand.",
            1500, null, KekkeiGenkai.BAKUTON, SkillType.NINJUTSU, 750, true),
    SHAKUTON_SCORCH_ORBS("shakuton_scorch_orbs", "Scorch Release: Scorch Orbs",
            "For 30 seconds three small suns circle you and fly at whoever comes near, drying them out.",
            450, null, KekkeiGenkai.SHAKUTON, SkillType.NINJUTSU, 150, true),
    SHAKUTON_STEAMING_MURDER("shakuton_steaming_murder", "Scorch Release: Extremely Steaming Murder",
            "Four orbs close in on the target you look at and boil the water out of the body.",
            750, null, KekkeiGenkai.SHAKUTON, SkillType.NINJUTSU, 450, true),
    SHAKUTON_SCORCHING_SUN("shakuton_scorching_sun", "Scorch Release: Scorching Sun",
            "Raise a great sun and throw it; it withers whoever it passes and bursts over a wide area.",
            2600, null, KekkeiGenkai.SHAKUTON, SkillType.NINJUTSU, 900, true),
    JITON_IRON_DRIZZLE("jiton_iron_drizzle", "Magnet Release: Iron Sand Drizzle",
            "Forty needles of iron sand rain on the spot you look at.",
            280, null, KekkeiGenkai.JITON, SkillType.NINJUTSU, 100, true),
    JITON_SAND_SHIELD("jiton_sand_shield", "Magnet Release: Shield of Sand",
            "For 30 seconds the sand meets every attack by itself, until it has taken 150 damage.",
            600, null, KekkeiGenkai.JITON, SkillType.NINJUTSU, 300, true),
    JITON_SAND_COFFIN("jiton_sand_coffin", "Magnet Release: Sand Binding Coffin",
            "The sand closes on the target you look at, holds it and crushes it.",
            850, null, KekkeiGenkai.JITON, SkillType.NINJUTSU, 500, true),
    JITON_IRON_WORLD("jiton_iron_world", "Magnet Release: Iron Sand: World Method",
            "A ball of iron sand rises over the spot and bursts into spikes that run everything below through.",
            2600, null, KekkeiGenkai.JITON, SkillType.NINJUTSU, 950, true),
    SHOTON_HEXAGONAL_SHURIKEN("shoton_hexagonal_shuriken", "Crystal Release: Hexagonal Shuriken",
            "Twelve spinning crystal shuriken that shatter where they hit.",
            220, null, KekkeiGenkai.SHOTON, SkillType.NINJUTSU, 75, true),
    SHOTON_CRYSTAL_PRISON("shoton_crystal_prison", "Crystal Release: Crystal Prison",
            "The target you look at is locked in crystal for five seconds; then it shatters.",
            650, null, KekkeiGenkai.SHOTON, SkillType.NINJUTSU, 350, true),
    SHOTON_CRYSTAL_FIELD("shoton_crystal_field", "Crystal Release: Crystal Field",
            "Crystal thorns grow out of the ground all around you and impale whoever stands there.",
            1000, null, KekkeiGenkai.SHOTON, SkillType.NINJUTSU, 600, true),
    SHOTON_CRYSTAL_DRAGON("shoton_crystal_dragon", "Crystal Release: Tearing Crystal Dragon",
            "A dragon of crystal rises and falls on your target.",
            2000, null, KekkeiGenkai.SHOTON, SkillType.NINJUTSU, 850, true),
    JINTON_DETACHMENT_CUBE("jinton_detachment_cube", "Dust Release: Detachment of the Primitive World",
            "A cube closes on your target; whoever is inside when it bursts becomes dust. A boss takes a very heavy hit instead.",
            2500, null, KekkeiGenkai.JINTON, SkillType.NINJUTSU, 800, true),
    JINTON_DETACHMENT_BEAM("jinton_detachment_beam", "Dust Release: Detachment: Cylinder",
            "The same dust as a beam sixty blocks long.",
            4000, null, KekkeiGenkai.JINTON, SkillType.NINJUTSU, 1200, true),
    JINTON_GREAT_CUBE("jinton_great_cube", "Dust Release: Detachment: Great Cube",
            "A cube 26 blocks wide erases whoever and whatever is in it.",
            8000, null, KekkeiGenkai.JINTON, SkillType.NINJUTSU, 2000, true),
    SWIFT_SHADOWLESS_FLIGHT("swift_shadowless_flight", "Swift Release: Shadowless Flight",
            "Too fast for a shadow: cuts through up to eight enemies around the one you look at and ends behind the last.",
            350, null, KekkeiGenkai.SWIFT, SkillType.NINJUTSU, 150, true),
    SWIFT_SONIC_STEP("swift_sonic_step", "Swift Release: Sonic Step",
            "A step of up to 26 blocks; the thunderclap you leave behind tears up everyone along the way.",
            600, null, KekkeiGenkai.SWIFT, SkillType.NINJUTSU, 400, true),
    SWIFT_HUNDRED_AFTERIMAGES("swift_hundred_afterimages", "Swift Release: Hundred Afterimages",
            "For 20 seconds the next eight attacks hit only an afterimage, and you stand behind the attacker.",
            1500, null, KekkeiGenkai.SWIFT, SkillType.NINJUTSU, 800, true),
    KOTON_PLASMA_LANCES("koton_plasma_lances", "Plasma Release: Plasma Lances",
            "Six lances of plasma go through everyone in line and burst where they stop.",
            350, null, KekkeiGenkai.KOTON, SkillType.NINJUTSU, 150, true),
    KOTON_CLOSING_HALO("koton_closing_halo", "Plasma Release: Closing Halo",
            "A ring of plasma closes around the spot you look at: whoever touches it is burned and thrown back inside.",
            900, null, KekkeiGenkai.KOTON, SkillType.NINJUTSU, 450, true),
    KOTON_SKY_PILLAR("koton_sky_pillar", "Plasma Release: Pillar of the Sky",
            "For six seconds a pillar of plasma falls from the sky and follows where you look.",
            2600, null, KekkeiGenkai.KOTON, SkillType.NINJUTSU, 900, true),
    UCHIHA_KOTOAMATSUKAMI("uchiha_kotoamatsukami", "Mangekyou: Kotoamatsukami",
            "For a minute the one you look at fights for you without ever knowing it.",
            4000, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.GENJUTSU, 900, true),
    UCHIHA_HINOKAGUTSUCHI("uchiha_hinokagutsuchi", "Mangekyou: Hinokagutsuchi",
            "A crescent of black flame flies through everyone in its way and leaves Amaterasu burning behind it.",
            1200, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.DOJUTSU, 700, true),
    UCHIHA_KAGUTSUCHI("uchiha_kagutsuchi", "Mangekyou: Kagutsuchi",
            "Seven spears of shaped black flame; whoever they hit burns with Amaterasu.",
            800, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.DOJUTSU, 700, true),
    UCHIHA_YASAKA_MAGATAMA("uchiha_yasaka_magatama", "Mangekyou: Yasaka Magatama",
            "A rain of great chakra magatama falls where you look.",
            1200, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.DOJUTSU, 700, true),
    UCHIHA_MARKED_WEAPONS("uchiha_marked_weapons", "Mangekyou: Marked Weapons",
            "Ten blades bearing your mark fly by your will, through the target and back again.",
            500, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.DOJUTSU, 600, true),
    UCHIHA_GRAVITY_ORBS("uchiha_gravity_orbs", "Mangekyou: Gravity Orbs",
            "Three spheres pull everyone near them in, crush them and burst.",
            900, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.DOJUTSU, 700, true),
    UCHIHA_BROTHERS_BOND("uchiha_brothers_bond", "Mangekyou: Brother's Bond",
            "For a minute you take the deadly blow of an ally near you upon yourself.",
            600, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.DOJUTSU, 600, true),
    UCHIHA_SUPPRESSION("uchiha_suppression", "Mangekyou: Suppression",
            "Enemies around you kneel for eight seconds: no step, no blow, no jutsu.",
            1000, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.GENJUTSU, 700, true),
    UCHIHA_IZANAMI("uchiha_izanami", "Mangekyou: Izanami",
            "The one you look at lives the same five seconds again and again; only the wounds stay.",
            1500, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.GENJUTSU, 800, true),
    UCHIHA_FORESIGHT("uchiha_foresight", "Mangekyou: Foresight",
            "For six seconds you see every attack coming and dodge it.",
            1000, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.DOJUTSU, 700, true),
    UCHIHA_EYE_LIGHTNING("uchiha_eye_lightning", "Mangekyou: Eye Lightning",
            "Twelve quick bolts strike where you look; each explodes and does eight times the damage of common lightning.",
            1800, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.DOJUTSU, 800, true),
    UCHIHA_BLOOD_WRATH("uchiha_blood_wrath", "Mangekyou: Blood Wrath",
            "For 30 seconds the less health you have the harder you hit, up to three times, and a quarter of the damage you deal heals you.",
            800, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.DOJUTSU, 700, true),
    UCHIHA_QUELL("uchiha_quell", "Mangekyou: Quelling Eye",
            "Puts out every running jutsu of everyone else around you.",
            2000, null, KekkeiGenkai.MANGEKYOU_SHARINGAN, SkillType.DOJUTSU, 800, true);

    private final String key;
    private final String displayName;
    private final String description;
    private final int chakraCost;
    private final NatureRelease requiredNature;
    private final KekkeiGenkai requiredKekkeiGenkai;
    private final SkillType requiredSkill;
    private final int requiredSkillPoints;
    private final boolean requiresUnlock;

    JutsuType(String key, String displayName, String description, int chakraCost) {
        this(key, displayName, description, chakraCost, null, null, null, 0, false);
    }

    JutsuType(
            String key,
            String displayName,
            String description,
            int chakraCost,
            NatureRelease requiredNature,
            SkillType requiredSkill,
            int requiredSkillPoints,
            boolean requiresUnlock
    ) {
        this(key, displayName, description, chakraCost, requiredNature, null, requiredSkill, requiredSkillPoints, requiresUnlock);
    }

    JutsuType(
            String key,
            String displayName,
            String description,
            int chakraCost,
            NatureRelease requiredNature,
            KekkeiGenkai requiredKekkeiGenkai,
            SkillType requiredSkill,
            int requiredSkillPoints,
            boolean requiresUnlock
    ) {
        this.key = key;
        this.displayName = displayName;
        this.description = description;
        this.chakraCost = chakraCost;
        this.requiredNature = requiredNature;
        this.requiredKekkeiGenkai = requiredKekkeiGenkai;
        this.requiredSkill = requiredSkill;
        this.requiredSkillPoints = requiredSkillPoints;
        this.requiresUnlock = requiresUnlock;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public String translationKey() {
        return "jutsu.naruto_shinobi_nations." + key + ".name";
    }

    public String descriptionTranslationKey() {
        return "jutsu.naruto_shinobi_nations." + key + ".description";
    }

    public MutableComponent displayComponent() {
        return ModText.jutsu(this);
    }

    public MutableComponent descriptionComponent() {
        return ModText.description(this);
    }

    public String description() {
        return description;
    }

    public int chakraCost() {
        return chakraCost;
    }

    public int requiredSkillPoints() {
        return requiredSkillPoints;
    }

    public NatureRelease requiredNature() {
        return requiredNature;
    }

    public KekkeiGenkai requiredKekkeiGenkai() {
        return requiredKekkeiGenkai;
    }

    public SkillType requiredSkill() {
        return requiredSkill;
    }

    public boolean isEyeAbility() {
        return this == HYUGA_BYAKUGAN
                || this == HYUGA_BYAKUGAN_2
                || this == HYUGA_BYAKUGAN_3
                || this == UCHIHA_SHARINGAN
                || this == UCHIHA_SHARINGAN_2_TOMOE
                || this == UCHIHA_SHARINGAN_3_TOMOE;
    }

    public boolean isKageBunshin() {
        return this == KAGE_BUNSHIN_LEVEL_1
                || this == KAGE_BUNSHIN_LEVEL_2
                || this == KAGE_BUNSHIN_LEVEL_3
                || this == KAGE_BUNSHIN_LEVEL_4;
    }

    public boolean isEightGatesUnlock() {
        return this == LEE_EIGHT_GATES
                || this == LEE_EIGHT_GATES_3_4
                || this == LEE_EIGHT_GATES_5_6
                || this == LEE_EIGHT_GATES_7_8;
    }

    public int kageBunshinCloneCount() {
        return switch (this) {
            case KAGE_BUNSHIN_LEVEL_1 -> 2;
            case KAGE_BUNSHIN_LEVEL_2 -> 10;
            case KAGE_BUNSHIN_LEVEL_3 -> 50;
            case KAGE_BUNSHIN_LEVEL_4 -> 200;
            default -> 0;
        };
    }

    public int kageBunshinMaxChakraPercent() {
        return switch (this) {
            case KAGE_BUNSHIN_LEVEL_1 -> 2;
            case KAGE_BUNSHIN_LEVEL_2 -> 8;
            case KAGE_BUNSHIN_LEVEL_3 -> 15;
            case KAGE_BUNSHIN_LEVEL_4 -> 70;
            default -> 0;
        };
    }

    public boolean hasRequirements(ServerPlayer player, boolean showMessage, boolean checkUnlock) {
        if (!AdminContentPolicy.checkJutsu(player,key,showMessage)) return false;
        if (requiredNature != null && !PlayerShinobiData.hasNatureRelease(player, requiredNature)) {
            if (showMessage) {
                player.displayClientMessage(ModText.text("message.release_required_use", requiredNature.displayComponent()), true);
            }

            return false;
        }

        if (requiredKekkeiGenkai != null && !PlayerShinobiData.hasKekkeiGenkai(player, requiredKekkeiGenkai)) {
            if (showMessage) {
                player.displayClientMessage(ModText.text("message.kekkei_required_use", requiredKekkeiGenkai.displayComponent()), true);
            }

            return false;
        }
        if (requiredKekkeiGenkai == KekkeiGenkai.RINNEGAN
                && !PlayerMangekyouData.rinneganReady(player)) {
            if (showMessage) {
                player.displayClientMessage(ModText.text("message.rinnegan.requires_eternal"), true);
            }
            return false;
        }
        if (requiredSkill != null && !SkillRequirements.has(player, requiredSkill, requiredSkillPoints)) {
            if (showMessage) {
                SkillRequirements.require(player, requiredSkill, requiredSkillPoints);
            }

            return false;
        }

        if (!JutsuSkillGate.check(player, this, showMessage)) {
            return false;
        }

        if (checkUnlock && requiresUnlock && !PlayerJutsuUnlockData.hasUnlocked(player, this)) {
            if (showMessage) {
                player.displayClientMessage(ModText.text("message.unlock_from_release_scroll"), true);
            }

            return false;
        }

        return true;
    }

    public boolean hasRequiredActiveEye(ServerPlayer player, boolean showMessage) {
        boolean active;
        KekkeiGenkai requiredEye;
        if (requiredKekkeiGenkai == KekkeiGenkai.RINNEGAN) {
            active = ClanJutsuManager.activeEyeSatisfies(player, KekkeiGenkai.RINNEGAN);
            requiredEye = KekkeiGenkai.RINNEGAN;
        } else if (requiredKekkeiGenkai == KekkeiGenkai.MANGEKYOU_SHARINGAN) {
            active = ClanJutsuManager.activeEyeSatisfies(player, KekkeiGenkai.MANGEKYOU_SHARINGAN);
            requiredEye = KekkeiGenkai.MANGEKYOU_SHARINGAN;
        } else {
            return true;
        }

        if (!active && showMessage) {
            player.displayClientMessage(ModText.text(
                    "message.active_eye_required", requiredEye.displayComponent()
            ), true);
        }
        return active;
    }

    public boolean cast(ServerPlayer player) {
        Boolean preparation=HandSealManager.intercept(player,this,false,player.isShiftKeyDown());
        if(preparation!=null)return preparation;
        if (KamuiJutsuManager.isIntangible(player) && this != UCHIHA_KAMUI_INTANGIBILITY) {
            player.displayClientMessage(ModText.text("message.kamui.intangible_action_blocked"), true);
            return false;
        }

        if (!hasRequiredActiveEye(player, true)) {
            return false;
        }

        if (!hasRequirements(player, true, true)) {
            return false;
        }

        if (this == TRANSFORMATION_TECHNIQUE) {
            return TransformationJutsuManager.cast(player, chakraCost);
        }

        // Add-on jutsus are real JutsuType entries, but their execution lives in
        // the add-on. Route direct casts here as well as slot-driven casts so
        // commands, copied casts and future callers cannot fall through to the
        // base clan manager and silently do nothing.
        if (ShinobiAddonRegistry.isAddonJutsu(this)) {
            return ShinobiAddonRegistry.castAddonJutsu(player, this, false);
        }

        if (LegacySkillJutsuManager.isSkillJutsu(this)) {
            return LegacySkillJutsuManager.cast(player, this);
        }

        if (this == KAMUI_DIMENSION_TRAVEL) {
            if (!PlayerJutsuUnlockData.hasUnlockedKey(
                    player, MangekyouSharinganScrollItem.KAMUI_DIMENSION_UNLOCK_KEY
            )) {
                player.displayClientMessage(ModText.text("message.kamui_not_unlocked"), true);
                return false;
            }
            return MangekyouJutsuManager.start(player, this);
        }

        if (this == RINNEGAN_DIMENSION_GATE) {
            return DimensionGateManager.begin(player, this);
        }

        if (ClanJutsuManager.isClanJutsu(this)) {
            return ClanJutsuManager.cast(player, this);
        }

        if (this == WOOD_NATIVITY_WORLD_TREES) {
            if (!JutsuCooldownManager.canUse(player, this, true)) {
                return false;
            }
            boolean started = WoodReleaseManager.startNativity(player);
            if (started) {
                JutsuCooldownManager.start(player, this);
                ClanJutsuManager.playJutsuSound(player, this);
            }
            return started;
        }

        if (this == WOOD_WALK) {
            boolean toggled = WoodReleaseManager.toggleWoodWalk(player);
            if (toggled) ClanJutsuManager.playJutsuSound(player, this);
            return toggled;
        }

        if (this == WOOD_HUMAN) {
            return WoodHumanManager.cast(player);
        }

        if (this == WOOD_TRUE_SEVERAL_THOUSAND_HANDS) {
            boolean toggled = TrueSeveralThousandHandsManager.cast(player);
            if (toggled) {
                ClanJutsuManager.playJutsuSound(player, this);
                ClanJutsuManager.recordObservedJutsu(player, this);
            }
            return toggled;
        }

        if (this == WIND_FEATHERFALL) {
            boolean toggled = WindReleaseManager.toggleFeatherfall(player);
            if (toggled) ClanJutsuManager.playJutsuSound(player, this);
            return toggled;
        }

        if (isKageBunshin()) {
            boolean summoned = KageBunshinManager.cast(
                    player,
                    kageBunshinCloneCount(),
                    kageBunshinMaxChakraPercent()
            );
            if (summoned) {
                ClanJutsuManager.playJutsuSound(player, this);
                ClanJutsuManager.recordObservedJutsu(player, this);
            }
            return summoned;
        }

        if (!JutsuCooldownManager.canUse(player, this, true)) {
            return false;
        }

        if (!PlayerSkillData.consumeChakra(player, chakraCost)) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }

        JutsuCooldownManager.start(player, this);

        if (requiredKekkeiGenkai != null && requiredKekkeiGenkai.isRelease()) {
            if (!ReleaseManager.cast(player, this)) {
                PlayerSkillData.restoreChakra(player, chakraCost);
                return false;
            }
            player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
            ClanJutsuManager.recordObservedJutsu(player, this);
            return true;
        }

        switch (this) {
            case HYOTON_ICE_SENBON, HYOTON_ICE_SPEARS,
                    HYOTON_ICE_PRISON, HYOTON_BLACK_EAGLE_WINGS,
                    HYOTON_DEMONIC_ICE_MIRRORS, HYOTON_ENDLESS_WINTER -> {
                if (!HyotonManager.cast(player, this)) {
                    PlayerSkillData.restoreChakra(player, chakraCost);
                    return false;
                }
                player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
            }
            case CHAKRA_TEST -> castChakraTest(player);
            case FIRE_BURNING_FIELD -> castFireBurningField(player);
            case FIRE_SEEKING_EMBERS -> castFireSeekingEmbers(player);
            case FIRE_DRAGON_FLAME_BULLET -> castFireDragonFlameBullet(player);
            case FIRE_BLAZING_NOVA -> castFireBlazingNova(player);
            case WATER_WALL_LEVEL_1 -> castWaterWall(player, 3, 6, 9, 20 * 30);
            case WATER_WALL_LEVEL_2 -> castWaterWall(player, 4, 8, 12, 20 * 60);
            case WATER_WALL_LEVEL_3 -> castWaterWall(player, 5, 10, 15, 20 * 120);
            case WATER_BLADE -> castWaterBlade(player);
            case HEALING_MIST -> castHealingMist(player);
            case WATER_PRISON -> castWaterPrison(player);
            case EARTH_WALL_LEVEL_1 -> castEarthWall(player, 3, 6, 9, 20 * 30, Blocks.STONE.defaultBlockState());
            case EARTH_WALL_LEVEL_2 -> castEarthWall(player, 4, 8, 12, 20 * 60, Blocks.DEEPSLATE.defaultBlockState());
            case EARTH_WALL_LEVEL_3 -> castEarthWall(player, 5, 10, 15, 20 * 120, Blocks.REINFORCED_DEEPSLATE.defaultBlockState());
            case EARTH_ARMOR -> castEarthArmor(player);
            case STONE_PILLAR -> castStonePillar(player);
            case BOULDER_SHOT -> castBoulderShot(player);
            case EARTH_SPIKE -> castEarthSpike(player);
            case WIND_JUMP -> castWindJump(player);
            case WIND_FEATHERFALL -> {
            }
            case WIND_SLASH -> castWindSlash(player);
            case TORNADO_FIELD -> castTornadoField(player);
            case SHOCK_TOUCH -> castShockTouch(player);
            case LIGHTNING_STRIKE -> castLightningStrike(player);
            case THUNDER_AURA -> castThunderAura(player);
            case RASENGAN -> SignatureJutsuManager.startRasengan(player);
            case CHIDORI -> SignatureJutsuManager.startChidori(player);
            case KAGE_BUNSHIN_LEVEL_1, KAGE_BUNSHIN_LEVEL_2, KAGE_BUNSHIN_LEVEL_3, KAGE_BUNSHIN_LEVEL_4 -> {
            }
            case KAMUI_DIMENSION_TRAVEL -> {
            }
            case WOOD_WORLD_OF_TREES_WALL -> castWoodWorldOfTreesWall(player);
            case WOOD_NATIVITY_WORLD_TREES -> {
            }
            case WOOD_TREE_BIND -> castWoodTreeBind(player);
            case WOOD_CLONE -> castWoodClone(player);
            case WOOD_TALL_TREES -> castWoodTallTrees(player);
            case WOOD_CUTTING_TECHNIQUE -> castWoodCuttingTechnique(player);
            case WOOD_FOUR_PILLAR_PRISON -> castWoodFourPillarPrison(player);
            case WOOD_DRAGON -> castWoodDragon(player);
            case WOOD_WALK -> {
            }
            case WOOD_HUMAN, WOOD_TRUE_SEVERAL_THOUSAND_HANDS -> {
            }
            case RINNEGAN_CHIBAKU_TENSEI -> castChibakuTensei(player, 1);
            case RINNEGAN_CHIBAKU_TENSEI_2 -> castChibakuTensei(player, 2);
            case RINNEGAN_SHINRA_TENSEI -> castShinraTensei(player, 1);
            case RINNEGAN_SHINRA_TENSEI_2 -> castShinraTensei(player, 2);
            case RINNEGAN_BANSHO_TENIN -> {
                if (!BanshoTeninManager.startSingle(player)) {
                    PlayerSkillData.restoreChakra(player, chakraCost());
                    return false;
                }
            }
            case RINNEGAN_BANSHO_TENIN_2 -> {
                if (!BanshoTeninManager.startArea(player)) {
                    PlayerSkillData.restoreChakra(player, chakraCost());
                    return false;
                }
            }
            case RINNEGAN_UNIVERSAL_CHIBAKU_TENSEI -> castChibakuTensei(player, 3);
            case RINNEGAN_UNIVERSAL_SHINRA_TENSEI -> castShinraTensei(player, 3);
            case RINNEGAN_AMENOTEJIKARA -> AmenotejikaraManager.cast(player);
            case RINNEGAN_DIMENSION_GATE -> {
            }
        }

        if (requiredKekkeiGenkai != KekkeiGenkai.HYOTON) ClanJutsuManager.playJutsuSound(player, this);
        ClanJutsuManager.recordObservedJutsu(player, this);
        return true;
    }

    private void castChakraTest(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 4, 1));
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);

        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.ELECTRIC_SPARK,
                    player.getX(),
                    player.getY() + 1.0D,
                    player.getZ(),
                    45,
                    0.45D,
                    0.6D,
                    0.45D,
                    0.18D
            );
        }
    }

    private void castFireBurningField(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 130, 0));

        BlockPos center = player.blockPosition();

        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) {
                    continue;
                }

                BlockPos firePos = findFirePlacement(serverLevel, center.offset(x, 0, z));

                if (firePos != null && ShinobiTerrainProtection.canDamage(serverLevel, firePos)) {
                    serverLevel.setBlock(firePos, ModBlocks.JUTSU_FIRE.get().defaultBlockState(), 3);
                    serverLevel.scheduleTick(firePos, ModBlocks.JUTSU_FIRE.get(), 20);
                }
            }
        }

        serverLevel.sendParticles(
                ParticleTypes.FLAME,
                player.getX(),
                player.getY() + 0.2D,
                player.getZ(),
                120,
                4.5D,
                0.25D,
                4.5D,
                0.05D
        );
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castFireDragonFlameBullet(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 18, 0));
        Vec3 direction = player.getLookAngle().normalize();
        FireDragonProjectileEntity projectile = new FireDragonProjectileEntity(serverLevel, player, direction);
        serverLevel.addFreshEntity(projectile);
        serverLevel.sendParticles(
                ParticleTypes.FLAME,
                player.getX() + direction.x,
                player.getEyeY() - 0.1D + direction.y,
                player.getZ() + direction.z,
                45,
                0.35D,
                0.25D,
                0.35D,
                0.12D
        );
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castFireSeekingEmbers(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 6, 0));
        LivingEntity target = findLookTarget(player, 28.0D);

        if (target == null) {
            player.displayClientMessage(ModText.text("message.no_target_in_sight"), true);
            PlayerSkillData.restoreChakra(player, chakraCost);
            return;
        }

        Vec3 right = player.getLookAngle().cross(new Vec3(0.0D, 1.0D, 0.0D));

        if (right.lengthSqr() < 0.0001D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }

        for (int i = 0; i < 5; i++) {
            double side = (i - 2) * 0.18D;
            double height = 0.08D * (i % 2);
            HomingFireballEntity fireball = new HomingFireballEntity(serverLevel, player, target, right.scale(side).add(0.0D, height, 0.0D));
            serverLevel.addFreshEntity(fireball);
        }

        serverLevel.sendParticles(
                ParticleTypes.FLAME,
                player.getX(),
                player.getEyeY() - 0.1D,
                player.getZ(),
                30,
                0.35D,
                0.2D,
                0.35D,
                0.08D
        );
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castFireBlazingNova(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 center = player.position().add(0.0D, 0.9D, 0.0D);
        BlockPos blockCenter = player.blockPosition();
        int radius = 16;

        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 25, 0));
        serverLevel.playSound(null, blockCenter, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2F, 0.65F);
        serverLevel.playSound(null, blockCenter, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.5F, 0.8F);

        for (int shard = 0; shard < 24; shard++) {
            double angle = (Math.PI * 2.0D * shard) / 24.0D;
            Vec3 direction = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            serverLevel.addFreshEntity(new FireNovaShardEntity(serverLevel, player, direction));
        }

        for (int ring = 4; ring <= radius; ring += 4) {
            int points = 24;

            for (int i = 0; i < points; i++) {
                double angle = (Math.PI * 2.0D * i) / points;
                double x = Math.cos(angle) * ring;
                double z = Math.sin(angle) * ring;
                double yWave = 0.1D + Math.sin(ring * 0.8D + i * 0.35D) * 0.18D;
                double particleX = center.x + x;
                double particleY = player.getY() + 0.45D + yWave;
                double particleZ = center.z + z;
                serverLevel.sendParticles(ParticleTypes.FLAME, particleX, particleY, particleZ, 2, 0.1D, 0.08D, 0.1D, 0.055D);

                if (i % 6 == 0) {
                    serverLevel.sendParticles(ParticleTypes.SMOKE, particleX, particleY, particleZ, 1, 0.08D, 0.05D, 0.08D, 0.025D);
                }
            }
        }

        int radiusSquared = radius * radius;

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distanceSquared = x * x + z * z;

                if (distanceSquared < 9 || distanceSquared > radiusSquared || Math.floorMod(x * 31 + z * 17, 9) != 0) {
                    continue;
                }

                BlockPos firePos = findFirePlacement(serverLevel, blockCenter.offset(x, 0, z));

                if (firePos != null && ShinobiTerrainProtection.canDamage(serverLevel, firePos)) {
                    serverLevel.setBlock(firePos, Blocks.FIRE.defaultBlockState(), 3);
                }
            }
        }

        serverLevel.sendParticles(ParticleTypes.LAVA, center.x, center.y, center.z, 34, 1.35D, 0.45D, 1.35D, 0.08D);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 3, 0.45D, 0.18D, 0.45D, 0.01D);
        serverLevel.explode(player, player.getX(), player.getY() + 0.25D, player.getZ(), 2.8F, true, Level.ExplosionInteraction.BLOCK);

        AABB damageArea = player.getBoundingBox().inflate(radius, 2.5D, radius);

        for (LivingEntity livingEntity : serverLevel.getEntitiesOfClass(LivingEntity.class, damageArea, entity -> entity.isAlive() && entity != player)) {
            double distance = livingEntity.distanceTo(player);

            if (distance > radius + 0.75D) {
                continue;
            }

            double closeness = 1.0D - Math.min(1.0D, distance / (radius + 0.75D));
            livingEntity.hurt(serverLevel.damageSources().onFire(), (float) (8.0D + closeness * 12.0D));
            livingEntity.setSecondsOnFire(8);
            Vec3 knockback = livingEntity.position().subtract(player.position());

            if (knockback.lengthSqr() > 0.0001D) {
                Vec3 normalized = knockback.normalize();
                livingEntity.knockback(0.8D + closeness * 0.5D, -normalized.x, -normalized.z);
            }
        }

        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castWaterWall(ServerPlayer player, int depth, int height, int width, int durationTicks) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 look = player.getLookAngle();
        int forwardX = directionSign(look.x);
        int forwardZ = directionSign(look.z);

        if (forwardX == 0 && forwardZ == 0) {
            forwardZ = 1;
        }

        int sideX = -forwardZ;
        int sideZ = forwardX;
        BlockPos base = player.blockPosition().offset(forwardX * 3, 0, forwardZ * 3);
        int left = -(width / 2);
        int placed = 0;

        for (int side = 0; side < width; side++) {
            int sideOffset = left + side;

            for (int thick = 0; thick < depth; thick++) {
                BlockPos columnBase = base.offset(
                        sideX * sideOffset + forwardX * thick,
                        0,
                        sideZ * sideOffset + forwardZ * thick
                );

                for (int y = 0; y < height; y++) {
                    BlockPos pos = columnBase.above(y);
                    BlockState state = serverLevel.getBlockState(pos);

                    if (state.isAir() || state.canBeReplaced() || state.getFluidState().isSource()) {
                        serverLevel.setBlock(pos, ModBlocks.JUTSU_WATER.get().defaultBlockState(), 2);
                        JutsuWaterManager.register(serverLevel, pos, state, durationTicks);
                        placed++;
                    }
                }
            }
        }

        double particleWidth = Math.max(1.0D, width * 0.45D);
        serverLevel.sendParticles(
                ParticleTypes.SPLASH,
                base.getX() + 0.5D,
                base.getY() + height * 0.5D,
                base.getZ() + 0.5D,
                Math.max(45, placed / 2),
                particleWidth,
                height * 0.35D,
                particleWidth,
                0.08D
        );
        serverLevel.playSound(null, base, SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 1.2F, 0.75F);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castEarthWall(ServerPlayer player, int depth, int height, int width, int durationTicks, BlockState wallState) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 look = player.getLookAngle();
        int forwardX = directionSign(look.x);
        int forwardZ = directionSign(look.z);

        if (forwardX == 0 && forwardZ == 0) {
            forwardZ = 1;
        }

        int sideX = -forwardZ;
        int sideZ = forwardX;
        BlockPos base = player.blockPosition().offset(forwardX * 3, 0, forwardZ * 3);
        int left = -(width / 2);
        int placed = 0;

        for (int side = 0; side < width; side++) {
            int sideOffset = left + side;

            for (int thick = 0; thick < depth; thick++) {
                BlockPos columnBase = base.offset(
                        sideX * sideOffset + forwardX * thick,
                        0,
                        sideZ * sideOffset + forwardZ * thick
                );

                for (int y = 0; y < height; y++) {
                    BlockPos pos = columnBase.above(y);
                    BlockState state = serverLevel.getBlockState(pos);

                    if (state.isAir() || state.canBeReplaced() || state.getFluidState().isSource()) {
                        serverLevel.setBlock(pos, wallState, 3);
                        JutsuWaterManager.register(serverLevel, pos, state, wallState, durationTicks);
                        placed++;
                    }
                }
            }
        }

        double particleWidth = Math.max(1.0D, width * 0.45D);
        serverLevel.sendParticles(
                ParticleTypes.POOF,
                base.getX() + 0.5D,
                base.getY() + height * 0.5D,
                base.getZ() + 0.5D,
                Math.max(45, placed / 3),
                particleWidth,
                height * 0.35D,
                particleWidth,
                0.05D
        );
        serverLevel.playSound(null, base, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.35F, 0.65F);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castWaterBlade(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 direction = player.getLookAngle().normalize();
        serverLevel.addFreshEntity(new WaterBladeEntity(serverLevel, player, direction));
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.0F, 1.35F);
        serverLevel.sendParticles(ParticleTypes.SPLASH, player.getX() + direction.x, player.getEyeY(), player.getZ() + direction.z, 24, 0.25D, 0.18D, 0.25D, 0.08D);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castHealingMist(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        double radius = 7.0D;

        for (ServerPlayer nearbyPlayer : serverLevel.getServer().getPlayerList().getPlayers()) {
            if (nearbyPlayer.serverLevel() != serverLevel || nearbyPlayer.distanceToSqr(player) > radius * radius) {
                continue;
            }

            nearbyPlayer.heal(6.0F);
            nearbyPlayer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 8, 1));
        }

        serverLevel.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY() + 1.0D, player.getZ(), 90, radius * 0.45D, 1.0D, radius * 0.45D, 0.08D);
        serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0D, player.getZ(), 28, radius * 0.35D, 0.8D, radius * 0.35D, 0.03D);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castWaterPrison(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        LivingEntity target = findLookTarget(player, 24.0D);

        if (target == null) {
            player.displayClientMessage(ModText.text("message.no_target_in_sight"), true);
            PlayerSkillData.restoreChakra(player, chakraCost);
            return;
        }

        BlockPos center = target.blockPosition().above(1);
        int placed = 0;

        for (int x = -2; x <= 2; x++) {
            for (int y = -1; y <= 3; y++) {
                for (int z = -2; z <= 2; z++) {
                    if (Math.max(Math.abs(x), Math.max(Math.abs(y - 1), Math.abs(z))) < 2) {
                        continue;
                    }

                    BlockPos pos = center.offset(x, y, z);
                    BlockState state = serverLevel.getBlockState(pos);

                    if (state.isAir() || state.canBeReplaced() || state.getFluidState().isSource()) {
                        serverLevel.setBlock(pos, ModBlocks.JUTSU_WATER.get().defaultBlockState(), 2);
                        JutsuWaterManager.register(serverLevel, pos, state, 20 * 10);
                        placed++;
                    }
                }
            }
        }

        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 8, 4));
        serverLevel.sendParticles(ParticleTypes.SPLASH, center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D, Math.max(60, placed), 1.8D, 1.8D, 1.8D, 0.08D);
        serverLevel.playSound(null, center, SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 1.2F, 1.2F);
        player.displayClientMessage(ModText.text("message.jutsu_used_target_locked", displayComponent(), target.getDisplayName()), true);
    }

    private void castEarthArmor(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 20 * 45, 2));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 35, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 8, 0));

        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 1.0D, player.getZ(), 55, 0.55D, 0.8D, 0.55D, 0.08D);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 1.1F, 0.65F);
        }

        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castStonePillar(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 focus = findLookPosition(player, 28.0D);
        BlockPos base = findGround(serverLevel, BlockPos.containing(focus), 8, 8);
        int height = 8;
        int placed = 0;

        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = 0; y < height; y++) {
                    BlockPos pos = base.offset(x, y, z);
                    BlockState state = serverLevel.getBlockState(pos);

                    if (state.isAir() || state.canBeReplaced() || state.getFluidState().isSource()) {
                        BlockState wallState = Blocks.STONE.defaultBlockState();
                        serverLevel.setBlock(pos, wallState, 3);
                        JutsuWaterManager.register(serverLevel, pos, state, wallState, 20 * 20);
                        placed++;
                    }
                }
            }
        }

        AABB liftArea = new AABB(base).inflate(2.0D, height + 1.0D, 2.0D);

        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, liftArea, entity -> entity.isAlive() && entity != player)) {
            target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.75D, 0.0D));
            target.hasImpulse = true;
            target.hurt(serverLevel.damageSources().playerAttack(player), 5.0F);
        }

        serverLevel.sendParticles(ParticleTypes.POOF, base.getX() + 0.5D, base.getY() + height * 0.5D, base.getZ() + 0.5D, Math.max(45, placed / 2), 1.5D, height * 0.35D, 1.5D, 0.08D);
        serverLevel.playSound(null, base, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.35F, 0.6F);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castBoulderShot(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 direction = player.getLookAngle().normalize();
        serverLevel.addFreshEntity(new BoulderShotEntity(serverLevel, player, direction));
        serverLevel.sendParticles(ParticleTypes.POOF, player.getX() + direction.x, player.getEyeY(), player.getZ() + direction.z, 24, 0.3D, 0.2D, 0.3D, 0.06D);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.2F, 0.55F);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castEarthSpike(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 focus = findLookPosition(player, 28.0D);
        BlockPos center = findGround(serverLevel, BlockPos.containing(focus), 8, 8);
        int radius = 5;
        int placed = 0;

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distanceSquared = x * x + z * z;

                if (distanceSquared > radius * radius || (Math.abs(x * 31 + z * 17) % 3 == 1)) {
                    continue;
                }

                int spikeHeight = 2 + Math.abs((x * 13 + z * 7) % 3);

                for (int y = 0; y < spikeHeight; y++) {
                    BlockPos pos = center.offset(x, y, z);
                    BlockState state = serverLevel.getBlockState(pos);

                    if (state.isAir() || state.canBeReplaced() || state.getFluidState().isSource()) {
                        BlockState spikeState = y == spikeHeight - 1 ? Blocks.STONE.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
                        serverLevel.setBlock(pos, spikeState, 3);
                        JutsuWaterManager.register(serverLevel, pos, state, spikeState, 20 * 12);
                        placed++;
                    }
                }
            }
        }

        AABB damageArea = new AABB(center).inflate(radius + 1.0D, 4.0D, radius + 1.0D);

        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, damageArea, entity -> entity.isAlive() && entity != player)) {
            target.hurt(serverLevel.damageSources().playerAttack(player), 12.0F);
            target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.45D, 0.0D));
            target.hasImpulse = true;
        }

        serverLevel.sendParticles(ParticleTypes.POOF, center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D, Math.max(70, placed / 2), radius * 0.55D, 1.2D, radius * 0.55D, 0.09D);
        serverLevel.playSound(null, center, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.4F, 0.65F);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castWindJump(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 look = player.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0D, look.z);

        if (forward.lengthSqr() < 0.0001D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }

        forward = forward.normalize();
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        PlayerMovementInputData.MovementInput input = PlayerMovementInputData.get(player);
        double forwardAxis = (input.forward() ? 1.0D : 0.0D) - (input.backward() ? 1.0D : 0.0D);
        double rightAxis = (input.right() ? 1.0D : 0.0D) - (input.left() ? 1.0D : 0.0D);
        Vec3 dash = forward.scale(forwardAxis).add(right.scale(rightAxis));

        if (dash.lengthSqr() < 0.0001D) {
            dash = forward;
        }

        Vec3 velocity = dash.normalize().scale(2.75D).add(0.0D, 0.16D, 0.0D);
        player.setDeltaMovement(velocity);
        player.hasImpulse = true;
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        serverLevel.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.3D, player.getZ(), 42, 0.55D, 0.22D, 0.55D, 0.12D);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.85F, 1.65F);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castWindSlash(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 direction = player.getLookAngle().normalize();
        serverLevel.addFreshEntity(new WindSlashEntity(serverLevel, player, direction));
        serverLevel.sendParticles(ParticleTypes.CLOUD, player.getX() + direction.x, player.getEyeY(), player.getZ() + direction.z, 24, 0.25D, 0.12D, 0.25D, 0.08D);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.1F, 1.55F);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    /** The jutsu itself for another line's art (OtsutsukiTechniques), which has its own price and requirements. */
    boolean reuse(ServerPlayer player) {
        switch (this) {
            case CHIDORI -> SignatureJutsuManager.startChidori(player);
            case RASENGAN -> SignatureJutsuManager.startRasengan(player);
            case HEALING_MIST -> castHealingMist(player);
            case TORNADO_FIELD -> castTornadoField(player);
            case RINNEGAN_SHINRA_TENSEI_2 -> castShinraTensei(player, 2);
            default -> { return false; }
        }
        ClanJutsuManager.playJutsuSound(player, this);
        return true;
    }

    private void castTornadoField(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 center = findLookPosition(player, 22.0D);
        JutsuEffectManager.startTornado(serverLevel, player, center);
        serverLevel.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 1.0D, center.z, 70, 2.5D, 1.0D, 2.5D, 0.12D);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castShockTouch(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        LivingEntity target = findLookTarget(player, 5.0D);

        if (target == null) {
            player.displayClientMessage(ModText.text("message.no_target_in_reach"), true);
            PlayerSkillData.restoreChakra(player, chakraCost);
            return;
        }

        target.hurt(serverLevel.damageSources().playerAttack(player), 11.0F);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 3, 2));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 3, 0));
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(), 35, 0.45D, 0.55D, 0.45D, 0.16D);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.9F, 1.55F);
        player.displayClientMessage(ModText.text("message.jutsu_used_target_shocked", displayComponent(), target.getDisplayName()), true);
    }

    private void castLightningStrike(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        LivingEntity target = findLookTarget(player, 48.0D);
        Vec3 strikePos = target == null ? findLookPosition(player, 48.0D) : target.position();
        Entity lightning = EntityType.LIGHTNING_BOLT.create(serverLevel);

        if (lightning != null) {
            lightning.moveTo(strikePos.x, strikePos.y, strikePos.z);
            serverLevel.addFreshEntity(lightning);
        }

        AABB damageArea = new AABB(strikePos, strikePos).inflate(4.0D, 4.0D, 4.0D);

        for (LivingEntity livingEntity : serverLevel.getEntitiesOfClass(LivingEntity.class, damageArea, entity -> entity.isAlive() && entity != player)) {
            livingEntity.hurt(serverLevel.damageSources().playerAttack(player), 14.0F);
            livingEntity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 2, 1));
        }

        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, strikePos.x, strikePos.y + 1.0D, strikePos.z, 70, 1.2D, 1.8D, 1.2D, 0.22D);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castThunderAura(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        JutsuEffectManager.startThunderAura(serverLevel, player);
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0D, player.getZ(), 70, 1.2D, 1.0D, 1.2D, 0.18D);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castChibakuTensei(ServerPlayer player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        LivingEntity target = findLookTarget(player, 64.0D);
        Vec3 focus = target == null ? findChibakuFocus(player, 48.0D) : target.position();
        ChibakuTenseiManager.start(serverLevel, player, target, focus, level);
        player.displayClientMessage(target == null
                ? ModText.text("message.jutsu_used", displayComponent())
                : ModText.text("message.jutsu_used_target_locked", displayComponent(), target.getDisplayName()), true);
    }

    private void castShinraTensei(ServerPlayer player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 10, 0));
        ShinraTenseiManager.start(serverLevel, player, level);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castWoodWorldOfTreesWall(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 look = player.getLookAngle();
        int forwardX = directionSign(look.x);
        int forwardZ = directionSign(look.z);

        if (forwardX == 0 && forwardZ == 0) {
            forwardZ = 1;
        }

        boolean xDominant = Math.abs(look.x) > Math.abs(look.z);
        BlockPos center = findGround(serverLevel, player.blockPosition().offset(forwardX * 5, 0, forwardZ * 5), 6, 6);
        int placed = 0;

        for (int side = -7; side <= 7; side++) {
            for (int depth = -1; depth <= 1; depth++) {
                for (int y = 0; y <= 6; y++) {
                    BlockPos pos = xDominant
                            ? center.offset(depth, y, side)
                            : center.offset(side, y, depth);
                    BlockState state = y >= 5 || Math.abs(side) == 7
                            ? persistentLeaves()
                            : Blocks.OAK_LOG.defaultBlockState();

                    if (placeWoodBlock(serverLevel, pos, state)) {
                        placed++;
                    }
                }
            }
        }

        serverLevel.sendParticles(ParticleTypes.COMPOSTER, center.getX() + 0.5D, center.getY() + 3.0D, center.getZ() + 0.5D, Math.max(70, placed / 4), 4.0D, 2.4D, 4.0D, 0.08D);
        serverLevel.playSound(null, center, SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.4F, 0.8F);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castWoodNativity(ServerPlayer player) {
        WoodReleaseManager.startNativity(player);
    }

    private void castWoodTreeBind(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        LivingEntity target = findLookTarget(player, 30.0D);

        if (target == null) {
            player.displayClientMessage(ModText.text("message.no_target_in_sight"), true);
            PlayerSkillData.restoreChakra(player, chakraCost);
            return;
        }

        target.hurt(serverLevel.damageSources().playerAttack(player), 7.0F);
        WoodReleaseManager.startTreeBind(serverLevel, player, target);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.2F, 0.7F);
        player.displayClientMessage(ModText.text("message.jutsu_used_target_bound", displayComponent(), target.getDisplayName()), true);
    }

    private void castWoodClone(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        int activeClones = 0;

        for (Entity entity : serverLevel.getAllEntities()) {
            if (entity instanceof WoodCloneEntity clone
                    && player.getUUID().equals(clone.getOwnerUUID())
                    && clone.isAlive()) {
                activeClones++;
            }
        }

        if (activeClones >= 16) {
            player.displayClientMessage(ModText.text("message.wood_clone_limit", 16), true);
            PlayerSkillData.restoreChakra(player, chakraCost);
            return;
        }

        WoodCloneEntity clone = ModEntities.WOOD_CLONE.get().create(serverLevel);

        if (clone == null) {
            PlayerSkillData.restoreChakra(player, chakraCost);
            return;
        }

        Vec3 side = player.getLookAngle().cross(new Vec3(0.0D, 1.0D, 0.0D));

        if (side.lengthSqr() < 0.0001D) {
            side = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            side = side.normalize();
        }

        clone.moveTo(player.getX() + side.x * 1.6D, player.getY(), player.getZ() + side.z * 1.6D, player.getYRot(), 0.0F);
        clone.tame(player);
        clone.setCustomName(ModText.text("entity.wood_clone.owner", player.getDisplayName()));
        clone.setCustomNameVisible(false);

        if (clone.getAttribute(Attributes.MAX_HEALTH) != null) {
            clone.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(1.0D, player.getMaxHealth() / 8.0D));
        }

        if (clone.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
            clone.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(
                    Math.max(0.125D, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / 8.0D)
            );
        }

        clone.setHealth(clone.getMaxHealth());
        serverLevel.addFreshEntity(clone);
        serverLevel.sendParticles(ParticleTypes.COMPOSTER, clone.getX(), clone.getY() + 0.6D, clone.getZ(), 65, 0.5D, 0.7D, 0.5D, 0.12D);
        serverLevel.playSound(null, clone.blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.1F, 0.75F);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castWoodTallTrees(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos center = findGround(serverLevel, player.blockPosition(), 4, 8);
        int placed = 0;

        for (int i = 0; i < 10; i++) {
            int x = -13 + serverLevel.random.nextInt(27);
            int z = -13 + serverLevel.random.nextInt(27);
            BlockPos base = findGround(serverLevel, center.offset(x, 0, z), 6, 10);
            placed += buildWoodCluster(serverLevel, base, 9 + serverLevel.random.nextInt(7), 2);
        }

        serverLevel.sendParticles(ParticleTypes.COMPOSTER, center.getX() + 0.5D, center.getY() + 2.0D, center.getZ() + 0.5D, Math.max(120, placed / 6), 8.0D, 2.0D, 8.0D, 0.1D);
        serverLevel.playSound(null, center, SoundEvents.AZALEA_PLACE, SoundSource.PLAYERS, 1.5F, 0.75F);
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private void castWoodCuttingTechnique(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        LivingEntity target = findLookTarget(player, 36.0D);

        if (target == null) {
            player.displayClientMessage(ModText.text("message.no_target_in_sight"), true);
            PlayerSkillData.restoreChakra(player, chakraCost);
            return;
        }

        CuttingWoodProjectileEntity projectile = new CuttingWoodProjectileEntity(serverLevel, player, target);
        serverLevel.addFreshEntity(projectile);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.displayClientMessage(ModText.text("message.jutsu_used_target", displayComponent(), target.getDisplayName()), true);
    }

    private void castWoodFourPillarPrison(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        LivingEntity target = findLookTarget(player, 34.0D);

        if (target == null) {
            player.displayClientMessage(ModText.text("message.no_target_in_sight"), true);
            PlayerSkillData.restoreChakra(player, chakraCost);
            return;
        }

        BlockPos center = target.blockPosition();
        int placed = placeFilledWoodSphere(serverLevel, center.above(2), 5);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 9, 6));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 6, 1));
        target.setDeltaMovement(0.0D, Math.min(0.0D, target.getDeltaMovement().y), 0.0D);
        target.hasImpulse = true;

        serverLevel.sendParticles(
                ParticleTypes.COMPOSTER,
                center.getX() + 0.5D,
                center.getY() + 2.0D,
                center.getZ() + 0.5D,
                Math.min(240, Math.max(80, placed / 3)),
                3.8D,
                3.8D,
                3.8D,
                0.1D
        );
        serverLevel.playSound(null, center, SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.4F, 0.65F);
        player.displayClientMessage(ModText.text("message.jutsu_used_target_imprisoned", displayComponent(), target.getDisplayName()), true);
    }

    private void castWoodDragon(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        LivingEntity target = findLookTarget(player, 44.0D);
        Vec3 direction = target == null
                ? player.getLookAngle()
                : target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D).subtract(player.getEyePosition());
        WoodDragonProjectileEntity dragon = new WoodDragonProjectileEntity(serverLevel, player, direction);
        serverLevel.addFreshEntity(dragon);
        serverLevel.playSound(
                null,
                player.blockPosition(),
                SoundEvents.ENDER_DRAGON_GROWL,
                SoundSource.PLAYERS,
                0.8F,
                1.45F
        );
        player.displayClientMessage(ModText.text("message.jutsu_used", displayComponent()), true);
    }

    private static BlockState persistentLeaves() {
        return Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, Boolean.TRUE);
    }

    private static boolean placeWoodBlock(ServerLevel level, BlockPos pos, BlockState placedState) {
        if (!level.isInWorldBounds(pos)) {
            return false;
        }

        BlockState currentState = level.getBlockState(pos);

        if (currentState.isAir() || currentState.canBeReplaced() || currentState.getFluidState().isSource()) {
            level.setBlock(pos, placedState, 3);
            return true;
        }

        return false;
    }

    private static int buildWoodCluster(ServerLevel level, BlockPos base, int height, int radius) {
        int placed = 0;
        BlockState log = Blocks.OAK_LOG.defaultBlockState();

        for (int y = 0; y < height; y++) {
            int swayX = (y % 4 == 0) ? level.random.nextInt(3) - 1 : 0;
            int swayZ = (y % 5 == 0) ? level.random.nextInt(3) - 1 : 0;

            for (int x = 0; x < radius; x++) {
                for (int z = 0; z < radius; z++) {
                    if (placeWoodBlock(level, base.offset(x + swayX, y, z + swayZ), log)) {
                        placed++;
                    }
                }
            }
        }

        placed += placeLeafBlob(level, base.offset(radius / 2, height, radius / 2), Math.max(2, radius + 2));
        return placed;
    }

    private static int placeLeafBlob(ServerLevel level, BlockPos center, int radius) {
        int placed = 0;
        int radiusSquared = radius * radius;
        BlockState leaves = persistentLeaves();

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    int distanceSquared = x * x + y * y + z * z;

                    if (distanceSquared > radiusSquared || (distanceSquared > radiusSquared - 3 && level.random.nextBoolean())) {
                        continue;
                    }

                    if (placeWoodBlock(level, center.offset(x, y, z), leaves)) {
                        placed++;
                    }
                }
            }
        }

        return placed;
    }

    private static int placeWoodCage(ServerLevel level, BlockPos center, int radius, int height, boolean capped) {
        int placed = 0;
        BlockPos base = center.below();
        BlockState log = Blocks.OAK_LOG.defaultBlockState();

        for (int y = 0; y <= height; y++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    boolean wall = Math.abs(x) == radius || Math.abs(z) == radius;
                    boolean floor = y == 0;
                    boolean roof = capped && y == height;

                    if (!wall && !floor && !roof) {
                        continue;
                    }

                    if (placeWoodBlock(level, base.offset(x, y, z), log)) {
                        placed++;
                    }
                }
            }
        }

        placed += placeLeafBlob(level, base.above(height + 1), Math.max(2, radius));
        return placed;
    }

    private static int placeFilledWoodSphere(ServerLevel level, BlockPos center, int radius) {
        int placed = 0;
        BlockState oakWood = Blocks.OAK_WOOD.defaultBlockState();
        int radiusSquared = radius * radius;

        for (int y = -radius; y <= radius; y++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z > radiusSquared) {
                        continue;
                    }

                    BlockPos pos = center.offset(x, y, z);
                    BlockState current = level.getBlockState(pos);

                    if (level.isInWorldBounds(pos) && current.getDestroySpeed(level, pos) >= 0.0F) {
                        level.setBlock(pos, oakWood, 3);
                        placed++;
                    }
                }
            }
        }

        return placed;
    }

    private static Vec3 findLookPosition(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult blockHit = player.level().clip(new ClipContext(
                eye,
                end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));

        if (blockHit.getType() != HitResult.Type.MISS) {
            return blockHit.getLocation();
        }

        return end;
    }

    private static BlockPos findGround(ServerLevel level, BlockPos origin, int above, int below) {
        for (int y = above; y >= -below; y--) {
            BlockPos pos = origin.offset(0, y, 0);
            BlockState state = level.getBlockState(pos);
            BlockState belowState = level.getBlockState(pos.below());

            if ((state.isAir() || state.canBeReplaced() || state.getFluidState().isSource())
                    && !belowState.isAir()
                    && belowState.isSolidRender(level, pos.below())) {
                return pos;
            }
        }

        return origin;
    }

    private static int directionSign(double value) {
        if (value > 0.35D) {
            return 1;
        }

        if (value < -0.35D) {
            return -1;
        }

        return 0;
    }

    private static BlockPos findFirePlacement(ServerLevel level, BlockPos basePos) {
        for (int yOffset = 2; yOffset >= -2; yOffset--) {
            BlockPos pos = basePos.offset(0, yOffset, 0);
            BlockState state = level.getBlockState(pos);
            BlockState below = level.getBlockState(pos.below());

            if ((state.isAir() || state.canBeReplaced()) && !below.isAir() && !below.is(Blocks.FIRE)) {
                return pos;
            }
        }

        return null;
    }

    private static LivingEntity findLookTarget(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult blockHit = player.level().clip(new ClipContext(
                eye,
                end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));

        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }

        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0D);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player.level(),
                player,
                eye,
                end,
                searchBox,
                entity -> isValidFireTarget(player, entity)
        );

        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity livingEntity) {
            return livingEntity;
        }

        return null;
    }

    private static Vec3 findChibakuFocus(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult blockHit = player.level().clip(new ClipContext(
                eye,
                end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));

        if (blockHit.getType() != HitResult.Type.MISS) {
            return blockHit.getLocation();
        }

        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);

        if (horizontal.lengthSqr() < 0.0001D) {
            horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        }

        return player.position().add(horizontal.normalize().scale(16.0D));
    }

    private static boolean isValidFireTarget(ServerPlayer player, Entity entity) {
        return entity instanceof LivingEntity livingEntity
                && livingEntity.isAlive()
                && livingEntity != player
                && !livingEntity.isSpectator();
    }

    public static JutsuType fromKey(String key) {
        for (JutsuType jutsuType : values()) {
            if (jutsuType.key.equals(key)) {
                return jutsuType;
            }
        }

        return null;
    }

    public boolean isClanJutsu() {
        return key.startsWith("kurama_")
                || key.startsWith("yamanaka_")
                || key.startsWith("hyuuga_")
                || key.startsWith("uchiha_")
                || key.startsWith("uzumaki_")
                || key.startsWith("otsutsuki_")
                || key.startsWith("palestine_")
                || key.startsWith("china_")
                || key.startsWith("turk_")
                || key.startsWith("english_")
                || key.startsWith("germany_")
                || key.startsWith("russia_")
                || key.startsWith("spain_")
                || key.startsWith("nara_")
                || key.startsWith("aburame_")
                || key.startsWith("deidara_")
                || key.startsWith("sewish_");
    }
}
