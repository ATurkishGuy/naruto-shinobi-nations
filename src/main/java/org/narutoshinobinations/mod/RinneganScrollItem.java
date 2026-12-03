package org.narutoshinobinations.mod;

import java.util.ArrayList;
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

public class RinneganScrollItem extends Item {
    public RinneganScrollItem(Properties properties) {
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

        if (!PlayerShinobiData.hasKekkeiGenkai(serverPlayer, KekkeiGenkai.RINNEGAN)) {
            serverPlayer.displayClientMessage(ModText.text("message.kekkei_required", ModText.kekkei(KekkeiGenkai.RINNEGAN)), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!PlayerMangekyouData.rinneganReady(serverPlayer)) {
            serverPlayer.displayClientMessage(ModText.text("message.rinnegan.requires_eternal"), true);
            return InteractionResultHolder.fail(stack);
        }

        List<JutsuType> progression = progression(serverPlayer);
        JutsuType nextJutsu = PlayerJutsuUnlockData.nextLocked(serverPlayer, progression);

        if (nextJutsu == null) {
            serverPlayer.displayClientMessage(ModText.text("message.kekkei_all_unlocked", ModText.kekkei(KekkeiGenkai.RINNEGAN)), true);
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
        tooltip.add(ModText.text("tooltip.scroll.kekkei_unlock_next", ModText.kekkei(KekkeiGenkai.RINNEGAN)).withStyle(ChatFormatting.GRAY));
        tooltip.add(ModText.text("tooltip.requires.kekkei", ModText.kekkei(KekkeiGenkai.RINNEGAN)).withStyle(ChatFormatting.LIGHT_PURPLE));
        ScrollTooltipHelper.addNextUnlockCost(tooltip, PlayerJutsuUnlockData.RINNEGAN_JUTSUS);
        tooltip.add(ModText.text("tooltip.progressive_cost").withStyle(ChatFormatting.AQUA));
        tooltip.add(ModText.text("tooltip.scroll.rinnegan.current_jutsus").withStyle(ChatFormatting.DARK_PURPLE));
    }

    private static void giveJutsuItem(ServerPlayer player, Item item) {
        ItemStack itemStack = new ItemStack(item);

        if (!player.getInventory().add(itemStack)) {
            player.drop(itemStack, false);
        }
    }

    private static List<JutsuType> progression(ServerPlayer player) {
        List<JutsuType> progression = new ArrayList<>();
        List<MangekyouType> owned = PlayerMangekyouData.getOwnedTypes(player);
        if (owned.isEmpty()) {
            owned = List.of(PlayerMangekyouData.ensureType(player));
        }
        for (MangekyouType type : owned) {
            for (JutsuType jutsu : type.rinneganJutsus()) {
                if (!progression.contains(jutsu)) {
                    progression.add(jutsu);
                }
            }
        }
        return progression;
    }
}
