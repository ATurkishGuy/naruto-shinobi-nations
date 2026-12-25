package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class MissionManager {
    private MissionManager() {
    }

    public static boolean interact(ServerPlayer player, NarutoNpcEntity npc) {
        ShinobiVillage playerVillage = PlayerNinjaProgressData.village(player);
        ShinobiVillage npcVillage = VillageAffiliation.of(npc.getVariant());
        if (playerVillage == null || npcVillage != playerVillage) return false;

        if (PlayerMissionData.hasActive(player)) {
            PlayerMissionData.deliver(player, npc);
            if (!PlayerMissionData.tryTurnIn(player, npc)) PlayerMissionData.sendProgress(player);
            return true;
        }

        NinjaRank playerRank = PlayerNinjaProgressData.rank(player);
        NinjaRank npcRank = effectiveNpcRank(player, npc);
        if (npcRank.ordinal() < playerRank.ordinal() || npc.isOwnedBy(player)) {
            // its things, with its role (shinobi following orders, or worker) on the side
            NpcInventoryMenu.open(player, npc);
            return true;
        }
        if (npcRank.ordinal() > playerRank.ordinal()) {
            List<String> offers = missionOffers(player, playerRank);
            if (!offers.isEmpty()) open(player, npc, npcRank, false, false, offers);
            return true;
        }
        return true;
    }

    /** A shinobi of the player's own village, above them in rank and not under their command: this one has missions to give. */
    static boolean offersWork(ServerPlayer player, NarutoNpcEntity npc) {
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        return village != null && VillageAffiliation.of(npc.getVariant()) == village && npc.getVariant() != NarutoNpcVariant.MISSION_BROKER
                && !npc.isOwnedBy(player) && !npc.isShadowClone()
                && effectiveNpcRank(player, npc).ordinal() > PlayerNinjaProgressData.rank(player).ordinal();
    }

    public static void handleSelection(ServerPlayer player, NarutoNpcEntity npc,
                                       ServerboundNpcInteractionPacket.Action action, String missionKey) {
        ShinobiVillage playerVillage = PlayerNinjaProgressData.village(player);
        ShinobiVillage npcVillage = VillageAffiliation.of(npc.getVariant());
        if (playerVillage == null || npcVillage != playerVillage) return;
        NinjaRank playerRank = PlayerNinjaProgressData.rank(player);
        NinjaRank npcRank = effectiveNpcRank(player, npc);

        if (action == ServerboundNpcInteractionPacket.Action.ACCEPT_MISSION) {
            if (PlayerMissionData.hasActive(player) || npcRank.ordinal() <= playerRank.ordinal()) return;
            MissionTemplate template = MissionTemplate.fromKey(missionKey);
            NinjaRank offeredRank = playerRank == NinjaRank.ACADEMY_STUDENT ? NinjaRank.GENIN : playerRank;
            if (template == null || template.rank() != offeredRank) return;
            PlayerMissionData.assign(player, template, npc.blockPosition(), npc.getUUID());
            return;
        }

        if (npcRank.ordinal() >= playerRank.ordinal()) return;
        if (action == ServerboundNpcInteractionPacket.Action.FOLLOW) {
            SquadManager.recruit(player, npc, true);
        } else if (action == ServerboundNpcInteractionPacket.Action.STOP_FOLLOW
                && player.getUUID().equals(npc.getCommanderUuid())) {
            SquadManager.release(player, npc, true);
        }
    }

    private static List<String> missionOffers(ServerPlayer player, NinjaRank playerRank) {
        NinjaRank offeredRank = playerRank == NinjaRank.ACADEMY_STUDENT ? NinjaRank.GENIN : playerRank;
        List<MissionTemplate> pool = new ArrayList<>();
        List<String> recent = PlayerMissionData.recent(player);
        for (MissionTemplate template : MissionTemplate.values()) {
            if (template.rank() == offeredRank && !recent.contains(template.key())) pool.add(template);
        }
        if (pool.size() < 3) {
            for (MissionTemplate template : MissionTemplate.values()) {
                if (template.rank() == offeredRank && !pool.contains(template)) pool.add(template);
            }
        }
        Collections.shuffle(pool, new java.util.Random(player.getRandom().nextLong()));
        return pool.stream().limit(3).map(MissionTemplate::key).toList();
    }

    private static void open(ServerPlayer player, NarutoNpcEntity npc, NinjaRank rank,
                             boolean commandMode, boolean following, List<String> missions) {
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ClientboundNpcInteractionPacket(npc.getId(), npc.getDisplayName().getString(), rank.key(),
                        commandMode, following, missions, ServerboundNpcInteractionPacket.canRename(player, npc),
                        AlchemyMentor.isMentor(npc)));
    }

    /** May this player take this shinobi under their command (same village, lower rank), or already has it? */
    static boolean canCommand(ServerPlayer player, NarutoNpcEntity npc) {
        if (npc.isOwnedBy(player)) return true;
        if (npc.getCommanderUuid() != null || npc.getVariant().unique()) return false;
        // a local worker is the village's: only its managers take it off work
        if (npc.villageWorker() && !(WorkZones.canDirect(player, npc) && WorkZones.canManageWork(player))) return false;
        ShinobiVillage playerVillage = PlayerNinjaProgressData.village(player);
        if (playerVillage == null || VillageAffiliation.of(npc.getVariant()) != playerVillage) return false;
        return effectiveNpcRank(player, npc).ordinal() < PlayerNinjaProgressData.rank(player).ordinal();
    }

    private static NinjaRank effectiveNpcRank(ServerPlayer player, NarutoNpcEntity npc) {
        return VillageGovernanceData.get(player.serverLevel()).effectiveNpcRank(npc.getVariant());
    }
}
