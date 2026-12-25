package org.narutoshinobinations.mod;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, NarutoShinobiNationsMod.MOD_ID);

    public static final RegistryObject<EntityType<JuubiOrbEntity>> JUUBI_ORB = ENTITY_TYPES.register(
            "juubi_orb", () -> EntityType.Builder.<JuubiOrbEntity>of(JuubiOrbEntity::new, MobCategory.MISC)
                    .sized(.25F, .25F).clientTrackingRange(96).updateInterval(1).fireImmune().noSave()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":juubi_orb"));

    public static final RegistryObject<EntityType<BijuuEntity>> BIJUU = ENTITY_TYPES.register(
            "bijuu",
            () -> EntityType.Builder.<BijuuEntity>of(BijuuEntity::new, MobCategory.MONSTER)
                    .sized(10.6F, 7.8F).clientTrackingRange(256).updateInterval(1).fireImmune()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":bijuu")
    );

    public static final RegistryObject<EntityType<BijuuBombEntity>> BIJUU_BOMB = ENTITY_TYPES.register(
            "bijuu_bomb",
            () -> EntityType.Builder.<BijuuBombEntity>of(BijuuBombEntity::new, MobCategory.MISC)
                    .sized(2.2F, 2.2F).clientTrackingRange(192).updateInterval(1).fireImmune()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":bijuu_bomb")
    );

    /** A thrown Smoke Bomb or Chakra Suppressing Dust (AlchemyThrown). */
    public static final RegistryObject<EntityType<AlchemyThrown.ThrownPillEntity>> THROWN_PILL = ENTITY_TYPES.register(
            "thrown_pill",
            () -> EntityType.Builder.<AlchemyThrown.ThrownPillEntity>of(AlchemyThrown.ThrownPillEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("thrown_pill"));

    public static final RegistryObject<EntityType<HomingFireballEntity>> HOMING_FIREBALL = ENTITY_TYPES.register(
            "homing_fireball",
            () -> EntityType.Builder.<HomingFireballEntity>of(HomingFireballEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":homing_fireball")
    );

    public static final RegistryObject<EntityType<FireDragonProjectileEntity>> FIRE_DRAGON_PROJECTILE = ENTITY_TYPES.register(
            "fire_dragon_projectile",
            () -> EntityType.Builder.<FireDragonProjectileEntity>of(FireDragonProjectileEntity::new, MobCategory.MISC)
                    .sized(0.9F, 0.9F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":fire_dragon_projectile")
    );

    public static final RegistryObject<EntityType<FireNovaShardEntity>> FIRE_NOVA_SHARD = ENTITY_TYPES.register(
            "fire_nova_shard",
            () -> EntityType.Builder.<FireNovaShardEntity>of(FireNovaShardEntity::new, MobCategory.MISC)
                    .sized(0.7F, 0.7F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":fire_nova_shard")
    );

    public static final RegistryObject<EntityType<DaytimeTigerEntity>> DAYTIME_TIGER = ENTITY_TYPES.register(
            "daytime_tiger",
            () -> EntityType.Builder.<DaytimeTigerEntity>of(DaytimeTigerEntity::new, MobCategory.MISC)
                    .sized(2.5F, 2.5F).clientTrackingRange(128).updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":daytime_tiger")
    );

    public static final RegistryObject<EntityType<LeafDragonGodEntity>> LEAF_DRAGON_GOD = ENTITY_TYPES.register(
            "leaf_dragon_god",
            () -> EntityType.Builder.<LeafDragonGodEntity>of(LeafDragonGodEntity::new, MobCategory.MISC)
                    .sized(6.0F, 6.0F).clientTrackingRange(128).updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":leaf_dragon_god")
    );

    public static final RegistryObject<EntityType<NightGuyEntity>> NIGHT_GUY = ENTITY_TYPES.register(
            "night_guy",
            () -> EntityType.Builder.<NightGuyEntity>of(NightGuyEntity::new, MobCategory.MISC)
                    .sized(12.0F, 12.0F).clientTrackingRange(192).updateInterval(1).fireImmune()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":night_guy")
    );

    public static final RegistryObject<EntityType<WaterBladeEntity>> WATER_BLADE = ENTITY_TYPES.register(
            "water_blade",
            () -> EntityType.Builder.<WaterBladeEntity>of(WaterBladeEntity::new, MobCategory.MISC)
                    .sized(0.7F, 0.7F)
                    .clientTrackingRange(80)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":water_blade")
    );

    public static final RegistryObject<EntityType<WindSlashEntity>> WIND_SLASH = ENTITY_TYPES.register(
            "wind_slash",
            () -> EntityType.Builder.<WindSlashEntity>of(WindSlashEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F)
                    .clientTrackingRange(80)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":wind_slash")
    );

    public static final RegistryObject<EntityType<BoulderShotEntity>> BOULDER_SHOT = ENTITY_TYPES.register(
            "boulder_shot",
            () -> EntityType.Builder.<BoulderShotEntity>of(BoulderShotEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(80)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":boulder_shot")
    );

    public static final RegistryObject<EntityType<NinjaToolProjectileEntity>> NINJA_TOOL_PROJECTILE = ENTITY_TYPES.register(
            "ninja_tool_projectile",
            () -> EntityType.Builder.<NinjaToolProjectileEntity>of(NinjaToolProjectileEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(80)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":ninja_tool_projectile")
    );

    public static final RegistryObject<EntityType<FlyingRaijinKunaiEntity>> FLYING_RAIJIN_KUNAI = ENTITY_TYPES.register(
            "flying_raijin_kunai",
            () -> EntityType.Builder.<FlyingRaijinKunaiEntity>of(FlyingRaijinKunaiEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":flying_raijin_kunai")
    );

    public static final RegistryObject<EntityType<WoodCloneEntity>> WOOD_CLONE = ENTITY_TYPES.register(
            "wood_clone",
            () -> EntityType.Builder.<WoodCloneEntity>of(WoodCloneEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(96)
                    .updateInterval(2)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":wood_clone")
    );

    public static final RegistryObject<EntityType<WoodDragonProjectileEntity>> WOOD_DRAGON_PROJECTILE = ENTITY_TYPES.register(
            "wood_dragon_projectile",
            () -> EntityType.Builder.<WoodDragonProjectileEntity>of(WoodDragonProjectileEntity::new, MobCategory.MISC)
                    .sized(1.4F, 1.4F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":wood_dragon_projectile")
    );

    public static final RegistryObject<EntityType<CuttingWoodProjectileEntity>> CUTTING_WOOD_PROJECTILE = ENTITY_TYPES.register(
            "cutting_wood_projectile",
            () -> EntityType.Builder.<CuttingWoodProjectileEntity>of(CuttingWoodProjectileEntity::new, MobCategory.MISC)
                    .sized(0.45F, 0.45F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":cutting_wood_projectile")
    );

    public static final RegistryObject<EntityType<ClanProjectileEntity>> CLAN_PROJECTILE = ENTITY_TYPES.register(
            "clan_projectile",
            () -> EntityType.Builder.<ClanProjectileEntity>of(ClanProjectileEntity::new, MobCategory.MISC)
                    .sized(0.45F, 0.45F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":clan_projectile")
    );

    public static final RegistryObject<EntityType<MirageCloneEntity>> MIRAGE_CLONE = ENTITY_TYPES.register(
            "mirage_clone",
            () -> EntityType.Builder.<MirageCloneEntity>of(MirageCloneEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":mirage_clone")
    );

    public static final RegistryObject<EntityType<AsenaWolfEntity>> ASENA_WOLF = ENTITY_TYPES.register(
            "asena_wolf",
            () -> EntityType.Builder.<AsenaWolfEntity>of(AsenaWolfEntity::new, MobCategory.MISC)
                    .sized(1.8F, 1.55F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .fireImmune()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":asena_wolf")
    );

    /** The sage beasts, one entity type for each kind. */
    public static final java.util.Map<SageBeastEntity.Kind, RegistryObject<EntityType<SageBeastEntity>>> SAGE_BEASTS =
            new java.util.EnumMap<>(SageBeastEntity.Kind.class);

    static {
        for (SageBeastEntity.Kind kind : SageBeastEntity.Kind.values()) {
            SAGE_BEASTS.put(kind, ENTITY_TYPES.register(kind.key(),
                    () -> EntityType.Builder.<SageBeastEntity>of((type, level) -> new SageBeastEntity(type, level, kind), MobCategory.CREATURE)
                            .sized(kind.width(), kind.height()).clientTrackingRange(128).updateInterval(2)
                            .build(NarutoShinobiNationsMod.MOD_ID + ":" + kind.key())));
        }
    }

    public static final RegistryObject<EntityType<WhiteHartEntity>> WHITE_HART = ENTITY_TYPES.register(
            "white_hart",
            () -> EntityType.Builder.<WhiteHartEntity>of(WhiteHartEntity::new, MobCategory.CREATURE)
                    .sized(1.4F, 2.2F).clientTrackingRange(128).updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":white_hart")
    );

    public static final RegistryObject<EntityType<MorozBearEntity>> MOROZ_BEAR = ENTITY_TYPES.register(
            "moroz_bear",
            () -> EntityType.Builder.<MorozBearEntity>of(MorozBearEntity::new, MobCategory.CREATURE)
                    .sized(1.4F, 1.4F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":moroz_bear")
    );

    public static final RegistryObject<EntityType<EnkiduEntity>> ENKIDU = ENTITY_TYPES.register(
            "enkidu",
            () -> EntityType.Builder.<EnkiduEntity>of(EnkiduEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 2.1F)
                    .clientTrackingRange(10)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":enkidu")
    );

    public static final RegistryObject<EntityType<ChinaCelestialDragonEntity>> CHINA_CELESTIAL_DRAGON = ENTITY_TYPES.register(
            "china_celestial_dragon",
            () -> EntityType.Builder.<ChinaCelestialDragonEntity>of(ChinaCelestialDragonEntity::new, MobCategory.MISC)
                    .sized(4.5F, 3.0F)
                    .clientTrackingRange(160)
                    .updateInterval(1)
                    .fireImmune()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":china_celestial_dragon")
    );

    public static final RegistryObject<EntityType<ShinobiCivilianEntity>> SHINOBI_CIVILIAN = ENTITY_TYPES.register(
            "shinobi_civilian",
            () -> EntityType.Builder.of(ShinobiCivilianEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)   // chunks, like a vanilla villager
                    .updateInterval(3)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":shinobi_civilian")
    );

    public static final RegistryObject<EntityType<NarutoNpcEntity>> NARUTO_NPC = ENTITY_TYPES.register(
            "naruto_npc",
            () -> EntityType.Builder.of(NarutoNpcEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(96)
                    .updateInterval(2)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":naruto_npc")
    );

    public static final RegistryObject<EntityType<NinjaTechniqueProjectileEntity>> NINJA_TECHNIQUE = ENTITY_TYPES.register(
            "ninja_technique",
            () -> EntityType.Builder.<NinjaTechniqueProjectileEntity>of(NinjaTechniqueProjectileEntity::new, MobCategory.MISC)
                    .sized(0.55F, 0.55F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":ninja_technique")
    );

    public static final RegistryObject<EntityType<NarutoJutsuFxEntity>> NARUTO_JUTSU_FX = ENTITY_TYPES.register(
            "naruto_jutsu_fx",
            () -> EntityType.Builder.<NarutoJutsuFxEntity>of(NarutoJutsuFxEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":naruto_jutsu_fx")
    );

    public static final RegistryObject<EntityType<SasukeJutsuFxEntity>> SASUKE_JUTSU_FX = ENTITY_TYPES.register(
            "sasuke_jutsu_fx",
            () -> EntityType.Builder.<SasukeJutsuFxEntity>of(SasukeJutsuFxEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":sasuke_jutsu_fx")
    );

    public static final RegistryObject<EntityType<SusanooEntity>> SUSANOO = ENTITY_TYPES.register(
            "susanoo",
            () -> EntityType.Builder.<SusanooEntity>of(SusanooEntity::new, MobCategory.MISC)
                    .sized(7.0F, 11.0F)
                    .clientTrackingRange(192)
                    .updateInterval(1)
                    .fireImmune()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":susanoo")
    );

    public static final RegistryObject<EntityType<SakuraJutsuFxEntity>> SAKURA_JUTSU_FX = ENTITY_TYPES.register(
            "sakura_jutsu_fx",
            () -> EntityType.Builder.<SakuraJutsuFxEntity>of(SakuraJutsuFxEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":sakura_jutsu_fx")
    );

    public static final RegistryObject<EntityType<KakashiJutsuFxEntity>> KAKASHI_JUTSU_FX = ENTITY_TYPES.register(
            "kakashi_jutsu_fx",
            () -> EntityType.Builder.<KakashiJutsuFxEntity>of(KakashiJutsuFxEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":kakashi_jutsu_fx")
    );

    public static final RegistryObject<EntityType<MinatoJutsuFxEntity>> MINATO_JUTSU_FX = ENTITY_TYPES.register(
            "minato_jutsu_fx",
            () -> EntityType.Builder.<MinatoJutsuFxEntity>of(MinatoJutsuFxEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":minato_jutsu_fx")
    );

    public static final RegistryObject<EntityType<TsunadeJutsuFxEntity>> TSUNADE_JUTSU_FX = ENTITY_TYPES.register(
            "tsunade_jutsu_fx",
            () -> EntityType.Builder.<TsunadeJutsuFxEntity>of(TsunadeJutsuFxEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":tsunade_jutsu_fx")
    );

    public static final RegistryObject<EntityType<JiraiyaJutsuFxEntity>> JIRAIYA_JUTSU_FX = ENTITY_TYPES.register(
            "jiraiya_jutsu_fx",
            () -> EntityType.Builder.<JiraiyaJutsuFxEntity>of(JiraiyaJutsuFxEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":jiraiya_jutsu_fx")
    );

    public static final RegistryObject<EntityType<HinataJutsuFxEntity>> HINATA_JUTSU_FX = ENTITY_TYPES.register(
            "hinata_jutsu_fx",
            () -> EntityType.Builder.<HinataJutsuFxEntity>of(HinataJutsuFxEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":hinata_jutsu_fx")
    );

    public static final RegistryObject<EntityType<RosterJutsuFxEntity>> ROSTER_JUTSU_FX = ENTITY_TYPES.register(
            "roster_jutsu_fx",
            () -> EntityType.Builder.<RosterJutsuFxEntity>of(RosterJutsuFxEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .build(NarutoShinobiNationsMod.MOD_ID + ":roster_jutsu_fx")
    );

    public static final RegistryObject<EntityType<TrueSeveralThousandHandsEntity>> TRUE_SEVERAL_THOUSAND_HANDS =
            ENTITY_TYPES.register(
                    "true_several_thousand_hands",
                    () -> EntityType.Builder.<TrueSeveralThousandHandsEntity>of(
                                    TrueSeveralThousandHandsEntity::new,
                                    MobCategory.MISC
                            )
                            .sized(80.0F, 130.0F)
                            .clientTrackingRange(512)
                            .updateInterval(1)
                            .fireImmune()
                            .build(NarutoShinobiNationsMod.MOD_ID + ":true_several_thousand_hands")
            );

    public static final RegistryObject<EntityType<WoodHumanEntity>> WOOD_HUMAN = ENTITY_TYPES.register("wood_human",
            () -> EntityType.Builder.<WoodHumanEntity>of(WoodHumanEntity::new,MobCategory.MISC)
                    .sized(12,29).clientTrackingRange(128).updateInterval(1).fireImmune().build(NarutoShinobiNationsMod.MOD_ID+":wood_human"));
    public static final RegistryObject<EntityType<WoodHumanDragonEntity>> WOOD_HUMAN_DRAGON = ENTITY_TYPES.register("wood_human_dragon",
            () -> EntityType.Builder.<WoodHumanDragonEntity>of(WoodHumanDragonEntity::new,MobCategory.MISC)
                    .sized(2,2).clientTrackingRange(128).updateInterval(1).fireImmune().build(NarutoShinobiNationsMod.MOD_ID+":wood_human_dragon"));

    public static final RegistryObject<EntityType<ChibakuDebrisEntity>> CHIBAKU_DEBRIS = ENTITY_TYPES.register("chibaku_debris",
            () -> EntityType.Builder.<ChibakuDebrisEntity>of(ChibakuDebrisEntity::new, MobCategory.MISC)
                    .sized(1, 1).clientTrackingRange(16).updateInterval(1).fireImmune().noSave()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":chibaku_debris"));
    public static final RegistryObject<EntityType<ShibukiBlastEntity>> SHIBUKI_BLAST = ENTITY_TYPES.register("shibuki_blast",
            () -> EntityType.Builder.<ShibukiBlastEntity>of(ShibukiBlastEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(20).fireImmune().noSave()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":shibuki_blast"));
    public static final RegistryObject<EntityType<NuibariNeedleEntity>> NUIBARI_NEEDLE = ENTITY_TYPES.register("nuibari_needle",
            () -> EntityType.Builder.<NuibariNeedleEntity>of(NuibariNeedleEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(10).updateInterval(1).fireImmune().noSave()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":nuibari_needle"));
    public static final RegistryObject<EntityType<ChibakuCoreEntity>> CHIBAKU_CORE = ENTITY_TYPES.register("chibaku_core",
            () -> EntityType.Builder.<ChibakuCoreEntity>of(ChibakuCoreEntity::new, MobCategory.MISC)
                    .sized(1, 1).clientTrackingRange(16).updateInterval(1).fireImmune().noSave()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":chibaku_core"));
    public static final RegistryObject<EntityType<AburameInsectDomeEntity>> ABURAME_INSECT_DOME = ENTITY_TYPES.register("aburame_insect_dome",
            () -> EntityType.Builder.<AburameInsectDomeEntity>of(AburameInsectDomeEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).noSave()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":aburame_insect_dome"));
    public static final RegistryObject<EntityType<AburameSwarmEntity>> ABURAME_SWARM = ENTITY_TYPES.register("aburame_swarm",
            () -> EntityType.Builder.<AburameSwarmEntity>of(AburameSwarmEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).noSave()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":aburame_swarm"));
    public static final RegistryObject<EntityType<YamanakaSpiritEntity>> YAMANAKA_SPIRIT = ENTITY_TYPES.register("yamanaka_spirit",
            () -> EntityType.Builder.<YamanakaSpiritEntity>of(YamanakaSpiritEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":yamanaka_spirit"));
    public static final RegistryObject<EntityType<NaraShadowEntity>> NARA_SHADOW = ENTITY_TYPES.register("nara_shadow",
            () -> EntityType.Builder.<NaraShadowEntity>of(NaraShadowEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.1F).clientTrackingRange(8).updateInterval(1).fireImmune().noSave()
                    .build(NarutoShinobiNationsMod.MOD_ID + ":nara_shadow"));
    public static final RegistryObject<EntityType<JutsuModelEntity>> JUTSU_MODEL = ENTITY_TYPES.register("jutsu_model",
            () -> EntityType.Builder.<JutsuModelEntity>of(JutsuModelEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .clientTrackingRange(128).updateInterval(1).noSave().build(NarutoShinobiNationsMod.MOD_ID + ":jutsu_model"));   // the great sanctuary's arches stand far off
    /** Deidara's clay owl and C2 dragon: real mounts (ClayMountEntity). */
    public static final RegistryObject<EntityType<ClayMountEntity>> CLAY_MOUNT = ENTITY_TYPES.register("clay_mount",
            () -> EntityType.Builder.<ClayMountEntity>of(ClayMountEntity::new, MobCategory.MISC).sized(2.6F, 1.8F)
                    .clientTrackingRange(10).updateInterval(1).build(NarutoShinobiNationsMod.MOD_ID + ":clay_mount"));   // a player's mount is saved

    /** A clan shinobi's body for a minute after death (PLAN_SIMYA_DNA.md). */
    public static final RegistryObject<EntityType<CorpseEntity>> CORPSE = ENTITY_TYPES.register("corpse",
            () -> EntityType.Builder.<CorpseEntity>of(CorpseEntity::new, MobCategory.MISC).sized(1.4F, 0.5F)
                    .clientTrackingRange(8).updateInterval(5).noSave().build(NarutoShinobiNationsMod.MOD_ID + ":corpse"));

    private ModEntities() {
    }
}
