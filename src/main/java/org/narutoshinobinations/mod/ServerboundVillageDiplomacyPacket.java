package org.narutoshinobinations.mod;

import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundVillageDiplomacyPacket(String targetKey, VillageRelation requested, int durationDays) {
    private static final Set<Integer> ALLOWED_DURATIONS = Set.of(10, 30, 60, 100, 150, 200);

    public static void encode(ServerboundVillageDiplomacyPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.targetKey, 64);
        buffer.writeEnum(packet.requested);
        buffer.writeVarInt(packet.durationDays);
    }

    public static ServerboundVillageDiplomacyPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundVillageDiplomacyPacket(buffer.readUtf(64),
                buffer.readEnum(VillageRelation.class), buffer.readVarInt());
    }

    public static void handle(ServerboundVillageDiplomacyPacket packet,
                              Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) return;
            DiplomacyVillageRef source = DiplomacyVillageRef.forPlayer(player);
            DiplomacyVillageRef target = DiplomacyVillageRef.resolve(player.serverLevel(), packet.targetKey);
            if (source == null || target == null || source.key().equals(target.key())
                    || !source.isActiveKage(player)) {
                player.sendSystemMessage(ModText.text("message.kage_authority_required"));
                return;
            }
            if (source.isEstablished() && target.isEstablished()) {
                handleEstablished(player, source.standardVillage(), target.standardVillage(), packet);
            } else {
                handleDynamic(player, source, target, packet);
            }
            ModNetworking.syncVillageManagement(player, target.key());
        });
        context.get().setPacketHandled(true);
    }

    private static void handleEstablished(ServerPlayer player, ShinobiVillage source, ShinobiVillage target,
                                          ServerboundVillageDiplomacyPacket packet) {
        VillageGovernanceData governance = VillageGovernanceData.get(player.serverLevel());
        VillageDiplomacyData diplomacy = VillageDiplomacyData.get(player.serverLevel());
        long now = player.getServer().overworld().getGameTime();
        if (diplomacy.relation(source, target) == VillageRelation.NON_AGGRESSION
                && (packet.requested == VillageRelation.WAR || packet.requested == VillageRelation.PEACE)) {
            player.sendSystemMessage(ModText.text("message.diplomacy.non_aggression_active", target.displayComponent()));
            return;
        }
        if (packet.requested == VillageRelation.WAR) {
            if (diplomacy.score(source, target) > 30) {
                player.sendSystemMessage(ModText.text("message.diplomacy.war_relation_too_high", target.displayComponent()));
                return;
            }
            if (diplomacy.relation(source, target) == VillageRelation.WAR) {
                player.sendSystemMessage(ModText.text("message.diplomacy.already_at_war", target.displayComponent()));
                return;
            }
            diplomacy.clearOffers(source, target);
            diplomacy.declareWar(source, target, now);
            diplomacy.addScore(source, target, -25);
            DiplomacyMessageService.notifyWar(player, source, target);
        } else if (packet.requested == VillageRelation.PEACE
                && diplomacy.relation(source, target) == VillageRelation.ALLIANCE) {
            long lock = diplomacy.allianceLockRemaining(source, target, now);
            if (lock > 0L) player.sendSystemMessage(ModText.text("message.diplomacy.alliance_locked",
                    (lock + 23_999L) / 24_000L));
            else {
                diplomacy.clearOffers(source, target);
                diplomacy.endAlliance(source, target, now);
                player.sendSystemMessage(ModText.text("message.diplomacy.alliance_ended", target.displayComponent()));
            }
        } else if (diplomacy.relation(source, target) == VillageRelation.WAR   // no treaty of any kind ends a young war
                && diplomacy.warPeaceLockRemaining(source, target, now) > 0L) {
            long lock = diplomacy.warPeaceLockRemaining(source, target, now);
            player.sendSystemMessage(ModText.text("message.diplomacy.peace_locked", (lock + 23_999L) / 24_000L));
        } else if (packet.requested == VillageRelation.ALLIANCE && diplomacy.score(source, target) < -30) {
            player.sendSystemMessage(ModText.text("message.diplomacy.alliance_relation_too_low", target.displayComponent()));
        } else if (packet.requested == VillageRelation.NON_AGGRESSION
                && !ALLOWED_DURATIONS.contains(packet.durationDays)) {
            return;
        } else if (governance.activePlayerKage(target) == null) {
            int score = diplomacy.score(source, target);
            boolean accepted;
            if (packet.requested == VillageRelation.NON_AGGRESSION) {
                accepted = NpcKageDiplomacyManager.acceptsNonAggression(
                        player.serverLevel(), diplomacy, source, target, score);
            } else accepted = packet.requested == VillageRelation.PEACE
                    ? diplomacy.warPeaceLockRemaining(source, target, now) == 0L && score >= -35 : score >= 45;
            if (accepted && packet.requested == VillageRelation.NON_AGGRESSION) {
                diplomacy.createOffer(source, target, packet.requested, packet.durationDays);
                diplomacy.acceptOffer(source, target, packet.requested, now);
            } else if (accepted && packet.requested == VillageRelation.ALLIANCE) {
                diplomacy.formAlliance(source, target, now);
            } else if (accepted) {
                diplomacy.setRelation(source, target, packet.requested);
            }
            player.sendSystemMessage(ModText.text(accepted
                    ? "message.diplomacy_accepted" : "message.diplomacy_rejected", target.displayComponent()));
        } else {
            diplomacy.createOffer(source, target, packet.requested, packet.durationDays);
            player.sendSystemMessage(ModText.text("message.diplomacy_offer_sent", target.displayComponent()));
            DiplomacyMessageService.notifyOffer(player, source, target, packet.requested, packet.durationDays);
        }
    }

    private static void handleDynamic(ServerPlayer player, DiplomacyVillageRef source,
                                      DiplomacyVillageRef target, ServerboundVillageDiplomacyPacket packet) {
        DynamicVillageDiplomacyData diplomacy = DynamicVillageDiplomacyData.get(player.serverLevel());
        long now = player.getServer().overworld().getGameTime();
        VillageRelation current = diplomacy.relation(source.key(), target.key());
        if (current == VillageRelation.NON_AGGRESSION
                && (packet.requested == VillageRelation.WAR || packet.requested == VillageRelation.PEACE)) {
            player.sendSystemMessage(ModText.text("message.diplomacy.non_aggression_active", target.displayComponent()));
            return;
        }
        if (packet.requested == VillageRelation.WAR) {
            if (diplomacy.score(source.key(), target.key()) > 30) {
                player.sendSystemMessage(ModText.text("message.diplomacy.war_relation_too_high", target.displayComponent()));
                return;
            }
            if (current == VillageRelation.WAR) {
                player.sendSystemMessage(ModText.text("message.diplomacy.already_at_war", target.displayComponent()));
                return;
            }
            diplomacy.clearOffers(source.key(), target.key());
            diplomacy.declareWar(source.key(), target.key(), now);
            diplomacy.addScore(source.key(), target.key(), -25);
            notifyDynamicTarget(player, source, target, true);
            return;
        }
        if (packet.requested == VillageRelation.PEACE && current == VillageRelation.ALLIANCE) {
            long lock = diplomacy.relationLockRemaining(source.key(), target.key(), now);
            if (lock > 0L) {
                player.sendSystemMessage(ModText.text("message.diplomacy.alliance_locked",
                        (lock + 23_999L) / 24_000L));
            } else if (diplomacy.endAlliance(source.key(), target.key(), now)) {
                player.sendSystemMessage(ModText.text("message.diplomacy.alliance_ended", target.displayComponent()));
            }
            return;
        }
        if (current == VillageRelation.WAR   // no treaty of any kind ends a young war
                && diplomacy.relationLockRemaining(source.key(), target.key(), now) > 0L) {
            long lock = diplomacy.relationLockRemaining(source.key(), target.key(), now);
            player.sendSystemMessage(ModText.text("message.diplomacy.peace_locked", (lock + 23_999L) / 24_000L));
            return;
        }
        if (packet.requested == VillageRelation.ALLIANCE
                && diplomacy.score(source.key(), target.key()) < -30) {
            player.sendSystemMessage(ModText.text("message.diplomacy.alliance_relation_too_low", target.displayComponent()));
            return;
        }
        if (packet.requested == VillageRelation.NON_AGGRESSION
                && !ALLOWED_DURATIONS.contains(packet.durationDays)) return;

        java.util.UUID ruler = target.activePlayerKage(player.serverLevel());
        if (ruler != null && !ruler.equals(player.getUUID())) {   // a player rules there: they are asked
            diplomacy.createOffer(source.key(), target.key(), packet.requested, packet.durationDays);
            player.sendSystemMessage(ModText.text("message.diplomacy_offer_sent", target.displayComponent()));
            ServerPlayer kage = player.getServer().getPlayerList().getPlayer(ruler);
            if (kage != null) DiplomacyMessageService.sendOffer(kage, source.key(), source.displayComponent(), packet.requested, packet.durationDays);
            return;
        }
        int score = diplomacy.score(source.key(), target.key());
        boolean accepted = switch (packet.requested) {
            case PEACE -> score >= -35;
            case ALLIANCE -> score >= 45;
            case NON_AGGRESSION -> score >= -20;
            case WAR -> true;
        };
        if (accepted && packet.requested == VillageRelation.ALLIANCE) {
            diplomacy.formAlliance(source.key(), target.key(), now);
        } else if (accepted && packet.requested == VillageRelation.NON_AGGRESSION) {
            diplomacy.formNonAggression(source.key(), target.key(), now, packet.durationDays);
        } else if (accepted) {
            diplomacy.setRelation(source.key(), target.key(), packet.requested);
        }
        player.sendSystemMessage(ModText.text(accepted
                ? "message.diplomacy_accepted" : "message.diplomacy_rejected", target.displayComponent()));
        if (accepted) notifyDynamicTarget(player, source, target, false);
    }

    private static void notifyDynamicTarget(ServerPlayer actor, DiplomacyVillageRef source,
                                            DiplomacyVillageRef target, boolean war) {
        java.util.UUID owner = target.activePlayerKage(actor.serverLevel());
        if (owner == null || actor.getServer() == null) return;
        ServerPlayer targetPlayer = actor.getServer().getPlayerList().getPlayer(owner);
        if (targetPlayer == null || targetPlayer == actor) return;
        targetPlayer.sendSystemMessage(ModText.text(war
                ? "message.diplomacy.war_declared" : "message.diplomacy_accepted",
                source.displayComponent()));
    }
}
