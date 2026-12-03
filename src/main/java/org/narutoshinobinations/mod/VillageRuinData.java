package org.narutoshinobinations.mod;

import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Villages under attack and villages destroyed (HIKAYE_BOLUM5_6_PLAN.md 4, chapter 6A; a general API for add-ons).
 * A village under attack or in ruins is open to fire and explosions whatever the terrain protection says; a ruined one
 * gets no more shinobi, civilians or merchants.
 */
public final class VillageRuinData extends SavedData {
    private static final String NAME = "naruto_shinobi_nations_village_ruins";
    private final Set<ShinobiVillage> ruined = EnumSet.noneOf(ShinobiVillage.class);
    private final Set<ShinobiVillage> attacked = EnumSet.noneOf(ShinobiVillage.class);
    /** Chunks of a ruined village already blown apart (VillageDevastation), as ChunkPos longs. */
    private final java.util.Map<ShinobiVillage, java.util.Set<Long>> devastated = new java.util.EnumMap<>(ShinobiVillage.class);

    public static VillageRuinData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(VillageRuinData::load, VillageRuinData::new, NAME);
    }

    public boolean isRuined(ShinobiVillage village) {
        return village != null && ruined.contains(village);
    }

    public boolean isAttacked(ShinobiVillage village) {
        return village != null && attacked.contains(village);
    }

    /** Fire and explosions may break the ground here: the village is burning or already burnt. */
    public boolean open(BlockPos pos) {
        ShinobiVillage village = ShinobiCivilians.villageAt(pos);
        return village != null && (ruined.contains(village) || attacked.contains(village));
    }

    public void setAttacked(ShinobiVillage village, boolean under) {
        if (under ? attacked.add(village) : attacked.remove(village)) setDirty();
    }

    /** When each village fell (game time): it burns on for a day after. */
    private final java.util.Map<ShinobiVillage, Long> fellAt = new java.util.EnumMap<>(ShinobiVillage.class);

    public void ruin(ShinobiVillage village) {
        attacked.remove(village);
        if (ruined.add(village)) {
            fellAt.put(village, currentTime);
            setDirty();
        }
    }

    /** The server's game time, kept by VillageDevastation's tick (the data has no level of its own). */
    long currentTime;

    public long fellAt(ShinobiVillage village) {
        return fellAt.getOrDefault(village, Long.MIN_VALUE);
    }

    /** Built again (an administrator, or a test): no longer ruined nor under attack. */
    public void restore(ShinobiVillage village) {
        if (ruined.remove(village) | attacked.remove(village) | devastated.remove(village) != null) setDirty();
    }

    public boolean isDevastated(ShinobiVillage village, int cx, int cz) {
        java.util.Set<Long> done = devastated.get(village);
        return done != null && done.contains(net.minecraft.world.level.ChunkPos.asLong(cx, cz));
    }

    public void markDevastated(ShinobiVillage village, int cx, int cz) {
        if (devastated.computeIfAbsent(village, v -> new java.util.HashSet<>()).add(net.minecraft.world.level.ChunkPos.asLong(cx, cz))) setDirty();
    }

    public Set<ShinobiVillage> ruined() {
        return Set.copyOf(ruined);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag r = new ListTag(), a = new ListTag();
        ruined.forEach(v -> r.add(StringTag.valueOf(v.key())));
        attacked.forEach(v -> a.add(StringTag.valueOf(v.key())));
        tag.put("Ruined", r);
        tag.put("Attacked", a);
        CompoundTag d = new CompoundTag();
        devastated.forEach((v, chunks) -> d.putLongArray(v.key(), chunks.stream().mapToLong(Long::longValue).toArray()));
        tag.put("Devastated", d);
        CompoundTag f = new CompoundTag();
        fellAt.forEach((v, t) -> f.putLong(v.key(), t));
        tag.put("FellAt", f);
        return tag;
    }

    private static VillageRuinData load(CompoundTag tag) {
        VillageRuinData data = new VillageRuinData();
        for (Tag t : tag.getList("Ruined", Tag.TAG_STRING)) {
            ShinobiVillage v = ShinobiVillage.fromKey(t.getAsString());
            if (v != null) data.ruined.add(v);
        }
        for (Tag t : tag.getList("Attacked", Tag.TAG_STRING)) {
            ShinobiVillage v = ShinobiVillage.fromKey(t.getAsString());
            if (v != null) data.attacked.add(v);
        }
        CompoundTag f = tag.getCompound("FellAt");
        for (String key : f.getAllKeys()) {
            ShinobiVillage v = ShinobiVillage.fromKey(key);
            if (v != null) data.fellAt.put(v, f.getLong(key));
        }
        CompoundTag d = tag.getCompound("Devastated");
        for (String key : d.getAllKeys()) {
            ShinobiVillage v = ShinobiVillage.fromKey(key);
            if (v == null) continue;
            java.util.Set<Long> chunks = new java.util.HashSet<>();
            for (long c : d.getLongArray(key)) chunks.add(c);
            data.devastated.put(v, chunks);
        }
        return data;
    }
}
