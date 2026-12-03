package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import net.minecraft.world.level.ChunkPos;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;

/** Shapes the takeoff scar and captures the original materials for its flying chips. */
final class JumpImpact {
    private static final float[] SUSANOO = {1, 1.22F, 1.58F, 2.05F, 3.8F, 5.8F, 8.2F};
    private static final float[] BIJUU = {1, 1.28F, 1.72F, 2.28F, 6.75F, 6.75F};

    record Strength(float wind, float radius, int depth, int blocks) {}

    record Damage(int blocks, float radius, List<AnimeJump.Fragment> fragments) {
        private static final Damage EMPTY = new Damage(0, 0, List.of());
    }

    private record Column(BlockPos position, float contour) {}

    private JumpImpact() {}

    static Strength strength(int training, int susanoo, int bijuu, boolean juubi, boolean wood, int gates, int sage) {
        int level = Math.max(0, training);
        int excess = Math.max(0, level - 200);
        float form = Math.max(SUSANOO[Mth.clamp(susanoo, 0, 6)], BIJUU[Mth.clamp(bijuu, 0, 5)]);
        if (juubi && bijuu >= 4) form = Math.max(form, bijuu == 4 ? 13F : 10.5F);
        if (wood) form = Math.max(form, 6.1F);
        form = Math.max(form, Math.max(1 + Mth.clamp(gates, 0, 8) * 0.23F,
                1 + Mth.clamp(sage, 0, 3) * 0.28F));

        float wind = (float) Math.min(26, form * (1 + Math.log1p(level / 150.0) * 0.55));
        float formDamage = Math.max(0, form - 2.6F);
        if (excess == 0 && formDamage == 0) return new Strength(wind, 0, 0, 0);
        float radius = Mth.clamp(1.55F + Mth.sqrt(excess) * 0.18F + formDamage * 0.59F, 1.55F, 12);
        int blocks = (int) Math.min(220, 5 + excess * 0.13 + formDamage * 10.5);
        float severity = excess + formDamage * 125;
        return new Strength(wind, radius, severity >= 1280 ? 3 : severity >= 470 ? 2 : 1, blocks);
    }

    static Damage damageSurface(ServerPlayer player, Vec3 ground, Strength strength) {
        if (strength.blocks() == 0 || !player.getAbilities().mayBuild || !JumpScars.enabled(player.server)) {
            return Damage.EMPTY;
        }
        ServerLevel level = player.serverLevel();
        BlockPos origin = BlockPos.containing(ground.add(0, -0.05, 0));
        int surfaceBudget = strength.blocks();
        // Convert the block budget back to a radius so a bounded impact still opens a filled disk.
        float radiusLimit = Math.min(strength.radius(), (float) Math.sqrt(surfaceBudget / Math.PI) + 0.08F);
        int bound = Mth.ceil(radiusLimit + 0.5F);
        var columns = new ArrayList<Column>();
        for (int x = -bound; x <= bound; x++) {
            for (int z = -bound; z <= bound; z++) {
                BlockPos column = origin.offset(x, 0, z);
                double dx = column.getX() + 0.5 - ground.x;
                double dz = column.getZ() + 0.5 - ground.z;
                float contour = (float) Math.sqrt(dx * dx + dz * dz) / radiusLimit;
                if (contour <= 1) columns.add(new Column(column, contour));
            }
        }
        columns.sort(Comparator.comparingDouble(Column::contour));

        var affected = new ArrayList<AnimeJump.Fragment>();
        var changed = new HashSet<ChunkPos>();
        var scars = JumpScars.get(level);
        int days = PerformanceSettings.get(player.server).value(PerformanceSettings.JUMP_HEAL_DAYS);
        for (Column column : columns) {
            if (affected.size() >= surfaceBudget) break;
            BlockPos surface = surface(level, column.position());
            if (surface == null || !AvatarImpactQueue.allowed(level, surface) || !level.mayInteract(player, surface)) continue;
            BlockState state = level.getBlockState(surface);
            if (!fracturable(level, surface, state, strength.depth())
                    || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, surface, state, player))
                    || !level.getBlockState(surface).equals(state)) continue;
            int stage = Mth.clamp(Mth.ceil(3 + strength.depth() + 3 * (1 - column.contour())), 1, 9);
            if (!scars.mark(level, surface, state, stage, days, ground, radiusLimit)) continue;
            affected.add(new AnimeJump.Fragment(surface.immutable(), Block.getId(state)));
            changed.add(new ChunkPos(surface));
        }
        if (affected.isEmpty()) return Damage.EMPTY;
        scars.sync(level, changed);

        float radius = 0.8F;
        for (AnimeJump.Fragment fragment : affected) {
            double dx = fragment.position().getX() + 0.5 - ground.x;
            double dz = fragment.position().getZ() + 0.5 - ground.z;
            radius = Math.max(radius, (float) Math.sqrt(dx * dx + dz * dz) + 0.5F);
        }
        int samples = Math.min(AnimeJump.Visual.MAX_FRAGMENTS, affected.size());
        var fragments = new ArrayList<AnimeJump.Fragment>(samples);
        for (int sample = 0; sample < samples; sample++) {
            fragments.add(affected.get(sample * affected.size() / samples));
        }
        return new Damage(affected.size(), radius, List.copyOf(fragments));
    }

    private static BlockPos surface(ServerLevel level, BlockPos column) {
        if (!level.hasChunkAt(column)) return null;
        for (int y = 2; y >= -2; y--) {
            BlockPos pos = column.above(y);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                BlockPos above = pos.above();
                BlockState cover = level.getBlockState(above);
                return cover.getFluidState().isEmpty() && cover.getCollisionShape(level, above).isEmpty() ? pos : null;
            }
        }
        return null;
    }

    private static boolean fracturable(BlockGetter level, BlockPos pos, BlockState state, int depth) {
        if (state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.BASE_STONE_NETHER) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY)
                || state.is(Blocks.SNOW_BLOCK)) return true;
        // Common solid floors (stone bricks, planks, concrete) can also break, while very hard blocks stay put.
        return state.isCollisionShapeFullBlock(level, pos) && state.getDestroySpeed(level, pos) <= 2 + depth;
    }
}
