package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent diplomacy for every pair containing at least one player-founded village. */
public final class DynamicVillageDiplomacyData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_dynamic_diplomacy";
    private final Map<String, VillageRelation> relations = new HashMap<>();
    private final Map<String, Integer> scores = new HashMap<>();
    private final Map<String, Long> nonAggressionUntil = new HashMap<>();
    private final Map<String, Long> warStartedAt = new HashMap<>();
    private final Map<String, Long> allianceStartedAt = new HashMap<>();
    private final Map<String, Long> insultCooldowns = new HashMap<>();
    /** A treaty laid before a village a player rules; it waits for their answer (one of each kind from each village). */
    record Offer(String from, String to, VillageRelation desired, int days) {}
    private final java.util.List<Offer> offers = new java.util.ArrayList<>();
    private boolean legacyMigrationComplete;

    void createOffer(String from, String to, VillageRelation desired, int days) {
        offers.removeIf(o -> o.from.equals(from) && o.to.equals(to) && o.desired == desired);
        offers.add(new Offer(from, to, desired, days));
        setDirty();
    }

    java.util.List<Offer> offersFor(String village) {
        return offers.stream().filter(o -> o.to.equals(village)).toList();
    }

    void clearOffers(String first, String second) {
        if (offers.removeIf(o -> pairKey(o.from, o.to).equals(pairKey(first, second)))) setDirty();
    }

    /** The ruler's answer; false when the offer is gone or a young war still forbids it. */
    boolean answer(String from, String to, VillageRelation desired, boolean accept, long now) {
        Offer offer = offers.stream().filter(o -> o.from.equals(from) && o.to.equals(to) && o.desired == desired).findFirst().orElse(null);
        if (offer == null) return false;
        if (accept && relation(from, to) == VillageRelation.WAR && relationLockRemaining(from, to, now) > 0L) return false;
        offers.remove(offer);
        setDirty();
        if (!accept) return true;
        clearOffers(from, to);
        if (desired == VillageRelation.ALLIANCE) formAlliance(from, to, now);
        else if (desired == VillageRelation.NON_AGGRESSION) formNonAggression(from, to, now, offer.days);
        else setRelation(from, to, desired);
        return true;
    }

    public static DynamicVillageDiplomacyData get(ServerLevel level) {
        ServerLevel storageLevel = level.getServer().overworld();
        DynamicVillageDiplomacyData canonical = storageLevel.getDataStorage().computeIfAbsent(DynamicVillageDiplomacyData::load,
                DynamicVillageDiplomacyData::new, DATA_NAME);
        canonical.migrateLegacyDimensionData(level.getServer());
        return canonical;
    }

    private void migrateLegacyDimensionData(MinecraftServer server) {
        if (legacyMigrationComplete) return;
        ServerLevel overworld = server.overworld();
        for (ServerLevel candidate : server.getAllLevels()) {
            if (candidate == overworld) continue;
            DynamicVillageDiplomacyData legacy = candidate.getDataStorage().computeIfAbsent(
                    DynamicVillageDiplomacyData::load, DynamicVillageDiplomacyData::new, DATA_NAME);
            legacy.relations.forEach(relations::putIfAbsent);
            legacy.scores.forEach(scores::putIfAbsent);
            legacy.nonAggressionUntil.forEach(nonAggressionUntil::putIfAbsent);
            legacy.warStartedAt.forEach(warStartedAt::putIfAbsent);
            legacy.allianceStartedAt.forEach(allianceStartedAt::putIfAbsent);
            legacy.insultCooldowns.forEach(insultCooldowns::putIfAbsent);
        }
        legacyMigrationComplete = true;
        setDirty();
    }

    public VillageRelation relation(String first, String second) {
        if (first.equals(second)) return VillageRelation.ALLIANCE;
        return relations.getOrDefault(pairKey(first, second), VillageRelation.PEACE);
    }

    public int score(String first, String second) {
        if (first.equals(second)) return 100;
        return scores.getOrDefault(pairKey(first, second), 0);
    }

    public void setScore(String first, String second, int value) {
        if (first.equals(second)) return;
        scores.put(pairKey(first, second), Math.max(-100, Math.min(100, value)));
        setDirty();
    }

    public void addScore(String first, String second, int amount) {
        int updated = Math.max(-100, Math.min(100, score(first, second) + amount));
        if (relation(first, second) == VillageRelation.ALLIANCE) updated = Math.max(40, updated);
        setScore(first, second, updated);
    }

    public void setRelation(String first, String second, VillageRelation relation) {
        if (first.equals(second)) return;
        String pair = pairKey(first, second);
        relations.put(pair, relation);
        if (relation != VillageRelation.NON_AGGRESSION) nonAggressionUntil.remove(pair);
        if (relation != VillageRelation.WAR) warStartedAt.remove(pair);
        if (relation != VillageRelation.ALLIANCE) allianceStartedAt.remove(pair);
        if (relation == VillageRelation.ALLIANCE && score(first, second) < 40) setScore(first, second, 40);
        setDirty();
    }

    public void declareWar(String first, String second, long now) {
        setRelation(first, second, VillageRelation.WAR);
        warStartedAt.put(pairKey(first, second), now);
        setDirty();
    }

    public void formAlliance(String first, String second, long now) {
        setRelation(first, second, VillageRelation.ALLIANCE);
        allianceStartedAt.put(pairKey(first, second), now);
        setDirty();
    }

    public boolean endAlliance(String first, String second, long now) {
        if (relation(first, second) != VillageRelation.ALLIANCE
                || relationLockRemaining(first, second, now) > 0L) return false;
        setRelation(first, second, VillageRelation.PEACE);
        return true;
    }

    public void formNonAggression(String first, String second, long now, int days) {
        setRelation(first, second, VillageRelation.NON_AGGRESSION);
        nonAggressionUntil.put(pairKey(first, second), now + Math.max(1, days) * 24_000L);
        setDirty();
    }

    public long relationLockRemaining(String first, String second, long now) {
        return switch (relation(first, second)) {
            case WAR -> remaining(warStartedAt, first, second, now, VillageDiplomacyData.DIPLOMACY_LOCK_TICKS);
            case ALLIANCE -> remaining(allianceStartedAt, first, second, now,
                    VillageDiplomacyData.DIPLOMACY_LOCK_TICKS);
            case NON_AGGRESSION -> Math.max(0L,
                    nonAggressionUntil.getOrDefault(pairKey(first, second), 0L) - now);
            default -> 0L;
        };
    }

    public long insultCooldownRemaining(String first, String second, long now) {
        return Math.max(0L, insultCooldowns.getOrDefault(pairKey(first, second), 0L) - now);
    }

    public void markInsult(String first, String second, long expires) {
        insultCooldowns.put(pairKey(first, second), expires);
        setDirty();
    }

    public void removeVillage(String villageKey) {
        if (villageKey == null || villageKey.isBlank()) return;
        boolean changed = offers.removeIf(o -> o.from.equals(villageKey) || o.to.equals(villageKey));
        changed |= relations.keySet().removeIf(pair -> containsVillage(pair, villageKey));
        changed |= scores.keySet().removeIf(pair -> containsVillage(pair, villageKey));
        changed |= nonAggressionUntil.keySet().removeIf(pair -> containsVillage(pair, villageKey));
        changed |= warStartedAt.keySet().removeIf(pair -> containsVillage(pair, villageKey));
        changed |= allianceStartedAt.keySet().removeIf(pair -> containsVillage(pair, villageKey));
        changed |= insultCooldowns.keySet().removeIf(pair -> containsVillage(pair, villageKey));
        if (changed) setDirty();
    }

    public void tick(long now) {
        boolean changed = false;
        for (String pair : java.util.List.copyOf(nonAggressionUntil.keySet())) {
            if (nonAggressionUntil.get(pair) > now) continue;
            nonAggressionUntil.remove(pair);
            if (relations.get(pair) == VillageRelation.NON_AGGRESSION) relations.put(pair, VillageRelation.PEACE);
            changed = true;
        }
        changed |= insultCooldowns.entrySet().removeIf(entry -> entry.getValue() <= now);
        if (changed) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("LegacyMigrationComplete", legacyMigrationComplete);
        CompoundTag relationTag = new CompoundTag();
        relations.forEach((key, value) -> relationTag.putString(key, value.name()));
        tag.put("Relations", relationTag);
        net.minecraft.nbt.ListTag offerTags = new net.minecraft.nbt.ListTag();
        for (Offer o : offers) {
            CompoundTag offer = new CompoundTag();
            offer.putString("From", o.from);
            offer.putString("To", o.to);
            offer.putString("Desired", o.desired.name());
            offer.putInt("Days", o.days);
            offerTags.add(offer);
        }
        tag.put("Offers", offerTags);
        writeInts(tag, "Scores", scores);
        writeLongs(tag, "NonAggressionUntil", nonAggressionUntil);
        writeLongs(tag, "WarStartedAt", warStartedAt);
        writeLongs(tag, "AllianceStartedAt", allianceStartedAt);
        writeLongs(tag, "InsultCooldowns", insultCooldowns);
        return tag;
    }

    static DynamicVillageDiplomacyData load(CompoundTag tag) {
        DynamicVillageDiplomacyData data = new DynamicVillageDiplomacyData();
        data.legacyMigrationComplete = tag.getBoolean("LegacyMigrationComplete");
        CompoundTag relationTag = tag.getCompound("Relations");
        relationTag.getAllKeys().forEach(key ->
                data.relations.put(key, VillageRelation.fromName(relationTag.getString(key))));
        for (var raw : tag.getList("Offers", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag offer = (CompoundTag) raw;
            data.offers.add(new Offer(offer.getString("From"), offer.getString("To"), VillageRelation.fromName(offer.getString("Desired")), offer.getInt("Days")));
        }
        readInts(tag, "Scores", data.scores);
        readLongs(tag, "NonAggressionUntil", data.nonAggressionUntil);
        readLongs(tag, "WarStartedAt", data.warStartedAt);
        readLongs(tag, "AllianceStartedAt", data.allianceStartedAt);
        readLongs(tag, "InsultCooldowns", data.insultCooldowns);
        data.setDirty(false);
        return data;
    }

    private static long remaining(Map<String, Long> starts, String first, String second,
                                  long now, long duration) {
        Long started = starts.get(pairKey(first, second));
        return started == null ? 0L : Math.max(0L, started + duration - now);
    }

    private static String pairKey(String first, String second) {
        return first.compareTo(second) <= 0 ? first + "||" + second : second + "||" + first;
    }

    private static boolean containsVillage(String pair, String villageKey) {
        int separator = pair.indexOf("||");
        return separator >= 0 && (pair.substring(0, separator).equals(villageKey)
                || pair.substring(separator + 2).equals(villageKey));
    }

    private static void writeInts(CompoundTag root, String name, Map<String, Integer> values) {
        CompoundTag child = new CompoundTag();
        values.forEach(child::putInt);
        root.put(name, child);
    }

    private static void readInts(CompoundTag root, String name, Map<String, Integer> values) {
        CompoundTag child = root.getCompound(name);
        child.getAllKeys().forEach(key -> values.put(key, child.getInt(key)));
    }

    private static void writeLongs(CompoundTag root, String name, Map<String, Long> values) {
        CompoundTag child = new CompoundTag();
        values.forEach(child::putLong);
        root.put(name, child);
    }

    private static void readLongs(CompoundTag root, String name, Map<String, Long> values) {
        CompoundTag child = root.getCompound(name);
        child.getAllKeys().forEach(key -> values.put(key, child.getLong(key)));
    }
}
