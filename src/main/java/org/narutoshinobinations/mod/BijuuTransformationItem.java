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

public final class BijuuTransformationItem extends Item {
    private final BijuuType type;

    public BijuuTransformationItem(BijuuType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public BijuuTransformationItem(Properties properties) { this(null, properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!(user instanceof ServerPlayer player)) return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        BijuuType requested = type == null ? PlayerBijuuData.type(player) : type;
        if (requested == null || !PlayerBijuuData.has(player, requested)) {
            player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.none").withStyle(ChatFormatting.RED));
            return InteractionResultHolder.fail(stack);
        }
        PlayerJutsuData.assignSelectedAction(player, PlayerJutsuData.bijuuStageAction(requested), stack.getHoverName());
        return InteractionResultHolder.success(stack);
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.naruto_shinobi_nations.bijuu_transform").withStyle(ChatFormatting.GOLD));
    }
}
