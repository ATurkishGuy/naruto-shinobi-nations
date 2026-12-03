package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The alchemist's laboratory (PLAN_SIMYA_FAZ4.md part 8): blocks set within four of an Alchemy Table join it and the
 * table screen lights their icons. The Distiller makes brews five purer, the Pill Press presses two pills from one mix
 * (a master three), the Cold Cabinet keeps blood tubes from going off, the Drying Rack dries herbs (each essence one
 * stronger), the Jar Shelf is for show. The four working ones together, a full laboratory, add three more purity.
 * Models: assets-source/alchemy/make_lab_assets.py. No particles.
 */
public final class AlchemyLab {
    private AlchemyLab() {
    }

    public enum Module {
        DISTILLER("distiller"), COLD_CABINET("cold_cabinet"), PILL_PRESS("pill_press"), DRYING_RACK("drying_rack"), JAR_SHELF("jar_shelf");

        public final String key;

        Module(String key) {
            this.key = key;
        }

        public int bit() {
            return 1 << ordinal();
        }
    }

    public static final int RADIUS = 4, DISTILLER_BONUS = 5, FULL_LAB_BONUS = 3;
    private static final int WORKING = Module.DISTILLER.bit() | Module.COLD_CABINET.bit() | Module.PILL_PRESS.bit() | Module.DRYING_RACK.bit();

    /** Which modules stand within four blocks of the table (a bit each). Only when the screen opens or a mix is made. */
    public static int scan(Level level, BlockPos table) {
        int mask = 0;
        for (BlockPos at : BlockPos.betweenClosed(table.offset(-RADIUS, -RADIUS, -RADIUS), table.offset(RADIUS, RADIUS, RADIUS))) {
            if (level.getBlockState(at).getBlock() instanceof ModuleBlock module && module.module != null) mask |= module.module.bit();
        }
        return mask;
    }

    public static boolean has(int mask, Module module) {
        return (mask & module.bit()) != 0;
    }

    public static boolean full(int mask) {
        return (mask & WORKING) == WORKING;
    }

    /** How much purer the lab makes a brew. */
    public static int purityBonus(int mask) {
        return (has(mask, Module.DISTILLER) ? DISTILLER_BONUS : 0) + (full(mask) ? FULL_LAB_BONUS : 0);
    }

    // ---------------------------------------------------------------- the blocks

    public static class ModuleBlock extends HorizontalDirectionalBlock {
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 15, 15);
        public final Module module;

