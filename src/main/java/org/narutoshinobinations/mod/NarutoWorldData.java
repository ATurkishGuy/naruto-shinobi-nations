package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class NarutoWorldData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_naruto_npcs";
    private final Map<NarutoNpcVariant, TrackedCharacter> characters = new HashMap<>();
    private final Map<ShinobiMapZones.Zone, Integer> naturalPopulation = new HashMap<>();
    /** Unique characters that were killed (not just unloaded or discarded): a story may keep them dead. */
    private final java.util.Set<NarutoNpcVariant> killed = java.util.EnumSet.noneOf(NarutoNpcVariant.class);
    private int spawnZoneVersion;

    public static NarutoWorldData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(NarutoWorldData::load, NarutoWorldData::new, DATA_NAME);
    }

    public boolean wasSpawned(NarutoNpcVariant variant) {
        return characters.containsKey(variant);
    }

    public boolean isAlive(NarutoNpcVariant variant) {
        TrackedCharacter character = characters.get(variant);
        return character != null && character.alive;
    }

    public BlockPos position(NarutoNpcVariant variant) {
        TrackedCharacter character = characters.get(variant);
        return character == null ? null : character.position;
    }

    public UUID uuid(NarutoNpcVariant variant) {
        TrackedCharacter character = characters.get(variant);
        return character == null ? null : character.uuid;
    }

    public void markSpawned(NarutoNpcVariant variant, UUID uuid, BlockPos position) {
        characters.put(variant, new TrackedCharacter(uuid, position.immutable(), true));
        setDirty();
    }

    void forgetTrackedPosition(NarutoNpcVariant variant, UUID uuid) {
        TrackedCharacter current = characters.get(variant);
        if (current != null && current.uuid.equals(uuid)) {
            characters.remove(variant);
            setDirty();
        }
    }

    public void updatePosition(NarutoNpcVariant variant, UUID uuid, BlockPos position) {
        TrackedCharacter current = characters.get(variant);
        if (current == null || !current.alive || !current.uuid.equals(uuid) || current.position.distManhattan(position) < 4) {
            return;
        }
        characters.put(variant, new TrackedCharacter(uuid, position.immutable(), true));
        setDirty();
    }

    public boolean wasKilled(NarutoNpcVariant variant) {
        return killed.contains(variant);
    }

    /** Only the tracked character itself: a manual or story copy dying does not kill the real one. */
    /** The real one died (the caller checked its id where it lived). */
    public void markKilled(NarutoNpcVariant variant) {
        if (killed.add(variant)) setDirty();
    }

    public void markKilled(NarutoNpcVariant variant, UUID uuid) {
        TrackedCharacter current = characters.get(variant);
        if (current != null && !current.uuid.equals(uuid)) return;
        if (killed.add(variant)) setDirty();
    }

    /** Back again (the normal game lets the dead return). */
    public void revived(NarutoNpcVariant variant) {
        if (killed.remove(variant)) setDirty();
    }

    public void markDead(NarutoNpcVariant variant, UUID uuid, BlockPos position) {
        TrackedCharacter current = characters.get(variant);
        if (current != null && !current.uuid.equals(uuid)) return;
        characters.put(variant, new TrackedCharacter(uuid, position.immutable(), false));
        setDirty();
    }

    /** Clears unique-character occupancy after an administrative world reset. */
    public void resetUniqueCharacters() {
        if (characters.isEmpty() && killed.isEmpty()) return;
        characters.clear();
        killed.clear();
        setDirty();
    }

    /** Clears all NPC occupancy and legacy natural-population counters. */
    public void resetNpcTracking() {
        if (characters.isEmpty() && naturalPopulation.isEmpty() && killed.isEmpty()) return;
        characters.clear();
        killed.clear();
        naturalPopulation.clear();
        setDirty();
    }

    public boolean upgradeSpawnZones(int version) {
        if (spawnZoneVersion >= version) {
            return false;
        }
        spawnZoneVersion = version;
        setDirty();
        return true;
    }

    public int naturalPopulation(ShinobiMapZones.Zone zone) {
        return naturalPopulation.getOrDefault(zone, 0);
    }

    public void recordNaturalSpawn(ShinobiMapZones.Zone zone) {
        if (zone == null) return;
        naturalPopulation.put(zone, naturalPopulation(zone) + 1);
        setDirty();
    }

    public void recordNaturalDeath(ShinobiMapZones.Zone zone) {
        if (zone == null) return;
        naturalPopulation.put(zone, Math.max(0, naturalPopulation(zone) - 1));
        setDirty();
    }

    public void ensurePopulationAtLeast(ShinobiMapZones.Zone zone, int loadedPopulation) {
        if (zone == null || loadedPopulation <= naturalPopulation(zone)) return;
        naturalPopulation.put(zone, loadedPopulation);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<NarutoNpcVariant, TrackedCharacter> entry : characters.entrySet()) {
            CompoundTag characterTag = new CompoundTag();
            characterTag.putString("Variant", entry.getKey().key());
            characterTag.putUUID("Uuid", entry.getValue().uuid);
            characterTag.putLong("Position", entry.getValue().position.asLong());
            characterTag.putBoolean("Alive", entry.getValue().alive);
            list.add(characterTag);
        }
        tag.put("Characters", list);
        ListTag killedTag = new ListTag();
        killed.forEach(v -> killedTag.add(net.minecraft.nbt.StringTag.valueOf(v.key())));
        tag.put("Killed", killedTag);
        tag.putInt("SpawnZoneVersion", spawnZoneVersion);
        CompoundTag populationTag = new CompoundTag();
        naturalPopulation.forEach((zone, count) -> populationTag.putInt(zone.name(), count));
        tag.put("NaturalPopulation", populationTag);
        return tag;
    }

    private static NarutoWorldData load(CompoundTag tag) {
        NarutoWorldData data = new NarutoWorldData();
        data.spawnZoneVersion = tag.getInt("SpawnZoneVersion");
        CompoundTag populationTag = tag.getCompound("NaturalPopulation");
        for (ShinobiMapZones.Zone zone : ShinobiMapZones.Zone.values()) {
            if (populationTag.contains(zone.name())) {
                data.naturalPopulation.put(zone, Math.max(0, populationTag.getInt(zone.name())));
            }
        }
        for (Tag element : tag.getList("Killed", Tag.TAG_STRING)) {
            NarutoNpcVariant variant = NarutoNpcVariant.fromKey(element.getAsString());
            if (variant.unique()) data.killed.add(variant);
        }
        ListTag list = tag.getList("Characters", Tag.TAG_COMPOUND);
        for (Tag element : list) {
            CompoundTag characterTag = (CompoundTag) element;
            NarutoNpcVariant variant = NarutoNpcVariant.fromKey(characterTag.getString("Variant"));
            if (!variant.unique() || !characterTag.hasUUID("Uuid")) {
                continue;
            }
            data.characters.put(variant, new TrackedCharacter(
                    characterTag.getUUID("Uuid"),
                    BlockPos.of(characterTag.getLong("Position")),
                    characterTag.getBoolean("Alive")
            ));
        }
        return data;
    }

    private record TrackedCharacter(UUID uuid, BlockPos position, boolean alive) {
    }
}
