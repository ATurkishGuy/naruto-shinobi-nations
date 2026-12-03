package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Fuin gate: a closed gate sealed for animals. Players and this mod's shinobi walk through it as if it were open;
 * animals and every other creature meet a fence (a gate that never has to be opened, and is never left open).
 */
public final class FuinGateBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape Z_SHAPE = Block.box(0, 0, 6, 16, 16, 10), X_SHAPE = Block.box(6, 0, 0, 10, 16, 16);
    private static final VoxelShape Z_WALL = Block.box(0, 0, 6, 16, 24, 10), X_WALL = Block.box(6, 0, 0, 10, 24, 16);

    public FuinGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    /** People pass: players and the mod's shinobi. */
    static boolean passes(Entity entity) {
        return entity instanceof Player || entity instanceof NarutoNpcEntity;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? X_SHAPE : Z_SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext entityContext && passes(entityContext.getEntity())) return Shapes.empty();
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? X_WALL : Z_WALL;
    }

    /** Animals' paths go round it (the shinobi's own path finder treats it as open: NarutoNpcEntity). */
    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, BlockGetter level, java.util.List<net.minecraft.network.chat.Component> tooltip,
                                net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.fuin_gate").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
