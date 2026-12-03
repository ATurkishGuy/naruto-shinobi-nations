package org.narutoshinobinations.mod;

import java.util.List;
import javax.annotation.Nullable;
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

/** A progressive scroll for skill schools that are not nature releases. */
public final class SkillJutsuScrollItem extends Item {
    @Nullable
    private final ShinobiClan requiredClan;
    private final List<JutsuType> progression;
    private final String schoolKey;

    public SkillJutsuScrollItem(Properties properties, @Nullable ShinobiClan requiredClan,
                                List<JutsuType> progression, String schoolKey) {
        super(properties);
        this.requiredClan = requiredClan;
        this.progression = progression;
        this.schoolKey = schoolKey;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.pass(stack);

        if (requiredClan != null && !PlayerShinobiData.hasClan(serverPlayer, requiredClan)) {
            serverPlayer.displayClientMessage(
                    ModText.text("message.clan_required", requiredClan.displayComponent()), true);
            return InteractionResultHolder.fail(stack);
        }

        JutsuType next = PlayerJutsuUnlockData.nextLocked(serverPlayer, progression);
        if (next == null) {
            serverPlayer.displayClientMessage(ModText.text("message.skill_school_all_unlocked", schoolKey), true);
            return InteractionResultHolder.success(stack);
        }
        if (!next.hasRequirements(serverPlayer, true, false)) {
            return InteractionResultHolder.fail(stack);
        }

        int cost = PlayerJutsuUnlockData.unlockCost(next);
        if (!PlayerJutsuUnlockData.unlockForCost(serverPlayer, next)) {
            return InteractionResultHolder.fail(stack);
        }

        if (next == JutsuType.LEE_EIGHT_GATES) {
            giveIfMissing(serverPlayer, ModItems.EIGHT_GATES_INCREASE.get());
            giveIfMissing(serverPlayer, ModItems.EIGHT_GATES_DECREASE.get());
        } else if (!next.isEightGatesUnlock()) {
            ItemStack unlocked = new ItemStack(ModItems.itemFor(next));
            if (!serverPlayer.getInventory().add(unlocked)) serverPlayer.drop(unlocked, false);
        }
        serverPlayer.displayClientMessage(ModText.text("message.jutsu_unlocked", next.displayComponent(), cost), true);
        return InteractionResultHolder.success(stack);
    }

    private static void giveIfMissing(ServerPlayer player, Item item) {
        if (player.getInventory().contains(new ItemStack(item))) return;
        ItemStack stack = new ItemStack(item);
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.scroll.skill_unlock_next", schoolKey).withStyle(ChatFormatting.GRAY));
        if (requiredClan != null) {
            tooltip.add(ModText.text("tooltip.requires.clan", requiredClan.displayComponent())
                    .withStyle(ChatFormatting.GOLD));
        }
        ScrollTooltipHelper.addNextUnlockCost(tooltip, progression);
        tooltip.add(ModText.text("tooltip.progressive_cost").withStyle(ChatFormatting.AQUA));
        tooltip.add(ModText.text("tooltip.scroll.skill_count", progression.size())
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
