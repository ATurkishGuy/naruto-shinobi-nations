package org.narutoshinobinations.mod;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

public final class VillageGovernanceData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_governance";
    private final Map<UUID, Candidate> candidates = new HashMap<>();
    /** With Permanent Kage on: each village's Kage for good (the first to reach the rank, or an operator's pick). */
    private final Map<ShinobiVillage, UUID> permanentKage = new EnumMap<>(ShinobiVillage.class);

    public static VillageGovernanceData get(ServerLevel level) {
        ServerLevel storageLevel = level.getServer().overworld();
        return storageLevel.getDataStorage().computeIfAbsent(
                VillageGovernanceData::load, VillageGovernanceData::new, DATA_NAME);
    }

    public void updatePlayer(ServerPlayer player) {
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (village == null) {
            if (candidates.remove(player.getUUID()) != null) setDirty();
            return;
        }
        int points = PlayerNinjaProgressData.missionPoints(player);
        Candidate old = candidates.get(player.getUUID());
        long reachedAt = old == null ? Long.MAX_VALUE : old.reachedAt;
        if (points >= NinjaRank.KAGE.requiredMissionPoints() && reachedAt == Long.MAX_VALUE) {
            reachedAt = player.serverLevel().getGameTime();
        }
        Candidate updated = new Candidate(player.getUUID(), player.getGameProfile().getName(), village, points, reachedAt);
        if (!updated.equals(old)) {
            candidates.put(player.getUUID(), updated);
            setDirty();
        }
    }

    public UUID activePlayerKage(ShinobiVillage village) {
        if (permanentMode()) return permanentKage(village);
        return candidates.values().stream()
                .filter(candidate -> candidate.village == village
                        && candidate.missionPoints >= NinjaRank.KAGE.requiredMissionPoints())
                .sorted(Comparator.comparingInt(Candidate::missionPoints).reversed()
                        .thenComparingLong(Candidate::reachedAt)
                        .thenComparing(candidate -> candidate.uuid.toString()))
                .map(Candidate::uuid)
                .findFirst().orElse(null);
    }

    private static boolean permanentMode() {
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        return server != null && ShinobiWorldSettingsData.get(server.overworld()).permanentKage();
    }

    /**
     * The village's permanent Kage while they still belong to it; if there is none, the first member to have
     * reached the Kage rank becomes it, for good.
     */
    private UUID permanentKage(ShinobiVillage village) {
        UUID fixed = permanentKage.get(village);
        Candidate holder = fixed == null ? null : candidates.get(fixed);
        if (holder != null && holder.village == village) return fixed;
        UUID first = candidates.values().stream()
                .filter(candidate -> candidate.village == village
                        && candidate.missionPoints >= NinjaRank.KAGE.requiredMissionPoints())
                .sorted(Comparator.comparingLong(Candidate::reachedAt).thenComparing(candidate -> candidate.uuid.toString()))
                .map(Candidate::uuid)
                .findFirst().orElse(null);
        if (first == null) {
            if (permanentKage.remove(village) != null) setDirty();
        } else if (!first.equals(fixed)) {
            permanentKage.put(village, first);
            setDirty();
        }
        return first;
    }

    /** Operator command: make this member the village's permanent Kage. False if they are not of that village. */
    public boolean setPermanentKage(ShinobiVillage village, UUID player) {
        Candidate candidate = candidates.get(player);
        if (candidate == null || candidate.village != village) return false;
        permanentKage.put(village, player);
        setDirty();
        return true;
    }

    /** Turning Permanent Kage off forgets the fixed holders, so turning it on again starts fresh. */
    public void clearPermanentKage() {
        if (!permanentKage.isEmpty()) {
            permanentKage.clear();
            setDirty();
        }
    }

    public String candidateName(UUID player) {
        Candidate candidate = player == null ? null : candidates.get(player);
        return candidate == null ? "?" : candidate.name;
    }

    public boolean isActiveKage(ServerPlayer player) {
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        UUID active = village == null ? null : activePlayerKage(village);
        return player.getUUID().equals(active);
    }

    /** Persisted standard-village membership used by offline-safe village systems. */
    public ShinobiVillage villageOf(UUID playerId) {
        Candidate candidate = playerId == null ? null : candidates.get(playerId);
        return candidate == null ? null : candidate.village;
    }

    public NinjaRank effectiveRank(ServerPlayer player) {
        int points = PlayerNinjaProgressData.missionPoints(player);
        if (points >= NinjaRank.KAGE.requiredMissionPoints()) {
            // A village-less shinobi, organization leader, or custom-group founder keeps
            // the earned Kage rank. The single-office restriction only applies inside
            // one of the five established villages.
            if (PlayerNinjaProgressData.village(player) == null) return NinjaRank.KAGE;
            return isActiveKage(player) ? NinjaRank.KAGE : NinjaRank.HALF_KAGE;
        }
        return NinjaRank.forPoints(points);
    }

    public static boolean isDefaultKage(NarutoNpcVariant variant, ShinobiVillage village) {
        return switch (village) {
            case LEAF -> variant == NarutoNpcVariant.TSUNADE;
            case SAND -> variant == NarutoNpcVariant.GAARA;
            case MIST -> variant == NarutoNpcVariant.MEI;
            case CLOUD -> variant == NarutoNpcVariant.RAIKAGE;
            case STONE -> variant == NarutoNpcVariant.ONOKI;
        };
    }

    public NinjaRank effectiveNpcRank(NarutoNpcVariant variant) {
        ShinobiVillage village = VillageAffiliation.of(variant);
        if (village == null || variant.rank() != NinjaRank.KAGE) return variant.rank();

        // A village has one active Kage office. Historical Kage and Kage-level fighters
        // keep their combat strength, but are treated as Half-Kage for rank interactions.
        if (activePlayerKage(village) != null) return NinjaRank.HALF_KAGE;
        return isDefaultKage(variant, village) ? NinjaRank.KAGE : NinjaRank.HALF_KAGE;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Candidate candidate : candidates.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Uuid", candidate.uuid);
            entry.putString("Name", candidate.name);
            entry.putString("Village", candidate.village.key());
            entry.putInt("MissionPoints", candidate.missionPoints);
            entry.putLong("ReachedAt", candidate.reachedAt);
            list.add(entry);
        }
        tag.put("Candidates", list);
        CompoundTag fixed = new CompoundTag();
        permanentKage.forEach((village, player) -> fixed.putUUID(village.key(), player));
        tag.put("PermanentKage", fixed);
        return tag;
    }

    private static VillageGovernanceData load(CompoundTag tag) {
        VillageGovernanceData data = new VillageGovernanceData();
        for (Tag raw : tag.getList("Candidates", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            ShinobiVillage village = ShinobiVillage.fromKey(entry.getString("Village"));
            if (village == null || !entry.hasUUID("Uuid")) continue;
            UUID uuid = entry.getUUID("Uuid");
            data.candidates.put(uuid, new Candidate(uuid, entry.getString("Name"), village,
                    entry.getInt("MissionPoints"), entry.getLong("ReachedAt")));
        }
        CompoundTag fixed = tag.getCompound("PermanentKage");
        for (String key : fixed.getAllKeys()) {
            ShinobiVillage village = ShinobiVillage.fromKey(key);
            if (village != null && fixed.hasUUID(key)) data.permanentKage.put(village, fixed.getUUID(key));
        }
        return data;
    }

    private record Candidate(UUID uuid, String name, ShinobiVillage village, int missionPoints, long reachedAt) {
    }
}
