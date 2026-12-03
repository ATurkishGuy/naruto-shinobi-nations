package org.narutoshinobinations.mod;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * A village's people put out fires on their land. Where a fight goes on (within two chunks) the fires there burn
 * until five seconds after the last blow; everywhere else they are fought at once. Two ways:
 * <ul>
 * <li>Every free shinobi and worker looks for fire within 24 blocks of it (a little below, well up into the trees)
 * and goes to beat it out, or throws a Suiton jet at it.</li>
 * <li>Every two seconds the village looks over all its loaded land: a fire nobody is on gets the nearest free
 * person of the village sent to it, from anywhere (blinking over when far).</li>
 * </ul>
 * Fire up in a tree is reached from below; one that cannot be walked to is blinked to. Amaterasu's black flames are
 * left alone: nothing puts those out.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
final class VillageFirefighting {
    private static final int SEARCH = 24, QUIET_TICKS = 100, SENT_PER_ROUND = 8;
    /** Village -> chunk -> game time of the last blow struck there by one of its people. */
    private static final Map<String, Map<Long, Long>> FIGHTS = new HashMap<>();

    private VillageFirefighting() {
    }

    /** Called each second for each village shinobi: a fight on the village's ground keeps the village from fighting fires. */
    static void noteFight(ServerLevel level, NarutoNpcEntity npc, String village) {
        if (npc.getTarget() != null && MobilizationData.inArea(level, village, npc.blockPosition())) {
            foughtAt(village, npc.blockPosition(), level.getGameTime());
        }
    }

    static void foughtAt(String village, BlockPos pos, long time) {
        FIGHTS.computeIfAbsent(village, k -> new HashMap<>()).put(net.minecraft.world.level.ChunkPos.asLong(pos), time);
    }

    /**
     * No fight near here (within two chunks) for five seconds. A guard fighting a zombie at the far end of a big
     * village used to keep every fire in it burning.
     */
    static boolean quiet(ServerLevel level, String village, BlockPos near) {
        Map<Long, Long> spots = FIGHTS.get(village);
        if (spots == null) return true;
        long now = level.getGameTime();
        spots.values().removeIf(time -> now - time >= QUIET_TICKS);
        int cx = near.getX() >> 4, cz = near.getZ() >> 4;
        for (long chunk : spots.keySet()) {
            if (Math.abs(net.minecraft.world.level.ChunkPos.getX(chunk) - cx) <= 2 && Math.abs(net.minecraft.world.level.ChunkPos.getZ(chunk) - cz) <= 2) return false;
        }
        return true;
    }

