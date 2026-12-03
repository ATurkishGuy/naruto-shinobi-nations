package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Work wand. On a block: first click a corner, second click the opposite corner (the box is kept on the wand,
 * for a work zone or an untouchable area). Shift-click a chest: that chest becomes the output for the next zone
 * setting. On a depot chest: Shift-click copies its tier and filter, click pastes them.
 */
public final class WorkWandItem extends Item {
    public WorkWandItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        }
        BlockPos pos = context.getClickedPos();
        ItemStack wand = context.getItemInHand();
        CompoundTag tag = wand.getOrCreateTag();
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity instanceof VillageDepotBlockEntity depot) {
            if (player.isShiftKeyDown()) {
                CompoundTag copy = new CompoundTag();
                copy.putInt("Tier", depot.tier());
                copy.put("Filter", VillageDepotBlockEntity.saveSlots(depot.filter()));
                tag.put("DepotCopy", copy);
                player.displayClientMessage(ModText.text("message.wand.depot_copied", depot.tier()), true);
            } else if (tag.contains("DepotCopy")) {
                CompoundTag copy = tag.getCompound("DepotCopy");
                if (!VillageDepotBlock.canOpen(player, depot)) {
                    player.displayClientMessage(ModText.text("message.depot.no_access", depot.tier()), true);
                    return InteractionResult.CONSUME;
                }
                for (VillageDepotBlockEntity member : VillageDepotBlock.group(level, pos, VillageDepotBlock.GROUP_MAX)) {
                    VillageDepotBlockEntity.loadSlots(member.filter(), copy.getList("Filter", net.minecraft.nbt.Tag.TAG_COMPOUND));
                }
                String tierProblem = DepotActions.setTier(player, depot, copy.getInt("Tier"));
                player.displayClientMessage(tierProblem == null ? ModText.text("message.wand.depot_pasted", depot.tier())
                        : ModText.text("message.wand.depot_pasted_filter_only", ModText.text("message.depot.tier_problem." + tierProblem)), true);
            }
            return InteractionResult.CONSUME;
        }
        if (player.isShiftKeyDown() && entity instanceof Container) {
            tag.putLong("Chest", pos.asLong());
            player.displayClientMessage(ModText.text("message.wand.chest", pos.getX(), pos.getY(), pos.getZ()), true);
            return InteractionResult.CONSUME;
        }
        if (!tag.contains("CornerA") || tag.contains("Box")) {
            tag.remove("Box");
            tag.putLong("CornerA", pos.asLong());
            player.displayClientMessage(ModText.text("message.wand.corner_a", pos.getX(), pos.getY(), pos.getZ()), true);
        } else {
            BoundingBox box = BoundingBox.fromCorners(BlockPos.of(tag.getLong("CornerA")), pos);
            tag.putIntArray("Box", WorkZoneData.box(box));
            player.displayClientMessage(ModText.text("message.wand.box", box.getXSpan(), box.getYSpan(), box.getZSpan()), true);
        }
        return InteractionResult.CONSUME;
    }

    /** Left click: never breaks the block (creative too); it clears the corner/box being marked. */
    @Override
    public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && player.isShiftKeyDown()) {
            deleteAt(serverPlayer, (ServerLevel) level, pos, player.getMainHandItem());
            return false;
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            ItemStack wand = player.getMainHandItem();
            if (wand.hasTag() && (wand.getTag().contains("CornerA") || wand.getTag().contains("Box"))) {
                wand.getTag().remove("CornerA");
                wand.getTag().remove("Box");
                serverPlayer.displayClientMessage(ModText.text("message.wand.cleared"), true);
            }
        }
        return false;
    }

    /**
     * Shift + left click: the work zone there (a work block's or a marked one; the smallest when they overlap; not the
     * village repair) is deleted, after a second Shift + left click on it within five seconds.
     */
    private static void deleteAt(ServerPlayer player, ServerLevel level, BlockPos pos, ItemStack wand) {
        WorkZoneData data = WorkZoneData.get(level.getServer());
        WorkZoneData.Zone found = null;
        long size = Long.MAX_VALUE;
        for (WorkZoneData.Zone zone : data.zonesOf(ShinobiWorkforceData.villageKey(player))) {
            if (zone.job == WorkZoneData.Job.REPAIR || !zone.dimension.equals(level.dimension())) continue;
            boolean in = zone.box != null
                    ? pos.getX() >= zone.box.minX() && pos.getX() <= zone.box.maxX() && pos.getZ() >= zone.box.minZ() && pos.getZ() <= zone.box.maxZ()
                    : zone.chunks.contains(net.minecraft.world.level.ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
            long area = zone.box != null ? (long) zone.box.getXSpan() * zone.box.getZSpan() : zone.chunks.size() * 256L;
            if (in && area < size) {
                found = zone;
                size = area;
            }
        }
        if (found == null) {
            player.displayClientMessage(ModText.text("message.wand.no_zone_here"), true);
            return;
        }
        CompoundTag tag = wand.getOrCreateTag();
        long now = level.getGameTime();
        if (tag.getInt("DeleteZone") != found.id || now - tag.getLong("DeleteAt") > 100) {
            tag.putInt("DeleteZone", found.id);
            tag.putLong("DeleteAt", now);
            player.displayClientMessage(ModText.text("message.wand.delete_again", found.name), true);
            return;
        }
        if (now - tag.getLong("DeleteAt") < 8) return;   // a held button (creative repeats it) is not a second click
        tag.remove("DeleteZone");
        tag.remove("DeleteAt");
        String name = found.name;
        String result = WorkZones.handle(player, WorkZones.Action.DELETE, found.id, 0, "", List.of(), List.of());
        player.displayClientMessage("deleted".equals(result) ? ModText.text("message.wand.deleted", name) : ModText.text("message.work_zone." + result), true);
        WorkZones.sync(player);
    }

    /** The wand this player carries (hands first), or empty. */
    static ItemStack find(Player player) {
        for (ItemStack stack : List.of(player.getMainHandItem(), player.getOffhandItem())) if (stack.is(ModItems.WORK_WAND.get())) return stack;
        for (ItemStack stack : player.getInventory().items) if (stack.is(ModItems.WORK_WAND.get())) return stack;
        return ItemStack.EMPTY;
    }

    static BoundingBox box(Player player) {
        ItemStack wand = find(player);
        return wand.hasTag() && wand.getTag().contains("Box") ? WorkZoneData.box(wand.getTag().getIntArray("Box")) : null;
    }

    static BlockPos chest(Player player) {
        ItemStack wand = find(player);
        return wand.hasTag() && wand.getTag().contains("Chest") ? BlockPos.of(wand.getTag().getLong("Chest")) : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.work_wand").withStyle(ChatFormatting.GRAY));
        if (stack.hasTag() && stack.getTag().contains("Box")) {
            BoundingBox box = WorkZoneData.box(stack.getTag().getIntArray("Box"));
            if (box != null) tooltip.add(ModText.text("tooltip.work_wand.box", box.getXSpan(), box.getYSpan(), box.getZSpan())
                    .withStyle(ChatFormatting.AQUA));
        }
    }
}
