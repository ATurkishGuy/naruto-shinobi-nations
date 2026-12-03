package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The untouchable wand: two clicks mark an x-z area (whole columns, height never matters) that the village's
 * repairers never touch; Shift-click inside one removes it. (Repair itself always covers the whole village land.)
 */
public final class LandWandItem extends Item {
    public LandWandItem(Properties properties) {
        super(properties);
    }

    private static void tell(ServerPlayer player, String result) {
        player.displayClientMessage(ModText.text("message.work_zone." + result), true);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack wand = context.getItemInHand();
        Player user = context.getPlayer();
        if (user == null) return InteractionResult.PASS;
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (!(context.getLevel() instanceof ServerLevel) || !(user instanceof ServerPlayer player)) return InteractionResult.CONSUME;
        if (!WorkZones.canManageWork(player)) {
            tell(player, "not_allowed");
            return InteractionResult.CONSUME;
        }
        BlockPos pos = context.getClickedPos();
        CompoundTag tag = wand.getOrCreateTag();
        if (player.isShiftKeyDown()) {
            tell(player, RepairAreas.removeUntouchable(player, pos));
            return InteractionResult.CONSUME;
        }
        if (!tag.contains("CornerA")) {
            tag.putLong("CornerA", pos.asLong());
            player.displayClientMessage(ModText.text("message.land_wand.corner", pos.getX(), pos.getZ()), true);
            return InteractionResult.CONSUME;
        }
        BlockPos first = BlockPos.of(tag.getLong("CornerA"));
        tag.remove("CornerA");
        int[] area = {Math.min(first.getX(), pos.getX()), Math.min(first.getZ(), pos.getZ()),
                Math.max(first.getX(), pos.getX()), Math.max(first.getZ(), pos.getZ())};
        String result = RepairAreas.addUntouchable(player, area);
        if (result.equals("untouchable_added")) {
            player.displayClientMessage(ModText.text("message.land_wand.untouchable_area", area[2] - area[0] + 1, area[3] - area[1] + 1), true);
        } else tell(player, result);
        return InteractionResult.CONSUME;
    }

    /** Left click never breaks a block; it forgets the corner being marked. */
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            ItemStack wand = player.getMainHandItem();
            if (wand.hasTag() && wand.getTag().contains("CornerA")) {
                wand.getTag().remove("CornerA");
                serverPlayer.displayClientMessage(ModText.text("message.wand.cleared"), true);
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.untouchable_wand").withStyle(ChatFormatting.GRAY));
        tooltip.add(ModText.text("tooltip.untouchable_wand.shift").withStyle(ChatFormatting.AQUA));
    }
}
