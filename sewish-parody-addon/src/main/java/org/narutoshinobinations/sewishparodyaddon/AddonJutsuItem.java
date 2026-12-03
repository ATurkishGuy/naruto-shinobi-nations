package org.narutoshinobinations.sewishparodyaddon;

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
import org.jetbrains.annotations.Nullable;
import org.narutoshinobinations.mod.JutsuType;
import org.narutoshinobinations.mod.PlayerJutsuData;
import org.narutoshinobinations.mod.PlayerJutsuUnlockData;
import org.narutoshinobinations.mod.PlayerShinobiData;
import org.narutoshinobinations.mod.ShinobiClan;

public final class AddonJutsuItem extends Item {
    private final JutsuType jutsuType;
    private final String tooltipKey;

    public AddonJutsuItem(Properties properties, JutsuType jutsuType, String tooltipKey) {
        super(properties);
        this.jutsuType = jutsuType;
        this.tooltipKey = tooltipKey;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        if (!PlayerShinobiData.hasClan(serverPlayer, ShinobiClan.SEWISH_PARODY)
                || !AddonPlayerData.confirmed(serverPlayer)) {
            serverPlayer.displayClientMessage(Component.translatable("message.sewish_parody_addon.clan_required"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!PlayerJutsuUnlockData.hasUnlocked(serverPlayer, jutsuType)) {
            serverPlayer.displayClientMessage(Component.translatable("message.sewish_parody_addon.not_unlocked"), true);
            return InteractionResultHolder.fail(stack);
        }
        PlayerJutsuData.assignSelectedSlot(serverPlayer, jutsuType);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sewish_parody_addon.assign").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GOLD));
        if (jutsuType == JutsuType.SEWISH_COUNCIL_SESSION) {
            tooltip.add(Component.translatable("tooltip.sewish_parody_addon.council_requirements")
                    .withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.translatable("tooltip.sewish_parody_addon.land_requirements")
                    .withStyle(ChatFormatting.RED));
        }
    }
}
