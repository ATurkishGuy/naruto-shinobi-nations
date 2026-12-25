package org.narutoshinobinations.mod;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetworking {
    private static final String PROTOCOL_VERSION = "99";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            Objects.requireNonNull(ResourceLocation.tryBuild(NarutoShinobiNationsMod.MOD_ID, "main")),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId;

    public static void register() {
        registerWork();
        CHANNEL.messageBuilder(ClientboundJumpScarsPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundJumpScarsPacket::encode).decoder(ClientboundJumpScarsPacket::decode)
                .consumerMainThread(ClientboundJumpScarsPacket::handle).add();
        CHANNEL.messageBuilder(AnimeJump.Start.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AnimeJump.Start::encode).decoder(AnimeJump.Start::decode)
                .consumerMainThread(AnimeJump.Start::handle).add();
        CHANNEL.messageBuilder(MeleeCombo.Swing.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(MeleeCombo.Swing::encode).decoder(MeleeCombo.Swing::decode)
                .consumerMainThread(MeleeCombo.Swing::handle).add();
        CHANNEL.messageBuilder(MeleeCombo.Visual.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MeleeCombo.Visual::encode).decoder(MeleeCombo.Visual::decode)
                .consumerMainThread(MeleeCombo.Visual::handle).add();
        CHANNEL.messageBuilder(KinshikiCombo.Swing.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(KinshikiCombo.Swing::encode).decoder(KinshikiCombo.Swing::decode)
                .consumerMainThread(KinshikiCombo.Swing::handle).add();
        CHANNEL.messageBuilder(KinshikiForm.Sync.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KinshikiForm.Sync::encode).decoder(KinshikiForm.Sync::decode)
                .consumerMainThread(KinshikiForm.Sync::handle).add();
        CHANNEL.messageBuilder(KinshikiCombo.Visual.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KinshikiCombo.Visual::encode).decoder(KinshikiCombo.Visual::decode)
                .consumerMainThread(KinshikiCombo.Visual::handle).add();
        CHANNEL.messageBuilder(MeleeCombo.Streak.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MeleeCombo.Streak::encode).decoder(MeleeCombo.Streak::decode)
                .consumerMainThread(MeleeCombo.Streak::handle).add();
        CHANNEL.messageBuilder(AnimeJump.Visual.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AnimeJump.Visual::encode).decoder(AnimeJump.Visual::decode)
                .consumerMainThread(AnimeJump.Visual::handle).add();
        CHANNEL.messageBuilder(ServerboundAvatarInputPacket.class,packetId++,NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundAvatarInputPacket::encode).decoder(ServerboundAvatarInputPacket::decode)
                .consumerMainThread(ServerboundAvatarInputPacket::handle).add();
        CHANNEL.messageBuilder(ServerboundHandSealSettingsPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundHandSealSettingsPacket::encode).decoder(ServerboundHandSealSettingsPacket::decode)
                .consumerMainThread(ServerboundHandSealSettingsPacket::handle).add();
        CHANNEL.messageBuilder(ClientboundHandSealPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundHandSealPacket::encode).decoder(ClientboundHandSealPacket::decode)
                .consumerMainThread(ClientboundHandSealPacket::handle).add();
        CHANNEL.messageBuilder(ServerboundAdminPanelPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundAdminPanelPacket::encode).decoder(ServerboundAdminPanelPacket::decode)
                .consumerMainThread(ServerboundAdminPanelPacket::handle).add();
        CHANNEL.messageBuilder(ClientboundAdminPanelPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundAdminPanelPacket::encode).decoder(ClientboundAdminPanelPacket::decode)
                .consumerMainThread(ClientboundAdminPanelPacket::handle).add();
        CHANNEL.messageBuilder(ServerboundVillageLandPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundVillageLandPacket::encode).decoder(ServerboundVillageLandPacket::decode)
                .consumerMainThread(ServerboundVillageLandPacket::handle).add();
        CHANNEL.messageBuilder(ClientboundVillageLandPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundVillageLandPacket::encode).decoder(ClientboundVillageLandPacket::decode)
                .consumerMainThread(ClientboundVillageLandPacket::handle).add();
        CHANNEL.messageBuilder(ServerboundJuubiOrbPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundJuubiOrbPacket::encode).decoder(ServerboundJuubiOrbPacket::decode)
                .consumerMainThread(ServerboundJuubiOrbPacket::handle).add();
        CHANNEL.messageBuilder(ClientboundJuubiOrbPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundJuubiOrbPacket::encode).decoder(ClientboundJuubiOrbPacket::decode)
                .consumerMainThread(ClientboundJuubiOrbPacket::handle).add();
        CHANNEL.messageBuilder(ClientboundOverworldSpawnSettingsPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundOverworldSpawnSettingsPacket::encode)
                .decoder(ClientboundOverworldSpawnSettingsPacket::decode)
                .consumerMainThread(ClientboundOverworldSpawnSettingsPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundSkillDataPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundSkillDataPacket::encode)
                .decoder(ClientboundSkillDataPacket::decode)
                .consumerMainThread(ClientboundSkillDataPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundChakraDataPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundChakraDataPacket::encode)
                .decoder(ClientboundChakraDataPacket::decode)
                .consumerMainThread(ClientboundChakraDataPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundMindControlPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundMindControlPacket::encode)
                .decoder(ClientboundMindControlPacket::decode)
                .consumerMainThread(ClientboundMindControlPacket::handle)
                .add();
        CHANNEL.messageBuilder(ServerboundPossessInputPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundPossessInputPacket::encode)
                .decoder(ServerboundPossessInputPacket::decode)
                .consumerMainThread(ServerboundPossessInputPacket::handle)
                .add();
        CHANNEL.messageBuilder(ClientboundBodySwapPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundBodySwapPacket::encode)
                .decoder(ClientboundBodySwapPacket::decode)
                .consumerMainThread(ClientboundBodySwapPacket::handle)
                .add();
        CHANNEL.messageBuilder(ClientboundBugDataPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundBugDataPacket::encode)
                .decoder(ClientboundBugDataPacket::decode)
                .consumerMainThread(ClientboundBugDataPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundJutsuBarDataPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundJutsuBarDataPacket::encode)
                .decoder(ClientboundJutsuBarDataPacket::decode)
                .consumerMainThread(ClientboundJutsuBarDataPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundClanVisualPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundClanVisualPacket::encode)
                .decoder(ClientboundClanVisualPacket::decode)
                .consumerMainThread(ClientboundClanVisualPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundPhantomInvasionPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundPhantomInvasionPacket::encode)
                .decoder(ClientboundPhantomInvasionPacket::decode)
                .consumerMainThread(ClientboundPhantomInvasionPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundEyeStatePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundEyeStatePacket::encode)
                .decoder(ClientboundEyeStatePacket::decode)
                .consumerMainThread(ClientboundEyeStatePacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundAmberRecallPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundAmberRecallPacket::encode)
                .decoder(ClientboundAmberRecallPacket::decode)
                .consumerMainThread(ClientboundAmberRecallPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundDiplomacyConfirmationPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundDiplomacyConfirmationPacket::encode)
                .decoder(ClientboundDiplomacyConfirmationPacket::decode)
                .consumerMainThread(ClientboundDiplomacyConfirmationPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundAffiliationDataPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundAffiliationDataPacket::encode)
                .decoder(ClientboundAffiliationDataPacket::decode)
                .consumerMainThread(ClientboundAffiliationDataPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundAffiliationConfirmationPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundAffiliationConfirmationPacket::encode)
                .decoder(ClientboundAffiliationConfirmationPacket::decode)
                .consumerMainThread(ClientboundAffiliationConfirmationPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundEyeAppearancePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundEyeAppearancePacket::encode)
                .decoder(ClientboundEyeAppearancePacket::decode)
                .consumerMainThread(ClientboundEyeAppearancePacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundDojutsuInsightPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundDojutsuInsightPacket::encode)
                .decoder(ClientboundDojutsuInsightPacket::decode)
                .consumerMainThread(ClientboundDojutsuInsightPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundChakraWalkStatePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundChakraWalkStatePacket::encode)
                .decoder(ClientboundChakraWalkStatePacket::decode)
                .consumerMainThread(ClientboundChakraWalkStatePacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundChakraWalkVisualPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundChakraWalkVisualPacket::encode)
                .decoder(ClientboundChakraWalkVisualPacket::decode)
                .consumerMainThread(ClientboundChakraWalkVisualPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundEightGatesPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundEightGatesPacket::encode)
                .decoder(ClientboundEightGatesPacket::decode)
                .consumerMainThread(ClientboundEightGatesPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundBijuuStatePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundBijuuStatePacket::encode)
                .decoder(ClientboundBijuuStatePacket::decode)
                .consumerMainThread(ClientboundBijuuStatePacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundBijuuActionPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundBijuuActionPacket::encode)
                .decoder(ClientboundBijuuActionPacket::decode)
                .consumerMainThread(ClientboundBijuuActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundDisguisePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundDisguisePacket::encode)
                .decoder(ClientboundDisguisePacket::decode)
                .consumerMainThread(ClientboundDisguisePacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundUnlimitedBijuuPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundUnlimitedBijuuPacket::encode)
                .decoder(ClientboundUnlimitedBijuuPacket::decode)
                .consumerMainThread(ClientboundUnlimitedBijuuPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundKamuiIntangibilityPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundKamuiIntangibilityPacket::encode)
                .decoder(ClientboundKamuiIntangibilityPacket::decode)
                .consumerMainThread(ClientboundKamuiIntangibilityPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundMangekyouBlindnessPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundMangekyouBlindnessPacket::encode)
                .decoder(ClientboundMangekyouBlindnessPacket::decode)
                .consumerMainThread(ClientboundMangekyouBlindnessPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundTsukuyomiPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundTsukuyomiPacket::encode)
                .decoder(ClientboundTsukuyomiPacket::decode)
                .consumerMainThread(ClientboundTsukuyomiPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundOpenDimensionGatePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundOpenDimensionGatePacket::encode)
                .decoder(ClientboundOpenDimensionGatePacket::decode)
                .consumerMainThread(ClientboundOpenDimensionGatePacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundOpenVillageSelectionPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundOpenVillageSelectionPacket::encode)
                .decoder(ClientboundOpenVillageSelectionPacket::decode)
                .consumerMainThread(ClientboundOpenVillageSelectionPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundVillageManagementPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundVillageManagementPacket::encode)
                .decoder(ClientboundVillageManagementPacket::decode)
                .consumerMainThread(ClientboundVillageManagementPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundNpcInteractionPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundNpcInteractionPacket::encode)
                .decoder(ClientboundNpcInteractionPacket::decode)
                .consumerMainThread(ClientboundNpcInteractionPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundSquadDataPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundSquadDataPacket::encode)
                .decoder(ClientboundSquadDataPacket::decode)
                .consumerMainThread(ClientboundSquadDataPacket::handle)
                .add();


        CHANNEL.messageBuilder(ServerboundSpendSkillPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundSpendSkillPacket::encode)
                .decoder(ServerboundSpendSkillPacket::decode)
                .consumerMainThread(ServerboundSpendSkillPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundRequestSkillDataPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundRequestSkillDataPacket::encode)
                .decoder(ServerboundRequestSkillDataPacket::decode)
                .consumerMainThread(ServerboundRequestSkillDataPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundAddRandomNaturePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundAddRandomNaturePacket::encode)
                .decoder(ServerboundAddRandomNaturePacket::decode)
                .consumerMainThread(ServerboundAddRandomNaturePacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundHyotonMirrorPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundHyotonMirrorPacket::encode)
                .decoder(ServerboundHyotonMirrorPacket::decode)
                .consumerMainThread(ServerboundHyotonMirrorPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundAddRandomKekkeiGenkaiPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundAddRandomKekkeiGenkaiPacket::encode)
                .decoder(ServerboundAddRandomKekkeiGenkaiPacket::decode)
                .consumerMainThread(ServerboundAddRandomKekkeiGenkaiPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundMoveJutsuSlotPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundMoveJutsuSlotPacket::encode)
                .decoder(ServerboundMoveJutsuSlotPacket::decode)
                .consumerMainThread(ServerboundMoveJutsuSlotPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundCastSelectedJutsuPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundCastSelectedJutsuPacket::encode)
                .decoder(ServerboundCastSelectedJutsuPacket::decode)
                .consumerMainThread(ServerboundCastSelectedJutsuPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundBijuuMeleePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundBijuuMeleePacket::encode)
                .decoder(ServerboundBijuuMeleePacket::decode)
                .consumerMainThread(ServerboundBijuuMeleePacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundAddJutsuSlotPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundAddJutsuSlotPacket::encode)
                .decoder(ServerboundAddJutsuSlotPacket::decode)
                .consumerMainThread(ServerboundAddJutsuSlotPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundEyeActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundEyeActionPacket::encode)
                .decoder(ServerboundEyeActionPacket::decode)
                .consumerMainThread(ServerboundEyeActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundEyeAppearancePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundEyeAppearancePacket::encode)
                .decoder(ServerboundEyeAppearancePacket::decode)
                .consumerMainThread(ServerboundEyeAppearancePacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundToggleChakraWalkPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundToggleChakraWalkPacket::encode)
                .decoder(ServerboundToggleChakraWalkPacket::decode)
                .consumerMainThread(ServerboundToggleChakraWalkPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundChakraWalkJumpPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundChakraWalkJumpPacket::encode)
                .decoder(ServerboundChakraWalkJumpPacket::decode)
                .consumerMainThread(ServerboundChakraWalkJumpPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundToggleHostileNinjaSpawnsPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundToggleHostileNinjaSpawnsPacket::encode)
                .decoder(ServerboundToggleHostileNinjaSpawnsPacket::decode)
                .consumerMainThread(ServerboundToggleHostileNinjaSpawnsPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundOverworldSpawnSettingsPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundOverworldSpawnSettingsPacket::encode)
                .decoder(ServerboundOverworldSpawnSettingsPacket::decode)
                .consumerMainThread(ServerboundOverworldSpawnSettingsPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundToggleShinobiWorldPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundToggleShinobiWorldPacket::encode)
                .decoder(ServerboundToggleShinobiWorldPacket::decode)
                .consumerMainThread(ServerboundToggleShinobiWorldPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundUnlimitedBijuuPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundUnlimitedBijuuPacket::encode)
                .decoder(ServerboundUnlimitedBijuuPacket::decode)
                .consumerMainThread(ServerboundUnlimitedBijuuPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundResetShinobiWorldPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundResetShinobiWorldPacket::encode)
                .decoder(ServerboundResetShinobiWorldPacket::decode)
                .consumerMainThread(ServerboundResetShinobiWorldPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundResetNarutoNpcsPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundResetNarutoNpcsPacket::encode)
                .decoder(ServerboundResetNarutoNpcsPacket::decode)
                .consumerMainThread(ServerboundResetNarutoNpcsPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundFlyingRaijinPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundFlyingRaijinPacket::encode)
                .decoder(ServerboundFlyingRaijinPacket::decode)
                .consumerMainThread(ServerboundFlyingRaijinPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundTrueHandsControlPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundTrueHandsControlPacket::encode)
                .decoder(ServerboundTrueHandsControlPacket::decode)
                .consumerMainThread(ServerboundTrueHandsControlPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundAsenaControlPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundAsenaControlPacket::encode)
                .decoder(ServerboundAsenaControlPacket::decode)
                .consumerMainThread(ServerboundAsenaControlPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundAsenaActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundAsenaActionPacket::encode)
                .decoder(ServerboundAsenaActionPacket::decode)
                .consumerMainThread(ServerboundAsenaActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundChinaDragonBreathPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundChinaDragonBreathPacket::encode)
                .decoder(ServerboundChinaDragonBreathPacket::decode)
                .consumerMainThread(ServerboundChinaDragonBreathPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundSusanooActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundSusanooActionPacket::encode)
                .decoder(ServerboundSusanooActionPacket::decode)
                .consumerMainThread(ServerboundSusanooActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundOpenDimensionGatePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundOpenDimensionGatePacket::encode)
                .decoder(ServerboundOpenDimensionGatePacket::decode)
                .consumerMainThread(ServerboundOpenDimensionGatePacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundSelectVillagePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundSelectVillagePacket::encode)
                .decoder(ServerboundSelectVillagePacket::decode)
                .consumerMainThread(ServerboundSelectVillagePacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundRequestVillageManagementPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundRequestVillageManagementPacket::encode)
                .decoder(ServerboundRequestVillageManagementPacket::decode)
                .consumerMainThread(ServerboundRequestVillageManagementPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundVillageDiplomacyPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundVillageDiplomacyPacket::encode)
                .decoder(ServerboundVillageDiplomacyPacket::decode)
                .consumerMainThread(ServerboundVillageDiplomacyPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundDiplomacyOfferResponsePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundDiplomacyOfferResponsePacket::encode)
                .decoder(ServerboundDiplomacyOfferResponsePacket::decode)
                .consumerMainThread(ServerboundDiplomacyOfferResponsePacket::handle)
                .add();

        CHANNEL.messageBuilder(RepairNeeds.Ask.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RepairNeeds.Ask::encode).decoder(RepairNeeds.Ask::decode).consumerMainThread(RepairNeeds.Ask::handle).add();
        CHANNEL.messageBuilder(RepairNeeds.Packet.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RepairNeeds.Packet::encode).decoder(RepairNeeds.Packet::decode).consumerMainThread(RepairNeeds.Packet::handle).add();
        CHANNEL.messageBuilder(WorkSiteReport.Ask.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WorkSiteReport.Ask::encode).decoder(WorkSiteReport.Ask::decode).consumerMainThread(WorkSiteReport.Ask::handle).add();
        CHANNEL.messageBuilder(WorkSiteReport.Report.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WorkSiteReport.Report::encode).decoder(WorkSiteReport.Report::decode).consumerMainThread(WorkSiteReport.Report::handle).add();
        CHANNEL.messageBuilder(RepairView.Ask.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RepairView.Ask::encode).decoder(RepairView.Ask::decode).consumerMainThread(RepairView.Ask::handle).add();
        CHANNEL.messageBuilder(RepairView.Piece.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RepairView.Piece::encode).decoder(RepairView.Piece::decode).consumerMainThread(RepairView.Piece::handle).add();
        CHANNEL.messageBuilder(ServerboundNuibariStrugglePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundNuibariStrugglePacket::encode)
                .decoder(ServerboundNuibariStrugglePacket::decode)
                .consumerMainThread(ServerboundNuibariStrugglePacket::handle)
                .add();
        CHANNEL.messageBuilder(ServerboundNpcInteractionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundNpcInteractionPacket::encode)
                .decoder(ServerboundNpcInteractionPacket::decode)
                .consumerMainThread(ServerboundNpcInteractionPacket::handle)
                .add();

        CHANNEL.messageBuilder(GiftCaravans.Request.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GiftCaravans.Request::encode).decoder(GiftCaravans.Request::decode).consumerMainThread(GiftCaravans.Request::handle).add();
        CHANNEL.messageBuilder(GiftCaravans.Candidates.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(GiftCaravans.Candidates::encode).decoder(GiftCaravans.Candidates::decode).consumerMainThread(GiftCaravans.Candidates::handle).add();
        CHANNEL.messageBuilder(ServerboundVillageRelationActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundVillageRelationActionPacket::encode)
                .decoder(ServerboundVillageRelationActionPacket::decode)
                .consumerMainThread(ServerboundVillageRelationActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundRequestAffiliationDataPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundRequestAffiliationDataPacket::encode)
                .decoder(ServerboundRequestAffiliationDataPacket::decode)
                .consumerMainThread(ServerboundRequestAffiliationDataPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundLeaveVillagePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundLeaveVillagePacket::encode)
                .decoder(ServerboundLeaveVillagePacket::decode)
                .consumerMainThread(ServerboundLeaveVillagePacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundAffiliationActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundAffiliationActionPacket::encode)
                .decoder(ServerboundAffiliationActionPacket::decode)
                .consumerMainThread(ServerboundAffiliationActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundAffiliationDecisionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundAffiliationDecisionPacket::encode)
                .decoder(ServerboundAffiliationDecisionPacket::decode)
                .consumerMainThread(ServerboundAffiliationDecisionPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundRequestSquadPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundRequestSquadPacket::encode)
                .decoder(ServerboundRequestSquadPacket::decode)
                .consumerMainThread(ServerboundRequestSquadPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundAdjustSquadPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundAdjustSquadPacket::encode)
                .decoder(ServerboundAdjustSquadPacket::decode)
                .consumerMainThread(ServerboundAdjustSquadPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundSquadOrderPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundSquadOrderPacket::encode)
                .decoder(ServerboundSquadOrderPacket::decode)
                .consumerMainThread(ServerboundSquadOrderPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundVillageStorageAccessPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundVillageStorageAccessPacket::encode)
                .decoder(ClientboundVillageStorageAccessPacket::decode)
                .consumerMainThread(ClientboundVillageStorageAccessPacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundAffiliationRosterPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundAffiliationRosterPacket::encode)
                .decoder(ClientboundAffiliationRosterPacket::decode)
                .consumerMainThread(ClientboundAffiliationRosterPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundRequestAffiliationRosterPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundRequestAffiliationRosterPacket::encode)
                .decoder(ServerboundRequestAffiliationRosterPacket::decode)
                .consumerMainThread(ServerboundRequestAffiliationRosterPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundAffiliationCallPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundAffiliationCallPacket::encode)
                .decoder(ServerboundAffiliationCallPacket::decode)
                .consumerMainThread(ServerboundAffiliationCallPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundOpenVillageStoragePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundOpenVillageStoragePacket::encode)
                .decoder(ServerboundOpenVillageStoragePacket::decode)
                .consumerMainThread(ServerboundOpenVillageStoragePacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundVillageStorageAccessPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundVillageStorageAccessPacket::encode)
                .decoder(ServerboundVillageStorageAccessPacket::decode)
                .consumerMainThread(ServerboundVillageStorageAccessPacket::handle)
                .add();

        CHANNEL.messageBuilder(ServerboundUnlockVillageStoragePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ServerboundUnlockVillageStoragePacket::encode)
                .decoder(ServerboundUnlockVillageStoragePacket::decode)
                .consumerMainThread(ServerboundUnlockVillageStoragePacket::handle)
                .add();

        CHANNEL.messageBuilder(ClientboundEyeSightPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundEyeSightPacket::encode)
                .decoder(ClientboundEyeSightPacket::decode)
                .consumerMainThread(ClientboundEyeSightPacket::handle)
                .add();
    }

    public static void syncSkills(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientboundSkillDataPacket(
                PlayerSkillData.getAvailablePoints(player),
                PlayerSkillData.getChakra(player),
                PlayerSkillData.getMaxChakra(player),
                PlayerSkillData.snapshot(player),
                PlayerShinobiData.getJutsuPoints(player),
                PlayerShinobiData.getClanKey(player),
                PlayerShinobiData.getClans(player),
                PlayerShinobiData.getNatureReleases(player),
                PlayerShinobiData.getKekkeiGenkai(player),
                PlayerJutsuUnlockData.getUnlocked(player),
                PlayerNinjaProgressData.missionPoints(player),
                PlayerNinjaProgressData.rank(player).key(),
                PlayerNinjaProgressData.naturalNormalMobSpawnsEnabled(player),
                PlayerNinjaProgressData.village(player) == null ? "" : PlayerNinjaProgressData.village(player).key()
        ).lineage(OtsutsukiLineage.of(player) == null ? "" : OtsutsukiLineage.of(player).key()).eyeByLoss(MangekyouLoss.on(player.level())));
    }

    public static void syncBugs(ServerPlayer player, int bugs, int capacity) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientboundBugDataPacket(bugs, capacity));
    }

    public static void syncChakra(ServerPlayer player, int chakra, int maxChakra) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientboundChakraDataPacket(chakra, maxChakra));
    }

    public static void syncVillageManagement(ServerPlayer player) {
        syncVillageManagement(player, "");
    }

    public static void syncVillageManagement(ServerPlayer player, ShinobiVillage selected) {
        syncVillageManagement(player, selected == null ? "" : selected.key());
    }

    public static void syncVillageManagement(ServerPlayer player, String selectedKey) {
        DiplomacyVillageRef own = DiplomacyVillageRef.forPlayer(player);
        java.util.List<DiplomacyVillageRef> targets = DiplomacyVillageRef.targets(player.serverLevel(), own);
        String[] keys = new String[targets.size()];
        String[] names = new String[targets.size()];
        String[] relations = new String[targets.size()];
        int[] scores = new int[targets.size()];
        int[] lockDays = new int[targets.size()];
        boolean[] self = new boolean[targets.size()];
        VillageDiplomacyData established = VillageDiplomacyData.get(player.serverLevel());
        DynamicVillageDiplomacyData dynamic = DynamicVillageDiplomacyData.get(player.serverLevel());
        long now = player.getServer().overworld().getGameTime();
        for (int i = 0; i < targets.size(); i++) {
            DiplomacyVillageRef target = targets.get(i);
            keys[i] = target.key();
            names[i] = target.name();
            self[i] = own != null && own.key().equals(target.key());
            if (own == null) {
                relations[i] = VillageRelation.PEACE.name();
                continue;
            }
            if (self[i]) {
                relations[i] = VillageRelation.ALLIANCE.name();
                scores[i] = 100;
                continue;
            }
            if (own.isEstablished() && target.isEstablished()) {
                relations[i] = established.relation(own.standardVillage(), target.standardVillage()).name();
                scores[i] = established.score(own.standardVillage(), target.standardVillage());
                lockDays[i] = (int) Math.ceil(established.relationLockRemaining(
                        own.standardVillage(), target.standardVillage(), now) / 24_000.0D);
            } else {
                relations[i] = dynamic.relation(own.key(), target.key()).name();
                scores[i] = dynamic.score(own.key(), target.key());
                lockDays[i] = (int) Math.ceil(dynamic.relationLockRemaining(
                        own.key(), target.key(), now) / 24_000.0D);
            }
        }
        boolean activeKage = own != null && own.isActiveKage(player);
        VillageStorageData.Context storageContext = VillageStorageData.context(player);
        VillageStorageData storageData = VillageStorageData.get(player.serverLevel());
        boolean hasStorage = storageContext != null;
        boolean canAccessStorage = hasStorage && storageData.canAccess(player, storageContext);
        boolean canManageStorage = hasStorage && VillageStorageData.isManager(player, storageContext);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientboundVillageManagementPacket(
                activeKage, keys, names, relations, scores, lockDays, self,
                selectedKey == null ? "" : selectedKey, hasStorage, canAccessStorage, canManageStorage,
                MobilizationData.get(player.getServer()).mobilized(ShinobiWorkforceData.villageKey(player))));
    }

    public static void syncJutsuBar(ServerPlayer player) {
        ClientboundJutsuBarDataPacket packet = new ClientboundJutsuBarDataPacket(
                PlayerJutsuData.getSelectedSlot(player),
                PlayerJutsuData.getUnlockedSlotCount(player),
                PlayerJutsuData.getNextSlotCost(player),
                PlayerJutsuData.getSlots(player)
        );
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    /** Work zones, depot chests and couriers (protocol 49). */
    private static void registerWork() {
        CHANNEL.messageBuilder(WorkZones.ActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WorkZones.ActionPacket::encode).decoder(WorkZones.ActionPacket::decode).consumerMainThread(WorkZones.ActionPacket::handle).add();
        CHANNEL.messageBuilder(ClientboundWorkZonesPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientboundWorkZonesPacket::encode).decoder(ClientboundWorkZonesPacket::decode).consumerMainThread(ClientboundWorkZonesPacket::handle).add();
        CHANNEL.messageBuilder(DepotActions.TierPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DepotActions.TierPacket::encode).decoder(DepotActions.TierPacket::decode).consumerMainThread(DepotActions.TierPacket::handle).add();
        CHANNEL.messageBuilder(CourierPackets.Status.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CourierPackets.Status::encode).decoder(CourierPackets.Status::decode).consumerMainThread(CourierPackets.Status::handle).add();
        CHANNEL.messageBuilder(NpcInventoryMenu.JobPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(NpcInventoryMenu.JobPacket::encode).decoder(NpcInventoryMenu.JobPacket::decode).consumerMainThread(NpcInventoryMenu.JobPacket::handle).add();
        CHANNEL.messageBuilder(MobilizationData.TogglePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(MobilizationData.TogglePacket::encode).decoder(MobilizationData.TogglePacket::decode).consumerMainThread(MobilizationData.TogglePacket::handle).add();
        CHANNEL.messageBuilder(NpcInventoryMenu.RolePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(NpcInventoryMenu.RolePacket::encode).decoder(NpcInventoryMenu.RolePacket::decode).consumerMainThread(NpcInventoryMenu.RolePacket::handle).add();
        CHANNEL.messageBuilder(BedPackets.Open.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BedPackets.Open::encode).decoder(BedPackets.Open::decode).consumerMainThread(BedPackets.Open::handle).add();
        CHANNEL.messageBuilder(BedPackets.Choose.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BedPackets.Choose::encode).decoder(BedPackets.Choose::decode).consumerMainThread(BedPackets.Choose::handle).add();
        CHANNEL.messageBuilder(WorkSiteBlock.OpenPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WorkSiteBlock.OpenPacket::encode).decoder(WorkSiteBlock.OpenPacket::decode).consumerMainThread(WorkSiteBlock.OpenPacket::handle).add();
        CHANNEL.messageBuilder(CourierPackets.Select.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CourierPackets.Select::encode).decoder(CourierPackets.Select::decode).consumerMainThread(CourierPackets.Select::handle).add();
        CHANNEL.messageBuilder(AlchemyItems.OpenBook.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AlchemyItems.OpenBook::encode).decoder(AlchemyItems.OpenBook::decode).consumerMainThread(AlchemyItems.OpenBook::handle).add();
        CHANNEL.messageBuilder(AlchemyTraits.Knowledge.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AlchemyTraits.Knowledge::encode).decoder(AlchemyTraits.Knowledge::decode).consumerMainThread(AlchemyTraits.Knowledge::handle).add();
        CHANNEL.messageBuilder(AlchemyMutations.Sync.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AlchemyMutations.Sync::encode).decoder(AlchemyMutations.Sync::decode).consumerMainThread(AlchemyMutations.Sync::handle).add();
        CHANNEL.messageBuilder(Senjutsu.Key.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Senjutsu.Key::encode).decoder(Senjutsu.Key::decode).consumerMainThread(Senjutsu.Key::handle).add();
        CHANNEL.messageBuilder(SageExtras.Look.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SageExtras.Look::encode).decoder(SageExtras.Look::decode).consumerMainThread(SageExtras.Look::handle).add();
        CHANNEL.messageBuilder(Karma.Sync.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Karma.Sync::encode).decoder(Karma.Sync::decode).consumerMainThread(Karma.Sync::handle).add();
        CHANNEL.messageBuilder(SlugPath.Panel.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SlugPath.Panel::encode).decoder(SlugPath.Panel::decode).consumerMainThread(SlugPath.Panel::handle).add();
        CHANNEL.messageBuilder(Senjutsu.Ping.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Senjutsu.Ping::encode).decoder(Senjutsu.Ping::decode).consumerMainThread(Senjutsu.Ping::handle).add();
        CHANNEL.messageBuilder(Senjutsu.Sync.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Senjutsu.Sync::encode).decoder(Senjutsu.Sync::decode).consumerMainThread(Senjutsu.Sync::handle).add();
        CHANNEL.messageBuilder(AlchemyMentor.Dialogue.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AlchemyMentor.Dialogue::encode).decoder(AlchemyMentor.Dialogue::decode).consumerMainThread(AlchemyMentor.Dialogue::handle).add();
        CHANNEL.messageBuilder(ShinobiHire.Screen.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ShinobiHire.Screen::encode).decoder(ShinobiHire.Screen::decode).consumerMainThread(ShinobiHire.Screen::handle).add();
        CHANNEL.messageBuilder(ShinobiHire.Request.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ShinobiHire.Request::encode).decoder(ShinobiHire.Request::decode).consumerMainThread(ShinobiHire.Request::handle).add();
        CHANNEL.messageBuilder(AlchemyMentor.Choice.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AlchemyMentor.Choice::encode).decoder(AlchemyMentor.Choice::decode).consumerMainThread(AlchemyMentor.Choice::handle).add();
        CHANNEL.messageBuilder(ArmorMaster.Shop.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ArmorMaster.Shop::encode).decoder(ArmorMaster.Shop::decode).consumerMainThread(ArmorMaster.Shop::handle).add();
        CHANNEL.messageBuilder(ArmorMaster.Order.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ArmorMaster.Order::encode).decoder(ArmorMaster.Order::decode).consumerMainThread(ArmorMaster.Order::handle).add();
    }
}
