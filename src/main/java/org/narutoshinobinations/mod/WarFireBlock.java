package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The war's fire (the user, 26 Nov): it eats any block, stone and sand as well as wood, so the Sand's and the Stone's
 * villages burn like the Leaf's. It lives only in a village under attack or in ruins (VillageRuinData.open); anywhere
 * else it goes out at once. Each flame eats for a few seconds and then burns on for about a minute (AGE), eats what it touches and lights the next; GEN counts
 * the generations from the first spark, so one spark wrecks a house, not the world. No particles (the mod's rule).
 */
public final class WarFireBlock extends Block {
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 15);
    public static final IntegerProperty GEN = IntegerProperty.create("gen", 0, 3);

    public WarFireBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(GEN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, GEN);
    }

    /** A spark here (air or a plant, beside something solid, in an open village): true if it caught. */
    public static boolean ignite(ServerLevel level, BlockPos pos, int gen) {
        if (gen > 3 || !level.hasChunkAt(pos) || !VillageRuinData.get(level.getServer()).open(pos)) return false;
        BlockState here = level.getBlockState(pos);
        if (!(here.isAir() || here.canBeReplaced()) || !here.getFluidState().isEmpty() || here.is(ModBlocks.WAR_FIRE.get())) return false;
        if (!touchesSolid(level, pos)) return false;
        return level.setBlock(pos, ModBlocks.WAR_FIRE.get().defaultBlockState().setValue(GEN, gen), Block.UPDATE_CLIENTS);
    }

    /** A spark at the first open space above the ground here (a roof, a street, a wall's foot). */
    public static boolean igniteOnSurface(ServerLevel level, int x, int z, int gen) {
        BlockPos top = new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return ignite(level, top, gen);
    }

    private static boolean touchesSolid(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.values()) if (edible(level, pos.relative(d))) return true;
        return false;
    }

    /** What the fire can eat: anything solid that a pickaxe could ever break (not bedrock, not water). */
    private static boolean edible(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return !s.isAir() && s.getFluidState().isEmpty() && s.getDestroySpeed(level, pos) >= 0.0F && !s.is(ModBlocks.WAR_FIRE.get());
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide) level.scheduleTick(pos, this, 12 + level.random.nextInt(14));
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!VillageRuinData.get(level.getServer()).open(pos) || !touchesSolid(level, pos)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            return;
        }
        int gen = state.getValue(GEN);
        int age = state.getValue(AGE);
        boolean hungry = age < 3;   // the first seconds it eats; after, it only burns (a village seen burning, not one eaten away)
        if (hungry && random.nextFloat() < 0.6F) {   // it eats what it touches (down first, then the walls)
            Direction d = random.nextFloat() < 0.35F ? Direction.DOWN : Direction.values()[random.nextInt(6)];
            BlockPos food = pos.relative(d);
            if (edible(level, food)) {
                level.removeBlockEntity(food);
                level.setBlock(food, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (gen < 3 && random.nextFloat() < 0.35F) ignite(level, food, gen + 1);
            }
        }
        if (hungry && gen < 3 && random.nextFloat() < 0.15F) {   // and leaps to the next thing
            ignite(level, pos.offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2), gen + 1);
        }
        if (age >= 15) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);   // burnt out
        } else {
            level.setBlock(pos, state.setValue(AGE, age + 1), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, this, hungry ? 25 + random.nextInt(21) : 60 + random.nextInt(41));   // about a minute of flame
        }
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
        if (living instanceof NarutoNpcEntity npc && npc.getCommanderUuid() != null) return;   // the fire's own side lit it
        living.setSecondsOnFire(5);
        if (living.tickCount % 10 == 0) living.hurt(level.damageSources().inFire(), 1.0F);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(24) == 0) {   // a crackle, no smoke (the mod has no particles)
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
                    1.0F + random.nextFloat(), random.nextFloat() * 0.7F + 0.3F, false);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
