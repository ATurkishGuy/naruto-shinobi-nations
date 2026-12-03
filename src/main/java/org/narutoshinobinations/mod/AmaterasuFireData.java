package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class AmaterasuFireData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_amaterasu_fire";
    private static final String FIRES_KEY = "Fires";
    private final Map<Long, UUID> owners = new HashMap<>();
    private final Map<UUID, Integer> ownerCounts = new HashMap<>();

    public static AmaterasuFireData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                AmaterasuFireData::load,
                AmaterasuFireData::new,
                DATA_NAME
        );
    }

    public void register(BlockPos pos, UUID owner) {
        UUID previous = owners.put(pos.asLong(), owner);
        if (!owner.equals(previous)) {
            decrement(previous);
            ownerCounts.merge(owner, 1, Integer::sum);
            setDirty();
        }
    }

    public void remove(BlockPos pos) {
        UUID previous = owners.remove(pos.asLong());
        if (previous != null) {
            decrement(previous);
            setDirty();
        }
    }

    public UUID ownerAt(BlockPos pos) {
        return owners.get(pos.asLong());
    }

    public int count(UUID owner) {
        return ownerCounts.getOrDefault(owner, 0);
    }

    public List<BlockPos> positions(UUID owner) {
        List<BlockPos> positions = new ArrayList<>();
        owners.forEach((packed, value) -> {
            if (owner.equals(value)) {
                positions.add(BlockPos.of(packed));
            }
        });
        return positions;
    }

    private static AmaterasuFireData load(CompoundTag tag) {
        AmaterasuFireData data = new AmaterasuFireData();
        ListTag fires = tag.getList(FIRES_KEY, Tag.TAG_COMPOUND);
        for (Tag entry : fires) {
            CompoundTag fire = (CompoundTag) entry;
            if (fire.hasUUID("Owner")) {
                UUID owner = fire.getUUID("Owner");
                data.owners.put(fire.getLong("Position"), owner);
                data.ownerCounts.merge(owner, 1, Integer::sum);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag fires = new ListTag();
        owners.forEach((position, owner) -> {
            CompoundTag fire = new CompoundTag();
            fire.putLong("Position", position);
            fire.putUUID("Owner", owner);
            fires.add(fire);
        });
        tag.put(FIRES_KEY, fires);
        return tag;
    }

    private void decrement(UUID owner) {
        if (owner == null) {
            return;
        }
        int remaining = ownerCounts.getOrDefault(owner, 0) - 1;
        if (remaining <= 0) {
            ownerCounts.remove(owner);
        } else {
            ownerCounts.put(owner, remaining);
        }
    }
}
