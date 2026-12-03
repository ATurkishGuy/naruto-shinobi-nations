package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Fills the five map villages (in the shinobi world) with civilians (HIKAYE_BOLUM5_6_PLAN.md 2.3): while a player walks a village, it is
 * topped up to the World Settings cap ("Civilians per village", 0 = none), a couple at a time, 20-48 blocks
 * off, on firm street ground (not roofs, leaves or magma), each given the nearest bed or door as its home.
 */
public final class ShinobiCivilians {
    private static final int INTERVAL = 200;
    private static final int PER_ROUND = 2;

    private ShinobiCivilians() {
    }

    /** The map village a spot lies in (the five standard ones), or null outside them. */
    public static ShinobiVillage villageAt(BlockPos position) {
        ShinobiMapZones.Zone zone = ShinobiMapZones.at(position);
        if (zone == null) return null;
        return switch (zone) {
            case KONOHA -> ShinobiVillage.LEAF;
            case SUNAGAKURE -> ShinobiVillage.SAND;
            case KIRIGAKURE -> ShinobiVillage.MIST;
            case KUMOGAKURE -> ShinobiVillage.CLOUD;
            case IWAGAKURE -> ShinobiVillage.STONE;
            default -> null;
        };
    }

    public static void tick(ServerLevel level) {
        if (!level.dimension().equals(ShinobiDimensions.SHINOBI_WORLD) || level.getGameTime() % INTERVAL != 0L) return;   // the map's villages
        int cap = ShinobiWorldSettingsData.get(level).civilianVillageCap();
        if (cap <= 0) return;
        ShinobiCivilianData data = ShinobiCivilianData.get(level.getServer());
        java.util.Set<ShinobiVillage> done = java.util.EnumSet.noneOf(ShinobiVillage.class);
        for (ServerPlayer player : level.players()) {
            ShinobiVillage village = villageAt(player.blockPosition());
            if (village == null || player.isSpectator() || !done.add(village)) continue;   // one round per village
            if (VillageRuinData.get(level.getServer()).isRuined(village)) continue;   // no one lives there now
            for (int i = 0; i < PER_ROUND && data.count(village) < cap; i++) {
                ShinobiCivilianEntity born = spawnNear(level, player, village, (int) (level.getGameTime() / INTERVAL) * 7 + i);
                if (born != null) data.add(village, born.getUUID());
            }
        }
    }

    /** Everyone living in the village, loaded or not. */
    public static int count(ServerLevel level, ShinobiVillage village) {
        return ShinobiCivilianData.get(level.getServer()).count(village);
    }

    /** Four in ten are men, a third women, the rest children. */
    static ShinobiCivilianEntity.Kind rollKind(net.minecraft.util.RandomSource random) {
        float roll = random.nextFloat();
        return roll < 0.40F ? ShinobiCivilianEntity.Kind.MAN : roll < 0.75F ? ShinobiCivilianEntity.Kind.WOMAN : ShinobiCivilianEntity.Kind.CHILD;
    }