        public ModuleBlock(Module module, Properties properties) {
            super(properties);
            this.module = module;
            registerDefaultState(defaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH)));
        }

        BlockState defaultState(BlockState state) {
            return state;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    // ---------------------------------------------------------------- the Cold Cabinet

    /** Nine blood tubes; the clock stops for those inside (their quality is kept as it was when they went in). */
    public static class ColdCabinetBlock extends ModuleBlock implements EntityBlock {
        public ColdCabinetBlock(Properties properties) {
            super(Module.COLD_CABINET, properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new ColdCabinetEntity(pos, state);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof ColdCabinetEntity cabinet && player instanceof ServerPlayer server) {
                server.openMenu(new SimpleMenuProvider((id, inventory, p) -> new DispenserMenu(id, inventory, cabinet.items),
                        Component.translatable("block.naruto_shinobi_nations.cold_cabinet")));
                level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F, 1.4F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
            if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ColdCabinetEntity cabinet) {
                for (int i = 0; i < cabinet.items.getContainerSize(); i++) {   // thawed as they come out
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), cabinet.items.removeItemNoUpdate(i));
                }
            }
            super.onRemove(state, level, pos, newState, moving);
        }
    }

    public static class ColdCabinetEntity extends BlockEntity {
        public final Cold items = new Cold(this);

        public ColdCabinetEntity(BlockPos pos, BlockState state) {
            super(ModBlockEntities.COLD_CABINET.get(), pos, state);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            NonNullList<ItemStack> list = NonNullList.withSize(items.getContainerSize(), ItemStack.EMPTY);
            for (int i = 0; i < list.size(); i++) list.set(i, items.getItem(i));
            ContainerHelper.saveAllItems(tag, list);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            NonNullList<ItemStack> list = NonNullList.withSize(items.getContainerSize(), ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag, list);
            for (int i = 0; i < list.size(); i++) items.raw(i, list.get(i));
        }
    }

    /** Takes only blood tubes; one going in is stamped "FrozenAt", one coming out gets the frozen time back. */
    public static class Cold extends SimpleContainer {
        private final ColdCabinetEntity owner;

        Cold(ColdCabinetEntity owner) {
            super(9);
            this.owner = owner;
        }

        void raw(int slot, ItemStack stack) {
            super.setItem(slot, stack);
        }

        private long now() {
            return owner.getLevel() == null ? 0L : owner.getLevel().getGameTime();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.getItem() instanceof AlchemyItems.BloodSampleItem;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (stack.getItem() instanceof AlchemyItems.BloodSampleItem) AlchemyItems.BloodSampleItem.freeze(stack, now());
            super.setItem(slot, stack);
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            ItemStack out = super.removeItem(slot, count);
            AlchemyItems.BloodSampleItem.thaw(out, now());
            return out;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack out = super.removeItemNoUpdate(slot);
            AlchemyItems.BloodSampleItem.thaw(out, now());
            return out;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            owner.setChanged();
        }
    }

    // ---------------------------------------------------------------- the Drying Rack

    /** Hang up to four herbs on it (right click); after half a day they are dried: every essence one stronger. */
    public static class DryingRackBlock extends ModuleBlock implements EntityBlock {
        public static final IntegerProperty HANGING = IntegerProperty.create("hanging", 0, 4);
        public static final BooleanProperty DRY = BooleanProperty.create("dry");
        public static final long DRYING_TICKS = 12000L;

        public DryingRackBlock(Properties properties) {
            super(Module.DRYING_RACK, properties);
        }

        @Override
        BlockState defaultState(BlockState state) {
            return state.setValue(HANGING, 0).setValue(DRY, false);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, HANGING, DRY);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new DryingRackEntity(pos, state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return state.getValue(HANGING) > 0 && !state.getValue(DRY);
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (level.getBlockEntity(pos) instanceof DryingRackEntity rack) rack.refresh();
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide || !(level.getBlockEntity(pos) instanceof DryingRackEntity rack)) return InteractionResult.sidedSuccess(level.isClientSide);
            ItemStack held = player.getItemInHand(hand);
            if (isHerb(held) && !isDried(held) && rack.hang(held, level.getGameTime())) {
                if (!player.getAbilities().instabuild) held.shrink(1);
                level.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
            } else {
                ItemStack taken = rack.take();
                if (!taken.isEmpty()) {
                    if (!player.getInventory().add(taken)) player.drop(taken, false);
                    level.playSound(null, pos, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 0.8F, 1.3F);
                }
            }
            return InteractionResult.CONSUME;
        }

        @Override
        public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
            if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DryingRackEntity rack) {
                rack.refresh();
                for (ItemStack herb : rack.herbs) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), herb);
            }
            super.onRemove(state, level, pos, newState, moving);
        }
    }

    public static boolean isHerb(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.BlockItem block && block.getBlock() instanceof AlchemyHerbs.HerbBlock;
    }

    public static boolean isDried(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean("Dried");
    }

    public static class DryingRackEntity extends BlockEntity {
        final NonNullList<ItemStack> herbs = NonNullList.withSize(4, ItemStack.EMPTY);
        private final long[] hungAt = new long[4];

        public DryingRackEntity(BlockPos pos, BlockState state) {
            super(ModBlockEntities.DRYING_RACK.get(), pos, state);
        }

        boolean hang(ItemStack herb, long now) {
            for (int i = 0; i < herbs.size(); i++) {
                if (!herbs.get(i).isEmpty()) continue;
                herbs.set(i, herb.copyWithCount(1));
                hungAt[i] = now;
                refresh();
                return true;
            }
            return false;
        }

        /** The last one hung up, dried or not. */
        ItemStack take() {
            refresh();
            for (int i = herbs.size() - 1; i >= 0; i--) {
                if (herbs.get(i).isEmpty()) continue;
                ItemStack out = herbs.get(i);
                herbs.set(i, ItemStack.EMPTY);
                refresh();
                return out;
            }
            return ItemStack.EMPTY;
        }

        /** Dries what has hung long enough and shows it on the block (how many hang, all dry). */
        public void refresh() {
            if (level == null) return;
            int hanging = 0;
            boolean allDry = true;
            for (int i = 0; i < herbs.size(); i++) {
                ItemStack herb = herbs.get(i);
                if (herb.isEmpty()) continue;
                hanging++;
                if (!isDried(herb) && level.getGameTime() - hungAt[i] >= DryingRackBlock.DRYING_TICKS) herb.getOrCreateTag().putBoolean("Dried", true);
                allDry &= isDried(herb);
            }
            BlockState state = getBlockState();
            BlockState shown = state.setValue(DryingRackBlock.HANGING, hanging).setValue(DryingRackBlock.DRY, hanging > 0 && allDry);
            if (shown != state) level.setBlock(worldPosition, shown, Block.UPDATE_ALL);
            setChanged();
        }

        /** For tests: as if the herbs had hung that much longer. */
        public void age(long ticks) {
            for (int i = 0; i < hungAt.length; i++) hungAt[i] -= ticks;
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            ContainerHelper.saveAllItems(tag, herbs);
            tag.putLongArray("HungAt", hungAt);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            ContainerHelper.loadAllItems(tag, herbs);
            long[] at = tag.getLongArray("HungAt");
            System.arraycopy(at, 0, hungAt, 0, Math.min(at.length, hungAt.length));
        }
    }
}
