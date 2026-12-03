package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class KamuiDimensionItem extends Item implements JutsuItem {
    public KamuiDimensionItem(Properties properties) {
        super(properties);
    }

    @Override
    public JutsuType getJutsuType() {
        return JutsuType.KAMUI_DIMENSION_TRAVEL;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        if (!PlayerShinobiData.hasKekkeiGenkai(serverPlayer, KekkeiGenkai.MANGEKYOU_SHARINGAN)) {
            serverPlayer.displayClientMessage(
                    ModText.text("message.kekkei_required", ModText.kekkei(KekkeiGenkai.MANGEKYOU_SHARINGAN)),
                    true
            );
            return InteractionResultHolder.fail(stack);
        }

        if (!PlayerJutsuUnlockData.hasUnlockedKey(
                        serverPlayer,
                        MangekyouSharinganScrollItem.KAMUI_DIMENSION_UNLOCK_KEY
                )) {
            serverPlayer.displayClientMessage(ModText.text("message.kamui_not_unlocked"), true);
            return InteractionResultHolder.fail(stack);
        }

        if (!getJutsuType().hasRequirements(serverPlayer, true, false)) {
            return InteractionResultHolder.fail(stack);
        }
        PlayerJutsuData.assignSelectedSlot(serverPlayer, getJutsuType());
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.jutsu.assign_or_remove").withStyle(ChatFormatting.GRAY));
        tooltip.add(ModText.text("tooltip.kamui_dimension.use").withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(ModText.text("tooltip.kamui_dimension.requirement").withStyle(ChatFormatting.GRAY));
    }
}
