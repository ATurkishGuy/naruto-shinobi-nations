package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Village depot chest. Goes only on the village's own land, at the lowest unlocked tier that still has room
 * (28 chests a tier). Opened by those whose storage access reaches its tier (or by anyone, if World Settings
 * say so); broken only if World Settings allow it, dropping what it holds.
 */
public final class VillageDepotBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Joined to a depot chest on that side (the frame is drawn only on the group's outer edges). */
    public static final java.util.Map<Direction, net.minecraft.world.level.block.state.properties.BooleanProperty> JOINED =
            net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION;
    /** Most chests that join into one. */
    public static final int GROUP_MAX = 16;

    public VillageDepotBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(FACING, Direction.NORTH);
        for (var property : JOINED.values()) state = state.setValue(property, false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        JOINED.values().forEach(builder::add);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        for (Direction side : Direction.values()) {
            state = state.setValue(JOINED.get(side), context.getLevel().getBlockState(context.getClickedPos().relative(side)).is(this));
        }
        return state;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, net.minecraft.world.level.LevelAccessor level,
                                  BlockPos pos, BlockPos neighbourPos) {
        return state.setValue(JOINED.get(side), neighbour.is(this));
    }

    /** The chests joined with this one (itself included), in a fixed order; at most {@code limit + 1} are looked at. */
    static java.util.List<VillageDepotBlockEntity> group(Level level, BlockPos start, int limit) {
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> open = new java.util.ArrayDeque<>(java.util.List.of(start));
        while (!open.isEmpty() && found.size() <= limit) {
            BlockPos pos = open.poll();
            if (!seen.add(pos) || !(level.getBlockEntity(pos) instanceof VillageDepotBlockEntity)) continue;
            found.add(pos);
            for (Direction side : Direction.values()) open.add(pos.relative(side));
        }
        found.sort(java.util.Comparator.comparingInt((BlockPos p) -> p.getY()).thenComparingInt(p -> p.getZ()).thenComparingInt(p -> p.getX()));
        java.util.List<VillageDepotBlockEntity> chests = new java.util.ArrayList<>();
        for (BlockPos pos : found) chests.add((VillageDepotBlockEntity) level.getBlockEntity(pos));
        return chests;
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.BlockGetter level,
            java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.village_depot").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VillageDepotBlockEntity(pos, state);
    }

    /** Why this player may not put a depot chest here, or null with the tier it gets. */
    static String placementProblem(ServerLevel level, ServerPlayer player, BlockPos pos, int[] tierOut) {
        DiplomacyVillageRef ref = DiplomacyVillageRef.forPlayer(player);
        VillageStorageData.Context context = VillageStorageData.context(player);
        if (ref == null || context == null) return "no_village";
        if (!ref.key().equals(VillageLandData.get(level).ownerAt(pos))) return "not_village_land";
        VillageStorageData storage = VillageStorageData.get(level);
        VillageDepotData depots = VillageDepotData.get(level.getServer());
        for (int tier = 1; tier <= storage.maximumTier(context); tier++) {
            if (storage.isTierUnlocked(context, tier) && depots.count(ref.key(), tier) < VillageDepotData.CHESTS_PER_TIER) {
                tierOut[0] = tier;
                return null;
            }
        }
        return "full";
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!(level instanceof ServerLevel server) || !(level.getBlockEntity(pos) instanceof VillageDepotBlockEntity chest)) return;
        if (!(placer instanceof ServerPlayer player)) {
            level.destroyBlock(pos, true);
            return;
        }
        int[] tier = new int[1];
        String problem = placementProblem(server, player, pos, tier);
        if (problem != null) {
            player.displayClientMessage(ModText.text("message.depot.cannot_place." + problem), true);
            level.removeBlock(pos, false);
            if (!player.getAbilities().instabuild) {
                ItemStack back = new ItemStack(ModItems.VILLAGE_DEPOT.get());
                if (!player.getInventory().add(back)) player.drop(back, false);
            }
            return;
        }
        DiplomacyVillageRef ref = DiplomacyVillageRef.forPlayer(player);
        java.util.List<VillageDepotBlockEntity> group = group(level, pos, GROUP_MAX);
        group.remove(chest);
        String joinProblem = null;
        if (group.size() + 1 > GROUP_MAX) joinProblem = "group_full";
        for (VillageDepotBlockEntity other : group) {
            if (!other.village().equals(ref.key())) joinProblem = "other_village";
            else if (other.tier() != group.get(0).tier()) joinProblem = "mixed_tiers";
        }
        if (joinProblem == null && !group.isEmpty()) {
            // a joined chest takes the group's tier, if that tier still has room
            tier[0] = group.get(0).tier();
            if (VillageDepotData.get(server.getServer()).count(ref.key(), tier[0]) >= VillageDepotData.CHESTS_PER_TIER) joinProblem = "full";
        }
        if (joinProblem != null) {
            player.displayClientMessage(ModText.text("message.depot.cannot_place." + joinProblem), true);
            level.removeBlock(pos, false);
            if (!player.getAbilities().instabuild) {
                ItemStack back = new ItemStack(ModItems.VILLAGE_DEPOT.get());
                if (!player.getInventory().add(back)) player.drop(back, false);
            }
            return;
        }
        chest.bind(ref.key(), VillageStorageData.context(player).key(), tier[0]);
        if (!group.isEmpty()) {
            VillageDepotBlockEntity.loadSlots(chest.filter(), VillageDepotBlockEntity.saveSlots(group.get(0).filter()));
        }
        VillageDepotData.get(server.getServer()).put(ref.key(), server.dimension(), pos, tier[0]);
        player.displayClientMessage(ModText.text("message.depot.placed", tier[0],
                VillageDepotData.get(server.getServer()).count(ref.key(), tier[0]), VillageDepotData.CHESTS_PER_TIER), true);
    }

    /** May this player open this chest? */
    static boolean canOpen(ServerPlayer player, VillageDepotBlockEntity chest) {
        if (player.hasPermissions(2)) return true;
        if (ShinobiWorldSettingsData.get(player.serverLevel()).depotOpenToAll()) return true;
        VillageStorageData.Context context = VillageStorageData.context(player);
        return context != null && context.key().equals(chest.storageKey())
                && VillageStorageData.get(player.serverLevel()).canAccess(player, context, chest.tier());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer) || !(level.getBlockEntity(pos) instanceof VillageDepotBlockEntity chest)) {
            return InteractionResult.PASS;
        }
        if (serverPlayer.getItemInHand(hand).is(ModItems.WORK_WAND.get())) return InteractionResult.PASS; // the wand copies/pastes
        if (!canOpen(serverPlayer, chest)) {
            serverPlayer.displayClientMessage(ModText.text("message.depot.no_access", chest.tier()), true);
            return InteractionResult.CONSUME;
        }
        VillageStorageData.Context context = VillageStorageData.context(serverPlayer);
        boolean manager = context != null && context.key().equals(chest.storageKey()) && VillageStorageData.isManager(serverPlayer, context)
                || serverPlayer.hasPermissions(2);
        NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                (id, inventory, opener) -> VillageDepotMenu.serverMenu(id, inventory, chest, manager), chest.displayName()), buffer -> {
            buffer.writeBlockPos(pos);
            buffer.writeVarInt(chest.tier());
            buffer.writeBoolean(manager);
            buffer.writeVarInt(group(level, pos, GROUP_MAX).size());
        });
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof VillageDepotBlockEntity chest) {
                Containers.dropContents(level, pos, chest.items());
            }
            if (level instanceof ServerLevel server) VillageDepotData.get(server.getServer()).remove(server.dimension(), pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
