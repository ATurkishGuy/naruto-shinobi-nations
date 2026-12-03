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

public final class EightGatesControlItem extends Item {
    public enum Direction { INCREASE, DECREASE }

    private final Direction direction;

    public EightGatesControlItem(Properties properties, Direction direction) {
        super(properties);
        this.direction = direction;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.pass(stack);

        if (player.isShiftKeyDown()) {
            LegacySkillJutsuManager.changeGate(serverPlayer, 0, true);
            return InteractionResultHolder.success(stack);
        }

        String actionKey = direction == Direction.INCREASE
                ? PlayerJutsuData.GATE_RAISE_ACTION : PlayerJutsuData.GATE_LOWER_ACTION;
        PlayerJutsuData.assignSelectedAction(serverPlayer, actionKey, stack.getHoverName());
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text(direction == Direction.INCREASE
                        ? "tooltip.eight_gates.increase" : "tooltip.eight_gates.decrease")
                .withStyle(ChatFormatting.GRAY));
        if (direction == Direction.INCREASE) {
            tooltip.add(ModText.text("tooltip.eight_gates.shift_close").withStyle(ChatFormatting.GOLD));
        }
    }
}
