package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.narutoshinobinations.mod.AlchemyTraits.Nature;

/**
 * The Herb Way's plants (PLAN_SIMYA_FAZ4.md part 7): each grows wild in its own biome (data/.../worldgen and
 * forge/biome_modifier, written by assets-source/alchemy/make_herb_assets.py) and holds cleaner essences than common
 * things. Planted on Alchemy Soil they spread to the soil beside them: the Moonflower only at night, the Chakra
 * Crystal only in the dark. The Moonflower opens and glows at night. Drawn by models, no particles.
 */
public final class AlchemyHerbs {
    private AlchemyHerbs() {
    }

    /** Where a herb may stand (besides Alchemy Soil, where every herb grows). */
    public enum Ground { SOIL, SAND, STONE }

    public enum Herb {
        MOONFLOWER("moonflower", Ground.SOIL, 0, Nature.YIN, 2, Nature.WATER, 1),
        RED_MOSS("red_moss", Ground.STONE, 3, Nature.YANG, 2, Nature.FIRE, 1),
        CHAKRA_CRYSTAL("chakra_crystal", Ground.STONE, 6, Nature.LIGHTNING, 2, Nature.YIN, 1),
        WIND_GRASS("wind_grass", Ground.SOIL, 0, Nature.WIND, 2, Nature.YANG, 1),
        SAND_ROSE("sand_rose", Ground.SAND, 0, Nature.EARTH, 2, Nature.WIND, 1),
        SHADOW_MUSHROOM("shadow_mushroom", Ground.SOIL, 1, Nature.YIN, 3),
        SALT_CRYSTAL("salt_crystal", Ground.SAND, 2, Nature.WATER, 2, Nature.EARTH, 1);

        public final String key;
        public final Ground ground;
        /** Light it gives (the Moonflower: 7, only when open). */
        public final int light;
        private final int[] traits = new int[Nature.values().length];

        Herb(String key, Ground ground, int light, Object... pairs) {
            this.key = key;
            this.ground = ground;
            this.light = light;
            for (int i = 0; i < pairs.length; i += 2) traits[((Nature) pairs[i]).ordinal()] = (Integer) pairs[i + 1];
        }

        public int[] traits() {
            return traits.clone();
        }
    }

    /** Open (the Moonflower at night). */
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    /** One random tick in this many lets a herb on Alchemy Soil seed the soil beside it. */
    public static final int SPREAD_CHANCE = 4;

    public static class HerbBlock extends BushBlock {
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);
        public final Herb herb;

        public HerbBlock(Herb herb, Properties properties) {
            super(properties);
            this.herb = herb;
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected boolean mayPlaceOn(BlockState below, BlockGetter level, BlockPos pos) {
            if (below.is(ModBlocks.ALCHEMY_SOIL.get())) return true;
            return switch (herb.ground) {
                case SOIL -> below.is(BlockTags.DIRT);
                case SAND -> below.is(BlockTags.SAND);
                case STONE -> below.is(BlockTags.BASE_STONE_OVERWORLD) || below.is(BlockTags.DIRT);
            };
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return true;
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (random.nextInt(SPREAD_CHANCE) == 0) spread(level, pos, random);
        }

        /** What a new sprout of it looks like here and now. */
        BlockState sprout(ServerLevel level) {
            return defaultBlockState();
        }

        /** On Alchemy Soil: seeds one free soil block beside it, if its time is right (night, the dark). */
        public void spread(ServerLevel level, BlockPos pos, RandomSource random) {
            if (!level.getBlockState(pos.below()).is(ModBlocks.ALCHEMY_SOIL.get())) return;
            if (herb == Herb.MOONFLOWER && !level.isNight()) return;
            if (herb == Herb.CHAKRA_CRYSTAL && level.getRawBrightness(pos, 0) > 7) return;
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos to = pos.relative(side);
            if (!level.isEmptyBlock(to) || !level.getBlockState(to.below()).is(ModBlocks.ALCHEMY_SOIL.get())) return;
            level.setBlock(to, sprout(level), Block.UPDATE_ALL);
        }
    }

    /** The Moonflower: closed by day, open and glowing at night (its light: 7 when open, see ModBlocks). */
    public static class MoonflowerBlock extends HerbBlock {
        public MoonflowerBlock(Properties properties) {
            super(Herb.MOONFLOWER, properties);
            registerDefaultState(stateDefinition.any().setValue(OPEN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(OPEN);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(OPEN, context.getLevel().isNight());
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(OPEN) != level.isNight()) level.setBlock(pos, state.setValue(OPEN, level.isNight()), Block.UPDATE_ALL);
            else super.randomTick(state, level, pos, random);
        }

        @Override
        BlockState sprout(ServerLevel level) {
            return defaultBlockState().setValue(OPEN, level.isNight());
        }
    }
}
