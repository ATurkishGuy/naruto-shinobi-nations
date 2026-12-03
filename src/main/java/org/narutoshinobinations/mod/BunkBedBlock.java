package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A bunk bed: a bed on a wooden frame whose posts meet the bunk above, so two or three stack into one bunk. Players
 * and shinobi sleep in each level like in any bed.
 */
public final class BunkBedBlock extends BedBlock {
    /** Most bunks one on top of another. */
    public static final int MAX_LEVELS = 3;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 3, 0, 16, 9, 16),
            Block.box(0, 0, 0, 2, 16, 2), Block.box(14, 0, 0, 16, 16, 2), Block.box(0, 0, 14, 2, 16, 16), Block.box(14, 0, 14, 16, 16, 16));

    public BunkBedBlock(Properties properties) {
        super(DyeColor.RED, properties);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // no fourth bunk: count the bunks below
        int below = 0;
        BlockPos pos = context.getClickedPos().below();
        while (below < MAX_LEVELS && context.getLevel().getBlockState(pos).getBlock() instanceof BunkBedBlock) {
            below++;
            pos = pos.below();
        }
        return below >= MAX_LEVELS ? null : super.getStateForPlacement(context);
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.BlockGetter level,
            java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.bunk_bed").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return null; // drawn by its model, not by the bed renderer
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
