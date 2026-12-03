package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Temporary Hyoton ice that remembers the block it replaced. It thaws by a scheduled tick at its time (no ticker: Endless
 * Winter lays tens of thousands of them), with random ticks as a fallback for ice from before (or a lost schedule).
 */
public final class HyotonFrostBlock extends BaseEntityBlock {
    public static final BooleanProperty DARK = BooleanProperty.create("dark");
    /** How it looks: packed ice, snow, or blue ice (Endless Winter's spikes). */
    public static final IntegerProperty LOOK = IntegerProperty.create("look", 0, 2);
    public static final int ICE = 0, SNOW = 1, BLUE = 2;
    private static final int FROST_UPDATE = UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE;

    public HyotonFrostBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DARK, false).setValue(LOOK, ICE));
    }

    static void freeze(ServerLevel level, BlockPos pos, BlockState original, long meltAt) {
        freeze(level, pos, original, meltAt, ICE);
    }

    static void freeze(ServerLevel level, BlockPos pos, BlockState original, long meltAt, int look) {
        if (!ShinobiTerrainProtection.canDamage(level, pos) || original.hasBlockEntity()) {
            return;
        }
        BlockState ice = ModBlocks.HYOTON_FROST.get().defaultBlockState()
                .setValue(DARK, original.is(Blocks.LAVA)).setValue(LOOK, look);
        if (level.setBlock(pos, ice, FROST_UPDATE) && level.getBlockEntity(pos) instanceof Snapshot snapshot) {
            snapshot.original = original;
            snapshot.meltAt = meltAt;
            snapshot.setChanged();
            level.scheduleTick(pos, ice.getBlock(), (int) Math.max(1, Math.min(Integer.MAX_VALUE, meltAt - level.getGameTime())));
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DARK, LOOK);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Snapshot(pos, state);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        thaw(level, pos);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        thaw(level, pos);
    }

    /** Back to what it was, once its time has come (or at once if the place has become protected). */
    private static void thaw(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof Snapshot snapshot)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), FROST_UPDATE);
            return;
        }
        if (level.getGameTime() < snapshot.meltAt && !ShinobiTerrainProtection.protects(level, pos)) return;
        BlockState restore = snapshot.originalTag == null ? snapshot.original : NbtUtils.readBlockState(
                level.registryAccess().lookupOrThrow(Registries.BLOCK), snapshot.originalTag);
        level.setBlock(pos, restore, FROST_UPDATE);
        var fluid = restore.getFluidState();
        if (!fluid.isEmpty()) level.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(level));
    }

    public static final class Snapshot extends BlockEntity {
        private BlockState original = Blocks.AIR.defaultBlockState();
        private CompoundTag originalTag;
        private long meltAt;

        public Snapshot(BlockPos pos, BlockState state) {
            super(ModBlockEntities.HYOTON_FROST.get(), pos, state);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.put("Original", originalTag == null ? NbtUtils.writeBlockState(original) : originalTag.copy());
            tag.putLong("MeltAt", meltAt);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            originalTag = tag.getCompound("Original");
            meltAt = tag.getLong("MeltAt");
        }
    }
}
