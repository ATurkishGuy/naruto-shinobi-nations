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

public final class OpenEternalItem extends Item {
    public OpenEternalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (!(player instanceof ServerPlayer serverPlayer)
                || !PlayerShinobiData.hasKekkeiGenkai(serverPlayer, KekkeiGenkai.MANGEKYOU_SHARINGAN)) {
            player.displayClientMessage(ModText.text(
                    "message.kekkei_required", ModText.kekkei(KekkeiGenkai.MANGEKYOU_SHARINGAN)
            ), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!PlayerMangekyouData.unlockEternal(serverPlayer)) {
            serverPlayer.displayClientMessage(ModText.text("message.eternal.already_unlocked"), true);
            return InteractionResultHolder.fail(stack);
        }

        if (!serverPlayer.getAbilities().instabuild) {
            stack.shrink(1);
        }
        serverPlayer.displayClientMessage(ModText.text("message.eternal.unlocked"), false);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.open_eternal").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(ModText.text("tooltip.open_eternal.drop_source").withStyle(ChatFormatting.GRAY));
    }

    public static boolean canDropFrom(NarutoNpcVariant variant) {
        return variant == NarutoNpcVariant.SASUKE
                || variant == NarutoNpcVariant.ITACHI
                || variant == NarutoNpcVariant.OBITO
                || variant == NarutoNpcVariant.MADARA;
    }
}
