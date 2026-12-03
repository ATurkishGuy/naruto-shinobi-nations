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

public class LightningReleaseScrollItem extends Item {
    public LightningReleaseScrollItem(Properties properties) {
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

        if (!PlayerShinobiData.hasNatureRelease(serverPlayer, NatureRelease.LIGHTNING)) {
            serverPlayer.displayClientMessage(ModText.text("message.release_required", ModText.nature(NatureRelease.LIGHTNING)), true);
            return InteractionResultHolder.fail(stack);
        }

        JutsuType nextJutsu = PlayerJutsuUnlockData.nextLocked(serverPlayer, PlayerJutsuUnlockData.LIGHTNING_RELEASE_JUTSUS);

        if (nextJutsu == null) {
            serverPlayer.displayClientMessage(ModText.text("message.release_all_unlocked", ModText.nature(NatureRelease.LIGHTNING)), true);
            return InteractionResultHolder.success(stack);
        }

        if (!nextJutsu.hasRequirements(serverPlayer, true, false)) {
            return InteractionResultHolder.fail(stack);
        }

        int unlockCost = PlayerJutsuUnlockData.unlockCost(nextJutsu);
        if (!PlayerJutsuUnlockData.unlockForCost(serverPlayer, nextJutsu)) {
            return InteractionResultHolder.fail(stack);
        }
        giveJutsuItem(serverPlayer, ModItems.itemFor(nextJutsu));
        serverPlayer.displayClientMessage(ModText.text("message.jutsu_unlocked", nextJutsu.displayComponent(), unlockCost), true);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.scroll.release_unlock_next", ModText.nature(NatureRelease.LIGHTNING)).withStyle(ChatFormatting.GRAY));
        tooltip.add(ModText.text("tooltip.requires.release", ModText.nature(NatureRelease.LIGHTNING)).withStyle(ChatFormatting.YELLOW));
        ScrollTooltipHelper.addNextUnlockCost(tooltip, PlayerJutsuUnlockData.LIGHTNING_RELEASE_JUTSUS);
        tooltip.add(ModText.text("tooltip.progressive_cost").withStyle(ChatFormatting.AQUA));
        tooltip.add(ModText.text("tooltip.scroll.lightning.current_jutsus").withStyle(ChatFormatting.AQUA));
    }

    private static void giveJutsuItem(ServerPlayer player, Item item) {
        ItemStack itemStack = new ItemStack(item);

        if (!player.getInventory().add(itemStack)) {
            player.drop(itemStack, false);
        }
    }
}