    /** Free to fight a fire: of a village, not a clone or an enemy, not fighting, not in a player's squad. */
    static boolean free(NarutoNpcEntity npc) {
        return !npc.isShadowClone() && !npc.getVariant().hostile() && npc.getTarget() == null && npc.getCommanderUuid() == null
                && npc.giftCaravan == 0 && npc.giftWalk == null
                && npc.villageKey() != null && !npc.villageKey().isEmpty();
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void tick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || event.getServer().getTickCount() % 40 != 7) return;
        for (ServerLevel level : event.getServer().getAllLevels()) dispatch(level);
    }

    /** Every fire on a village's loaded land that nobody is on gets the nearest free person of that village sent to it. */
    static void dispatch(ServerLevel level) {
        VillageLandData land = VillageLandData.get(level);
        Map<String, java.util.List<BlockPos>> fires = new HashMap<>();
        for (long chunkKey : land.claimedChunks()) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(net.minecraft.world.level.ChunkPos.getX(chunkKey), net.minecraft.world.level.ChunkPos.getZ(chunkKey));
            if (chunk == null) continue;
            String village = land.owner(chunkKey);
            if (village == null) continue;
            BlockPos fire = firstFire(level, chunk);
            if (fire != null && quiet(level, village, fire)) fires.computeIfAbsent(village, k -> new java.util.ArrayList<>()).add(fire);
        }
        if (fires.isEmpty()) return;
        Map<String, java.util.List<NarutoNpcEntity>> people = new HashMap<>();
        for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
            if (entity instanceof NarutoNpcEntity npc && npc.isAlive() && free(npc) && fires.containsKey(npc.villageKey())) {
                people.computeIfAbsent(npc.villageKey(), k -> new java.util.ArrayList<>()).add(npc);
            }
        }
        fires.forEach((village, spots) -> {
            java.util.List<NarutoNpcEntity> ours = people.get(village);
            if (ours == null) return;
            int sent = 0;
            for (BlockPos fire : spots) {
                if (sent >= SENT_PER_ROUND) break;
                // someone already on it (sent there, or close by): no one more
                boolean covered = false;
                NarutoNpcEntity nearest = null;
                double best = Double.MAX_VALUE;
                for (NarutoNpcEntity npc : ours) {
                    double d = npc.blockPosition().distSqr(fire);
                    if (npc.fireOrder != null && npc.fireOrder.distSqr(fire) <= 256 || d <= 100) covered = true;
                    if (npc.fireOrder == null && d < best) {
                        best = d;
                        nearest = npc;
                    }
                }
                if (covered || nearest == null) continue;
                if (nearest.isSleeping()) nearest.stopSleeping();
                nearest.fireOrder = fire;
                if (best > 48 * 48) WorkerJobs.flicker(level, nearest, fire);   // far: there at once
                sent++;
            }
        });
    }

    /** A fire in a chunk (any height), or null; sections without fire are skipped whole. */
    private static BlockPos firstFire(ServerLevel level, LevelChunk chunk) {
        LevelChunkSection[] sections = chunk.getSections();
        for (int sy = 0; sy < sections.length; sy++) {
            LevelChunkSection section = sections[sy];
            if (section.hasOnlyAir() || !section.getStates().maybeHas(VillageFirefighting::isFire)) continue;
            int baseY = level.getSectionYFromSectionIndex(sy) << 4;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (isFire(section.getBlockState(x, y, z)) && !section.getBlockState(x, y, z).is(ModBlocks.JUTSU_FIRE.get())) {
                            return new BlockPos(chunk.getPos().getMinBlockX() + x, baseY + y, chunk.getPos().getMinBlockZ() + z);
                        }
                    }
                }
            }
        }
        return null;
    }

    /** Close enough to beat a fire out: three blocks across, from three below to six above (up into a tree). */
    static boolean inReach(NarutoNpcEntity npc, BlockPos fire) {
        double dx = fire.getX() + 0.5 - npc.getX(), dz = fire.getZ() + 0.5 - npc.getZ(), dy = fire.getY() - npc.getY();
        return dx * dx + dz * dz <= 9.0D && dy >= -3 && dy <= 6;
    }

    static boolean isFire(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(ModBlocks.JUTSU_FIRE.get());
    }

    /** The nearest fire on the village's land within SEARCH blocks, or null. Sections with no fire are skipped whole. */
    static BlockPos nearestFire(ServerLevel level, String village, BlockPos from) {
        VillageLandData land = VillageLandData.get(level);
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        int minY = Math.max(level.getMinBuildHeight(), from.getY() - 8), maxY = Math.min(level.getMaxBuildHeight() - 1, from.getY() + 24);
        for (int cx = (from.getX() - SEARCH) >> 4; cx <= (from.getX() + SEARCH) >> 4; cx++) {
            for (int cz = (from.getZ() - SEARCH) >> 4; cz <= (from.getZ() + SEARCH) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                for (int sy = level.getSectionIndex(minY); sy <= level.getSectionIndex(maxY); sy++) {
                    LevelChunkSection section = chunk.getSection(sy);
                    if (section.hasOnlyAir() || !section.getStates().maybeHas(VillageFirefighting::isFire)) continue;
                    int baseY = level.getSectionYFromSectionIndex(sy) << 4;
                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            for (int x = 0; x < 16; x++) {
                                if (!isFire(section.getBlockState(x, y, z))) continue;
                                BlockPos pos = new BlockPos((cx << 4) + x, baseY + y, (cz << 4) + z);
                                double d = pos.distSqr(from);
                                if (d < bestDist && d <= SEARCH * SEARCH && village.equals(land.ownerAt(pos))) {
                                    best = pos;
                                    bestDist = d;
                                }
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    /** Beats out the fire here and any within two blocks of it (three up: flames climb). */
    static void putOut(ServerLevel level, NarutoNpcEntity npc, BlockPos at) {
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-2, -2, -2), at.offset(2, 3, 2))) {
            if (isFire(level.getBlockState(pos))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.01);
                level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.1);
            }
        }
        npc.swing(InteractionHand.MAIN_HAND);
        level.playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.7F, 1.0F + level.random.nextFloat() * 0.3F);
    }

    /**
     * A little Suiton: a shinobi (villagers never cast) within ten blocks of a fire it can see throws a jet of water
     * at it (10 chakra) that puts out every fire within four blocks of where it lands. Water is never left behind.
     * True if it was thrown.
     */
    static boolean suiton(ServerLevel level, NarutoNpcEntity npc, BlockPos fire) {
        if (npc.isWorker() || EntityChakra.get(npc) < 10) return false;
        net.minecraft.world.phys.Vec3 from = npc.getEyePosition(), to = net.minecraft.world.phys.Vec3.atCenterOf(fire);
        if (from.distanceTo(to) > 10) return false;
        var hit = level.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, npc));
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && hit.getBlockPos().distSqr(fire) > 4) return false;
        EntityChakra.drain(npc, 10);
        // the jet: a line of water from the hands to the fire
        net.minecraft.world.phys.Vec3 step = to.subtract(from).scale(1.0 / 12);
        for (int i = 1; i <= 12; i++) {
            net.minecraft.world.phys.Vec3 at = from.add(step.scale(i));
            level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 4, 0.08, 0.08, 0.08, 0.05);
            level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0.0);
        }
        level.playSound(null, npc.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 0.9F, 1.3F);
        level.playSound(null, fire, SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 0.8F, 1.0F);
        for (BlockPos pos : BlockPos.betweenClosed(fire.offset(-4, -2, -4), fire.offset(4, 3, 4))) {
            if (!isFire(level.getBlockState(pos))) continue;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.01);
        }
        level.playSound(null, fire, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.8F, 1.0F);
        npc.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    /** The goal itself: free, quiet, a fire on our land nearby: go and put it out. */
    static final class FightFireGoal extends Goal {
        private final NarutoNpcEntity npc;
        private BlockPos fire;
        private int tries, jetReady;

        FightFireGoal(NarutoNpcEntity npc) {
            this.npc = npc;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private String village() {
            if (!(npc.level() instanceof ServerLevel) || npc.isShadowClone() || npc.getVariant().hostile() || npc.getTarget() != null) return null;
            return npc.villageKey();
        }

        @Override
        public boolean canUse() {
            String village = village();
            if (village == null || !(npc.level() instanceof ServerLevel level)) return false;
            if (npc.fireOrder != null) {   // the village sent it
                if (isFire(level.getBlockState(npc.fireOrder))) {
                    fire = npc.fireOrder;
                    tries = 0;
                    return true;
                }
                npc.fireOrder = null;
            }
            if (npc.tickCount % 40 != npc.getId() % 40) return false;   // look once every two seconds, spread over the NPCs
            fire = nearestFire(level, village, npc.blockPosition());
            if (fire != null && !quiet(level, village, fire)) fire = null;
            tries = 0;
            return fire != null;
        }

        @Override
        public boolean canContinueToUse() {
            return fire != null && village() != null && tries < 400;
        }

        @Override
        public void start() {
            jetReady = 0;
            npc.getNavigation().moveTo(fire.getX() + 0.5, fire.getY(), fire.getZ() + 0.5, 1.2);
        }

        @Override
        public void tick() {
            if (!(npc.level() instanceof ServerLevel level) || fire == null) return;
            tries++;
            npc.getLookControl().setLookAt(fire.getX() + 0.5, fire.getY() + 0.5, fire.getZ() + 0.5);
            if (!isFire(level.getBlockState(fire))) {   // gone (put out by someone else, or burnt out): the next one
                fire = nearestFire(level, npc.villageKey(), npc.blockPosition());
                if (fire != null) npc.getNavigation().moveTo(fire.getX() + 0.5, fire.getY(), fire.getZ() + 0.5, 1.2);
                return;
            }
            // a shinobi in reach throws water from where it stands (every three seconds); otherwise it beats the fire out by hand
            if (tries >= jetReady && npc.blockPosition().distSqr(fire) <= 100.0D && suiton(level, npc, fire)) {
                jetReady = tries + 60;
                npc.getNavigation().stop();
                fire = nearestFire(level, npc.villageKey(), npc.blockPosition());
                if (fire != null) npc.getNavigation().moveTo(fire.getX() + 0.5, fire.getY(), fire.getZ() + 0.5, 1.2);
            } else if (inReach(npc, fire)) {
                putOut(level, npc, fire);
                fire = nearestFire(level, npc.villageKey(), npc.blockPosition());
                if (fire != null) npc.getNavigation().moveTo(fire.getX() + 0.5, fire.getY(), fire.getZ() + 0.5, 1.2);
            } else if (tries % 100 == 99) {   // no way there on foot (up a tree, over a wall): it blinks next to it
                WorkerJobs.flicker(level, npc, fire);
            } else if (npc.getNavigation().isDone()) {
                npc.getNavigation().moveTo(fire.getX() + 0.5, fire.getY(), fire.getZ() + 0.5, 1.2);
            }
        }

        @Override
        public void stop() {
            fire = null;
            npc.fireOrder = null;
            npc.getNavigation().stop();
        }
    }
}
