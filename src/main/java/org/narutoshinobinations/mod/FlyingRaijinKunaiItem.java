package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class FlyingRaijinKunaiItem extends Item {
    public FlyingRaijinKunaiItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        int slot = FlyingRaijinManager.firstFreeSlot(serverPlayer);
        if (slot < 0) {
            serverPlayer.displayClientMessage(
                    Component.translatable("text.naruto_shinobi_nations.message.flying_raijin_slots_full"),
                    true
            );
            return InteractionResultHolder.fail(stack);
        }

        FlyingRaijinKunaiEntity kunai = new FlyingRaijinKunaiEntity(level, serverPlayer, slot);
        kunai.shootFromRotation(serverPlayer, serverPlayer.getXRot(), serverPlayer.getYRot(), 0.0F, 2.6F, 0.0F);
        level.addFreshEntity(kunai);
        FlyingRaijinManager.record(serverPlayer, kunai);

        level.playSound(
                null,
                serverPlayer.getX(),
                serverPlayer.getY(),
                serverPlayer.getZ(),
                SoundEvents.TRIDENT_THROW,
                SoundSource.PLAYERS,
                0.8F,
                1.15F
        );

        serverPlayer.awardStat(Stats.ITEM_USED.get(this));
        if (!serverPlayer.getAbilities().instabuild) {
            stack.shrink(1);
        }

        serverPlayer.displayClientMessage(
                Component.translatable(
                        "text.naruto_shinobi_nations.message.flying_raijin_marked",
                        FlyingRaijinManager.displaySlot(slot)
                ),
                true
        );
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("text.naruto_shinobi_nations.tooltip.flying_raijin.throw")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("text.naruto_shinobi_nations.tooltip.flying_raijin.teleport")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("text.naruto_shinobi_nations.tooltip.flying_raijin.retrieve")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("text.naruto_shinobi_nations.tooltip.flying_raijin.requirement")
                .withStyle(ChatFormatting.DARK_PURPLE));
    }
}
