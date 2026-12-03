package org.narutoshinobinations.mod;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

public final class KamuiGenerationData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_kamui_columns_v3";
    private static final String CHUNKS_KEY = "GeneratedChunks";
    private final Set<Long> generatedChunks = new HashSet<>();

    public static KamuiGenerationData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                KamuiGenerationData::load,
                KamuiGenerationData::new,
                DATA_NAME
        );
    }

    public static KamuiGenerationData load(CompoundTag tag) {
        KamuiGenerationData data = new KamuiGenerationData();
        for (long chunk : tag.getLongArray(CHUNKS_KEY)) {
            data.generatedChunks.add(chunk);
        }
        return data;
    }

    public boolean isGenerated(ChunkPos chunkPos) {
        return generatedChunks.contains(chunkPos.toLong());
    }

    public void markGenerated(ChunkPos chunkPos) {
        if (generatedChunks.add(chunkPos.toLong())) {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        long[] chunks = new long[generatedChunks.size()];
        int index = 0;
        for (long chunk : generatedChunks) {
            chunks[index++] = chunk;
        }
        tag.putLongArray(CHUNKS_KEY, chunks);
        return tag;
    }
}
