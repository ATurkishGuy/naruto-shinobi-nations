package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ChibakuTenseiManager {
    private static final int BASE_DURATION_TICKS = 20 * 28;
    private static final int BASE_PULL_RADIUS = 46;
    private static final int BASE_BLOCK_SCAN_RADIUS = 36;
    private static final int BASE_MAX_BLOCKS = 9000;
    private static final int BASE_BLOCKS_PER_TICK = 20;
    private static final int BASE_DESTINATION_RADIUS = 13;
    private static final List<ActiveChibakuTensei> ACTIVE = new LinkedList<>();
    // Physical mode (optimization page, off by default), per level 1 / 2 / universal. Rocks keep tearing
    // loose until they hold as many blocks as the original sphere (radius 13 / 26 / 57), so the packed
    // core ends up as big as the old one. Footprint half-size and depth are random, skewed toward small
    // rocks with the odd huge slab; spread is how far from the focus they come from.
    private static final int[] MASS_HALF_MIN = {1, 2, 2};
    private static final int[] MASS_HALF_MAX = {7, 10, 13};
    private static final int[] MASS_DEPTH_MIN = {2, 3, 4};
    private static final int[] MASS_DEPTH_MAX = {8, 11, 15};
    private static final int[] MASS_SPREAD = {34, 70, 130};
    /** Rocks allowed in the air at once, and rocks torn per tick (every other tick on level 1). */
    private static final int[] MASS_IN_FLIGHT = {30, 80, 200};
    private static final int[] MASS_PER_TICK = {1, 1, 2};
    private static final int MASS_ATTEMPT_LIMIT = 6000;
    /** Ticks the black sphere takes to climb from the caster's hand to the core. */
    private static final int[] RISE_TICKS = {70, 90, 110};
    private static final float[] ORB_RADIUS = {1.8F, 2.8F, 4.2F};

    private ChibakuTenseiManager() {
    }

    public static void start(
            ServerLevel level,
            ServerPlayer caster,
            LivingEntity lockedTarget,
            Vec3 focus,
            int jutsuLevel
    ) {
        ChibakuSettings settings = ChibakuSettings.forLevel(jutsuLevel);
        double coreY = Math.min(
                level.getMaxBuildHeight() - 10.0D,
                Math.max(
                        focus.y + settings.coreHeightOffset,
                        caster.getY() + settings.coreHeightOffset - 4.0D
                )
        );
        Vec3 hand = caster.getEyePosition().add(caster.getLookAngle().scale(1.2D));
        Vec3 core = orbitCore(hand, new Vec3(focus.x, coreY, focus.z), caster.getLookAngle());
        int rise = RISE_TICKS[settings.level - 1];
        boolean physical = PerformanceSettings.get(level.getServer()).value(PerformanceSettings.CHIBAKU_PHYSICAL) == 1;
        List<BlockPos> sources = settings.level >= 3 || physical
                ? List.of()
                : collectBlockSources(level, BlockPos.containing(focus), caster.blockPosition(), settings);

        ACTIVE.add(new ActiveChibakuTensei(
                level.dimension(),
                caster.getUUID(),
                lockedTarget == null ? null : lockedTarget.getUUID(),
                focus,
                core,
                level.getGameTime() + settings.durationTicks + rise,
                level.getGameTime() + rise,
                sources,
                settings,
                physical
        ));
        ChibakuCoreEntity.spawn(level, hand, core, rise,
                ACTIVE.get(ACTIVE.size() - 1).id, ORB_RADIUS[settings.level - 1]);

        level.playSound(null, caster.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.55F, 1.65F);
    }

    public static void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (now % 40L == 0L) {
            ChibakuDebrisEntity.pruneCarried(now);
        }
        Iterator<ActiveChibakuTensei> iterator = ACTIVE.iterator();

        while (iterator.hasNext()) {
            ActiveChibakuTensei active = iterator.next();

            if (!active.dimension.equals(level.dimension())) {
                continue;
            }

            if (now > active.expiresAt) {
                active.placePatches(level, true);
                iterator.remove();
                continue;
            }

            active.tick(level, now);
        }
    }

    public static void clear(ServerLevel level) {
        ACTIVE.removeIf(active -> active.dimension.equals(level.dimension()));
    }

    private static ActiveChibakuTensei find(UUID id) {
        for (ActiveChibakuTensei active : ACTIVE) {
            if (active.id.equals(id)) return active;
        }
        return null;
    }

    /**
     * The core sits over the focus, but never almost straight above the hand: the sphere's climb is a
     * log curve over its horizontal travel, which needs some run to show. Closer than 0.6 of the climb,
     * the core moves out along the line to the focus (or the look direction when standing on it).
     */
    static Vec3 orbitCore(Vec3 hand, Vec3 core, Vec3 look) {
        Vec3 flat = new Vec3(core.x - hand.x, 0, core.z - hand.z);
        double run = Math.max(6.0D, (core.y - hand.y) * 0.6D);
        if (flat.length() >= run) return core;
        Vec3 direction = flat.lengthSqr() > 0.25D ? flat.normalize() : new Vec3(look.x, 0, look.z);
        direction = direction.lengthSqr() < 1.0E-4D ? new Vec3(1, 0, 0) : direction.normalize();
        return new Vec3(hand.x + direction.x * run, core.y, hand.z + direction.z * run);
    }

    static boolean isActive(UUID id) {
        return find(id) != null;
    }

    /** A rock has arrived once it touches the packed sphere (or, if the jutsu ended, its old core). */
    static boolean reachedCore(UUID chibakuId, Vec3 rockCenter, double rockReach, Vec3 core) {
        ActiveChibakuTensei active = find(chibakuId);
        double sphere = active == null ? 0.0D : active.packedRadius();
        return rockCenter.distanceTo(core) <= sphere + rockReach + 1.0D;
    }

    /**
     * Packs a rock into the sphere. Its blocks take the open cells of the innermost unfinished shells
     * nearest the impact point, so the sphere stays round and the rock looks squeezed flat onto the
     * surface; they appear over about eight ticks, spreading out from where it hit. If the jutsu has
     * ended the rock freezes where it is.
     */
    static void deposit(ServerLevel level, ChibakuDebrisEntity rock, UUID chibakuId) {
        ActiveChibakuTensei active = find(chibakuId);
        int width = rock.gridWidth();
        List<int[]> order = new ArrayList<>();
        for (int y = 0; y < rock.gridHeight(); y++)
            for (int z = 0; z < width; z++)
                for (int x = 0; x < width; x++)
                    if (!rock.stateAt(x, y, z).isAir()) order.add(new int[]{x, y, z});
        if (active == null) {
            for (int[] cell : order) {
                BlockPos destination = ChibakuDebrisEntity.cellPos(rock.position(), width, cell[0], cell[1], cell[2]);
                if (!level.hasChunkAt(destination) || !ShinobiTerrainProtection.canDamage(level, destination)
                        || !isOpen(level.getBlockState(destination))) continue;
                level.setBlock(destination, ActiveChibakuTensei.stableDestinationState(level, destination,
                        rock.stateAt(cell[0], cell[1], cell[2])), 2);
            }
            rock.crushed(level);
            return;
        }
        Vec3 core = active.core;
        Vec3 direction = rock.center().subtract(core);
        direction = direction.lengthSqr() < 1.0E-6D ? new Vec3(0, 1, 0) : direction.normalize();
        // the rock's leading face lands right at the impact point, its far side further out on the cap
        order.sort((a, b) -> Double.compare(cellCenter(rock, a).distanceToSqr(core), cellCenter(rock, b).distanceToSqr(core)));
        List<BlockPos> spots = active.reserve(level, direction, order.size());
        List<BlockState> states = new ArrayList<>(spots.size());
        for (int k = 0; k < spots.size(); k++) {
            int[] cell = order.get(k);
            states.add(rock.stateAt(cell[0], cell[1], cell[2]));
        }
        if (!spots.isEmpty()) active.patches.add(new Patch(spots, states));
        rock.crushed(level);
    }

    /** A rock's blocks on their way into the sphere: placed a slice per tick, nearest the impact first. */
    private static final class Patch {
        final List<BlockPos> spots;
        final List<BlockState> states;
        final int perTick;
        int next;

        Patch(List<BlockPos> spots, List<BlockState> states) {
            this.spots = spots;
            this.states = states;
            perTick = Math.max(24, (spots.size() + 7) / 8);
        }
    }

    private static Vec3 cellCenter(ChibakuDebrisEntity rock, int[] cell) {
        return Vec3.atCenterOf(ChibakuDebrisEntity.cellPos(rock.position(), rock.gridWidth(), cell[0], cell[1], cell[2]));
    }

    private static boolean isOpen(BlockState state) {
        return (state.isAir() || state.canBeReplaced()) && !state.is(ModBlocks.JUTSU_WATER.get());
    }

    static List<BlockPos> shellOffsets(int radius) {
        return ActiveChibakuTensei.createSphereShellOffsets(radius);
    }

    /**
     * Up to {@code count} indices of the free cells of {@code shell}, those facing {@code direction}
     * first (ties stay in the shell's shuffled order).
     */
    static List<Integer> pickShellCells(List<BlockPos> shell, java.util.BitSet taken, Vec3 direction, int count) {
        int free = shell.size() - taken.cardinality();
        long[] keys = new long[free];
        int n = 0;
        for (int i = taken.nextClearBit(0); i < shell.size(); i = taken.nextClearBit(i + 1)) {
            BlockPos o = shell.get(i);
            double length = Math.sqrt(distanceSquared(o));
            double facing = length == 0 ? 1.0D : (o.getX() * direction.x + o.getY() * direction.y + o.getZ() * direction.z) / length;
            keys[n++] = (long)Math.round((1.0D - facing) * 1_000_000.0D) << 20 | i; // shells stay under 2^20 cells
        }
        java.util.Arrays.sort(keys, 0, n);
        List<Integer> picked = new ArrayList<>(Math.min(count, n));
        for (int k = 0; k < n && picked.size() < count; k++) picked.add((int)(keys[k] & 0xFFFFF));
        return picked;
    }

    /**
     * Highest movable block (water included) in the column within {@code scan} of {@code column}'s y,
     * starting from the world surface and skipping anything inside {@code keepOut} of {@code core}
     * (the packed sphere must not be torn back down).
     */
    private static int surfaceY(ServerLevel level, BlockPos column, int scan, Vec3 core, double keepOut) {
        if (!level.hasChunkAt(column)) return Integer.MIN_VALUE;
        int top = Math.min(column.getY() + scan, level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1);
        for (int y = top; y >= column.getY() - scan; y--) {
            BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
            if (keepOut > 0 && Vec3.atCenterOf(pos).distanceToSqr(core) < keepOut * keepOut) continue;
            if (isMovableBlock(level, pos, level.getBlockState(pos))) return y;
        }
        return Integer.MIN_VALUE;
    }

    /**
     * Tears a chunk of ground (water included) out at {@code column}. Its outline is a random lumpy
     * ellipse inside the square grid; each column keeps its own surface on top and a jagged bottom that
     * is deepest at the centre. Returns null when there is too little ground there (air, protected land).
     */
    static ChibakuDebrisEntity tearMass(ServerLevel level, BlockPos column, int half, int depth, int scan,
                                        UUID chibakuId, Vec3 core, int tier) {
        ActiveChibakuTensei active = find(chibakuId);
        double keepOut = active == null ? 0.0D : active.packedRadius() + 3.0D;
        var random = level.random;
        int width = half * 2 + 1;
        double angle = random.nextDouble() * Math.PI;
        double cos = Math.cos(angle), sin = Math.sin(angle);
        double radiusA = half + 0.75D, radiusB = (half + 0.75D) * (0.55D + random.nextDouble() * 0.45D);
        double phase1 = random.nextDouble() * Math.PI * 2.0D, phase2 = random.nextDouble() * Math.PI * 2.0D;
        int[] tops = new int[width * width];
        int[] bottoms = new int[width * width];
        int maxTop = Integer.MIN_VALUE;
        int minBottom = Integer.MAX_VALUE;
        int footprint = 0;
        for (int z = 0; z < width; z++) {
            for (int x = 0; x < width; x++) {
                tops[z * width + x] = Integer.MIN_VALUE;
                double u = (x - half) * cos + (z - half) * sin, v = (z - half) * cos - (x - half) * sin;
                double phi = Math.atan2(v, u);
                double edge = 1.0D + 0.16D * Math.sin(3.0D * phi + phase1) + 0.1D * Math.sin(5.0D * phi + phase2);
                double r = Math.sqrt((u / radiusA) * (u / radiusA) + (v / radiusB) * (v / radiusB)) / edge;
                if (r > 1.0D && (x != half || z != half)) continue;
                footprint++;
                int top = surfaceY(level, column.offset(x - half, 0, z - half), scan, core, keepOut);
                if (top == Integer.MIN_VALUE) continue;
                tops[z * width + x] = top;
                int columnDepth = Math.max(1, (int)Math.round(depth * Math.sqrt(Math.max(0.0D, 1.0D - r * r))
                        * (0.7D + random.nextDouble() * 0.3D)));
                bottoms[z * width + x] = top - columnDepth + 1;
                maxTop = Math.max(maxTop, top);
                minBottom = Math.min(minBottom, top - columnDepth + 1);
            }
        }
        if (maxTop == Integer.MIN_VALUE) return null;
        int height = Math.min(32, maxTop - minBottom + 1);
        minBottom = maxTop - height + 1;
        int[] cells = new int[width * height * width];
        List<BlockPos> taken = new ArrayList<>();
        for (int z = 0; z < width; z++) {
            for (int x = 0; x < width; x++) {
                int top = tops[z * width + x];
                if (top == Integer.MIN_VALUE) continue;
                for (int y = Math.max(minBottom, bottoms[z * width + x]); y <= top; y++) {
                    BlockPos pos = new BlockPos(column.getX() - half + x, y, column.getZ() - half + z);
                    BlockState state = level.getBlockState(pos);
                    if (!isMovableBlock(level, pos, state) || !ShinobiTerrainProtection.canDamage(level, pos)) continue;
                    cells[((y - minBottom) * width + z) * width + x] = Block.getId(state);
                    taken.add(pos);
                }
            }
        }
        if (taken.size() < footprint / 2 + 1) return null;
        ChibakuDebrisEntity rock = ChibakuDebrisEntity.create(level,
                new Vec3(column.getX() + 0.5D, minBottom, column.getZ() + 0.5D), width, height, cells, chibakuId, core, tier);
        if (rock == null) return null;
        // Flag 2: the hole opens without neighbour cascades (sand, gravel, water edges) across the whole area.
        for (BlockPos pos : taken) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        level.addFreshEntity(rock);
        level.sendParticles(ParticleTypes.EXPLOSION, rock.getX(), maxTop + 1.0D, rock.getZ(), 1, half * 0.5D, 0.2D, half * 0.5D, 0.0D);
        level.playSound(null, BlockPos.containing(rock.position()), SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 2.0F, 0.5F);
        return rock;
    }

    private static List<BlockPos> collectBlockSources(
            ServerLevel level,
            BlockPos focusOrigin,
            BlockPos casterOrigin,
            ChibakuSettings settings
    ) {
        Set<BlockPos> surfaceSources = new LinkedHashSet<>();
        Set<BlockPos> deepSources = new LinkedHashSet<>();

        collectSurfaceSourcesAround(
                level,
                focusOrigin,
                settings.blockScanRadius,
                settings.verticalScan,
                surfaceSources
        );
        collectSurfaceSourcesAround(
                level,
                casterOrigin,
                settings.blockScanRadius,
                settings.verticalScan,
                surfaceSources
        );
        collectDeepSourcesAround(
                level,
                focusOrigin,
                settings.blockScanRadius,
                settings.verticalScan,
                deepSources
        );
        collectDeepSourcesAround(
                level,
                casterOrigin,
                settings.blockScanRadius,
                settings.verticalScan,
                deepSources
        );

        deepSources.removeAll(surfaceSources);
        List<BlockPos> candidates = new ArrayList<>(surfaceSources);
        List<BlockPos> deepCandidates = new ArrayList<>(deepSources);
        Collections.shuffle(candidates);
        Collections.shuffle(deepCandidates);
        candidates.addAll(deepCandidates);

        if (candidates.size() > settings.maxBlocks) {
            return new ArrayList<>(candidates.subList(0, settings.maxBlocks));
        }

        return candidates;
    }

    private static void collectSurfaceSourcesAround(
            ServerLevel level,
            BlockPos origin,
            int radius,
            int verticalScan,
            Set<BlockPos> candidates
    ) {
        int radiusSquared = radius * radius;

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radiusSquared) {
                    continue;
                }

                for (int y = verticalScan; y >= -verticalScan; y--) {
                    BlockPos pos = origin.offset(x, y, z);

                    if (level.hasChunkAt(pos) && isMovableBlock(level, pos, level.getBlockState(pos))) {
                        candidates.add(pos.immutable());
                        break;
                    }
                }
            }
        }
    }

    private static void collectDeepSourcesAround(
            ServerLevel level,
            BlockPos origin,
            int radius,
            int verticalScan,
            Set<BlockPos> candidates
    ) {
        int radiusSquared = radius * radius;

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radiusSquared) {
                    continue;
                }

                for (int y = verticalScan / 2; y >= -verticalScan - 8; y--) {
                    BlockPos pos = origin.offset(x, y, z);

                    if (level.hasChunkAt(pos) && isMovableBlock(level, pos, level.getBlockState(pos))) {
                        candidates.add(pos.immutable());
                    }
                }
            }
        }
    }

    private static boolean isMovableBlock(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(Blocks.WATER)) {
            return true;
        }

        if (state.isAir()
                || state.hasBlockEntity()
                || state.is(Blocks.BEDROCK)
                || state.is(Blocks.END_PORTAL_FRAME)
                || state.is(ModBlocks.JUTSU_FIRE.get())
                || state.is(ModBlocks.JUTSU_WATER.get())
                || !state.getFluidState().isEmpty()
                || state.getFluidState().is(FluidTags.WATER)
                || state.getFluidState().is(FluidTags.LAVA)) {
            return false;
        }

        if (state.getCollisionShape(level, pos).isEmpty()) {
            return false;
        }

        float destroySpeed = state.getDestroySpeed(level, pos);
        return destroySpeed >= 0.0F && destroySpeed <= 50.0F;
    }

    private static List<BlockPos> createFilledSphereOffsets(int radius) {
        List<BlockPos> offsets = new ArrayList<>();
        int radiusSquared = radius * radius;

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    int distanceSquared = x * x + y * y + z * z;

                    if (distanceSquared <= radiusSquared) {
                        offsets.add(new BlockPos(x, y, z));
                    }
                }
            }
        }

        offsets.sort((first, second) -> {
            int firstDistance = distanceSquared(first);
            int secondDistance = distanceSquared(second);

            if (firstDistance != secondDistance) {
                return Integer.compare(firstDistance, secondDistance);
            }

            int firstHash = Math.floorMod(
                    first.getX() * 734287 + first.getY() * 912271 + first.getZ() * 438289,
                    9973
            );
            int secondHash = Math.floorMod(
                    second.getX() * 734287 + second.getY() * 912271 + second.getZ() * 438289,
                    9973
            );
            return Integer.compare(firstHash, secondHash);
        });
        return offsets;
    }

    private static int distanceSquared(BlockPos pos) {
        return pos.getX() * pos.getX()
                + pos.getY() * pos.getY()
                + pos.getZ() * pos.getZ();
    }

    private static boolean shouldPullEntity(
            LivingEntity entity,
            ServerPlayer caster,
            UUID lockedTargetId,
            int jutsuLevel
    ) {
        if (entity == caster || entity.isSpectator()) {
            return false;
        }

        if (lockedTargetId != null && entity.getUUID().equals(lockedTargetId)) {
            return true;
        }

        if (VillageAffiliation.areProtectedAllies(caster.serverLevel(), caster, entity)) {
            return false;
        }

        if (entity instanceof ServerPlayer player
                && PlayerSkillData.get(player, SkillType.NINJUTSU) >= ninjutsuResistance(jutsuLevel)
                && PlayerSkillData.get(player, SkillType.TAIJUTSU) >= 500) {
            return false;
        }

        return true;
    }

    private static int ninjutsuResistance(int jutsuLevel) {
        return 1000 << Math.max(0, Math.min(2, jutsuLevel - 1));
    }

    private static class ActiveChibakuTensei {
        private final ResourceKey<Level> dimension;
        private final UUID casterId;
        private final UUID lockedTargetId;
        private final Vec3 focus;
        private final Vec3 core;
        private final BlockPos coreBlock;
        private final long expiresAt;
        /** The black sphere is still climbing until then; nothing is pulled before it arrives. */
        private final long pullStartsAt;
        private final List<BlockPos> blockSources;
        private final List<BlockPos> destinationOffsets;
        private final ChibakuSettings settings;
        private final UUID id = UUID.randomUUID();
        private final boolean physical;
        /** Recently torn footprints: x, z, half-size, game time; a fresh hole is not torn again while its rock lifts off. */
        private final List<long[]> masses = new ArrayList<>();
        private final List<ChibakuDebrisEntity> inFlight = new ArrayList<>();
        private int massAttempts;
        /** Blocks torn loose so far. */
        private long collected;
        /** The physical core fills shell by shell: current radius, its cells, and which are spoken for. */
        private int shellRadius;
        private List<BlockPos> shell = List.of(BlockPos.ZERO);
        private java.util.BitSet shellTaken = new java.util.BitSet();
        private final List<Patch> patches = new ArrayList<>();
        private int sourceIndex;
        private int destinationIndex;
        private int proceduralSourceRadius;
        private int proceduralSourceShellIndex;
        private List<BlockPos> proceduralSourceShellOffsets = List.of(BlockPos.ZERO);
        private int proceduralDestinationRadius;
        private int proceduralShellIndex;
        private List<BlockPos> proceduralShellOffsets = List.of(BlockPos.ZERO);
        private int repairRadius;
        private int repairShellIndex;
        private List<BlockPos> repairShellOffsets = List.of(BlockPos.ZERO);
        private BlockState repairState = Blocks.STONE.defaultBlockState();

        private ActiveChibakuTensei(
                ResourceKey<Level> dimension,
                UUID casterId,
                UUID lockedTargetId,
                Vec3 focus,
                Vec3 core,
                long expiresAt,
                long pullStartsAt,
                List<BlockPos> blockSources,
                ChibakuSettings settings,
                boolean physical
        ) {
            this.physical = physical;
            this.dimension = dimension;
            this.casterId = casterId;
            this.lockedTargetId = lockedTargetId;
            this.focus = focus;
            this.core = core;
            this.coreBlock = BlockPos.containing(core);
            this.expiresAt = expiresAt;
            this.pullStartsAt = pullStartsAt;
            this.blockSources = blockSources;
            this.settings = settings;
            this.destinationOffsets = settings.level >= 3 || physical
                    ? List.of()
                    : createFilledSphereOffsets(settings.destinationRadius);
        }

        /** Radius the packed sphere has reached. */
        private double packedRadius() {
            return shellRadius;
        }

        /**
         * Claims {@code count} open cells for a rock that hit from {@code direction}: the rest of the
         * innermost unfinished shell first (nearest the impact), then the next shell out.
         */
        private List<BlockPos> reserve(ServerLevel level, Vec3 direction, int count) {
            List<BlockPos> result = new ArrayList<>(count);
            int limit = settings.destinationRadius * 3 / 2 + 4;
            while (result.size() < count && shellRadius <= limit) {
                List<Integer> picked = pickShellCells(shell, shellTaken, direction, count - result.size());
                if (picked.isEmpty()) {
                    shellRadius++;
                    shell = createSphereShellOffsets(shellRadius);
                    shellTaken = new java.util.BitSet(shell.size());
                    continue;
                }
                for (int index : picked) {
                    shellTaken.set(index);
                    BlockPos pos = coreBlock.offset(shell.get(index));
                    if (level.hasChunkAt(pos) && ShinobiTerrainProtection.canDamage(level, pos) && isOpen(level.getBlockState(pos))) {
                        result.add(pos);
                    }
                }
            }
            return result;
        }

        /** Places the next slice of every arriving rock; {@code all} finishes them at once (jutsu ending). */
        private void placePatches(ServerLevel level, boolean all) {
            int budget = all ? Integer.MAX_VALUE : 6000;
            Iterator<Patch> iterator = patches.iterator();
            while (iterator.hasNext() && budget > 0) {
                Patch patch = iterator.next();
                int end = Math.min(patch.spots.size(), patch.next + (all ? patch.spots.size() : Math.min(patch.perTick, budget)));
                for (; patch.next < end; patch.next++, budget--) {
                    BlockPos pos = patch.spots.get(patch.next);
                    if (!isOpen(level.getBlockState(pos))) continue;
                    BlockState placed = stableDestinationState(level, pos, patch.states.get(patch.next));
                    level.setBlock(pos, placed, 2);
                    if (!placed.is(ModBlocks.JUTSU_WATER.get())) repairState = placed;
                }
                if (patch.next >= patch.spots.size()) iterator.remove();
            }
        }

        private void tick(ServerLevel level, long gameTime) {
            placePatches(level, false);
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);

            if (caster == null || gameTime < pullStartsAt) {
                return;
            }
            if (gameTime == pullStartsAt) {
                level.playSound(null, BlockPos.containing(core), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 0.55F);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, core.x, core.y, core.z, 180, 3.0D, 3.0D, 3.0D, 0.18D);
            }

            pullEntities(level, caster);
            if (physical) {
                tearMasses(level, caster, gameTime);
            } else {
                moveBlocks(level);
            }
            if (!physical && settings.level >= 3 && gameTime + 1600L >= expiresAt) {
                repairUniversalSphere(level);
            }

            if (gameTime % 4L == 0L) {
                level.sendParticles(
                        ParticleTypes.REVERSE_PORTAL,
                        core.x,
                        core.y,
                        core.z,
                        38,
                        2.6D,
                        2.6D,
                        2.6D,
                        0.12D
                );
                level.sendParticles(
                        ParticleTypes.CRIT,
                        core.x,
                        core.y,
                        core.z,
                        18,
                        4.0D,
                        4.0D,
                        4.0D,
                        0.18D
                );
            }

            if (gameTime % 40L == 0L) {
                level.playSound(
                        null,
                        BlockPos.containing(core),
                        SoundEvents.BEACON_AMBIENT,
                        SoundSource.PLAYERS,
                        1.2F,
                        0.45F
                );
            }
        }

        /**
         * Physical mode: keep tearing rocks loose until they hold as many blocks as the original sphere,
         * with at most this level's count in the air at once.
         */
        private void tearMasses(ServerLevel level, ServerPlayer caster, long gameTime) {
            int tier = settings.level - 1;
            double target = 4.0D / 3.0D * Math.PI * Math.pow(settings.destinationRadius, 3);
            inFlight.removeIf(Entity::isRemoved);
            masses.removeIf(mass -> gameTime - mass[3] > 40L);
            if (collected >= target || massAttempts >= MASS_ATTEMPT_LIMIT || tier == 0 && gameTime % 2L != 0L) {
                return;
            }
            var random = level.random;
            for (int torn = 0; torn < MASS_PER_TICK[tier] && inFlight.size() < MASS_IN_FLIGHT[tier]; torn++) {
                for (int attempt = 0; attempt < 6 && massAttempts < MASS_ATTEMPT_LIMIT; attempt++) {
                    massAttempts++;
                    // squared random: mostly small rocks, now and then a huge slab
                    double size = random.nextDouble() * random.nextDouble();
                    int half = MASS_HALF_MIN[tier] + (int)Math.round(size * (MASS_HALF_MAX[tier] - MASS_HALF_MIN[tier]));
                    int depth = MASS_DEPTH_MIN[tier] + (int)Math.round((0.35D * random.nextDouble() + 0.65D * size)
                            * (MASS_DEPTH_MAX[tier] - MASS_DEPTH_MIN[tier]));
                    BlockPos origin = random.nextInt(3) == 0 ? caster.blockPosition() : BlockPos.containing(focus);
                    double angle = random.nextDouble() * Math.PI * 2.0D;
                    double distance = Math.sqrt(random.nextDouble()) * MASS_SPREAD[tier];
                    BlockPos column = origin.offset((int)Math.round(Math.cos(angle) * distance), 0, (int)Math.round(Math.sin(angle) * distance));
                    if (overlaps(column, half) || Math.abs(caster.getBlockX() - column.getX()) <= half + 1
                            && Math.abs(caster.getBlockZ() - column.getZ()) <= half + 1) {
                        continue; // the caster keeps their own footing
                    }
                    ChibakuDebrisEntity rock = tearMass(level, column, half, depth, settings.verticalScan, id, core, tier);
                    if (rock != null) {
                        masses.add(new long[]{column.getX(), column.getZ(), half, gameTime});
                        inFlight.add(rock);
                        collected += rock.blockCount();
                        break;
                    }
                }
            }
        }

        private boolean overlaps(BlockPos column, int half) {
            for (long[] mass : masses) {
                if (Math.abs(mass[0] - column.getX()) <= mass[2] + half + 1 && Math.abs(mass[1] - column.getZ()) <= mass[2] + half + 1) {
                    return true;
                }
            }
            return false;
        }

        private void pullEntities(ServerLevel level, ServerPlayer caster) {
            Set<UUID> pulledEntities = new HashSet<>();
            AABB pullArea = new AABB(
                    Math.min(focus.x, core.x) - settings.pullRadius,
                    Math.min(focus.y, core.y) - settings.pullRadius,
                    Math.min(focus.z, core.z) - settings.pullRadius,
                    Math.max(focus.x, core.x) + settings.pullRadius,
                    Math.max(focus.y, core.y) + settings.pullRadius,
                    Math.max(focus.z, core.z) + settings.pullRadius
            );

            long now = level.getGameTime();
            for (LivingEntity livingEntity : level.getEntitiesOfClass(LivingEntity.class, pullArea, LivingEntity::isAlive)) {
                if (!shouldPullEntity(livingEntity, caster, lockedTargetId, settings.level)
                        || ChibakuDebrisEntity.carried(livingEntity, now)) {
                    continue; // riders go up with their rock
                }

                pullEntity(level, livingEntity);
                pulledEntities.add(livingEntity.getUUID());
            }

            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                if (player.serverLevel() != level
                        || pulledEntities.contains(player.getUUID())
                        || ChibakuDebrisEntity.carried(player, now)
                        || !pullArea.contains(player.position())
                        || !shouldPullEntity(player, caster, lockedTargetId, settings.level)) {
                    continue;
                }

                pullEntity(level, player);
                pulledEntities.add(player.getUUID());
            }

            if (lockedTargetId == null || pulledEntities.contains(lockedTargetId)) {
                return;
            }

            Entity lockedEntity = level.getServer().getPlayerList().getPlayer(lockedTargetId);

            if (lockedEntity == null) {
                lockedEntity = level.getEntity(lockedTargetId);
            }

            if (lockedEntity instanceof LivingEntity livingEntity
                    && livingEntity.isAlive()
                    && livingEntity != caster) {
                pullEntity(level, livingEntity);
            }
        }

        private void pullEntity(ServerLevel level, LivingEntity livingEntity) {
            Vec3 bodyCenter = livingEntity.position().add(
                    0.0D,
                    livingEntity.getBbHeight() * 0.55D,
                    0.0D
            );
            Vec3 toCore = core.subtract(bodyCenter);
            double distance = Math.max(1.0D, toCore.length());
            double pullStrength = settings.pullStrength
                    + Math.min(settings.maxExtraPullStrength, settings.pullDistanceBoost / distance);

            if (lockedTargetId != null && livingEntity.getUUID().equals(lockedTargetId)) {
                pullStrength *= 1.85D;
            }

            Vec3 pull = toCore.normalize().scale(pullStrength);

            if (livingEntity instanceof ServerPlayer serverPlayer) {
                Vec3 step = pull.scale(1.25D);
                serverPlayer.setDeltaMovement(step);
                serverPlayer.connection.teleport(
                        serverPlayer.getX() + step.x,
                        serverPlayer.getY() + step.y,
                        serverPlayer.getZ() + step.z,
                        serverPlayer.getYRot(),
                        serverPlayer.getXRot()
                );
                serverPlayer.fallDistance = 0.0F;
                sendPullParticles(level, serverPlayer);
                return;
            }

            Vec3 movement = livingEntity.getDeltaMovement().scale(0.42D).add(pull);
            livingEntity.setDeltaMovement(movement);
            livingEntity.hasImpulse = true;
            livingEntity.fallDistance = 0.0F;
            sendPullParticles(level, livingEntity);
        }

        private void sendPullParticles(ServerLevel level, LivingEntity livingEntity) {
            level.sendParticles(
                    ParticleTypes.PORTAL,
                    livingEntity.getX(),
                    livingEntity.getY() + livingEntity.getBbHeight() * 0.5D,
                    livingEntity.getZ(),
                    3,
                    0.25D,
                    0.45D,
                    0.25D,
                    0.05D
            );
        }

        private void moveBlocks(ServerLevel level) {
            if (settings.level >= 3) {
                moveBlocksProcedurally(level);
                return;
            }
            int moved = 0;

            while (sourceIndex < blockSources.size() && moved < settings.blocksPerTick) {
                BlockPos source = blockSources.get(sourceIndex++);
                BlockState sourceState = level.getBlockState(source);

                if (!isMovableBlock(level, source, sourceState)) {
                    continue;
                }

                BlockPos destination = findDestination(level);

                if (destination == null || source.equals(destination)) {
                    sourceIndex--;
                    break;
                }
                if (!ShinobiTerrainProtection.canDamage(level, source)
                        || !ShinobiTerrainProtection.canDamage(level, destination)) {
                    continue;
                }

                BlockState destinationState = stableDestinationState(level, destination, sourceState);
                level.setBlock(source, Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(destination, destinationState, 3);
                repairState = destinationState.is(ModBlocks.JUTSU_WATER.get())
                        ? Blocks.STONE.defaultBlockState()
                        : destinationState;
                level.sendParticles(
                        ParticleTypes.POOF,
                        source.getX() + 0.5D,
                        source.getY() + 0.5D,
                        source.getZ() + 0.5D,
                        2,
                        0.18D,
                        0.18D,
                        0.18D,
                        0.02D
                );
                moved++;
            }
        }

        private void moveBlocksProcedurally(ServerLevel level) {
            int moved = 0;
            int checked = 0;
            BlockPos focusOrigin = BlockPos.containing(focus);
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            BlockPos casterOrigin = caster == null ? focusOrigin : caster.blockPosition();

            while (moved < settings.blocksPerTick && checked < settings.blocksPerTick * 96) {
                BlockPos offset = nextProceduralSourceOffset();
                if (offset == null) {
                    return;
                }
                checked++;
                BlockPos source = findProceduralSource(level, focusOrigin, casterOrigin, offset);
                if (source == null) {
                    continue;
                }
                BlockState sourceState = level.getBlockState(source);
                BlockPos destination = findProceduralDestination(level);
                if (destination == null) {
                    return;
                }
                if (!ShinobiTerrainProtection.canDamage(level, source)
                        || !ShinobiTerrainProtection.canDamage(level, destination)) {
                    continue;
                }
                BlockState destinationState = stableDestinationState(level, destination, sourceState);
                level.setBlock(source, Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(destination, destinationState, 3);
                repairState = destinationState.is(ModBlocks.JUTSU_WATER.get())
                        ? Blocks.STONE.defaultBlockState()
                        : destinationState;
                moved++;
                if (moved % 12 == 0) {
                    level.sendParticles(ParticleTypes.POOF, source.getX() + 0.5D, source.getY() + 0.5D,
                            source.getZ() + 0.5D, 2, 0.18D, 0.18D, 0.18D, 0.02D);
                }
            }
        }

        private BlockPos nextProceduralSourceOffset() {
            while (proceduralSourceRadius <= settings.blockScanRadius) {
                if (proceduralSourceShellIndex < proceduralSourceShellOffsets.size()) {
                    return proceduralSourceShellOffsets.get(proceduralSourceShellIndex++);
                }
                proceduralSourceRadius++;
                if (proceduralSourceRadius > settings.blockScanRadius) {
                    return null;
                }
                proceduralSourceShellOffsets = createSphereShellOffsets(proceduralSourceRadius);
                proceduralSourceShellIndex = 0;
            }
            return null;
        }

        private BlockPos findProceduralSource(ServerLevel level, BlockPos focusOrigin,
                                               BlockPos casterOrigin, BlockPos offset) {
            BlockPos source = focusOrigin.offset(offset);
            if (isUsableProceduralSource(level, source)) {
                return source;
            }
            if (!casterOrigin.equals(focusOrigin)) {
                source = casterOrigin.offset(offset);
                if (isUsableProceduralSource(level, source)) {
                    return source;
                }
            }
            return null;
        }

        private boolean isUsableProceduralSource(ServerLevel level, BlockPos source) {
            if (!level.hasChunkAt(source)
                    || source.distSqr(coreBlock) <= (long) settings.destinationRadius * settings.destinationRadius) {
                return false;
            }
            return isMovableBlock(level, source, level.getBlockState(source));
        }

        private BlockPos findDestination(ServerLevel level) {
            while (destinationIndex < destinationOffsets.size()) {
                BlockPos pos = coreBlock.offset((Vec3i) destinationOffsets.get(destinationIndex++));
                BlockState destinationState = level.getBlockState(pos);

                if ((!destinationState.isAir() && !destinationState.canBeReplaced())
                        || !destinationState.getFluidState().isEmpty()) {
                    continue;
                }

                return pos;
            }

            return null;
        }

        private BlockPos findProceduralDestination(ServerLevel level) {
            while (proceduralDestinationRadius <= settings.destinationRadius) {
                if (proceduralShellIndex >= proceduralShellOffsets.size()) {
                    proceduralDestinationRadius++;
                    if (proceduralDestinationRadius > settings.destinationRadius) {
                        return null;
                    }
                    proceduralShellOffsets = createSphereShellOffsets(proceduralDestinationRadius);
                    proceduralShellIndex = 0;
                }

                BlockPos offset = proceduralShellOffsets.get(proceduralShellIndex++);
                BlockPos pos = coreBlock.offset(offset);
                BlockState state = level.getBlockState(pos);
                if ((state.isAir() || state.canBeReplaced()) && state.getFluidState().isEmpty()) {
                    return pos;
                }
            }
            return null;
        }

        private static BlockState stableDestinationState(ServerLevel level, BlockPos destination, BlockState sourceState) {
            if (sourceState.is(Blocks.WATER)) {
                return ModBlocks.JUTSU_WATER.get().defaultBlockState();
            }
            if (sourceState.getBlock() instanceof FallingBlock) {
                return Blocks.STONE.defaultBlockState();
            }
            BlockState result = sourceState;
            if (result.hasProperty(BlockStateProperties.PERSISTENT)) {
                result = result.setValue(BlockStateProperties.PERSISTENT, true);
            }
            return result.canSurvive(level, destination)
                    ? result
                    : Blocks.STONE.defaultBlockState();
        }

        private void repairUniversalSphere(ServerLevel level) {
            int processed = 0;
            while (processed < 560 && repairRadius <= settings.destinationRadius) {
                if (repairShellIndex >= repairShellOffsets.size()) {
                    repairRadius++;
                    if (repairRadius > settings.destinationRadius) {
                        return;
                    }
                    repairShellOffsets = createSphereShellOffsets(repairRadius);
                    repairShellIndex = 0;
                }

                BlockPos pos = coreBlock.offset(repairShellOffsets.get(repairShellIndex++));
                processed++;
                if (!level.hasChunkAt(pos)) {
                    continue;
                }
                BlockState current = level.getBlockState(pos);
                if (ShinobiTerrainProtection.canDamage(level, pos)
                        && (current.isAir() || current.canBeReplaced() || !current.getFluidState().isEmpty())) {
                    BlockState fill = repairState.canSurvive(level, pos)
                            ? repairState
                            : Blocks.STONE.defaultBlockState();
                    level.setBlock(pos, fill, 2);
                }
            }
        }

        private static List<BlockPos> createSphereShellOffsets(int radius) {
            List<BlockPos> offsets = new ArrayList<>();
            int outerSquared = radius * radius;
            int innerSquared = (radius - 1) * (radius - 1);

            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    int xySquared = x * x + y * y;
                    if (xySquared > outerSquared) {
                        continue;
                    }
                    int maxZ = (int) Math.floor(Math.sqrt(outerSquared - xySquared));
                    for (int z = -maxZ; z <= maxZ; z++) {
                        int distanceSquared = x * x + y * y + z * z;
                        if (distanceSquared <= outerSquared && distanceSquared > innerSquared) {
                            offsets.add(new BlockPos(x, y, z));
                        }
                    }
                }
            }

            Collections.shuffle(offsets);
            return offsets;
        }

    }

    private record ChibakuSettings(
            int level,
            int durationTicks,
            int pullRadius,
            int blockScanRadius,
            int maxBlocks,
            int blocksPerTick,
            int destinationRadius,
            int verticalScan,
            double coreHeightOffset,
            double pullStrength,
            double maxExtraPullStrength,
            double pullDistanceBoost
    ) {
        private static ChibakuSettings forLevel(int level) {
            if (level >= 3) {
                return new ChibakuSettings(
                        3,
                        BASE_DURATION_TICKS * 10,
                        BASE_PULL_RADIUS * 4,
                        114,
                        820000,
                        160,
                        57,
                        120,
                        90.0D,
                        0.24D,
                        0.52D,
                        8.5D
                );
            }
            if (level >= 2) {
                return new ChibakuSettings(
                        2,
                        BASE_DURATION_TICKS * 2,
                        BASE_PULL_RADIUS * 2,
                        BASE_BLOCK_SCAN_RADIUS * 2,
                        76000,
                        BASE_BLOCKS_PER_TICK,
                        BASE_DESTINATION_RADIUS * 2,
                        72,
                        52.0D,
                        0.24D,
                        0.52D,
                        8.5D
                );
            }

            return new ChibakuSettings(
                    1,
                    BASE_DURATION_TICKS,
                    BASE_PULL_RADIUS,
                    BASE_BLOCK_SCAN_RADIUS,
                    BASE_MAX_BLOCKS,
                    BASE_BLOCKS_PER_TICK,
                    BASE_DESTINATION_RADIUS,
                    36,
                    26.0D,
                    0.24D,
                    0.52D,
                    8.5D
            );
        }
    }
}
