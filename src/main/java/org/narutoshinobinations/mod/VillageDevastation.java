package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * A ruined village is blown apart and burnt from end to end (the user, 26 Nov: "darmaduman"), not only where its
 * attacker stood. Chunk by chunk round every player in the shinobi world (a chunk far from everyone waits until someone
 * comes): blast craters, fallen roofs, fires, and no one left alive in it. Each chunk is wrecked once (VillageRuinData).
 * The craters are carved by hand: no particles (the mod's rule) and no blast that could hurt a passer-by later.
 */
public final class VillageDevastation {
    /** Chunks wrecked per tick across the world: a wave of blasts, not one frozen moment. */
    private static final int PER_TICK = 1;
    /** How far round a player chunks are wrecked (in chunks). */
    private static final int REACH = 8;

    private VillageDevastation() {
    }

    public static ShinobiMapZones.Zone zone(ShinobiVillage village) {
        return switch (village) {
            case LEAF -> ShinobiMapZones.Zone.KONOHA;
            case SAND -> ShinobiMapZones.Zone.SUNAGAKURE;
            case MIST -> ShinobiMapZones.Zone.KIRIGAKURE;
            case CLOUD -> ShinobiMapZones.Zone.KUMOGAKURE;
            case STONE -> ShinobiMapZones.Zone.IWAGAKURE;
        };
    }

    public static void tick(ServerLevel level) {
        if (!level.dimension().equals(ShinobiDimensions.SHINOBI_WORLD) || level.players().isEmpty()) return;
        VillageRuinData ruins = VillageRuinData.get(level.getServer());
        ruins.currentTime = level.getGameTime();
        if (ruins.ruined().isEmpty()) return;
        if (level.getGameTime() % 10 == 0) smoulder(level, ruins);
        int budget = PER_TICK;
        for (ServerPlayer player : level.players()) {
            ShinobiVillage village = nearRuin(ruins, player.blockPosition());
            if (village == null) continue;
            ShinobiMapZones.Zone zone = zone(village);
            int pcx = player.blockPosition().getX() >> 4, pcz = player.blockPosition().getZ() >> 4;
            for (int ring = 0; ring <= REACH && budget > 0; ring++) {   // nearest first: the blasts walk outward
                for (int dx = -ring; dx <= ring && budget > 0; dx++) {
                    for (int dz = -ring; dz <= ring && budget > 0; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                        int cx = pcx + dx, cz = pcz + dz;
                        if (!inZone(zone, cx, cz) || ruins.isDevastated(village, cx, cz) || !level.hasChunk(cx, cz)) continue;
                        devastate(level, village, zone, cx, cz);
                        ruins.markDevastated(village, cx, cz);
                        budget--;
                    }
                }
            }
            if (budget <= 0) return;
        }
    }

    /** For a day after it fell, the village keeps burning round whoever walks in it. */
    private static void smoulder(ServerLevel level, VillageRuinData ruins) {
        for (ServerPlayer player : level.players()) {
            ShinobiVillage village = ShinobiCivilians.villageAt(player.blockPosition());
            if (village == null || !ruins.isRuined(village) || level.getGameTime() - ruins.fellAt(village) > BURNS_FOR) continue;
            for (int i = 0; i < 10; i++) {
                int x = player.getBlockX() + level.random.nextInt(97) - 48, z = player.getBlockZ() + level.random.nextInt(97) - 48;
                if (Math.abs(x - player.getBlockX()) < 5 && Math.abs(z - player.getBlockZ()) < 5) continue;
                WarFireBlock.igniteOnSurface(level, x, z, 3);   // the last generation: it burns, it does not run on
            }
        }
    }

    /** How long a fallen village burns on (game ticks): one day. */
    private static final long BURNS_FOR = 24000L;

    /** The ruined village whose land (with a margin of the reach) this spot is in, or null. */
    private static ShinobiVillage nearRuin(VillageRuinData ruins, BlockPos pos) {
        for (ShinobiVillage v : ruins.ruined()) {
            ShinobiMapZones.Zone z = zone(v);
            int m = REACH * 16;
            if (pos.getX() >= z.minX() - m && pos.getX() <= z.maxX() + m && pos.getZ() >= z.minZ() - m && pos.getZ() <= z.maxZ() + m) return v;
        }
        return null;
    }

    private static boolean inZone(ShinobiMapZones.Zone zone, int cx, int cz) {
        return (cx << 4) + 15 >= zone.minX() && (cx << 4) <= zone.maxX() && (cz << 4) + 15 >= zone.minZ() && (cz << 4) <= zone.maxZ();
    }

    /** One chunk of the village: its buildings blown open (the blasts aim at what stands tallest), roofs fallen in, fires, its people dead. */
    static void devastate(ServerLevel level, ShinobiVillage village, ShinobiMapZones.Zone zone, int cx, int cz) {
        RandomSource random = RandomSource.create(((long) cx * 341873128712L) ^ ((long) cz * 132897987541L) ^ village.ordinal());
        int ground = Integer.MAX_VALUE;   // the chunk's street level: its lowest surface
        java.util.List<BlockPos> tops = new java.util.ArrayList<>();
        for (int i = 0; i < 24; i++) {
            int x = (cx << 4) + random.nextInt(16), z = (cz << 4) + random.nextInt(16);
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (!zone.contains(top)) continue;
            ground = Math.min(ground, top.getY());
            tops.add(top);
        }
        if (tops.isEmpty()) return;
        tops.sort((a, b) -> Integer.compare(b.getY(), a.getY()));   // the tallest first: the houses, not the road
        int craters = 3 + random.nextInt(3);
        for (int i = 0; i < Math.min(craters, tops.size()); i++) {
            BlockPos top = tops.get(i * Math.max(1, tops.size() / craters) % tops.size());
            int height = Math.max(0, top.getY() - ground);
            BlockPos at = top.below(height > 2 ? random.nextInt(height / 2 + 1) + 1 : 0);   // into the walls, not only the roof
            if (nearPlayer(level, at, 7)) continue;
            crater(level, at, 4 + random.nextInt(4), random);
            if (level.getNearestPlayer(at.getX(), at.getY(), at.getZ(), 96, false) != null) {
                level.playSound(null, at, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, 0.6F + random.nextFloat() * 0.3F);
            }
        }
        for (int i = 0; i < 6; i++) {   // roofs cave in where a house stands (never a hole in the street)
            BlockPos top = tops.get(random.nextInt(tops.size()));
            if (top.getY() - ground < 4 || nearPlayer(level, top, 5)) continue;
            int depth = 2 + random.nextInt(Math.max(1, top.getY() - ground - 1));
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                if (random.nextInt(4) == 0) continue;
                for (int d = 1; d <= depth; d++) breakBlock(level, top.offset(dx, -d, dz));
            }
        }
        for (int i = 0; i < 8; i++) {   // what still stands burns, whatever it is built of (a short line: gen 2)
            WarFireBlock.igniteOnSurface(level, (cx << 4) + random.nextInt(16), (cz << 4) + random.nextInt(16), 2);
        }
        AABB box = new AABB(cx << 4, level.getMinBuildHeight(), cz << 4, (cx << 4) + 16, level.getMaxBuildHeight(), (cz << 4) + 16);
        for (ShinobiCivilianEntity c : level.getEntitiesOfClass(ShinobiCivilianEntity.class, box, c -> c.village() == village)) {
            c.setRemainingFireTicks(200);
            c.hurt(level.damageSources().inFire(), 1000.0F);
        }
        for (net.minecraft.world.entity.Mob m : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box,
                ShinobiVillagerMerchantManager::isManagedMerchant)) {   // its merchants too: no one trades in ash
            m.setRemainingFireTicks(200);
            m.hurt(level.damageSources().inFire(), 1000.0F);
        }
        for (NarutoNpcEntity n : level.getEntitiesOfClass(NarutoNpcEntity.class, box,
                n -> !n.getVariant().unique() && n.getCommanderUuid() == null && VillageAffiliation.of(n.getVariant()) == village)) {
            n.setRemainingFireTicks(200);
            n.hurt(level.damageSources().inFire(), 1000.0F);
        }
    }

    /** A blast hole carved by hand: a rough sphere round the spot, a burnt rim on top. */
    public static int crater(ServerLevel level, BlockPos center, int radius, RandomSource random) {
        int broken = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy * 1.6D + dz * dz);   // flatter than a ball, like a real crater
                    if (d > radius - random.nextFloat() * 1.3F) continue;
                    if (breakBlock(level, center.offset(dx, dy, dz))) broken++;
                }
            }
        }
        for (int i = 0; i < radius * 3; i++) {   // the rim smoulders
            BlockPos rim = center.offset(random.nextInt(radius * 2 + 1) - radius, 0, random.nextInt(radius * 2 + 1) - radius);
            BlockPos floor = rim.below();
            while (floor.getY() > level.getMinBuildHeight() && level.getBlockState(floor).isAir()) floor = floor.below();
            BlockState s = level.getBlockState(floor);
            if (s.is(BlockTags.DIRT) || s.is(Blocks.GRASS_BLOCK) || s.is(BlockTags.SAND)) level.setBlock(floor, Blocks.COARSE_DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (random.nextInt(3) == 0) WarFireBlock.ignite(level, floor.above(), 1);
        }
        return broken;
    }

    /** Broken to air without drops or particles; bedrock and the unbreakable stay. */
    private static boolean breakBlock(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F || !state.getFluidState().isEmpty()) return false;
        level.removeBlockEntity(pos);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        return true;
    }

    private static boolean nearPlayer(ServerLevel level, BlockPos pos, double distance) {
        return level.getNearestPlayer(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, distance, false) != null;
    }
}
