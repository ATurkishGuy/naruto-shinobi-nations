package org.narutoshinobinations.mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Carves the loaded terrain in a large clay explosion, working outwards from the blast. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class ClayCraterQueue {
    private static final int SCAN_PER_TICK = 24_576;
    private static final int BREAK_PER_TICK = 2_048;
    private static final Map<ServerLevel, ArrayDeque<Crater>> QUEUES = new HashMap<>();

    private ClayCraterQueue() {
    }

    static void enqueue(ServerLevel level, Entity owner, Vec3 center, double radius) {
        Explosion explosion = new Explosion(level, owner, center.x, center.y, center.z, (float) radius, false,
                Explosion.BlockInteraction.DESTROY);
        if (MinecraftForge.EVENT_BUS.post(new ExplosionEvent.Start(level, explosion))) return;
        MinecraftForge.EVENT_BUS.post(new ExplosionEvent.Detonate(level, explosion, new ArrayList<>()));
        Crater crater = new Crater(level, center, radius);
        QUEUES.computeIfAbsent(level, unused -> new ArrayDeque<>()).addLast(crater);
    }

    static void tick(ServerLevel level) {
        ArrayDeque<Crater> queue = QUEUES.get(level);
        if (queue == null) return;
        Crater crater = queue.removeFirst();
        if (crater.carve(level)) queue.addLast(crater);
        if (queue.isEmpty()) QUEUES.remove(level);
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) QUEUES.remove(level);
    }

    private static final class Crater {
        private final Vec3 center;
        private final double radiusSquared;
        private final List<Section> sections = new ArrayList<>();
        private int nextSection;
        private int nextBlock;

        Crater(ServerLevel level, Vec3 center, double radius) {
            this.center = center;
            radiusSquared = radius * radius;
            int minSectionY = Math.max(level.getMinSection(), Mth.floor(center.y - radius) >> 4);
            int maxSectionY = Math.min(level.getMaxSection() - 1, Mth.floor(center.y + radius) >> 4);
            for (int x = Mth.floor(center.x - radius) >> 4; x <= Mth.floor(center.x + radius) >> 4; x++) {
                for (int z = Mth.floor(center.z - radius) >> 4; z <= Mth.floor(center.z + radius) >> 4; z++) {
                    for (int y = minSectionY; y <= maxSectionY; y++) {
                        double dx = center.x - Mth.clamp(center.x, x * 16 + 0.5D, x * 16 + 15.5D);
                        double dy = center.y - Mth.clamp(center.y, y * 16 + 0.5D, y * 16 + 15.5D);
                        double dz = center.z - Mth.clamp(center.z, z * 16 + 0.5D, z * 16 + 15.5D);
                        double distance = dx * dx + dy * dy + dz * dz;
                        if (distance <= radiusSquared) sections.add(new Section(x, y, z, distance));
                    }
                }
            }
            sections.sort(Comparator.comparingDouble(Section::distance));
        }

        boolean carve(ServerLevel level) {
            int scan = SCAN_PER_TICK;
            int breaks = BREAK_PER_TICK;
            var guard = ShinobiTerrainProtection.bombGuard(level);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            while (scan > 0 && breaks > 0 && nextSection < sections.size()) {
                Section section = sections.get(nextSection);
                LevelChunk chunk = guard.chunks().test(ChunkPos.asLong(section.x(), section.z())) ? null
                        : level.getChunkSource().getChunkNow(section.x(), section.z());
                if (chunk != null && !chunk.getSection(chunk.getSectionIndex(section.y() << 4)).hasOnlyAir()) {
                    while (scan > 0 && breaks > 0 && nextBlock < 4096) {
                        int index = nextBlock++;
                        scan--;
                        pos.set((section.x() << 4) + (index & 15), (section.y() << 4) + (index >> 8),
                                (section.z() << 4) + ((index >> 4) & 15));
                        if (pos.distToCenterSqr(center.x, center.y, center.z) > radiusSquared) continue;
                        var state = chunk.getBlockState(pos);
                        if (state.isAir() || guard.protectsPartial(pos) || ShinobiTerrainProtection.protects(level, pos)
                                || !BijuuBombDestructionManager.breakable(level, state, pos)) continue;
                        if (chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false) != null) {
                            breaks--;
                            level.onBlockStateChange(pos, state, Blocks.AIR.defaultBlockState());
                            level.getChunkSource().blockChanged(pos);
                        }
                    }
                    if (nextBlock < 4096) return true;
                } else {
                    // Bound chunk lookups even if much of the sphere is empty or outside loaded terrain.
                    scan -= 64;
                }
                nextSection++;
                nextBlock = 0;
            }
            return nextSection < sections.size();
        }
    }

    private record Section(int x, int y, int z, double distance) { }
}
