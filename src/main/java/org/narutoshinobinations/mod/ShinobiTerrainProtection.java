package org.narutoshinobinations.mod;

import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Central server-side terrain guard for the bundled Shinobi World. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ShinobiTerrainProtection {
    public static final int MAP_MIN_X = -1536;
    public static final int MAP_MAX_X = 2559;
    public static final int MAP_MIN_Z = -3072;
    public static final int MAP_MAX_Z = -1;

    private ShinobiTerrainProtection() { }

    public static boolean protects(ServerLevel level, BlockPos pos) {
        if (!level.dimension().equals(ShinobiDimensions.SHINOBI_WORLD)) return false;
        if (VillageRuinData.get(level.getServer()).open(pos)) return false;   // a village at war burns (story add-on)
        ShinobiWorldSettingsData settings = ShinobiWorldSettingsData.get(level);
        return (settings.villageTerrainProtection() && (ShinobiMapZones.isMajorVillage(pos)
                    || VillageLandData.get(level).ownerAt(pos)!=null))
                || (settings.mapTerrainProtection() && isInsideMainMap(pos));
    }

    public static boolean isInsideMainMap(BlockPos pos) {
        return pos.getX() >= MAP_MIN_X && pos.getX() <= MAP_MAX_X
                && pos.getZ() >= MAP_MIN_Z && pos.getZ() <= MAP_MAX_Z;
    }

    public static boolean canDamage(ServerLevel level, BlockPos pos) {
        return !protects(level, pos);
    }

    /** Whole chunks can be skipped; partial Amegakure border chunks need exact position checks. */
    public record BombGuard(java.util.function.LongPredicate chunks, boolean rainVillage) {
        public boolean protectsPartial(BlockPos pos) {
            return rainVillage && ShinobiMapZones.Zone.AMEGAKURE.contains(pos);
        }
        public boolean protects(BlockPos pos) {
            return chunks.test(net.minecraft.world.level.ChunkPos.asLong(pos.getX()>>4,pos.getZ()>>4))
                    || protectsPartial(pos);
        }
        public java.util.function.Predicate<BlockPos> positionFilter() {
            return new java.util.function.Predicate<>() {
                long last=Long.MIN_VALUE;boolean protectedChunk;
                public boolean test(BlockPos pos) {
                    long key=net.minecraft.world.level.ChunkPos.asLong(pos.getX()>>4,pos.getZ()>>4);
                    if(key!=last) {last=key;protectedChunk=chunks.test(key);}
                    return protectedChunk || protectsPartial(pos);
                }
            };
        }
    }
    public static BombGuard bombGuard(ServerLevel level) {
        if (!level.dimension().equals(ShinobiDimensions.SHINOBI_WORLD)) return new BombGuard(key -> false,false);
        var settings=ShinobiWorldSettingsData.get(level);
        boolean map=settings.mapTerrainProtection();
        var claims=settings.villageTerrainProtection() ? VillageLandData.get(level).claimedChunks()
                : java.util.Set.<Long>of();
        return new BombGuard(key -> claims.contains(key) || map
                && net.minecraft.world.level.ChunkPos.getX(key)>=(MAP_MIN_X>>4)
                && net.minecraft.world.level.ChunkPos.getX(key)<=(MAP_MAX_X>>4)
                && net.minecraft.world.level.ChunkPos.getZ(key)>=(MAP_MIN_Z>>4)
                && net.minecraft.world.level.ChunkPos.getZ(key)<=(MAP_MAX_Z>>4),settings.villageTerrainProtection());
    }

    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !level.dimension().equals(ShinobiDimensions.SHINOBI_WORLD)) return;
        var guard=bombGuard(level);
        var ruins=VillageRuinData.get(level.getServer());
        var filter=guard.positionFilter();
        event.getAffectedBlocks().removeIf(p -> filter.test(p) && !ruins.open(p));
    }

    /** Cleans command blocks from older saves as their chunks are loaded. */
    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !level.dimension().equals(ShinobiDimensions.SHINOBI_WORLD)
                || !(event.getChunk() instanceof LevelChunk chunk)) return;
        for (BlockPos pos : new ArrayList<>(chunk.getBlockEntities().keySet())) {
            if (chunk.getBlockEntity(pos) instanceof CommandBlockEntity
                    || chunk.getBlockState(pos).is(Blocks.COMMAND_BLOCK)
                    || chunk.getBlockState(pos).is(Blocks.CHAIN_COMMAND_BLOCK)
                    || chunk.getBlockState(pos).is(Blocks.REPEATING_COMMAND_BLOCK)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
            }
        }
    }
}
