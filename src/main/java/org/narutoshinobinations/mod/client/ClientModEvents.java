package org.narutoshinobinations.mod.client;

import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ModBlocks;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.ModParticles;
import org.narutoshinobinations.mod.ModItems;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientModEvents {
    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new NpcJutsuModelRegistry());
    }

    /** Blood, essence and serum take their clan's colour on the liquid layer (layer1). */
    @SubscribeEvent
    public static void registerItemColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer != 1 ? -1 : org.narutoshinobinations.mod.GeneticData.color(stack.hasTag()
                        ? org.narutoshinobinations.mod.ShinobiClan.fromKey(stack.getTag().getString("Clan")) : null),
                ModItems.BLOOD_SAMPLE.get(), ModItems.DNA_ESSENCE.get(), ModItems.DNA_SERUM.get());
        event.register(org.narutoshinobinations.mod.ArmorClothItem::color, ModItems.ARMOR_CLOTH.get());
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(SkillKeyMappings.OPEN_ADMIN_PANEL);
        event.register(SkillKeyMappings.OPEN_SKILLS);
        event.register(SkillKeyMappings.PREVIOUS_JUTSU_SLOT);
        event.register(SkillKeyMappings.NEXT_JUTSU_SLOT);
        event.register(SkillKeyMappings.EYE_ACTION);
        event.register(SkillKeyMappings.EYE_ALIGNMENT);
        event.register(SkillKeyMappings.WORKFORCE);
        event.register(SkillKeyMappings.CHAKRA_WALK);
        event.register(SkillKeyMappings.OPEN_SQUAD_COMMAND);
        event.register(SkillKeyMappings.SUSANOO);
        event.register(SkillKeyMappings.SAGE);
        event.register(SkillKeyMappings.YAMANAKA_RETURN);
        event.register(SkillKeyMappings.SQUAD_ORDERS);
        event.register(SkillKeyMappings.FLYING_RAIJIN);
        event.register(SkillKeyMappings.SIX_PATHS);
        event.register(SkillKeyMappings.COMBO_DASH);
        event.register(SkillKeyMappings.COMBO_LOW);
        event.register(SkillKeyMappings.COMBO_ART);
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.JUUBI_ORB.get(), JuubiOrbRenderer::new);
        event.registerEntityRenderer(ModEntities.JUTSU_MODEL.get(), JutsuModelRenderer::new);
        event.registerEntityRenderer(ModEntities.CLAY_MOUNT.get(), ClayMountRenderer::new);
        event.registerEntityRenderer(ModEntities.CORPSE.get(), CorpseRenderer::new);
        event.registerEntityRenderer(ModEntities.BIJUU.get(), BijuuRenderer::new);
        event.registerEntityRenderer(ModEntities.BIJUU_BOMB.get(), BijuuBombRenderer::new);
        event.registerEntityRenderer(ModEntities.HOMING_FIREBALL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.THROWN_PILL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.FIRE_DRAGON_PROJECTILE.get(), FireDragonProjectileRenderer::new);
        event.registerEntityRenderer(ModEntities.FIRE_NOVA_SHARD.get(), FireNovaShardRenderer::new);
        event.registerEntityRenderer(ModEntities.WATER_BLADE.get(), ParticleOnlyEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.WIND_SLASH.get(), ParticleOnlyEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.BOULDER_SHOT.get(), ParticleOnlyEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.NINJA_TOOL_PROJECTILE.get(), NinjaToolProjectileRenderer::new);
        event.registerEntityRenderer(ModEntities.FLYING_RAIJIN_KUNAI.get(), FlyingRaijinKunaiRenderer::new);
        event.registerEntityRenderer(ModEntities.WOOD_CLONE.get(), WoodCloneRenderer::new);
        event.registerEntityRenderer(ModEntities.WOOD_DRAGON_PROJECTILE.get(), WoodDragonRenderer::new);
        event.registerEntityRenderer(ModEntities.CUTTING_WOOD_PROJECTILE.get(), CuttingWoodProjectileRenderer::new);
        event.registerEntityRenderer(ModEntities.CLAN_PROJECTILE.get(), ClanProjectileRenderer::new);
        event.registerEntityRenderer(ModEntities.MIRAGE_CLONE.get(), MirageCloneRenderer::new);
        event.registerEntityRenderer(ModEntities.ASENA_WOLF.get(), AsenaWolfRenderer::new);
        event.registerEntityRenderer(ModEntities.WHITE_HART.get(), context -> new NationBeastRenderer<>(context, "nation_en_hart", 0.2F, 0.8F));
        ModEntities.SAGE_BEASTS.forEach((kind, type) -> event.registerEntityRenderer(type.get(), context -> new SageBeastRenderer(context, kind)));
        event.registerEntityRenderer(ModEntities.MOROZ_BEAR.get(), context -> new NationBeastRenderer<>(context, "nation_ru_bear", 0.21F, 0.9F));
        event.registerEntityRenderer(ModEntities.ENKIDU.get(), context -> new NationBeastRenderer<>(context, "nation_iq_enkidu", 0.36F, 0.5F));
        event.registerEntityRenderer(ModEntities.CHINA_CELESTIAL_DRAGON.get(), context -> new NationBeastRenderer<>(context, "nation_cn_celestial", 0.5F, 3.0F));
        event.registerEntityRenderer(ModEntities.NARUTO_NPC.get(), NarutoNpcRenderer::new);
        event.registerEntityRenderer(ModEntities.SHINOBI_CIVILIAN.get(), ShinobiCivilianRenderer::new);
        event.registerEntityRenderer(ModEntities.NINJA_TECHNIQUE.get(), NinjaTechniqueProjectileRenderer::new);
        event.registerEntityRenderer(ModEntities.NARUTO_JUTSU_FX.get(), NarutoJutsuFxRenderer::new);
        event.registerEntityRenderer(ModEntities.SASUKE_JUTSU_FX.get(), SasukeJutsuFxRenderer::new);
        event.registerEntityRenderer(ModEntities.SUSANOO.get(), SusanooAvatarRenderer::new);
        event.registerEntityRenderer(ModEntities.WOOD_HUMAN.get(), WoodHumanRenderer::new);
        event.registerEntityRenderer(ModEntities.WOOD_HUMAN_DRAGON.get(), WoodHumanDragonRenderer::new);
        event.registerEntityRenderer(ModEntities.CHIBAKU_DEBRIS.get(), ChibakuDebrisRenderer::new);
        event.registerEntityRenderer(ModEntities.CHIBAKU_CORE.get(), ChibakuCoreRenderer::new);
        event.registerEntityRenderer(ModEntities.SHIBUKI_BLAST.get(), ShibukiBlastRenderer::new);
        event.registerEntityRenderer(ModEntities.NUIBARI_NEEDLE.get(), NuibariNeedleRenderer::new);
        event.registerEntityRenderer(ModEntities.NARA_SHADOW.get(), NaraShadowRenderer::new);
        event.registerEntityRenderer(ModEntities.ABURAME_INSECT_DOME.get(), AburameInsectDomeRenderer::new);
        event.registerEntityRenderer(ModEntities.ABURAME_SWARM.get(), AburameSwarmRenderer::new);
        event.registerEntityRenderer(ModEntities.YAMANAKA_SPIRIT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.SAKURA_JUTSU_FX.get(), SakuraJutsuFxRenderer::new);
        event.registerEntityRenderer(ModEntities.KAKASHI_JUTSU_FX.get(), KakashiJutsuFxRenderer::new);
        event.registerEntityRenderer(ModEntities.MINATO_JUTSU_FX.get(), MinatoJutsuFxRenderer::new);
        event.registerEntityRenderer(ModEntities.TSUNADE_JUTSU_FX.get(), TsunadeJutsuFxRenderer::new);
        event.registerEntityRenderer(ModEntities.JIRAIYA_JUTSU_FX.get(), JiraiyaJutsuFxRenderer::new);
        event.registerEntityRenderer(ModEntities.HINATA_JUTSU_FX.get(), HinataJutsuFxRenderer::new);
        event.registerEntityRenderer(ModEntities.ROSTER_JUTSU_FX.get(), RosterJutsuFxRenderer::new);
        event.registerEntityRenderer(ModEntities.TRUE_SEVERAL_THOUSAND_HANDS.get(), TrueSeveralThousandHandsRenderer::new);
        event.registerEntityRenderer(ModEntities.DAYTIME_TIGER.get(), DaytimeTigerRenderer::new);
        event.registerEntityRenderer(ModEntities.LEAF_DRAGON_GOD.get(), LeafDragonGodRenderer::new);
        event.registerEntityRenderer(ModEntities.NIGHT_GUY.get(), NightGuyRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(WoodDragonRenderer.LAYER, WoodDragonModel::createBodyLayer);
        event.registerLayerDefinition(WoodDragonRenderer.HAND_LAYER, WoodHandModel::createBodyLayer);
        event.registerLayerDefinition(SusanooModel.LAYER, SusanooModel::createBodyLayer);
        event.registerLayerDefinition(TrueSeveralThousandHandsModel.CENTRAL_LAYER, TrueSeveralThousandHandsModel::createCentralLayer);
        event.registerLayerDefinition(TrueSeveralThousandHandsModel.ARMS_NEAR_LAYER, TrueSeveralThousandHandsModel::createNearArmsLayer);
        event.registerLayerDefinition(TrueSeveralThousandHandsModel.ARMS_MEDIUM_LAYER, TrueSeveralThousandHandsModel::createMediumArmsLayer);
        event.registerLayerDefinition(TrueSeveralThousandHandsModel.HALO_BASE_LAYER, TrueSeveralThousandHandsModel::createHaloBaseLayer);
        event.registerLayerDefinition(TrueSeveralThousandHandsModel.DISTANT_LAYER, TrueSeveralThousandHandsModel::createDistantLayer);
        event.registerLayerDefinition(DaytimeTigerModel.LAYER, DaytimeTigerModel::createBodyLayer);
        event.registerLayerDefinition(LeafDragonGodModel.LAYER, LeafDragonGodModel::createBodyLayer);
        event.registerLayerDefinition(NightGuyModel.LAYER, NightGuyModel::createBodyLayer);
        event.registerLayerDefinition(EightGatesLayer.LEGACY_LAYER, EightGatesLayer::createLegacyLayer);
        event.registerLayerDefinition(BijuuChakraLayer.LAYER, BijuuChakraLayer::createLayer);
        event.registerLayerDefinition(BijuuChakraLayer.JUUBI_LAYER, BijuuChakraLayer::createJuubiLayer);
        event.registerLayerDefinition(HeritageJutsuModel.LAYER, HeritageJutsuModel::createBodyLayer);
        event.registerLayerDefinition(EuropeanJutsuModel.LAYER, EuropeanJutsuModel::createBodyLayer);
        event.registerLayerDefinition(HeritageTrioJutsuModel.LAYER, HeritageTrioJutsuModel::createBodyLayer);
        event.registerLayerDefinition(RussianMorozutonFxModel.LAYER, RussianMorozutonFxModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void addPlayerLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            var renderer = event.getSkin(skin);
            if (renderer instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new DojutsuEyesLayer(playerRenderer));
                playerRenderer.addLayer(new EightGatesLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new BijuuChakraLayer(playerRenderer, event.getEntityModels()));
                playerRenderer.addLayer(new HandSealFingerLayer(playerRenderer));
                playerRenderer.addLayer(new MutationLayer(playerRenderer));
                playerRenderer.addLayer(new SageMarksLayer(playerRenderer));
                playerRenderer.addLayer(new KarmaLayer(playerRenderer));
            }
        }
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.CHAKRA_SPARK.get(), sprites -> ClanParticle.provider(sprites, 0.25F, 0.8F, 1.0F, 0.12F, 18));
        event.registerSpriteSet(ModParticles.RED_ILLUSION_MIST.get(), sprites -> ClanParticle.provider(sprites, 0.65F, 0.03F, 0.08F, 0.5F, 36));
        event.registerSpriteSet(ModParticles.BLUE_TENKETSU_DOT.get(), sprites -> ClanParticle.provider(sprites, 0.2F, 0.75F, 1.0F, 0.1F, 22));
        event.registerSpriteSet(ModParticles.SHARINGAN_TRACE.get(), sprites -> ClanParticle.provider(sprites, 0.95F, 0.04F, 0.08F, 0.14F, 20));
        event.registerSpriteSet(ModParticles.GOLDEN_SEAL_LINE.get(), sprites -> ClanParticle.provider(sprites, 1.0F, 0.62F, 0.05F, 0.14F, 28));
        event.registerSpriteSet(ModParticles.CHAKRA_CHAIN_LINK.get(), sprites -> ClanParticle.provider(sprites, 1.0F, 0.35F, 0.04F, 0.16F, 24));
        event.registerSpriteSet(ModParticles.BLACK_RECEIVER_TRAIL.get(), sprites -> ClanParticle.provider(sprites, 0.12F, 0.03F, 0.18F, 0.13F, 24));
        event.registerSpriteSet(ModParticles.SPACE_RIFT_PARTICLE.get(), sprites -> ClanParticle.provider(sprites, 0.55F, 0.18F, 1.0F, 0.22F, 30));
        event.registerSpriteSet(ModParticles.COSMIC_DUST.get(), sprites -> ClanParticle.provider(sprites, 0.8F, 0.65F, 1.0F, 0.11F, 34));
        event.registerSpriteSet(ModParticles.SEAL_CIRCLE_PARTICLE.get(), sprites -> ClanParticle.provider(sprites, 1.0F, 0.78F, 0.18F, 0.16F, 30));
        event.registerSpriteSet(ModParticles.IMPACT_RING.get(), sprites -> ClanParticle.provider(sprites, 0.7F, 0.9F, 1.0F, 0.3F, 14));
        event.registerSpriteSet(ModParticles.ILLUSION_GLASS_BREAK.get(), sprites -> ClanParticle.provider(sprites, 0.8F, 0.1F, 0.18F, 0.18F, 20));
        event.registerSpriteSet(ModParticles.OLIVE_LEAF.get(), sprites -> ClanParticle.provider(sprites, 0.55F, 0.82F, 0.28F, 0.16F, 24));
        event.registerSpriteSet(ModParticles.OLIVE_TRAIL.get(), sprites -> ClanParticle.provider(sprites, 0.72F, 0.92F, 0.58F, 0.11F, 16));
        event.registerSpriteSet(ModParticles.OLIVE_IMPACT.get(), sprites -> ClanParticle.provider(sprites, 0.95F, 0.78F, 0.25F, 0.24F, 18));
        event.registerSpriteSet(ModParticles.MIRAGE_HEAT.get(), sprites -> ClanParticle.provider(sprites, 0.94F, 0.73F, 0.42F, 0.28F, 28));
        event.registerSpriteSet(ModParticles.MIRAGE_DUST.get(), sprites -> ClanParticle.provider(sprites, 0.72F, 0.58F, 0.37F, 0.12F, 22));
        event.registerSpriteSet(ModParticles.JADE_SPARK.get(), sprites -> ClanParticle.provider(sprites, 0.18F, 0.92F, 0.67F, 0.13F, 22));
        event.registerSpriteSet(ModParticles.TURK_WIND.get(), sprites -> ClanParticle.provider(sprites, 0.35F, 0.82F, 1.0F, 0.15F, 20));
        event.registerSpriteSet(ModParticles.WOLF_MARK.get(), sprites -> ClanParticle.provider(sprites, 0.55F, 0.92F, 1.0F, 0.16F, 26));
        event.registerSpriteSet(ModParticles.CLAN_LIGHTNING.get(), sprites -> ClanParticle.provider(sprites, 0.72F, 0.96F, 1.0F, 0.12F, 16));
        event.registerSpriteSet(ModParticles.AVALON_MIST.get(), sprites -> ClanParticle.provider(sprites, 0.82F, 0.91F, 0.88F, 0.32F, 42));
        event.registerSpriteSet(ModParticles.MIST_NEEDLE.get(), sprites -> ClanParticle.provider(sprites, 0.78F, 0.94F, 1.0F, 0.10F, 16));
        event.registerSpriteSet(ModParticles.HART_WISP.get(), sprites -> ClanParticle.provider(sprites, 0.92F, 1.0F, 0.94F, 0.16F, 24));
        event.registerSpriteSet(ModParticles.RESONANCE_SPARK.get(), sprites -> ClanParticle.provider(sprites, 1.0F, 0.66F, 0.16F, 0.14F, 22));
        event.registerSpriteSet(ModParticles.RESONANCE_RING.get(), sprites -> ClanParticle.provider(sprites, 1.0F, 0.83F, 0.34F, 0.22F, 28));
        event.registerSpriteSet(ModParticles.AMBER_FRAGMENT.get(), sprites -> ClanParticle.provider(sprites, 0.96F, 0.46F, 0.08F, 0.18F, 26));
        event.registerSpriteSet(ModParticles.FROST_MOTE.get(), sprites -> ClanParticle.provider(sprites, 0.72F, 0.92F, 1.0F, 0.13F, 30));
        event.registerSpriteSet(ModParticles.RIMEGLASS_SHARD.get(), sprites -> ClanParticle.provider(sprites, 0.55F, 0.84F, 1.0F, 0.18F, 22));
        event.registerSpriteSet(ModParticles.AURORA_FRAGMENT.get(), sprites -> ClanParticle.provider(sprites, 0.38F, 1.0F, 0.72F, 0.19F, 34));
        event.registerSpriteSet(ModParticles.MOSAIC_SPARK.get(), sprites -> ClanParticle.provider(sprites, 1.0F, 0.42F, 0.2F, 0.14F, 22));
        event.registerSpriteSet(ModParticles.WIND_STREAK.get(), sprites -> ClanParticle.provider(sprites, 0.64F, 0.92F, 1.0F, 0.12F, 18));
        event.registerSpriteSet(ModParticles.PRISM_GLINT.get(), sprites -> ClanParticle.provider(sprites, 1.0F, 0.84F, 0.42F, 0.17F, 26));
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(org.narutoshinobinations.mod.ModMenus.VILLAGE_STORAGE.get(), VillageStorageScreen::new);
            MenuScreens.register(org.narutoshinobinations.mod.ModMenus.NPC_INVENTORY.get(), NpcInventoryScreen::new);
            MenuScreens.register(org.narutoshinobinations.mod.ModMenus.VILLAGE_DEPOT.get(), DepotChestScreen::new);
            MenuScreens.register(org.narutoshinobinations.mod.ModMenus.ALCHEMY_TABLE.get(), AlchemyScreen::new);
            ItemProperties.register(ModItems.EMPTY_SYRINGE.get(),
                    ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "fill"),
                    (stack, level, entity, seed) -> org.narutoshinobinations.mod.AlchemyItems.EmptySyringeItem.fill(stack) / 3.0F);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.JUTSU_WATER.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.AMATERASU_FIRE.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.WAR_FIRE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.BUNK_BED.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.FUIN_GATE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.FUIN_SEAL.get(), RenderType.cutout());
            for (var worn : java.util.List.of(ModItems.OTSUTSUKI_CLAN_SCROLL, ModItems.KARMA)) ItemProperties.register(worn.get(),   // the scroll and the Karma wear the player's own line octagon
                    ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, "lineage"),
                    (stack, level, entity, seed) -> {
                        org.narutoshinobinations.mod.OtsutsukiLineage line = org.narutoshinobinations.mod.OtsutsukiLineage.fromKey(org.narutoshinobinations.mod.ClientShinobiData.lineageKey());
                        return line == null ? 0.0F : (line.ordinal() + 1) / 10.0F;
                    });
            ItemProperties.register(ModItems.MISTWOOD_LONGBOW.get(),
                    ResourceLocation.fromNamespaceAndPath("minecraft", "pull"),
                    (stack, level, entity, seed) -> entity == null || entity.getUseItem() != stack
                            ? 0.0F : (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F);
            ItemProperties.register(ModItems.MISTWOOD_LONGBOW.get(),
                    ResourceLocation.fromNamespaceAndPath("minecraft", "pulling"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem()
                            && entity.getUseItem() == stack ? 1.0F : 0.0F);
        });
    }

}
