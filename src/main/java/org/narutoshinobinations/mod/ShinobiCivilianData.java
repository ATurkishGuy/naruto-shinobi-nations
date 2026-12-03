package org.narutoshinobinations.mod;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Who lives in each village, loaded or not: so the cap counts the whole village, not only the part around a player. */
public final class ShinobiCivilianData extends SavedData {
    private static final String NAME = "naruto_shinobi_nations_civilians";
    private final Map<ShinobiVillage, Set<UUID>> residents = new EnumMap<>(ShinobiVillage.class);

    public static ShinobiCivilianData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ShinobiCivilianData::load, ShinobiCivilianData::new, NAME);
    }

    public int count(ShinobiVillage village) {
        return residents.getOrDefault(village, Set.of()).size();
    }

    public void add(ShinobiVillage village, UUID uuid) {
        if (residents.computeIfAbsent(village, v -> new HashSet<>()).add(uuid)) setDirty();
    }

    public boolean has(ShinobiVillage village, UUID uuid) {
        return residents.getOrDefault(village, Set.of()).contains(uuid);
    }

    public void remove(UUID uuid) {
        for (Set<UUID> set : residents.values()) if (set.remove(uuid)) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        residents.forEach((village, set) -> {
            ListTag list = new ListTag();
            set.forEach(uuid -> list.add(NbtUtils.createUUID(uuid)));
            tag.put(village.key(), list);
        });
        return tag;
    }

    private static ShinobiCivilianData load(CompoundTag tag) {
        ShinobiCivilianData data = new ShinobiCivilianData();
        for (ShinobiVillage village : ShinobiVillage.values()) {
            for (Tag element : tag.getList(village.key(), Tag.TAG_INT_ARRAY)) {
                data.residents.computeIfAbsent(village, v -> new HashSet<>()).add(NbtUtils.loadUUID(element));
            }
        }
        return data;
    }
}
