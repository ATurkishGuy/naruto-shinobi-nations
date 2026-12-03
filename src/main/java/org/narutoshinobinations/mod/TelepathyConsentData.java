package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Who lets which Yamanaka into their mind. Each player can open or close their mind to one Yamanaka at a time;
 * with no choice made, village mates are let in and everyone else is not. Saved with the world.
 */
public final class TelepathyConsentData extends SavedData {
    private static final String ID = "naruto_shinobi_nations_telepathy_consent";
    /** Stands for every Yamanaka the listener made no choice about; a choice about one Yamanaka wins over it. */
    public static final UUID EVERYONE = new UUID(0L, 0L);
    /** listener -> (Yamanaka -> let in) */
    private final Map<UUID, Map<UUID, Boolean>> choices = new HashMap<>();

    public static TelepathyConsentData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TelepathyConsentData::load, TelepathyConsentData::new, ID);
    }

    /** The listener's own choice about this Yamanaka, or null when they never made one. */
    public Boolean choice(UUID listener, UUID yamanaka) {
        Map<UUID, Boolean> mine = choices.get(listener);
        return mine == null ? null : mine.get(yamanaka);
    }

    public void set(UUID listener, UUID yamanaka, boolean open) {
        choices.computeIfAbsent(listener, id -> new HashMap<>()).put(yamanaka, open);
        setDirty();
    }

    private static TelepathyConsentData load(CompoundTag tag) {
        TelepathyConsentData data = new TelepathyConsentData();
        for (String listener : tag.getAllKeys()) {
            CompoundTag mine = tag.getCompound(listener);
            for (String yamanaka : mine.getAllKeys()) {
                try {
                    data.choices.computeIfAbsent(UUID.fromString(listener), id -> new HashMap<>()).put(UUID.fromString(yamanaka), mine.getBoolean(yamanaka));
                } catch (IllegalArgumentException ignored) {
                    // a damaged key: skip it rather than lose the rest
                }
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        choices.forEach((listener, mine) -> {
            CompoundTag entry = new CompoundTag();
            mine.forEach((yamanaka, open) -> entry.putBoolean(yamanaka.toString(), open));
            tag.put(listener.toString(), entry);
        });
        return tag;
    }
}