    static ShinobiCivilianEntity spawnNear(ServerLevel level, ServerPlayer player, ShinobiVillage village, int seed) {
        BlockPos spot = findSpot(level, player, village, seed);
        if (spot == null) return null;
        ShinobiCivilianEntity civilian = ModEntities.SHINOBI_CIVILIAN.get().create(level);
        if (civilian == null) return null;
        civilian.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        civilian.setup(village, rollKind(level.random), level.random.nextInt(ShinobiCivilianEntity.SKINS), homeNear(level, spot));
        civilian.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null, null);
        return level.addFreshEntity(civilian) ? civilian : null;
    }

    /** The village filled up to this many people round a spot (a story's raid): returns how many came. */
    public static int fill(ServerLevel level, BlockPos around, ShinobiVillage village, int want) {
        int cap = ShinobiWorldSettingsData.get(level).civilianVillageCap();
        if (cap <= 0 || VillageRuinData.get(level.getServer()).isRuined(village)) return 0;
        ShinobiCivilianData data = ShinobiCivilianData.get(level.getServer());
        int here = level.getEntitiesOfClass(ShinobiCivilianEntity.class, new net.minecraft.world.phys.AABB(around).inflate(64.0D),
                c -> c.isAlive() && c.village() == village).size();
        int need = Math.min(want, cap) - here, made = 0;   // who is already round the spot counts; the village cap still holds
        for (int i = 0; i < need * 4 && made < need && data.count(village) < cap; i++) {
            BlockPos spot = findSpot(level, around, village, (int) (level.getGameTime() % 997) + i * 13, 12);
            if (spot == null) continue;
            ShinobiCivilianEntity civilian = ModEntities.SHINOBI_CIVILIAN.get().create(level);
            if (civilian == null) break;
            civilian.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
            civilian.setup(village, rollKind(level.random), level.random.nextInt(ShinobiCivilianEntity.SKINS), homeNear(level, spot));
            civilian.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null, null);
            if (level.addFreshEntity(civilian)) {
                data.add(village, civilian.getUUID());
                made++;
            }
        }
        return made;
    }

    private static boolean safeGround(ServerLevel level, BlockPos below) {
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(below);
        if (!state.isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) return false;
        if (state.is(net.minecraft.tags.BlockTags.LEAVES) || state.is(net.minecraft.tags.BlockTags.CAMPFIRES)) return false;
        return !state.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) && !state.is(net.minecraft.world.level.block.Blocks.CACTUS);
    }

    /** A home for the newcomer: the nearest bed around, else the nearest door (stood inside it), else where it was born. */
    static BlockPos homeNear(ServerLevel level, BlockPos spot) {
        BlockPos bed = null, door = null;
        double bedDistance = Double.MAX_VALUE, doorDistance = Double.MAX_VALUE;
        for (BlockPos at : BlockPos.betweenClosed(spot.offset(-16, -4, -16), spot.offset(16, 4, 16))) {
            net.minecraft.world.level.block.state.BlockState state = level.getBlockState(at);
            double distance = at.distSqr(spot);
            if (state.is(net.minecraft.tags.BlockTags.BEDS) && distance < bedDistance) {
                bed = at.immutable();
                bedDistance = distance;
            } else if (state.is(net.minecraft.tags.BlockTags.WOODEN_DOORS) && distance < doorDistance
                    && state.getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) {
                door = at.immutable();
                doorDistance = distance;
            }
        }
        if (bed != null) return bed;
        return door != null ? door : spot;
    }

    private static BlockPos findSpot(ServerLevel level, ServerPlayer player, ShinobiVillage village, int seed) {
        return findSpot(level, player.blockPosition(), village, seed, 0);
    }

    /** reach 0: 20-48 blocks off a player, near their height; otherwise anywhere within 48 of the spot, near its height. */
    private static BlockPos findSpot(ServerLevel level, BlockPos origin, ShinobiVillage village, int seed, int reach) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = (seed * 0.61D + attempt * 1.13D) % Mth.TWO_PI;
            int distance = (reach > 0 ? 4 : 20) + Math.floorMod(seed * 7 + attempt * 11, reach > 0 ? 45 : 29);   // 20-48 blocks off (4-48 round a spot)
            int x = Mth.floor(origin.getX() + 0.5D + Math.cos(angle) * distance);
            int z = Mth.floor(origin.getZ() + 0.5D + Math.sin(angle) * distance);
            if (!level.hasChunkAt(new BlockPos(x, 0, z))) continue;
            BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (villageAt(spot) != village) continue;
            int below = reach > 0 ? reach : 4, above = reach > 0 ? reach : 3;
            if (spot.getY() < origin.getY() - below || spot.getY() > origin.getY() + above) continue;   // a roof, a pit
            if (!level.getFluidState(spot).isEmpty() || !level.getFluidState(spot.below()).isEmpty()) continue;
            if (!level.getBlockState(spot).isAir() || !level.getBlockState(spot.above()).isAir()) continue;
            if (!safeGround(level, spot.below())) continue;
            // a roof has a room under it; the street has earth for blocks down
            if (level.getBlockState(spot.below(2)).isAir() || level.getBlockState(spot.below(3)).isAir()) continue;
            if (!level.noCollision(ModEntities.SHINOBI_CIVILIAN.get().getAABB(x + 0.5D, spot.getY(), z + 0.5D))) continue;
            return spot;
        }
        return null;
    }
}
