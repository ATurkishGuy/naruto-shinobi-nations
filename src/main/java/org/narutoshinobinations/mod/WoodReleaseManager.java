package org.narutoshinobinations.mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class WoodReleaseManager {
    public static final int NATIVITY_CHAKRA_PER_HALF_SECOND = 580;
    public static final int WOOD_WALK_CHAKRA_PER_SECOND = 40;
    // 100 % rates are the original forest; the optimization page scales them (PerformanceSettings).
    private static final int NATIVITY_BLOCKS_PER_TICK = 128;
    private static final int MAX_NATIVITY_BLOCKS_PER_LEVEL_TICK = 256;
    private static final int NATIVITY_BLOCKS_PER_STRUCTURE_TICK = 6;
    private static final int NATIVITY_WAVE_TICKS = 40;
    private static final int TREE_BIND_BLOCKS_PER_TICK = 12;
    private static final int MAX_NATIVITY_STRUCTURES = 144;
    private static final Map<UUID, NativityTask> NATIVITY_TASKS = new HashMap<>();
    private static final List<TreeBindTask> TREE_BIND_TASKS = new ArrayList<>();
    private static final Set<UUID> WOOD_WALKERS = new HashSet<>();
    private static final Map<UUID, Integer> WOOD_WALK_TICKS = new HashMap<>();
    private static final BlockState LOG = Blocks.OAK_LOG.defaultBlockState();
    private static final BlockState BARK = Blocks.OAK_WOOD.defaultBlockState();
    private static final BlockState KNOT = Blocks.DARK_OAK_WOOD.defaultBlockState();
    private static final BlockState LEAVES =
            Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, Boolean.TRUE);

    private WoodReleaseManager() {
    }

    public static boolean startNativity(ServerPlayer player) {
        NativityTask existingTask = NATIVITY_TASKS.get(player.getUUID());

        if (existingTask != null && !existingTask.dimension.equals(player.level().dimension())) {
            NATIVITY_TASKS.remove(player.getUUID());
            existingTask = null;
        }

        if (existingTask != null && existingTask.channeling) {
            return true;
        }

        if (!PlayerSkillData.consumeChakra(player, NATIVITY_CHAKRA_PER_HALF_SECOND)) {
            player.displayClientMessage(ModText.text("message.nativity_not_enough_chakra"), true);
            return false;
        }

        if (existingTask != null) {
            existingTask.channeling = true;
            existingTask.tick = 0;
            existingTask.enqueueWave(player.serverLevel(), player.blockPosition(), nativityRadius(player.serverLevel()));
            return true;
        }

        NativityTask task = new NativityTask(player);
        NATIVITY_TASKS.put(player.getUUID(), task);
        task.enqueueWave(player.serverLevel(), player.blockPosition(), nativityRadius(player.serverLevel()));
        player.serverLevel().playSound(
                null,
                player.blockPosition(),
                SoundEvents.AZALEA_PLACE,
                SoundSource.PLAYERS,
                1.8F,
                0.62F
        );
        player.displayClientMessage(
                ModText.text("message.nativity_hold", NATIVITY_CHAKRA_PER_HALF_SECOND, "0.5"),
                true
        );
        return true;
    }

    public static void stopNativity(ServerPlayer player) {
        NATIVITY_TASKS.remove(player.getUUID());
    }

    public static void startTreeBind(ServerLevel level, ServerPlayer owner, LivingEntity target) {
        TREE_BIND_TASKS.add(new TreeBindTask(level, owner, target));
    }

    public static boolean toggleWoodWalk(ServerPlayer player) {
        UUID playerUuid = player.getUUID();

        if (WOOD_WALKERS.remove(playerUuid)) {
            WOOD_WALK_TICKS.remove(playerUuid);
            player.displayClientMessage(ModText.text("message.wood_walk_deactivated"), true);
            return true;
        }

        if (!PlayerSkillData.hasChakra(player, WOOD_WALK_CHAKRA_PER_SECOND)) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }

        WOOD_WALKERS.add(playerUuid);
        WOOD_WALK_TICKS.put(playerUuid, 0);
        player.displayClientMessage(ModText.text("message.wood_walk_activated"), true);
        return true;
    }

    public static void tickWoodWalk(ServerPlayer player) {
        UUID playerUuid = player.getUUID();

        if (!WOOD_WALKERS.contains(playerUuid)) {
            return;
        }

        if (!player.isAlive() || player.isSpectator()) {
            WOOD_WALKERS.remove(playerUuid);
            WOOD_WALK_TICKS.remove(playerUuid);
            return;
        }

        int activeTicks = WOOD_WALK_TICKS.getOrDefault(playerUuid, 0) + 1;

        if (activeTicks >= 20) {
            activeTicks = 0;

            if (!PlayerSkillData.consumeChakra(player, WOOD_WALK_CHAKRA_PER_SECOND)) {
                WOOD_WALKERS.remove(playerUuid);
                WOOD_WALK_TICKS.remove(playerUuid);
                player.displayClientMessage(ModText.text("message.wood_walk_ended_chakra"), true);
                return;
            }
        }

        WOOD_WALK_TICKS.put(playerUuid, activeTicks);
        ServerLevel level = player.serverLevel();
        int platformY = net.minecraft.util.Mth.floor(player.getY()) - 1;
        BlockPos center = new BlockPos(
                net.minecraft.util.Mth.floor(player.getX()),
                platformY,
                net.minecraft.util.Mth.floor(player.getZ())
        );
        BlockState oakWood = Blocks.OAK_WOOD.defaultBlockState();

        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos pos = center.offset(x, 0, z);
                BlockState current = level.getBlockState(pos);

                if (current.isAir() || current.canBeReplaced() || !current.getFluidState().isEmpty()) {
                    level.setBlock(pos, oakWood, 3);
                }
            }
        }
    }

    private static int nativityRadius(ServerLevel level) {
        return PerformanceSettings.get(level.getServer()).value(PerformanceSettings.NATIVITY_DIAMETER);
    }

    /** {@code base} at {@code percent} percent, never below 1. */
    static int scaled(int base, int percent) {
        return Math.max(1, (int)Math.round(base * percent / 100.0D));
    }

    public static void tick(ServerLevel level) {
        if (!NATIVITY_TASKS.isEmpty()) {
            tickNativity(level);
        }

        Iterator<TreeBindTask> bindIterator = TREE_BIND_TASKS.iterator();

        while (bindIterator.hasNext()) {
            TreeBindTask task = bindIterator.next();

            if (task.level == level && !task.tick()) {
                bindIterator.remove();
            }
        }
    }

    private static void tickNativity(ServerLevel level) {
        PerformanceSettings settings = PerformanceSettings.get(level.getServer());
        int speed = settings.value(PerformanceSettings.NATIVITY_SPEED);
        int radius = settings.value(PerformanceSettings.NATIVITY_DIAMETER);
        int activeNativityCount = 0;

        for (NativityTask task : NATIVITY_TASKS.values()) {
            if (task.dimension.equals(level.dimension())) {
                activeNativityCount++;
            }
        }

        int perCaster = scaled(NATIVITY_BLOCKS_PER_TICK, speed);
        int nativityBudget = activeNativityCount == 0
                ? perCaster
                : Math.max(1, scaled(MAX_NATIVITY_BLOCKS_PER_LEVEL_TICK, speed) / activeNativityCount);
        Iterator<Map.Entry<UUID, NativityTask>> nativityIterator = NATIVITY_TASKS.entrySet().iterator();

        while (nativityIterator.hasNext()) {
            NativityTask task = nativityIterator.next().getValue();

            if (!task.tick(level, Math.min(perCaster, nativityBudget), speed, radius)) {
                nativityIterator.remove();
            }
        }
    }

    public static void clearPlayer(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        NATIVITY_TASKS.remove(playerUuid);
        WOOD_WALKERS.remove(playerUuid);
        WOOD_WALK_TICKS.remove(playerUuid);
        TREE_BIND_TASKS.removeIf(task -> task.ownerUuid.equals(playerUuid));
    }

    public static void clear(ServerLevel level) {
        NATIVITY_TASKS.entrySet().removeIf(entry -> entry.getValue().dimension.equals(level.dimension()));
        TREE_BIND_TASKS.removeIf(task -> task.level == level);

        for (ServerPlayer player : level.players()) {
            clearPlayer(player);
        }
    }

    static int nativityInnerRadius(int wave) {
        return 3 * (wave == 0 ? 14 : Math.min(116, 36 + Math.max(0, wave) * 16));
    }

    static int nativityOuterRadius(int wave) {
        int originalInner = wave == 0 ? 14 : Math.min(116, 36 + Math.max(0, wave) * 16);
        return 3 * (wave == 0 ? 84 : Math.min(172, originalInner + 48));
    }

    private static final class NativityTask {
        private final UUID ownerUuid;
        private final ResourceKey<Level> dimension;
        private final List<GrowingStructure> structures = new ArrayList<>();
        private final Queue<StructureRequest> pendingStructures = new ArrayDeque<>();
        private boolean channeling = true;
        private int tick;
        private int wave;

        private NativityTask(ServerPlayer owner) {
            ownerUuid = owner.getUUID();
            dimension = owner.level().dimension();
        }

        private boolean tick(ServerLevel level, int placementBudget, int speed, int diameter) {
            if (!level.dimension().equals(dimension)) {
                return true;
            }

            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerUuid);

            if (owner == null || owner.level() != level || !owner.isAlive()) {
                return false;
            }

            tick++;
            int waveTicks = Math.max(5, (int)Math.round(NATIVITY_WAVE_TICKS * 100.0D / speed));

            if (channeling && tick % 10 == 0 && !PlayerSkillData.consumeChakra(owner, NATIVITY_CHAKRA_PER_HALF_SECOND)) {
                channeling = false;
                structures.clear();
                owner.displayClientMessage(ModText.text("message.nativity_ended_chakra"), true);
                return false;
            }
            if (channeling && tick % waveTicks == 0 && structureCount() < MAX_NATIVITY_STRUCTURES) {
                enqueueWave(level, owner.blockPosition(), diameter);
            }

            int starts = Math.max(1, (int)Math.round(speed / 100.0D));
            for (int started = 0; started < starts
                    && !pendingStructures.isEmpty() && structures.size() < MAX_NATIVITY_STRUCTURES; started++) {
                structures.add(pendingStructures.remove().build(level, speed));
            }

            int placed = 0;
            int perStructure = scaled(NATIVITY_BLOCKS_PER_STRUCTURE_TICK, speed);
            Iterator<GrowingStructure> structureIterator = structures.iterator();

            while (structureIterator.hasNext() && placed < placementBudget) {
                GrowingStructure structure = structureIterator.next();
                int remainingBudget = placementBudget - placed;
                placed += structure.tick(level, Math.min(perStructure, remainingBudget), owner.blockPosition());

                if (structure.isFinished()) {
                    structureIterator.remove();
                }
            }

            if (placed > 0 && tick % 5 == 0) {
                level.playSound(
                        null,
                        owner.blockPosition(),
                        SoundEvents.WOOD_PLACE,
                        SoundSource.PLAYERS,
                        0.75F,
                        0.65F + level.random.nextFloat() * 0.2F
                );
            }

            return channeling;
        }

        /**
         * One growth wave, scattered over the whole wave area instead of a ring of trees joined to the caster
         * by straight spokes: leaning giant trees, trunks that burst out of the ground and dive back in,
         * roots that meander and hump through the soil, and branches bridging neighbouring crowns.
         * Wave 0 erupts right around the caster.
         */
        /** {@code diameter} is the whole forest's span in blocks; every wave scales with it. */
        private void enqueueWave(ServerLevel level, BlockPos playerPos, int diameter) {
            RandomSource random = level.random;
            int trees = wave == 0 ? 24 : 10 + Math.min(6, wave);
            double scale = diameter / (double)PerformanceSettings.NATIVITY_DIAMETER_DEFAULT;
            double inner = (wave == 0 ? 8 : nativityInnerRadius(wave)) * scale;
            double outer = nativityOuterRadius(wave) * scale;
            List<Vec3> crowns = new ArrayList<>();

            for (int i = 0; i < trees; i++) {
                BlockPos base = randomGround(level, playerPos, inner, outer, random);
                if (base == null) continue;
                int height = 26 + random.nextInt(21);
                double lean = Math.tan(Math.toRadians(random.nextInt(32)));
                double leanAngle = random.nextDouble() * Math.PI * 2.0D;
                double leanX = Math.cos(leanAngle) * lean;
                double leanZ = Math.sin(leanAngle) * lean;
                queueStructure(new TreeRequest(base, height, random.nextFloat() < 0.48F ? 2 : 1, leanX, leanZ));
                double h = height * (0.45D + random.nextDouble() * 0.3D);
                crowns.add(new Vec3(base.getX() + leanX * h, base.getY() + h, base.getZ() + leanZ * h));
            }

            for (int i = 0; i < trees / 2; i++) {
                BlockPos a = randomGround(level, playerPos, inner * 0.7D, outer, random);
                if (a == null) continue;
                double angle = random.nextDouble() * Math.PI * 2.0D;
                int span = 12 + random.nextInt(22);
                BlockPos column = a.offset((int)Math.round(Math.cos(angle) * span), 0, (int)Math.round(Math.sin(angle) * span));
                if (!level.hasChunkAt(column)) continue;
                BlockPos b = findGround(level, column, 16, 24);
                Vec3 from = Vec3.atBottomCenterOf(a);
                Vec3 to = Vec3.atBottomCenterOf(b);
                Vec3 side = new Vec3(-Math.sin(angle), 0.0D, Math.cos(angle)).scale((random.nextDouble() - 0.5D) * span * 0.6D);
                double apex = 8 + random.nextInt(16);
                queueStructure(new PathRequest(List.of(
                        from.add(0, -2, 0),
                        from.add(0, apex * 0.55D, 0).add(side.scale(0.3D)),
                        from.lerp(to, 0.5D).add(0, apex, 0).add(side),
                        to.add(0, apex * 0.5D, 0).add(side.scale(0.3D)),
                        to.add(0, -2, 0)), 2.2D, 1.2D, 0, random.nextBoolean()));
            }

            for (int i = 0; i < trees; i++) {
                BlockPos start = randomGround(level, playerPos, wave == 0 ? 3 : inner * 0.6D, outer, random);
                if (start == null) continue;
                double heading = random.nextDouble() * Math.PI * 2.0D;
                List<Vec3> points = new ArrayList<>();
                points.add(Vec3.atBottomCenterOf(start).add(0, -1, 0));
                BlockPos cursor = start;
                int joints = 4 + random.nextInt(3);
                for (int k = 1; k <= joints; k++) {
                    heading += (random.nextDouble() - 0.5D) * 1.6D;
                    int step = 7 + random.nextInt(8);
                    BlockPos column = cursor.offset((int)Math.round(Math.cos(heading) * step), 0, (int)Math.round(Math.sin(heading) * step));
                    if (!level.hasChunkAt(column)) break;
                    cursor = findGround(level, column, 12, 16);
                    // alternate dives into the soil with humps above it
                    double rise = k % 2 == 1 ? 1 + random.nextInt(4) : -1;
                    points.add(Vec3.atBottomCenterOf(cursor).add(0, rise, 0));
                }
                if (points.size() > 2) {
                    queueStructure(new PathRequest(points, 1.6D + random.nextDouble() * 0.8D, 0.7D, 1, false));
                }
            }

            for (int i = 0; i < crowns.size(); i++) {
                if (random.nextFloat() > 0.6F) continue;
                Vec3 from = crowns.get(i);
                Vec3 nearest = null;
                for (int j = 0; j < crowns.size(); j++) {
                    Vec3 other = crowns.get(j);
                    double d = other.distanceToSqr(from);
                    if (j != i && d < 40 * 40 && d > 36 && (nearest == null || d < nearest.distanceToSqr(from))) nearest = other;
                }
                if (nearest == null) continue;
                Vec3 middle = from.lerp(nearest, 0.5D).add(0, 3 + random.nextInt(6), 0)
                        .add((random.nextDouble() - 0.5D) * 8, 0, (random.nextDouble() - 0.5D) * 8);
                queueStructure(new PathRequest(List.of(from, middle, nearest), 1.4D, 1.0D, 0, true));
            }

            wave++;
        }

        private int structureCount() {
            return structures.size() + pendingStructures.size();
        }

        private void queueStructure(StructureRequest request) {
            if (structureCount() < MAX_NATIVITY_STRUCTURES) {
                pendingStructures.add(request);
            }
        }
    }

    /**
     * Random ground spot in the annulus around {@code center}, weighted toward its inner edge so each wave
     * is densest where it begins (area-uniform spacing left ~90 blocks between trees); null if not loaded.
     */
    private static BlockPos randomGround(ServerLevel level, BlockPos center, double inner, double outer, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double u = random.nextDouble();
        double distance = inner + Math.max(0.0D, outer - inner) * u * u;
        BlockPos column = center.offset((int)Math.round(Math.cos(angle) * distance), 0, (int)Math.round(Math.sin(angle) * distance));
        return level.hasChunkAt(column) ? findGround(level, column, 16, 24) : null;
    }

    /** Stage delays were tuned at 100 % speed. */
    private static int stageDelay(int base, int speed) {
        return (int)Math.round(base * 100.0D / speed);
    }

    private interface StructureRequest {
        GrowingStructure build(ServerLevel level, int speed);
    }

    private record TreeRequest(BlockPos base, int height, int trunkRadius, double leanX, double leanZ) implements StructureRequest {
        @Override
        public GrowingStructure build(ServerLevel level, int speed) {
            return GrowingStructure.byHeight(createGiantTree(level, base, height, trunkRadius, leanX, leanZ), stageDelay(4, speed));
        }
    }

    /** A wooden tube along a Catmull-Rom curve, grown from its first point to its last. */
    private record PathRequest(List<Vec3> points, double startRadius, double endRadius, int delay, boolean leafy) implements StructureRequest {
        @Override
        public GrowingStructure build(ServerLevel level, int speed) {
            return new GrowingStructure(createTube(level, points, startRadius, endRadius, leafy), stageDelay(delay, speed));
        }
    }

    private static final class TreeBindTask {
        private final ServerLevel level;
        private final UUID ownerUuid;
        private final UUID targetUuid;
        private final Queue<WoodPlacement> pending;
        private int tick;

        private TreeBindTask(ServerLevel level, ServerPlayer owner, LivingEntity target) {
            this.level = level;
            ownerUuid = owner.getUUID();
            targetUuid = target.getUUID();
            pending = new ArrayDeque<>(createTangledBind(level, target.blockPosition()));
        }

        private boolean tick() {
            tick++;
            Entity entity = level.getEntity(targetUuid);

            if (entity instanceof LivingEntity target && target.isAlive() && tick <= 200) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 8, false, false));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 8, 1, false, false));
                target.setDeltaMovement(target.getDeltaMovement().multiply(0.08D, 0.0D, 0.08D));
                target.hasImpulse = true;
            }

            int placed = 0;

            while (placed < TREE_BIND_BLOCKS_PER_TICK && !pending.isEmpty()) {
                WoodPlacement placement = pending.remove();

                if (placeWood(level, placement.pos(), placement.state())) {
                    placed++;
                    level.sendParticles(
                            ParticleTypes.COMPOSTER,
                            placement.pos().getX() + 0.5D,
                            placement.pos().getY() + 0.5D,
                            placement.pos().getZ() + 0.5D,
                            3,
                            0.2D,
                            0.25D,
                            0.2D,
                            0.04D
                    );
                }
            }

            if (placed > 0) {
                level.playSound(
                        null,
                        BlockPos.containing(entity == null ? net.minecraft.world.phys.Vec3.ZERO : entity.position()),
                        SoundEvents.WOOD_PLACE,
                        SoundSource.PLAYERS,
                        0.8F,
                        0.65F + level.random.nextFloat() * 0.25F
                );
            }

            return !pending.isEmpty() && level.getServer().getPlayerList().getPlayer(ownerUuid) != null;
        }
    }

    private static final class GrowingStructure {
        private final Queue<Queue<WoodPlacement>> stages = new ArrayDeque<>();
        private final int delayBetweenStages;
        private int cooldown;

        private GrowingStructure(List<List<WoodPlacement>> stages, int delayBetweenStages) {
            for (List<WoodPlacement> stage : stages) {
                if (!stage.isEmpty()) {
                    this.stages.add(new ArrayDeque<>(stage));
                }
            }

            this.delayBetweenStages = delayBetweenStages;
        }

        private static GrowingStructure byHeight(List<WoodPlacement> placements, int delayBetweenStages) {
            placements.sort(Comparator.comparingInt(placement -> placement.pos().getY()));
            List<List<WoodPlacement>> layers = new ArrayList<>();
            List<WoodPlacement> currentLayer = null;
            int currentY = Integer.MIN_VALUE;

            for (WoodPlacement placement : placements) {
                if (placement.pos().getY() != currentY) {
                    currentY = placement.pos().getY();
                    currentLayer = new ArrayList<>();
                    layers.add(currentLayer);
                }

                currentLayer.add(placement);
            }

            return new GrowingStructure(layers, delayBetweenStages);
        }

        private int tick(ServerLevel level, int budget, BlockPos protectedCenter) {
            if (cooldown > 0) {
                cooldown--;
                return 0;
            }

            Queue<WoodPlacement> stage = stages.peek();

            if (stage == null) {
                return 0;
            }

            int placed = 0;
            int attempts = 0;

            while (placed < budget && !stage.isEmpty() && attempts < budget * 3) {
                attempts++;
                WoodPlacement placement = stage.remove();

                if (placeWood(level, placement.pos(), placement.state(), protectedCenter)) {
                    placed++;

                    if (placed % 8 == 0) {
                        level.sendParticles(
                                ParticleTypes.COMPOSTER,
                                placement.pos().getX() + 0.5D,
                                placement.pos().getY() + 0.6D,
                                placement.pos().getZ() + 0.5D,
                                3,
                                0.2D,
                                0.25D,
                                0.2D,
                                0.04D
                        );
                    }
                }
            }

            if (stage.isEmpty()) {
                stages.remove();
                cooldown = delayBetweenStages;
            }

            return placed;
        }

        private boolean isFinished() {
            return stages.isEmpty();
        }
    }

    private static List<List<WoodPlacement>> createTube(
            ServerLevel level,
            List<Vec3> points,
            double startRadius,
            double endRadius,
            boolean leafy
    ) {
        RandomSource random = level.random;
        List<List<WoodPlacement>> stages = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        double length = 0.0D;
        for (int i = 1; i < points.size(); i++) {
            length += points.get(i).distanceTo(points.get(i - 1));
        }
        int samples = Math.max(2, (int)Math.ceil(length / 0.6D));
        List<WoodPlacement> stage = new ArrayList<>();
        Vec3 highest = points.get(0);

        for (int s = 0; s <= samples; s++) {
            double u = s / (double)samples;
            Vec3 c = catmullRom(points, u);
            if (c.y > highest.y) highest = c;
            double radius = startRadius + (endRadius - startRadius) * u;
            int reach = (int)Math.ceil(radius);
            for (int ox = -reach; ox <= reach; ox++) {
                for (int oy = -reach; oy <= reach; oy++) {
                    for (int oz = -reach; oz <= reach; oz++) {
                        if (ox * ox + oy * oy + oz * oz <= radius * radius + 0.5D) {
                            BlockPos pos = BlockPos.containing(c.x + ox, c.y + oy, c.z + oz);
                            if (seen.add(pos)) stage.add(new WoodPlacement(pos, random.nextFloat() < 0.06F ? KNOT : BARK));
                        }
                    }
                }
            }
            if (stage.size() >= 24 || s == samples) {
                stages.add(stage);
                stage = new ArrayList<>();
            }
        }

        if (leafy) {
            List<WoodPlacement> leaves = new ArrayList<>();
            addLeafCrown(leaves, BlockPos.containing(highest).above(2), 3 + random.nextInt(2), random);
            stages.add(leaves);
        }
        return stages;
    }

    /** Uniform Catmull-Rom spline through every point (end points repeated), u in [0, 1]. */
    static Vec3 catmullRom(List<Vec3> points, double u) {
        int segments = points.size() - 1;
        double f = Math.max(0.0D, Math.min(1.0D, u)) * segments;
        int i = Math.min(segments - 1, (int)f);
        double t = f - i;
        Vec3 p0 = points.get(Math.max(0, i - 1));
        Vec3 p1 = points.get(i);
        Vec3 p2 = points.get(i + 1);
        Vec3 p3 = points.get(Math.min(segments, i + 2));
        double t2 = t * t;
        double t3 = t2 * t;
        return p1.scale(2.0D)
                .add(p2.subtract(p0).scale(t))
                .add(p0.scale(2.0D).subtract(p1.scale(5.0D)).add(p2.scale(4.0D)).subtract(p3).scale(t2))
                .add(p3.subtract(p0).add(p1.scale(3.0D)).subtract(p2.scale(3.0D)).scale(t3))
                .scale(0.5D);
    }

    /**
     * A Wood Release giant: buttress roots that flare into the ground, a leaning trunk that wanders on a slow helix
     * with two bark strands spiralling around it, and recursive branches (each forking once or twice) that
     * end in leaf crowns. All wood is bark-on-every-side with a few darker knots.
     */
    private static List<WoodPlacement> createGiantTree(
            ServerLevel level,
            BlockPos base,
            int height,
            int trunkRadius,
            double leanX,
            double leanZ
    ) {
        List<WoodPlacement> placements = new ArrayList<>();
        RandomSource random = level.random;
        double phase = random.nextDouble() * Math.PI * 2.0D;
        double twist = 0.6D + random.nextDouble() * 0.9D;
        double swayAmount = 1.5D + random.nextDouble() * 2.5D;

        int roots = 4 + random.nextInt(3);
        for (int r = 0; r < roots; r++) {
            double angle = phase + r * Math.PI * 2.0D / roots + random.nextDouble() * 0.5D;
            int length = 5 + random.nextInt(6);
            for (int step = 0; step <= length; step++) {
                double progress = step / (double)length;
                double reach = trunkRadius + step;
                int thick = progress < 0.45D ? 1 : 0;
                disc(placements, base, Math.cos(angle) * reach, 3.0D - progress * 4.5D, Math.sin(angle) * reach, thick, random);
            }
        }

        double cx = 0.0D;
        double cz = 0.0D;
        for (int y = 0; y < height; y++) {
            double t = y / (double)height;
            cx = Math.sin(phase + t * twist * Math.PI * 2.0D) * swayAmount * t + leanX * y;
            cz = Math.cos(phase * 1.3D + t * twist * Math.PI * 2.0D) * swayAmount * t + leanZ * y;
            int radius = y < 6 ? trunkRadius + 1 + (6 - y) / 3 : Math.max(1, (int)Math.round(trunkRadius * (1.0D - 0.3D * t)));
            disc(placements, base, cx, y, cz, radius, random);
            for (int strand = 0; strand < 2; strand++) {
                double angle = phase + strand * Math.PI + t * twist * Math.PI * 4.0D;
                disc(placements, base, cx + Math.cos(angle) * (radius + 0.7D), y, cz + Math.sin(angle) * (radius + 0.7D), 0, random);
            }

            if (y > height * 0.35D && y < height - 3 && y % 4 == 0) {
                double angle = phase + y * 2.39996D; // golden angle keeps the branches spread around the trunk
                double rise = 0.25D + random.nextDouble() * 0.35D;
                branch(placements, base, cx, y, cz, Math.cos(angle), rise, Math.sin(angle),
                        7 + random.nextInt(7), 1, 1 + random.nextInt(2), random);
            }
        }

        addLeafCrown(placements, base.offset((int)Math.round(cx), height, (int)Math.round(cz)), 6 + random.nextInt(2), random);
        return placements;
    }

    /** A curving branch of bark; forks into thinner branches until {@code forks} runs out, then grows leaves. */
    private static void branch(
            List<WoodPlacement> placements,
            BlockPos base,
            double x,
            double y,
            double z,
            double dx,
            double dy,
            double dz,
            int length,
            int thickness,
            int forks,
            RandomSource random
    ) {
        for (int step = 0; step < length; step++) {
            double norm = Math.sqrt(dx * dx + dy * dy + dz * dz);
            x += dx / norm;
            y += dy / norm;
            z += dz / norm;
            // branches arc upward and wander a little
            dy += 0.05D;
            dx += (random.nextDouble() - 0.5D) * 0.25D;
            dz += (random.nextDouble() - 0.5D) * 0.25D;
            disc(placements, base, x, y, z, step < length * 0.6D ? thickness : 0, random);
        }
        if (forks > 0 && length > 4) {
            for (int fork = 0; fork < 2; fork++) {
                double side = fork == 0 ? 1.0D : -1.0D;
                branch(placements, base, x, y, z, dx - dz * side * 0.8D, dy + 0.15D, dz + dx * side * 0.8D,
                        Math.max(3, (int)(length * 0.6D)), 0, forks - 1, random);
            }
        } else {
            addLeafCrown(placements, base.offset((int)Math.round(x), (int)Math.round(y), (int)Math.round(z)), 3 + random.nextInt(2), random);
        }
    }

    /** A horizontal disc of bark (radius 0 = one block, 1 = a plus) around a fractional centre. */
    private static void disc(List<WoodPlacement> placements, BlockPos base, double x, double y, double z, int radius, RandomSource random) {
        int bx = (int)Math.round(x);
        int by = (int)Math.round(y);
        int bz = (int)Math.round(z);
        for (int ox = -radius; ox <= radius; ox++) {
            for (int oz = -radius; oz <= radius; oz++) {
                if (ox * ox + oz * oz <= radius * radius + (radius > 1 ? 1 : radius)) {
                    placements.add(new WoodPlacement(base.offset(bx + ox, by, bz + oz), random.nextFloat() < 0.06F ? KNOT : BARK));
                }
            }
        }
    }

    private static void addLeafCrown(
            List<WoodPlacement> placements,
            BlockPos center,
            int radius,
            RandomSource random
    ) {
        int radiusSquared = radius * radius;

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius / 2; y <= radius / 2 + 2; y++) {
                for (int z = -radius; z <= radius; z++) {
                    int distance = x * x + z * z + y * y * 2;

                    if (distance <= radiusSquared && (distance < radiusSquared - 4 || random.nextFloat() > 0.28F)) {
                        placements.add(new WoodPlacement(center.offset(x, y, z), LEAVES));
                    }
                }
            }
        }
    }

    private static List<WoodPlacement> createTangledBind(ServerLevel level, BlockPos center) {
        List<WoodPlacement> placements = new ArrayList<>();
        RandomSource random = level.random;
        int radius = 7;
        int radiusSquared = radius * radius;
        BlockPos sphereCenter = center.above(3);

        for (int y = -radius; y <= radius; y++) {
            List<WoodPlacement> layer = new ArrayList<>();

            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    int distanceSquared = x * x + y * y + z * z;
                    int organicEdge = radiusSquared + random.nextInt(9) - 4;

                    if (distanceSquared > organicEdge) {
                        continue;
                    }

                    BlockState state = random.nextFloat() < 0.7F ? LOG : LEAVES;
                    layer.add(new WoodPlacement(sphereCenter.offset(x, y, z), state));
                }
            }

            java.util.Collections.shuffle(layer, new java.util.Random(random.nextLong()));
            placements.addAll(layer);
        }

        return placements;
    }

    private static BlockPos findGround(ServerLevel level, BlockPos origin, int above, int below) {
        if (!level.hasChunkAt(origin)) {
            return origin;
        }

        for (int y = above; y >= -below; y--) {
            BlockPos pos = origin.offset(0, y, 0);

            if (level.getBlockState(pos).isAir() && !level.getBlockState(pos.below()).isAir()) {
                return pos;
            }
        }

        return origin;
    }

    private static boolean placeWood(ServerLevel level, BlockPos pos, BlockState state) {
        return placeWood(level, pos, state, null);
    }

    private static boolean placeWood(ServerLevel level, BlockPos pos, BlockState state, BlockPos protectedCenter) {
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)) {
            return false;
        }

        if (protectedCenter != null
                && Math.abs(pos.getX() - protectedCenter.getX()) <= 1
                && Math.abs(pos.getZ() - protectedCenter.getZ()) <= 1) {
            return false;
        }

        BlockState current = level.getBlockState(pos);

        if (!current.isAir() && !current.canBeReplaced() && current.getFluidState().isEmpty()) {
            return false;
        }

        return level.setBlock(pos, state, 2);
    }

    private record WoodPlacement(BlockPos pos, BlockState state) {
    }
}
