package org.narutoshinobinations.mod;

import java.util.EnumMap;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class VillageDiplomacyData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_diplomacy";
    public static final long DIPLOMACY_LOCK_TICKS = 30L * 24000L;
    private final Map<ShinobiVillage, EnumMap<ShinobiVillage, VillageRelation>> relations =
            new EnumMap<>(ShinobiVillage.class);
    private final Map<ShinobiVillage, EnumMap<ShinobiVillage, Integer>> scores =
            new EnumMap<>(ShinobiVillage.class);
    private final Map<String, ShinobiVillage> pendingOffers = new HashMap<>();
    private final Map<String, Integer> pendingOfferDays = new HashMap<>();
    private final Map<String, Long> nonAggressionUntil = new HashMap<>();
    private final Map<String, Long> warStartedAt = new HashMap<>();
    private final Map<String, Long> allianceStartedAt = new HashMap<>();
    private final Map<String, Long> npcEvaluationTimes = new HashMap<>();
    private final Map<String, Long> insultCooldowns = new HashMap<>();
    private final Map<UUID, Confirmation> confirmations = new HashMap<>();

    public VillageDiplomacyData() {
        for (ShinobiVillage village : ShinobiVillage.values()) {
            relations.put(village, new EnumMap<>(ShinobiVillage.class));
            scores.put(village, new EnumMap<>(ShinobiVillage.class));
        }
    }

    public static VillageDiplomacyData get(ServerLevel level) {
        ServerLevel storageLevel = level.getServer().overworld();
        return storageLevel.getDataStorage().computeIfAbsent(
                VillageDiplomacyData::load, VillageDiplomacyData::new, DATA_NAME);
    }

    public VillageRelation relation(ShinobiVillage first, ShinobiVillage second) {
        if (first == second) return VillageRelation.ALLIANCE;
        return relations.get(first).getOrDefault(second, VillageRelation.PEACE);
    }

    public int score(ShinobiVillage first, ShinobiVillage second) {
        if (first == second) return 100;
        return scores.get(first).getOrDefault(second, 0);
    }

    public void setRelation(ShinobiVillage first, ShinobiVillage second, VillageRelation relation) {
        if (first == second) return;
        relations.get(first).put(second, relation);
        relations.get(second).put(first, relation);
        if (relation != VillageRelation.NON_AGGRESSION) nonAggressionUntil.remove(pairKey(first, second));
        if (relation != VillageRelation.WAR) warStartedAt.remove(pairKey(first, second));
        if (relation != VillageRelation.ALLIANCE) allianceStartedAt.remove(pairKey(first, second));
        if (relation == VillageRelation.ALLIANCE && score(first, second) < 40) setScore(first, second, 40);
        setDirty();
    }

    public void declareWar(ShinobiVillage first, ShinobiVillage second, long now) {
        setRelation(first, second, VillageRelation.WAR);
        warStartedAt.put(pairKey(first, second), now);
        setDirty();
    }

    public void formAlliance(ShinobiVillage first, ShinobiVillage second, long now) {
        setRelation(first, second, VillageRelation.ALLIANCE);
        allianceStartedAt.put(pairKey(first, second), now);
        setDirty();
    }

    public boolean endAlliance(ShinobiVillage first, ShinobiVillage second, long now) {
        if (relation(first, second) != VillageRelation.ALLIANCE || allianceLockRemaining(first, second, now) > 0L)
            return false;
        setRelation(first, second, VillageRelation.PEACE);
        return true;
    }

    public long warPeaceLockRemaining(ShinobiVillage first, ShinobiVillage second, long now) {
        if (relation(first, second) != VillageRelation.WAR) return 0L;
        Long started = warStartedAt.get(pairKey(first, second));
        return started == null ? 0L : Math.max(0L, started + DIPLOMACY_LOCK_TICKS - now);
    }

    public long allianceLockRemaining(ShinobiVillage first, ShinobiVillage second, long now) {
        if (relation(first, second) != VillageRelation.ALLIANCE) return 0L;
        Long started = allianceStartedAt.get(pairKey(first, second));
        return started == null ? 0L : Math.max(0L, started + DIPLOMACY_LOCK_TICKS - now);
    }

    public long relationLockRemaining(ShinobiVillage first, ShinobiVillage second, long now) {
        return switch (relation(first, second)) {
            case WAR -> warPeaceLockRemaining(first, second, now);
            case ALLIANCE -> allianceLockRemaining(first, second, now);
            case NON_AGGRESSION -> nonAggressionRemaining(first, second, now);
            default -> 0L;
        };
    }

    public void setScore(ShinobiVillage first, ShinobiVillage second, int value) {
        if (first == null || second == null || first == second) return;
        int clamped = Math.max(-100, Math.min(100, value));
        scores.get(first).put(second, clamped);
        scores.get(second).put(first, clamped);
        setDirty();
    }

    public void addScore(ShinobiVillage first, ShinobiVillage second, int amount) {
        if (first == null || second == null || first == second) return;
        int updated = Math.max(-100, Math.min(100, score(first, second) + amount));
        if (relation(first, second) == VillageRelation.ALLIANCE) updated = Math.max(40, updated);
        scores.get(first).put(second, updated);
        scores.get(second).put(first, updated);
        setDirty();
    }

    public void createOffer(ShinobiVillage proposer, ShinobiVillage target,
                            VillageRelation desired, int durationDays) {
        if (proposer == null || target == null || proposer == target || desired == VillageRelation.WAR) return;
        String key = offerKey(proposer, target, desired);
        pendingOffers.put(key, proposer);
        pendingOfferDays.put(key, Math.max(0, durationDays));
        setDirty();
    }

    public boolean hasOffer(ShinobiVillage proposer, ShinobiVillage target, VillageRelation desired) {
        return pendingOffers.get(offerKey(proposer, target, desired)) == proposer;
    }

    public int offerDays(ShinobiVillage proposer, ShinobiVillage target, VillageRelation desired) {
        return pendingOfferDays.getOrDefault(offerKey(proposer, target, desired), 0);
    }

    public java.util.List<PendingOffer> offersFor(ShinobiVillage target) {
        java.util.List<PendingOffer> result = new java.util.ArrayList<>();
        for (Map.Entry<String, ShinobiVillage> entry : pendingOffers.entrySet()) {
            ShinobiVillage proposer = entry.getValue();
            for (VillageRelation desired : new VillageRelation[]{VillageRelation.PEACE,
                    VillageRelation.ALLIANCE, VillageRelation.NON_AGGRESSION}) {
                if (proposer != target && entry.getKey().equals(offerKey(proposer, target, desired))) {
                    result.add(new PendingOffer(proposer, target, desired,
                            pendingOfferDays.getOrDefault(entry.getKey(), 0)));
                }
            }
        }
        return result;
    }

    public boolean acceptOffer(ShinobiVillage proposer, ShinobiVillage target,
                               VillageRelation desired, long now) {
        if (!hasOffer(proposer, target, desired)) return false;
        if (desired == VillageRelation.PEACE && warPeaceLockRemaining(proposer, target, now) > 0L) return false;
        if (desired == VillageRelation.ALLIANCE && (score(proposer, target) < -30
                || relation(proposer, target) == VillageRelation.WAR)) return false;
        int days = offerDays(proposer, target, desired);
        removeOffer(proposer, target, desired);
        if (desired == VillageRelation.NON_AGGRESSION) {
            setRelation(proposer, target, VillageRelation.NON_AGGRESSION);
            nonAggressionUntil.put(pairKey(proposer, target), now + Math.max(1, days) * 24000L);
            setDirty();
        } else if (desired == VillageRelation.ALLIANCE) formAlliance(proposer, target, now);
        else setRelation(proposer, target, desired);
        return true;
    }

    public boolean rejectOffer(ShinobiVillage proposer, ShinobiVillage target, VillageRelation desired) {
        if (!hasOffer(proposer, target, desired)) return false;
        removeOffer(proposer, target, desired);
        return true;
    }

    public void requestConfirmation(UUID player, ShinobiVillage proposer, ShinobiVillage target,
                                    VillageRelation desired, boolean accept, long expires) {
        confirmations.put(player, new Confirmation(proposer, target, desired, accept, expires));
    }

    public Confirmation confirmation(UUID player, long now) {
        Confirmation confirmation = confirmations.get(player);
        if (confirmation != null && confirmation.expires >= now) return confirmation;
        confirmations.remove(player);
        return null;
    }

    public void clearConfirmation(UUID player) { confirmations.remove(player); }

    private void removeOffer(ShinobiVillage proposer, ShinobiVillage target, VillageRelation desired) {
        String key = offerKey(proposer, target, desired);
        pendingOffers.remove(key);
        pendingOfferDays.remove(key);
        setDirty();
    }

    public long nonAggressionRemaining(ShinobiVillage first, ShinobiVillage second, long now) {
        return Math.max(0L, nonAggressionUntil.getOrDefault(pairKey(first, second), 0L) - now);
    }

    public int warsOf(ShinobiVillage village) {
        int result = 0;
        for (ShinobiVillage other : ShinobiVillage.values())
            if (other != village && relation(village, other) == VillageRelation.WAR) result++;
        return result;
    }

    public void tick(long now) {
        boolean changed = false;
        for (String key : new java.util.ArrayList<>(nonAggressionUntil.keySet())) {
            if (nonAggressionUntil.get(key) > now) continue;
            nonAggressionUntil.remove(key);
            ShinobiVillage[] pair = villagesFromPairKey(key);
            if (pair != null && relation(pair[0], pair[1]) == VillageRelation.NON_AGGRESSION) {
                relations.get(pair[0]).put(pair[1], VillageRelation.PEACE);
                relations.get(pair[1]).put(pair[0], VillageRelation.PEACE);
            }
            changed = true;
        }
        long period = 24000L * 10L;
        long periodIndex = now / period;
        long previous = normalizationPeriod;
        if (previous == 0L) {
            normalizationPeriod = periodIndex;
            setDirty();
            return;
        }
        if (periodIndex > previous) {
            long steps = Math.min(100L, periodIndex - previous);
            for (ShinobiVillage first : ShinobiVillage.values()) for (ShinobiVillage second : ShinobiVillage.values()) {
                if (first.ordinal() >= second.ordinal()) continue;
                int value = score(first, second);
                if (relation(first, second) == VillageRelation.ALLIANCE) value = Math.max(40, value);
                else if (value > 0) value = Math.max(0, value - (int)steps);
                else if (value < 0) value = Math.min(0, value + (int)steps);
                scores.get(first).put(second, value); scores.get(second).put(first, value);
            }
            normalizationPeriod = periodIndex;
            changed = true;
        }
        if (changed) setDirty();
    }

    private long normalizationPeriod;

    public boolean offerOrAccept(ShinobiVillage proposer, ShinobiVillage target,
                                 VillageRelation desired, long now) {
        if (proposer == target || desired == VillageRelation.WAR) return false;
        if (desired == VillageRelation.PEACE && warPeaceLockRemaining(proposer, target, now) > 0L) return false;
        if (desired == VillageRelation.ALLIANCE && (score(proposer, target) < -30
                || relation(proposer, target) == VillageRelation.WAR)) return false;
        String key = offerKey(proposer, target, desired);
        String reverseKey = offerKey(target, proposer, desired);
        if (pendingOffers.get(reverseKey) == target) {
            pendingOffers.remove(reverseKey);
            pendingOfferDays.remove(reverseKey);
            if (desired == VillageRelation.ALLIANCE) formAlliance(proposer, target, now);
            else setRelation(proposer, target, desired);
            return true;
        }
        pendingOffers.put(key, proposer);
        setDirty();
        return false;
    }

    public void clearOffers(ShinobiVillage first, ShinobiVillage second) {
        pendingOffers.remove(offerKey(first, second, VillageRelation.PEACE));
        pendingOffers.remove(offerKey(first, second, VillageRelation.ALLIANCE));
        pendingOffers.remove(offerKey(first, second, VillageRelation.NON_AGGRESSION));
        pendingOfferDays.remove(offerKey(first, second, VillageRelation.PEACE));
        pendingOfferDays.remove(offerKey(first, second, VillageRelation.ALLIANCE));
        pendingOfferDays.remove(offerKey(first, second, VillageRelation.NON_AGGRESSION));
        pendingOffers.remove(offerKey(second, first, VillageRelation.PEACE));
        pendingOffers.remove(offerKey(second, first, VillageRelation.ALLIANCE));
        pendingOffers.remove(offerKey(second, first, VillageRelation.NON_AGGRESSION));
        pendingOfferDays.remove(offerKey(second, first, VillageRelation.PEACE));
        pendingOfferDays.remove(offerKey(second, first, VillageRelation.ALLIANCE));
        pendingOfferDays.remove(offerKey(second, first, VillageRelation.NON_AGGRESSION));
        setDirty();
    }

    public boolean canNpcEvaluate(ShinobiVillage first, ShinobiVillage second, long now) {
        return now >= npcEvaluationTimes.getOrDefault(pairKey(first, second), 0L);
    }

    public void markNpcEvaluation(ShinobiVillage first, ShinobiVillage second, long nextTime) {
        npcEvaluationTimes.put(pairKey(first, second), nextTime);
        setDirty();
    }

    public long insultCooldownRemaining(ShinobiVillage first, ShinobiVillage second, long now) {
        return Math.max(0L, insultCooldowns.getOrDefault(pairKey(first, second), 0L) - now);
    }

    public void markInsult(ShinobiVillage first, ShinobiVillage second, long nextTime) {
        insultCooldowns.put(pairKey(first, second), nextTime);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        for (ShinobiVillage first : ShinobiVillage.values()) {
            for (ShinobiVillage second : ShinobiVillage.values()) {
                if (first.ordinal() >= second.ordinal()) continue;
                String key = pairKey(first, second);
                tag.putString("Relation_" + key, relation(first, second).name());
                tag.putInt("Score_" + key, score(first, second));
            }
        }
        CompoundTag offers = new CompoundTag();
        pendingOffers.forEach((key, village) -> offers.putString(key, village.key()));
        tag.put("PendingOffers", offers);
        CompoundTag offerDays = new CompoundTag();
        pendingOfferDays.forEach(offerDays::putInt);
        tag.put("PendingOfferDays", offerDays);
        CompoundTag treaties = new CompoundTag();
        nonAggressionUntil.forEach(treaties::putLong);
        tag.put("NonAggressionUntil", treaties);
        CompoundTag wars = new CompoundTag();
        warStartedAt.forEach(wars::putLong);
        tag.put("WarStartedAt", wars);
        CompoundTag alliances = new CompoundTag();
        allianceStartedAt.forEach(alliances::putLong);
        tag.put("AllianceStartedAt", alliances);
        tag.putLong("NormalizationPeriod", normalizationPeriod);
        CompoundTag evaluationTimes = new CompoundTag();
        npcEvaluationTimes.forEach(evaluationTimes::putLong);
        tag.put("NpcEvaluationTimes", evaluationTimes);
        CompoundTag insults = new CompoundTag();
        insultCooldowns.forEach(insults::putLong);
        tag.put("InsultCooldowns", insults);
        return tag;
    }

    private static VillageDiplomacyData load(CompoundTag tag) {
        VillageDiplomacyData data = new VillageDiplomacyData();
        for (ShinobiVillage first : ShinobiVillage.values()) {
            for (ShinobiVillage second : ShinobiVillage.values()) {
                if (first.ordinal() >= second.ordinal()) continue;
                String key = pairKey(first, second);
                data.setRelation(first, second, VillageRelation.fromName(tag.getString("Relation_" + key)));
                int score = tag.getInt("Score_" + key);
                data.scores.get(first).put(second, score);
                data.scores.get(second).put(first, score);
            }
        }
        CompoundTag offers = tag.getCompound("PendingOffers");
        for (String key : offers.getAllKeys()) {
            if (!key.contains("_to_")) continue;
            ShinobiVillage proposer = ShinobiVillage.fromKey(offers.getString(key));
            if (proposer != null) data.pendingOffers.put(key, proposer);
        }
        CompoundTag offerDays = tag.getCompound("PendingOfferDays");
        for (String key : offerDays.getAllKeys()) data.pendingOfferDays.put(key, offerDays.getInt(key));
        CompoundTag treaties = tag.getCompound("NonAggressionUntil");
        for (String key : treaties.getAllKeys()) data.nonAggressionUntil.put(key, treaties.getLong(key));
        CompoundTag wars = tag.getCompound("WarStartedAt");
        for (String key : wars.getAllKeys()) data.warStartedAt.put(key, wars.getLong(key));
        CompoundTag alliances = tag.getCompound("AllianceStartedAt");
        for (String key : alliances.getAllKeys()) data.allianceStartedAt.put(key, alliances.getLong(key));
        data.normalizationPeriod = tag.getLong("NormalizationPeriod");
        CompoundTag evaluationTimes = tag.getCompound("NpcEvaluationTimes");
        for (String key : evaluationTimes.getAllKeys()) {
            data.npcEvaluationTimes.put(key, evaluationTimes.getLong(key));
        }
        CompoundTag insults = tag.getCompound("InsultCooldowns");
        for (String key : insults.getAllKeys()) data.insultCooldowns.put(key, insults.getLong(key));
        data.setDirty(false);
        return data;
    }

    private static String pairKey(ShinobiVillage first, ShinobiVillage second) {
        return first.ordinal() < second.ordinal()
                ? first.key() + "_" + second.key()
                : second.key() + "_" + first.key();
    }

    private static ShinobiVillage[] villagesFromPairKey(String key) {
        for (ShinobiVillage first : ShinobiVillage.values()) for (ShinobiVillage second : ShinobiVillage.values()) {
            if (first.ordinal() < second.ordinal() && pairKey(first, second).equals(key))
                return new ShinobiVillage[]{first, second};
        }
        return null;
    }

    private static String offerKey(ShinobiVillage first, ShinobiVillage second, VillageRelation relation) {
        return first.key() + "_to_" + second.key() + "_" + relation.name();
    }

    public record PendingOffer(ShinobiVillage proposer, ShinobiVillage target,
                               VillageRelation desired, int durationDays) { }
    public record Confirmation(ShinobiVillage proposer, ShinobiVillage target,
                               VillageRelation desired, boolean accept, long expires) { }
}
