package org.narutoshinobinations.mod;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class NarutoNpcSpawnManager {
    private static final int SPAWN_ZONE_VERSION = 2;
    private static final int VILLAGE_SPAWN_BUFFER = 100;
    private static final long WILDERNESS_SPAWN_INTERVAL_TICKS = 1200L;
    private static final float WILDERNESS_SPAWN_CHANCE = 0.03F; // a quarter of the old 0.12: fewer shinobi outside villages
    private static final int MAX_WILDERNESS_POPULATION_NEAR_PLAYER = 8;
    private static final long ROGUE_TEAM_SPAWN_INTERVAL_TICKS = 2400L;
    private static final float ROGUE_TEAM_SPAWN_CHANCE = 0.002F; // a quarter of the old 0.008
    private static final int MAX_ROGUE_NINJA_NEAR_PLAYER = 4;
    private static final long OVERWORLD_SPAWN_INTERVAL_TICKS = 1200L;
    private static final float OVERWORLD_SPAWN_CHANCE = 0.03F; // a quarter of the old 0.12
    private static final int MAX_OVERWORLD_SHINOBI_NEAR_PLAYER = 8;
    private static final List<NarutoNpcVariant> OVERWORLD_SHINOBI = Arrays.stream(NarutoNpcVariant.values())
            .filter(variant -> variant != NarutoNpcVariant.MISSION_BROKER && variant != NarutoNpcVariant.SHINOBI_WORKER)
            .toList();
    private static final List<NarutoNpcVariant> WILDERNESS_SHINOBI = List.of(
            NarutoNpcVariant.LEAF_GENIN, NarutoNpcVariant.LEAF_CHUNIN, NarutoNpcVariant.LEAF_JONIN,
            NarutoNpcVariant.SAND_GENIN, NarutoNpcVariant.SAND_CHUNIN, NarutoNpcVariant.SAND_JONIN,
            NarutoNpcVariant.MIST_GENIN, NarutoNpcVariant.MIST_CHUNIN, NarutoNpcVariant.MIST_JONIN,
            NarutoNpcVariant.CLOUD_GENIN, NarutoNpcVariant.CLOUD_CHUNIN, NarutoNpcVariant.CLOUD_JONIN,
            NarutoNpcVariant.STONE_GENIN, NarutoNpcVariant.STONE_CHUNIN, NarutoNpcVariant.STONE_JONIN,
            NarutoNpcVariant.ANBU, NarutoNpcVariant.ROGUE_NINJA
    );
    private static final List<NarutoNpcVariant> UNIQUE_SHINOBI = Arrays.stream(NarutoNpcVariant.values())
            .filter(NarutoNpcVariant::unique)
            .toList();

    private NarutoNpcSpawnManager() {
    }

    public static void tick(ServerLevel level) {
        if (level.players().isEmpty()) return;
        if (level.getGameTime() % 100L == 50L
                && (level.dimension().equals(Level.OVERWORLD) || ShinobiDimensions.isShinobiWorld(level))) sweepDisallowed(level);
        if (level.dimension().equals(Level.OVERWORLD)) {
            spawnOverworldShinobi(level);
            return;
        }
        if (!ShinobiDimensions.isShinobiWorld(level)) return;

        NarutoWorldData.get(level).upgradeSpawnZones(SPAWN_ZONE_VERSION);
        long gameTime = level.getGameTime();
        if (gameTime % 200L == 0L) ShinobiVillagerMerchantManager.tick(level);
        ShinobiWorldSettingsData settings = ShinobiWorldSettingsData.get(level);
        if (!settings.shinobiWorldShinobiSpawns()) return;
        if (gameTime % 200L == 0L) {
            spawnMissingUniqueShinobi(level);
            spawnRankedPatrols(level);
        }
        if (gameTime % ROGUE_TEAM_SPAWN_INTERVAL_TICKS == 0L) spawnRogueTeams(level);
        if (gameTime % WILDERNESS_SPAWN_INTERVAL_TICKS == 0L) spawnWildernessShinobi(level);
    }

    /**
     * A spawn setting turned off takes its shinobi away too, not only the new ones (user, 3 Dec: "the setting is off,
     * yet they are still there"): the ones the world brought (natural spawns) that it would not bring now leave. Story,
     * owned, hired, worker and unique ones stay.
     */
    static void sweepDisallowed(ServerLevel level) {
        ShinobiWorldSettingsData s = ShinobiWorldSettingsData.get(level);
        boolean overworld = level.dimension().equals(Level.OVERWORLD);
        for (ServerPlayer player : level.players()) {
            for (NarutoNpcEntity npc : level.getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(160.0D),
                    // story allies from the hostile side (Akatsuki, rogues won over) carry the story tag or an owner: never swept
                    n -> n.isNaturalShinobiSpawn() && !n.getVariant().unique() && !n.isShadowClone()
                            && !n.getPersistentData().contains("NsnStoryNpc")
                            && n.getCommanderUuid() == null && !n.villageWorker() && !ShinobiHire.isHired(n))) {
                boolean hostile = npc.getVariant().hostile() || npc.isHostileTo(player);
                boolean allowed = overworld
                        ? (hostile ? s.overworldHostileShinobiSpawns() : s.overworldShinobiSpawns())
                        : s.shinobiWorldShinobiSpawns() && (!hostile || s.shinobiWorldHostileShinobiSpawns());
                if (!allowed) npc.discard();
            }
        }
    }

    private static void spawnOverworldShinobi(ServerLevel level) {
        ShinobiWorldSettingsData settings = ShinobiWorldSettingsData.get(level);
        if ((!settings.overworldShinobiSpawns() && !settings.overworldHostileShinobiSpawns())
                || level.getGameTime() % OVERWORLD_SPAWN_INTERVAL_TICKS != 0L) return;

        for (ServerPlayer player : level.players()) {
            if (level.random.nextFloat() > OVERWORLD_SPAWN_CHANCE) continue;
            AABB area = player.getBoundingBox().inflate(128.0D);
            int nearby = level.getEntitiesOfClass(NarutoNpcEntity.class, area,
                    npc -> !npc.isShadowClone()).size();
            if (nearby >= MAX_OVERWORLD_SHINOBI_NEAR_PLAYER) continue;

            List<NarutoNpcVariant> eligible = OVERWORLD_SHINOBI.stream()
                    .filter(variant -> variant.hostile()
                            ? settings.overworldHostileShinobiSpawns()
                            : settings.overworldShinobiSpawns() && VillageAffiliation.of(variant) != null)
                    .filter(variant -> !variant.unique()
                            || !NarutoNpcPopulationManager.isUniquePresent(level, variant))
                    .toList();
            if (eligible.isEmpty()) continue;
            NarutoNpcVariant variant = randomVariant(level, eligible);
            BlockPos position = findOverworldPositionNear(level, player, 40, 88, level.random.nextInt());
            if (variant.hostile() && !hostileRoll(level)) continue;
            if (position != null && !(variant.hostile() && nearVillageLand(level, position))) spawnOverworld(level, variant, position);
        }
    }

    private static NarutoNpcEntity spawnOverworld(ServerLevel level, NarutoNpcVariant variant, BlockPos position) {
        NarutoNpcEntity entity = ModEntities.NARUTO_NPC.get().create(level);
        if (entity == null) return null;
        entity.moveTo(position.getX() + 0.5D, position.getY(), position.getZ() + 0.5D,
                level.random.nextFloat() * 360.0F, 0.0F);
        entity.setVariant(variant);
        entity.finalizeSpawn(level, level.getCurrentDifficultyAt(position), MobSpawnType.EVENT, null, null);
        entity.markNaturalShinobiSpawn();
        if (variant.unique()) entity.restrictTo(position, 72);
        return level.addFreshEntity(entity) ? entity : null;
    }

    private static void spawnMissingUniqueShinobi(ServerLevel level) {
        boolean hostileSpawns = ShinobiWorldSettingsData.get(level).shinobiWorldHostileShinobiSpawns();
        List<NarutoNpcVariant> missing = UNIQUE_SHINOBI.stream()
                .filter(variant -> hostileSpawns || !variant.hostile())
                .filter(variant -> !NarutoNpcPopulationManager.isUniquePresent(level, variant))
                .toList();
        if (missing.isEmpty()) return;

        int spawned = 0;
        int start = level.random.nextInt(missing.size());
        for (int offset = 0; offset < missing.size() && spawned < 5; offset++) {
            NarutoNpcVariant variant = missing.get((start + offset) % missing.size());
            ShinobiMapZones.Zone home = uniqueHome(variant);
            BlockPos position;
            NarutoNpcEntity entity;
            if (home != null) {
                // The Swordsmen's zone includes open water, so use the loaded shoreline.
                position = home == ShinobiMapZones.Zone.SEVEN_SWORDSMEN_HIDEOUT
                        ? findPositionInZone(level, home, level.random.nextInt(), pos -> safeOrganizationSurface(level, variant, pos))
                        : findPositionInZone(level, home, 7000 + variant.ordinal() * 137);
                entity = position == null ? null : spawn(level, variant, position, true);
            } else {
                position = findUniqueWildernessPosition(level, variant);
                entity = position == null ? null : spawnWilderness(level, variant, position);
            }
            if (entity != null) spawned++;
        }
    }

    static ShinobiMapZones.Zone uniqueHome(NarutoNpcVariant variant) {
        if (variant == NarutoNpcVariant.PAIN || variant == NarutoNpcVariant.KONAN) {
            return ShinobiMapZones.Zone.AMEGAKURE;
        }
        return ShinobiMapZones.forFaction(variant.faction());
    }

    static boolean hasChangedOrganizationHome(NarutoNpcVariant variant) {
        return variant.faction() == NarutoNpcVariant.Faction.SEVEN_SWORDSMEN
                || variant == NarutoNpcVariant.GOZU || variant == NarutoNpcVariant.RINJI;
    }

    static BlockPos findOrganizationHome(ServerLevel level, NarutoNpcEntity npc, ShinobiMapZones.Zone home) {
        // Sample different loaded columns on retries so a blocked surface cannot stall relocation.
        return findPositionInZone(level, home, level.random.nextInt(), pos ->
                safeOrganizationSurface(level, npc.getVariant(), pos)
                        && level.noCollision(npc, npc.getBoundingBox().move(
                                pos.getX() + 0.5D - npc.getX(), pos.getY() - npc.getY(), pos.getZ() + 0.5D - npc.getZ())));
    }

    private static boolean safeOrganizationSurface(ServerLevel level, NarutoNpcVariant variant, BlockPos pos) {
        return ShinobiMapZones.allows(variant, pos) && level.getWorldBorder().isWithinBounds(pos)
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    private static BlockPos findUniqueWildernessPosition(ServerLevel level, NarutoNpcVariant variant) {
        for (ServerPlayer player : level.players()) {
            if (!ShinobiMapZones.insidePlayableMap(player.blockPosition())) continue;
            BlockPos position = findWildernessPositionNear(level, player, 48, 96,
                    variant.ordinal() * 31 + level.random.nextInt());
            if (position != null) return position;
        }
        return null;
    }

    private static void spawnWildernessShinobi(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            BlockPos playerPosition = player.blockPosition();
            if (!ShinobiMapZones.insidePlayableMap(playerPosition)
                    || ShinobiMapZones.isWithinMajorVillageBuffer(playerPosition, VILLAGE_SPAWN_BUFFER)
                    || level.random.nextFloat() > WILDERNESS_SPAWN_CHANCE) {
                continue;
            }

            AABB area = player.getBoundingBox().inflate(128.0D);
            int nearby = level.getEntitiesOfClass(NarutoNpcEntity.class, area,
                    npc -> !npc.isShadowClone() && !npc.getVariant().unique()).size();
            if (nearby >= MAX_WILDERNESS_POPULATION_NEAR_PLAYER) continue;

            List<NarutoNpcVariant> eligible = WILDERNESS_SHINOBI.stream()
                    .filter(variant -> ShinobiWorldSettingsData.get(level).shinobiWorldHostileShinobiSpawns()
                            || !variant.hostile())
                    .filter(variant -> !hasMissingVillageUnique(level, VillageAffiliation.of(variant)))
                    .toList();
            if (eligible.isEmpty()) continue;
            NarutoNpcVariant variant = selectWildernessVariant(level, player, eligible);
            if (variant.hostile() && !hostileRoll(level)) continue;
            BlockPos position = findWildernessPositionNear(level, player, 40, 88, level.random.nextInt());
            if (position != null) spawnWilderness(level, variant, position);
        }
    }

    /**
     * Keeps the remaining wilderness encounters varied without turning every
     * journey into an ambush. Friendly scouts are most common, neutral scouts
     * are less common, and war/rogue encounters are deliberately rare.
     */
    private static NarutoNpcVariant selectWildernessVariant(ServerLevel level, ServerPlayer player,
                                                             List<NarutoNpcVariant> eligible) {
        ShinobiVillage playerVillage = PlayerNinjaProgressData.village(player);
        VillageDiplomacyData diplomacy = VillageDiplomacyData.get(level);
        List<NarutoNpcVariant> friendly = eligible.stream()
                .filter(variant -> playerVillage != null && VillageAffiliation.of(variant) == playerVillage)
                .toList();
        List<NarutoNpcVariant> neutral = eligible.stream()
                .filter(variant -> {
                    ShinobiVillage village = VillageAffiliation.of(variant);
                    return village != null && village != playerVillage
                            && (playerVillage == null
                            || diplomacy.relation(playerVillage, village) != VillageRelation.WAR);
                })
                .toList();
        List<NarutoNpcVariant> hostile = eligible.stream()
                .filter(variant -> {
                    ShinobiVillage village = VillageAffiliation.of(variant);
                    return variant == NarutoNpcVariant.ROGUE_NINJA
                            || playerVillage != null && village != null
                            && diplomacy.relation(playerVillage, village) == VillageRelation.WAR;
                })
                .toList();

        float roll = level.random.nextFloat();
        if (roll < 0.65F && !friendly.isEmpty()) return randomVariant(level, friendly);
        if (roll < 0.95F && !neutral.isEmpty()) return randomVariant(level, neutral);
        if (!hostile.isEmpty()) return randomVariant(level, hostile);
        if (!friendly.isEmpty()) return randomVariant(level, friendly);
        if (!neutral.isEmpty()) return randomVariant(level, neutral);
        return randomVariant(level, eligible);
    }

    /** The world's hostile spawn setting (% of the base rate; over 100 lets every roll through, the cap stays the base). */
    private static boolean hostileRoll(ServerLevel level) {
        return level.random.nextInt(100) < ShinobiWorldSettingsData.get(level).hostileSpawnPercent();
    }

    private static NarutoNpcVariant randomVariant(ServerLevel level, List<NarutoNpcVariant> variants) {
        return variants.get(level.random.nextInt(variants.size()));
    }

    private static void spawnDefaultKage(ServerLevel level) {
        NarutoWorldData data = NarutoWorldData.get(level);
        List<NarutoNpcVariant> variants = List.of(
                NarutoNpcVariant.TSUNADE, NarutoNpcVariant.GAARA, NarutoNpcVariant.MEI,
                NarutoNpcVariant.RAIKAGE, NarutoNpcVariant.ONOKI);
        List<ShinobiMapZones.Zone> zones = List.of(
                ShinobiMapZones.Zone.KONOHA, ShinobiMapZones.Zone.SUNAGAKURE,
                ShinobiMapZones.Zone.KIRIGAKURE, ShinobiMapZones.Zone.KUMOGAKURE,
                ShinobiMapZones.Zone.IWAGAKURE);
        for (int i = 0; i < variants.size(); i++) {
            NarutoNpcVariant variant = variants.get(i);
            if (data.isAlive(variant)) continue;
            BlockPos position = findPositionInZone(level, zones.get(i), 7000 + i * 137);
            if (position != null) spawn(level, variant, position, true);
        }
    }

    private static void spawnAmegakureLeaders(ServerLevel level) {
        NarutoWorldData data = NarutoWorldData.get(level);
        for (NarutoNpcVariant variant : List.of(NarutoNpcVariant.PAIN, NarutoNpcVariant.KONAN)) {
            if (data.isAlive(variant)) continue;
            BlockPos position = findPositionInZone(level, ShinobiMapZones.Zone.AMEGAKURE, variant.ordinal() * 31);
            if (position != null) spawn(level, variant, position, true);
        }
    }

    private static void spawnRogueTeams(ServerLevel level) {
        if (!ShinobiWorldSettingsData.get(level).shinobiWorldHostileShinobiSpawns()) return;
        for (ServerPlayer player : level.players()) {
            if (!ShinobiMapZones.isWilderness(player.blockPosition())
                    || !ShinobiMapZones.insidePlayableMap(player.blockPosition())
                    || level.random.nextFloat() > ROGUE_TEAM_SPAWN_CHANCE || !hostileRoll(level)) continue;

            AABB area = player.getBoundingBox().inflate(96.0D);
            int nearby = level.getEntitiesOfClass(NarutoNpcEntity.class, area,
                    npc -> npc.getVariant() == NarutoNpcVariant.ROGUE_NINJA).size();
            if (nearby >= MAX_ROGUE_NINJA_NEAR_PLAYER) continue;

            BlockPos first = findPositionNear(level, player, NarutoNpcVariant.ROGUE_NINJA, 34, 60, 29);
            if (first == null || nearVillageLand(level, first)) continue;   // the player stood outside, the spot is by a village
            NarutoNpcEntity one = spawn(level, NarutoNpcVariant.ROGUE_NINJA, first, true);
            NarutoNpcEntity two = spawn(level, NarutoNpcVariant.ROGUE_NINJA,
                    findNearbySurface(level, first.offset(2, 0, 2)), true);
            if (one != null && one.isHostileTo(player)) one.setTarget(player);   // a ninja of no village passes in peace
            if (two != null && two.isHostileTo(player)) two.setTarget(player);
        }
    }

    private static void spawnRankedPatrols(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            ShinobiMapZones.Zone zone = ShinobiMapZones.at(player.blockPosition());
            if (zone == null || !zone.majorVillage() || zone == ShinobiMapZones.Zone.AMEGAKURE) continue;
            ShinobiVillage village = villageForZone(zone);
            if (village == null || hasMissingVillageUnique(level, village)) continue;
            int population = countVillagePopulation(level, zone);
            int cap = ShinobiWorldSettingsData.get(level).npcVillageCap();
            int limit = cap <= 0 ? Integer.MAX_VALUE : cap;
            if (population >= limit || level.random.nextFloat() > 0.72F) continue;

            NarutoNpcVariant first = patrolFor(level, zone, level.random.nextBoolean());
            NarutoNpcVariant second = patrolFor(level, zone, false);
            // somewhere on the village's land that is loaded, not right by the player; else near the player as before
            BlockPos origin = landSpot(level, village, player);
            if (origin == null) origin = findPositionNear(level, player, first, 22, 42, 43);
            if (origin == null) continue;
            spawn(level, first, origin, true);
            if (population + 1 < limit) {
                spawn(level, second, findNearbySurface(level, origin.offset(2, 0, 2)), true);
            }
        }
    }

    /** A spot on the village's land, in a loaded chunk 24-120 blocks from the player (a few tries), or null. */
    private static BlockPos landSpot(ServerLevel level, ShinobiVillage village, ServerPlayer player) {
        List<Long> land = new java.util.ArrayList<>(VillageLandData.get(level).all(village.key()));
        if (land.isEmpty()) return null;
        for (int tries = 0; tries < 10; tries++) {
            long chunk = land.get(level.random.nextInt(land.size()));
            int x = (net.minecraft.world.level.ChunkPos.getX(chunk) << 4) + 8, z = (net.minecraft.world.level.ChunkPos.getZ(chunk) << 4) + 8;
            double d = Math.hypot(x - player.getX(), z - player.getZ());
            if (d < 24 || d > 120 || !level.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos at = findNearbySurface(level, new BlockPos(x, (int) player.getY(), z));
            if (at != null) return at;
        }
        return null;
    }

    /** Within about 100 blocks of any village's land (bought land too): no enemy is born there. */
    static boolean nearVillageLand(ServerLevel level, BlockPos position) {
        VillageLandData land = VillageLandData.get(level);
        int cx = position.getX() >> 4, cz = position.getZ() >> 4;
        for (int dx = -6; dx <= 6; dx += 2) {
            for (int dz = -6; dz <= 6; dz += 2) {
                if (land.owner(VillageLandRules.pack(cx + dx, cz + dz)) != null) return true;
            }
        }
        return false;
    }

    private static int countVillagePopulation(ServerLevel level, ShinobiMapZones.Zone zone) {
        ShinobiVillage village = villageForZone(zone);
        return village == null ? 0 : NarutoNpcPopulationManager.population(level, village);
    }

    private static boolean hasMissingVillageUnique(ServerLevel level, ShinobiVillage village) {
        if (village == null) return false;
        return UNIQUE_SHINOBI.stream().anyMatch(variant -> VillageAffiliation.of(variant) == village
                && !NarutoNpcPopulationManager.isUniquePresent(level, variant)
                && NarutoNpcPopulationManager.uniqueRespawn.test(level, variant));   // killed for good: not waited for
    }

    private static ShinobiVillage villageForZone(ShinobiMapZones.Zone zone) {
        return switch (zone) {
            case KONOHA -> ShinobiVillage.LEAF;
            case SUNAGAKURE -> ShinobiVillage.SAND;
            case KIRIGAKURE -> ShinobiVillage.MIST;
            case KUMOGAKURE -> ShinobiVillage.CLOUD;
            case IWAGAKURE -> ShinobiVillage.STONE;
            case AMEGAKURE, SOUND_HIDEOUT, AKATSUKI_HIDEOUT, SEVEN_SWORDSMEN_HIDEOUT -> null;
        };
    }

    private static NarutoNpcVariant patrolFor(ServerLevel level, ShinobiMapZones.Zone zone, boolean leader) {
        return switch (zone) {
            case KONOHA -> leader
                    ? (level.random.nextFloat() < 0.2F ? NarutoNpcVariant.ANBU : NarutoNpcVariant.LEAF_JONIN)
                    : (level.random.nextBoolean() ? NarutoNpcVariant.LEAF_CHUNIN : NarutoNpcVariant.LEAF_GENIN);
            case SUNAGAKURE -> leader ? NarutoNpcVariant.SAND_JONIN
                    : (level.random.nextBoolean() ? NarutoNpcVariant.SAND_CHUNIN : NarutoNpcVariant.SAND_GENIN);
            case KIRIGAKURE -> leader ? NarutoNpcVariant.MIST_JONIN
                    : (level.random.nextBoolean() ? NarutoNpcVariant.MIST_CHUNIN : NarutoNpcVariant.MIST_GENIN);
            case KUMOGAKURE -> leader ? NarutoNpcVariant.CLOUD_JONIN
                    : (level.random.nextBoolean() ? NarutoNpcVariant.CLOUD_CHUNIN : NarutoNpcVariant.CLOUD_GENIN);
            case IWAGAKURE -> leader ? NarutoNpcVariant.STONE_JONIN
                    : (level.random.nextBoolean() ? NarutoNpcVariant.STONE_CHUNIN : NarutoNpcVariant.STONE_GENIN);
            case AMEGAKURE, SOUND_HIDEOUT, AKATSUKI_HIDEOUT, SEVEN_SWORDSMEN_HIDEOUT -> NarutoNpcVariant.ROGUE_NINJA;
        };
    }

    private static NarutoNpcEntity spawn(ServerLevel level, NarutoNpcVariant variant, BlockPos position,
                                         boolean naturalSpawn) {
        if (naturalSpawn && ShinobiDimensions.isShinobiWorld(level)
                && (!ShinobiWorldSettingsData.get(level).shinobiWorldShinobiSpawns()
                || variant.hostile()
                && !ShinobiWorldSettingsData.get(level).shinobiWorldHostileShinobiSpawns())) {
            return null;
        }
        if (!ShinobiMapZones.allows(variant, position)) return null;
        if (!level.getBlockState(position).getCollisionShape(level, position).isEmpty()
                || !level.getBlockState(position.above()).getCollisionShape(level, position.above()).isEmpty()) {
            position = findNearbySurface(level, position);
        }
        if (!ShinobiMapZones.allows(variant, position)) return null;

        NarutoNpcEntity entity = ModEntities.NARUTO_NPC.get().create(level);
        if (entity == null) return null;
        entity.moveTo(position.getX() + 0.5D, position.getY(), position.getZ() + 0.5D,
                level.random.nextFloat() * 360.0F, 0.0F);
        entity.setVariant(variant);
        entity.finalizeSpawn(level, level.getCurrentDifficultyAt(position), MobSpawnType.EVENT, null, null);
        if (naturalSpawn) entity.markNaturalShinobiSpawn();
        if (variant.unique()) entity.restrictTo(position, 72);
        if (naturalSpawn && !variant.unique() && ShinobiDimensions.isShinobiWorld(level)
                && !ShinobiWorldSettingsData.get(level).shinobiWorldHostileShinobiSpawns()
                && hostileToNearbyPlayer(level, entity)) return null;
        if (!level.addFreshEntity(entity)) return null;
        if (naturalSpawn) NarutoWorldData.get(level).recordNaturalSpawn(ShinobiMapZones.at(position));
        if (variant.unique()) NarutoWorldData.get(level).markSpawned(variant, entity.getUUID(), entity.blockPosition());
        return entity;
    }

    private static NarutoNpcEntity spawnWilderness(ServerLevel level, NarutoNpcVariant variant, BlockPos position) {
        ShinobiWorldSettingsData settings = ShinobiWorldSettingsData.get(level);
        if (!settings.shinobiWorldShinobiSpawns()
                || variant.hostile() && !settings.shinobiWorldHostileShinobiSpawns()) return null;
        if (!ShinobiMapZones.insidePlayableMap(position)
                || ShinobiMapZones.isWithinMajorVillageBuffer(position, VILLAGE_SPAWN_BUFFER)
                || variant.hostile() && nearVillageLand(level, position)) {
            return null;
        }
        if (!level.getBlockState(position).getCollisionShape(level, position).isEmpty()
                || !level.getBlockState(position.above()).getCollisionShape(level, position.above()).isEmpty()) {
            position = findNearbySurface(level, position);
        }
        if (!ShinobiMapZones.insidePlayableMap(position)
                || ShinobiMapZones.isWithinMajorVillageBuffer(position, VILLAGE_SPAWN_BUFFER)) {
            return null;
        }

        NarutoNpcEntity entity = ModEntities.NARUTO_NPC.get().create(level);
        if (entity == null) return null;
        entity.moveTo(position.getX() + 0.5D, position.getY(), position.getZ() + 0.5D,
                level.random.nextFloat() * 360.0F, 0.0F);
        entity.setVariant(variant);
        entity.finalizeSpawn(level, level.getCurrentDifficultyAt(position), MobSpawnType.EVENT, null, null);
        entity.markNaturalShinobiSpawn();
        if (variant.unique()) entity.restrictTo(position, 72);
        if (!settings.shinobiWorldHostileShinobiSpawns() && hostileToNearbyPlayer(level, entity)) return null;   // hostile spawns off: no village enemy either
        if (!level.addFreshEntity(entity)) return null;
        if (variant.unique()) NarutoWorldData.get(level).markSpawned(variant, entity.getUUID(), entity.blockPosition());
        return entity;
    }

    private static boolean hostileToNearbyPlayer(ServerLevel level, NarutoNpcEntity entity) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(entity) < 160.0D * 160.0D && entity.isHostileTo(player)) return true;
        }
        return false;
    }

    private static BlockPos findPositionInZone(ServerLevel level, ShinobiMapZones.Zone zone, int seed) {
        return findPositionInZone(level, zone, seed, pos -> true);
    }

    private static BlockPos findPositionInZone(ServerLevel level, ShinobiMapZones.Zone zone, int seed,
                                               java.util.function.Predicate<BlockPos> valid) {
        int width = Math.max(1, zone.maxX() - zone.minX() + 1);
        int depth = Math.max(1, zone.maxZ() - zone.minZ() + 1);
        for (int attempt = 0; attempt < 32; attempt++) {
            int x = zone.minX() + Math.floorMod(seed * 17 + attempt * 73, width);
            int z = zone.minZ() + Math.floorMod(seed * 29 + attempt * 97, depth);
            BlockPos horizontal = new BlockPos(x, 0, z);
            if (!level.hasChunkAt(horizontal)) continue;
            BlockPos candidate = surface(level, x, z);
            if (level.getBlockState(candidate).isAir() && level.getBlockState(candidate.above()).isAir()
                    && valid.test(candidate)) return candidate;
        }
        return null;
    }

    private static BlockPos findPositionNear(ServerLevel level, ServerPlayer player, NarutoNpcVariant variant,
                                             int minimumDistance, int maximumDistance, int angleSeed) {
        int range = Math.max(1, maximumDistance - minimumDistance + 1);
        for (int attempt = 0; attempt < 18; attempt++) {
            double angle = (angleSeed * 0.37D + attempt * 0.91D) % Mth.TWO_PI;
            int distance = minimumDistance + Math.floorMod(angleSeed + attempt * 13, range);
            BlockPos horizontal = new BlockPos(
                    Mth.floor(player.getX() + Math.cos(angle) * distance), player.getBlockY(),
                    Mth.floor(player.getZ() + Math.sin(angle) * distance));
            if (!level.hasChunkAt(horizontal) || !ShinobiMapZones.allows(variant, horizontal)) continue;
            BlockPos candidate = surface(level, horizontal.getX(), horizontal.getZ());
            if (ShinobiMapZones.allows(variant, candidate)
                    && level.getBlockState(candidate).isAir() && level.getBlockState(candidate.above()).isAir()) {
                return candidate;
            }
        }
        return null;
    }

    private static BlockPos findWildernessPositionNear(ServerLevel level, ServerPlayer player,
                                                        int minimumDistance, int maximumDistance, int angleSeed) {
        int range = Math.max(1, maximumDistance - minimumDistance + 1);
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = (angleSeed * 0.37D + attempt * 0.91D) % Mth.TWO_PI;
            int distance = minimumDistance + Math.floorMod(angleSeed + attempt * 13, range);
            BlockPos horizontal = new BlockPos(
                    Mth.floor(player.getX() + Math.cos(angle) * distance), player.getBlockY(),
                    Mth.floor(player.getZ() + Math.sin(angle) * distance));
            if (!level.hasChunkAt(horizontal)
                    || !ShinobiMapZones.insidePlayableMap(horizontal)
                    || ShinobiMapZones.isWithinMajorVillageBuffer(horizontal, VILLAGE_SPAWN_BUFFER)) {
                continue;
            }
            BlockPos candidate = surface(level, horizontal.getX(), horizontal.getZ());
            if (level.getBlockState(candidate).isAir() && level.getBlockState(candidate.above()).isAir()) {
                return candidate;
            }
        }
        return null;
    }

    private static BlockPos findOverworldPositionNear(ServerLevel level, ServerPlayer player,
                                                       int minimumDistance, int maximumDistance, int angleSeed) {
        int range = Math.max(1, maximumDistance - minimumDistance + 1);
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = (angleSeed * 0.37D + attempt * 0.91D) % Mth.TWO_PI;
            int distance = minimumDistance + Math.floorMod(angleSeed + attempt * 13, range);
            int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
            BlockPos horizontal = new BlockPos(x, player.getBlockY(), z);
            if (!level.hasChunkAt(horizontal)) continue;
            BlockPos candidate = surface(level, x, z);
            if (level.getWorldBorder().isWithinBounds(candidate)
                    && level.getBlockState(candidate).isAir()
                    && level.getBlockState(candidate.above()).isAir()) return candidate;
        }
        return null;
    }

    private static BlockPos findNearbySurface(ServerLevel level, BlockPos origin) {
        for (int radius = 0; radius <= 8; radius += 2) {
            for (int dx = -radius; dx <= radius; dx += 2) {
                for (int dz = -radius; dz <= radius; dz += 2) {
                    BlockPos candidate = surface(level, origin.getX() + dx, origin.getZ() + dz);
                    if (level.getBlockState(candidate).isAir() && level.getBlockState(candidate.above()).isAir()) {
                        return candidate;
                    }
                }
            }
        }
        return surface(level, origin.getX(), origin.getZ());
    }

    private static BlockPos surface(ServerLevel level, int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }
}
