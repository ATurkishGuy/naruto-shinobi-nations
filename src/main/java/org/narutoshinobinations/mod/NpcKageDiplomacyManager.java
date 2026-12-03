package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;

public final class NpcKageDiplomacyManager {
    private static final long EVALUATION_INTERVAL = 24000L * 3L;

    private NpcKageDiplomacyManager() {
    }

    public static void tick(ServerLevel level) {
        if (!ShinobiDimensions.isShinobiWorld(level) || level.getGameTime() % 1200L != 0L) return;
        VillageDiplomacyData diplomacy = VillageDiplomacyData.get(level);
        VillageGovernanceData governance = VillageGovernanceData.get(level);
        long now = level.getServer().overworld().getGameTime();

        for (ShinobiVillage first : ShinobiVillage.values()) {
            for (ShinobiVillage second : ShinobiVillage.values()) {
                if (first.ordinal() >= second.ordinal() || !diplomacy.canNpcEvaluate(first, second, now)) continue;
                UUID firstPlayerKage = governance.activePlayerKage(first);
                UUID secondPlayerKage = governance.activePlayerKage(second);
                int score = diplomacy.score(first, second);
                VillageRelation current = diplomacy.relation(first, second);

                if (current == VillageRelation.WAR && score >= -20) {
                    decide(level, diplomacy, first, second, VillageRelation.PEACE, firstPlayerKage, secondPlayerKage);
                } else if (current == VillageRelation.PEACE && score >= 70) {
                    decide(level, diplomacy, first, second, VillageRelation.ALLIANCE, firstPlayerKage, secondPlayerKage);
                } else if (current == VillageRelation.PEACE && score <= -70) {
                    ShinobiVillage declarer = firstPlayerKage == null ? first : secondPlayerKage == null ? second : null;
                    if (declarer != null) {
                        diplomacy.declareWar(first, second, now);
                        diplomacy.clearOffers(first, second);
                        ShinobiVillage target = declarer == first ? second : first;
                        DiplomacyMessageService.notifyWar(level.getServer(), declarer, target);
                    }
                }
                diplomacy.markNpcEvaluation(first, second, now + EVALUATION_INTERVAL);
            }
        }
    }

    public static boolean acceptsNonAggression(ServerLevel level, VillageDiplomacyData diplomacy,
                                                ShinobiVillage proposer, ShinobiVillage target, int score) {
        int wars = diplomacy.warsOf(target);
        if (wars >= 2) return true;
        if (wars >= 1 && score >= -20) return true;
        int proposerStrength = villageStrength(level, proposer);
        int targetStrength = villageStrength(level, target);
        int pressure = proposerStrength - targetStrength;
        int threshold = pressure >= 8 ? -20 : pressure >= 0 ? -5 : 1;
        return score >= threshold;
    }

    private static int villageStrength(ServerLevel level, ShinobiVillage village) {
        int strength = 0;
        for (ServerLevel world : level.getServer().getAllLevels()) for (net.minecraft.world.entity.Entity entity : world.getAllEntities()) {
            if (entity instanceof NarutoNpcEntity npc && npc.isAlive() && VillageAffiliation.of(npc.getVariant()) == village) {
                strength += switch (VillageGovernanceData.get(world).effectiveNpcRank(npc.getVariant())) {
                    case ACADEMY_STUDENT -> 1; case GENIN -> 2; case CHUNIN -> 4;
                    case JONIN -> 7; case ANBU -> 9; case HALF_KAGE -> 12; case KAGE -> 16;
                };
            }
        }
        for (net.minecraft.server.level.ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (PlayerNinjaProgressData.village(player) == village)
                strength += switch (PlayerNinjaProgressData.rank(player)) {
                    case ACADEMY_STUDENT -> 1; case GENIN -> 2; case CHUNIN -> 4;
                    case JONIN -> 7; case ANBU -> 9; case HALF_KAGE -> 12; case KAGE -> 16;
                };
        }
        return strength;
    }

    private static void decide(ServerLevel level, VillageDiplomacyData data, ShinobiVillage first, ShinobiVillage second,
                               VillageRelation desired, UUID firstPlayerKage, UUID secondPlayerKage) {
        long now=level.getServer().overworld().getGameTime();
        if (desired == VillageRelation.PEACE && data.warPeaceLockRemaining(first,second,now)>0L) return;
        if (firstPlayerKage == null && secondPlayerKage == null) {
            if (desired == VillageRelation.ALLIANCE) data.formAlliance(first,second,now);
            else data.setRelation(first, second, desired);
            data.clearOffers(first, second);
        } else if (firstPlayerKage == null) {
            boolean accepted=data.offerOrAccept(first, second, desired, level.getServer().overworld().getGameTime());
            DiplomacyMessageService.notifyNpcDecision(level.getServer(),first,second,desired,accepted);
        } else if (secondPlayerKage == null) {
            boolean accepted=data.offerOrAccept(second, first, desired, level.getServer().overworld().getGameTime());
            DiplomacyMessageService.notifyNpcDecision(level.getServer(),second,first,desired,accepted);
        }
    }
}
