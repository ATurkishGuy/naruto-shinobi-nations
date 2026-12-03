package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkWatchEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class JumpScars extends SavedData {
    static final String ID = "naruto_shinobi_nations_jump_scars";
    static final int PER_CHUNK = 192;
    private static final int PER_DIMENSION = 8192;
    private final Map<ChunkPos, LinkedHashMap<BlockPos, Scar>> chunks = new HashMap<>();
    private int count;

    record Scar(BlockState state, long start, long end, int stage, Vec3 center, float radius) {}

    static JumpScars get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(JumpScars::load, JumpScars::new, ID);
    }

    static boolean enabled(MinecraftServer server) {
        return PerformanceSettings.get(server).value(PerformanceSettings.JUMP_SCARS) == 1;
    }

    boolean mark(ServerLevel level, BlockPos pos, BlockState state, int stage, int days, Vec3 center, float radius) {
        long now = level.getGameTime();
        ChunkPos chunk = new ChunkPos(pos);
        var marks = chunks.get(chunk);
        Scar previous = marks == null ? null : marks.get(pos);
        if (previous == null || !previous.state().equals(state) || previous.end() <= now) {
            if (previous == null && count >= PER_DIMENSION) return false;
        } else {
            stage = Math.max(stage, ClientboundJumpScarsPacket.stageAt(previous.start(), previous.end(), previous.stage(), now));
        }
        put(pos.immutable(), new Scar(state, now, now + days * 24_000L, stage, new Vec3(center.x, pos.getY(), center.z), radius));
        setDirty();
        return true;
    }

    private void put(BlockPos pos, Scar scar) {
        var marks = chunks.computeIfAbsent(new ChunkPos(pos), key -> new LinkedHashMap<>());
        if (!marks.containsKey(pos) && marks.size() >= PER_CHUNK) {
            marks.remove(marks.keySet().iterator().next());
            count--;
        }
        if (marks.put(pos, scar) == null) count++;
    }

    Scar at(BlockPos pos) {
        var marks = chunks.get(new ChunkPos(pos));
        return marks == null ? null : marks.get(pos);
    }

    boolean expire(ServerLevel level, long now) {
        int before = count;
        for (var iterator = chunks.entrySet().iterator(); iterator.hasNext();) {
            var entry = iterator.next();
            var chunk = level.getChunkSource().getChunkNow(entry.getKey().x, entry.getKey().z);
            var marks = entry.getValue();
            int size = marks.size();
            marks.entrySet().removeIf(mark -> mark.getValue().end() <= now
                    || chunk != null && !chunk.getBlockState(mark.getKey()).equals(mark.getValue().state()));
            count -= size - marks.size();
            if (marks.isEmpty()) iterator.remove();
        }
        if (before == count) return false;
        setDirty();
        return true;
    }

    void sync(ServerLevel level, Set<ChunkPos> changed) {
        for (ChunkPos key : changed) {
            var chunk = level.getChunkSource().getChunkNow(key.x, key.z);
            if (chunk != null) ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> chunk), packet(level, key));
        }
    }

    private ClientboundJumpScarsPacket packet(ServerLevel level, ChunkPos chunk) {
        var marks = chunks.get(chunk);
        var entries = marks == null ? java.util.List.<ClientboundJumpScarsPacket.Entry>of()
                : marks.entrySet().stream().filter(entry -> entry.getValue().end() > level.getGameTime()).map(entry -> {
                    Scar scar = entry.getValue();
                    return new ClientboundJumpScarsPacket.Entry(entry.getKey(), Block.getId(scar.state()),
                            scar.start(), scar.end(), scar.stage(), scar.center(), scar.radius());
                }).toList();
        return new ClientboundJumpScarsPacket(false, level.dimension().location(), chunk, entries);
    }

    @SubscribeEvent
    public static void watch(ChunkWatchEvent.Watch event) {
        ServerLevel level = event.getLevel();
        if (!enabled(level.getServer())) return;
        var data = get(level);
        if (data.chunks.containsKey(event.getPos())) {
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(event::getPlayer), data.packet(level, event.getPos()));
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level
                && level.getGameTime() % 100 == 0) get(level).expire(level, level.getGameTime());
    }

    static void clearIfDisabled(MinecraftServer server) {
        if (enabled(server)) return;
        for (ServerLevel level : server.getAllLevels()) {
            var data = get(level);
            if (data.count == 0) continue;
            data.chunks.clear();
            data.count = 0;
            data.setDirty();
        }
        ModNetworking.CHANNEL.send(PacketDistributor.ALL.noArg(), ClientboundJumpScarsPacket.clearAll());
    }

    static JumpScars load(CompoundTag tag) {
        var data = new JumpScars();
        for (Tag raw : tag.getList("Scars", Tag.TAG_COMPOUND)) {
            if (data.count >= PER_DIMENSION) break;
            CompoundTag entry = (CompoundTag) raw;
            BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), entry.getCompound("State"));
            if (state.isAir()) continue;
            BlockPos pos = BlockPos.of(entry.getLong("Pos"));
            Vec3 center = entry.contains("Radius") ? new Vec3(entry.getDouble("CenterX"), pos.getY(),
                    entry.getDouble("CenterZ")) : Vec3.atCenterOf(pos);
            data.put(pos, new Scar(state, entry.getLong("Start"), entry.getLong("End"),
                    net.minecraft.util.Mth.clamp(entry.getByte("Stage"), 1, 9), center, entry.contains("Radius") ? entry.getFloat("Radius") : 1));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        var entries = new ListTag();
        chunks.values().forEach(marks -> marks.forEach((pos, scar) -> {
            var entry = new CompoundTag();
            entry.putLong("Pos", pos.asLong());
            entry.put("State", NbtUtils.writeBlockState(scar.state()));
            entry.putDouble("CenterX", scar.center().x);
            entry.putDouble("CenterZ", scar.center().z);
            entry.putFloat("Radius", scar.radius());
            entry.putLong("Start", scar.start());
            entry.putLong("End", scar.end());
            entry.putByte("Stage", (byte) scar.stage());
            entries.add(entry);
        }));
        tag.put("Scars", entries);
        return tag;
    }
}
