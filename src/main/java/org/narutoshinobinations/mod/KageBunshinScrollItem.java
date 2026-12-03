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

public class KageBunshinScrollItem extends Item {
    public KageBunshinScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }

        JutsuType nextJutsu = PlayerJutsuUnlockData.nextLocked(
                serverPlayer,
                PlayerJutsuUnlockData.KAGE_BUNSHIN_JUTSUS
        );
        if (nextJutsu == null) {
            serverPlayer.displayClientMessage(ModText.text("message.kage_bunshin_all_unlocked"), true);
            return InteractionResultHolder.success(stack);
        }
        if (!nextJutsu.hasRequirements(serverPlayer, true, false)) {
            return InteractionResultHolder.fail(stack);
        }

        int cost = PlayerJutsuUnlockData.unlockCost(nextJutsu);
        if (!PlayerJutsuUnlockData.unlockForCost(serverPlayer, nextJutsu)) {
            return InteractionResultHolder.fail(stack);
        }

        ItemStack jutsuItem = new ItemStack(ModItems.itemFor(nextJutsu));
        if (!serverPlayer.getInventory().add(jutsuItem)) {
            serverPlayer.drop(jutsuItem, false);
        }
        serverPlayer.displayClientMessage(
                ModText.text("message.jutsu_unlocked", nextJutsu.displayComponent(), cost),
                true
        );
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.scroll.kage_bunshin.unlock_next").withStyle(ChatFormatting.GRAY));
        ScrollTooltipHelper.addNextUnlockCost(tooltip, PlayerJutsuUnlockData.KAGE_BUNSHIN_JUTSUS);
        tooltip.add(ModText.text("tooltip.progressive_cost").withStyle(ChatFormatting.AQUA));
    }
}
