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

/** Teaches the jutsu of a blended nature, cheapest first. */
public class KekkeiScrollItem extends Item {
    private final KekkeiGenkai kekkei;

    public KekkeiScrollItem(KekkeiGenkai kekkei) {
        super(new Properties().stacksTo(1));
        this.kekkei = kekkei;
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

        if (!PlayerShinobiData.hasKekkeiGenkai(serverPlayer, kekkei)) {
            serverPlayer.displayClientMessage(ModText.text("message.kekkei_required", ModText.kekkei(kekkei)), true);
            return InteractionResultHolder.fail(stack);
        }

        JutsuType nextJutsu = PlayerJutsuUnlockData.nextLocked(serverPlayer, PlayerJutsuUnlockData.kekkeiJutsus(kekkei));

        if (nextJutsu == null) {
            serverPlayer.displayClientMessage(ModText.text("message.kekkei_all_unlocked", ModText.kekkei(kekkei)), true);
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
        tooltip.add(ModText.text("tooltip.scroll.kekkei_unlock_next", ModText.kekkei(kekkei)).withStyle(ChatFormatting.GRAY));
        tooltip.add(ModText.text("tooltip.requires.kekkei", ModText.kekkei(kekkei)).withStyle(ChatFormatting.GREEN));
        ScrollTooltipHelper.addNextUnlockCost(tooltip, PlayerJutsuUnlockData.kekkeiJutsus(kekkei));
        tooltip.add(ModText.text("tooltip.progressive_cost").withStyle(ChatFormatting.AQUA));
        if (kekkei == KekkeiGenkai.HYOTON) tooltip.add(ModText.text("tooltip.scroll.hyoton.current_jutsus").withStyle(ChatFormatting.DARK_GREEN));
        else for (JutsuType jutsu : PlayerJutsuUnlockData.kekkeiJutsus(kekkei)) tooltip.add(Component.literal("- ").append(jutsu.displayComponent()).withStyle(ChatFormatting.DARK_GREEN));
    }

    private static void giveJutsuItem(ServerPlayer player, Item item) {
        ItemStack itemStack = new ItemStack(item);

        if (!player.getInventory().add(itemStack)) {
            player.drop(itemStack, false);
        }
    }
}
