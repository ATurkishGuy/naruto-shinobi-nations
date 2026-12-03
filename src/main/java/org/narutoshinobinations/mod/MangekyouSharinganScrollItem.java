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

public class MangekyouSharinganScrollItem extends Item {
    public static final String KAMUI_DIMENSION_UNLOCK_KEY = "mangekyou_kamui_dimension";
    public static final int KAMUI_DIMENSION_UNLOCK_COST = 600;

    public MangekyouSharinganScrollItem(Properties properties) {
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

        if (!PlayerShinobiData.hasKekkeiGenkai(serverPlayer, KekkeiGenkai.MANGEKYOU_SHARINGAN)) {
            serverPlayer.displayClientMessage(
                    ModText.text("message.kekkei_required", ModText.kekkei(KekkeiGenkai.MANGEKYOU_SHARINGAN)),
                    true
            );
            return InteractionResultHolder.fail(stack);
        }

        MangekyouType mangekyouType = PlayerMangekyouData.ensureType(serverPlayer);

        JutsuType next = PlayerJutsuUnlockData.nextLocked(serverPlayer, mangekyouType.mangekyouJutsus());
        if (next != null) {
            if (!next.hasRequirements(serverPlayer, true, false)) {
                return InteractionResultHolder.fail(stack);
            }
            int cost = PlayerJutsuUnlockData.unlockCost(next);
            if (!PlayerJutsuUnlockData.unlockForCost(serverPlayer, next)) {
                return InteractionResultHolder.fail(stack);
            }
            give(serverPlayer, new ItemStack(ModItems.itemFor(next)));
            serverPlayer.displayClientMessage(ModText.text("message.jutsu_unlocked", next.displayComponent(), cost), true);
            return InteractionResultHolder.success(stack);
        }

        if (mangekyouType == MangekyouType.OBITO_KAMUI
                && !PlayerJutsuUnlockData.hasUnlockedKey(serverPlayer, KAMUI_DIMENSION_UNLOCK_KEY)) {
            if (!PlayerShinobiData.spendJutsuPoints(serverPlayer, KAMUI_DIMENSION_UNLOCK_COST)) {
                serverPlayer.displayClientMessage(ModText.text(
                        "message.jutsu_points_required_have",
                        KAMUI_DIMENSION_UNLOCK_COST,
                        PlayerShinobiData.getJutsuPoints(serverPlayer)
                ), true);
                return InteractionResultHolder.fail(stack);
            }

            if (!PlayerJutsuUnlockData.unlockKey(serverPlayer, KAMUI_DIMENSION_UNLOCK_KEY)) {
                PlayerShinobiData.addJutsuPoints(serverPlayer, KAMUI_DIMENSION_UNLOCK_COST);
                return InteractionResultHolder.fail(stack);
            }

            give(serverPlayer, new ItemStack(ModItems.KAMUI_DIMENSION.get()));
            serverPlayer.displayClientMessage(ModText.text(
                    "message.jutsu_unlocked",
                    ModItems.KAMUI_DIMENSION.get().getDescription(),
                    KAMUI_DIMENSION_UNLOCK_COST
            ), true);
            return InteractionResultHolder.success(stack);
        }

        int nextSusanooStage = PlayerJutsuUnlockData.getUnlockedSusanooStage(serverPlayer) + 1;
        if (nextSusanooStage <= 6) {
            if (!JutsuType.UCHIHA_SUSANOO.hasRequirements(serverPlayer, true, false)) {
                return InteractionResultHolder.fail(stack);
            }
            int cost = PlayerJutsuUnlockData.susanooStageCost(nextSusanooStage);
            if (!PlayerJutsuUnlockData.unlockNextSusanooStage(serverPlayer)) {
                return InteractionResultHolder.fail(stack);
            }
            serverPlayer.displayClientMessage(ModText.text(
                    "message.susanoo.stage_unlocked", nextSusanooStage, cost
            ), true);
            return InteractionResultHolder.success(stack);
        }

        serverPlayer.displayClientMessage(ModText.text("message.mangekyou_all_unlocked"), true);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.scroll.mangekyou_unlock_next").withStyle(ChatFormatting.GRAY));
        tooltip.add(ModText.text("tooltip.requires.kekkei", ModText.kekkei(KekkeiGenkai.MANGEKYOU_SHARINGAN))
                .withStyle(ChatFormatting.DARK_RED));
        tooltip.add(ModText.text("tooltip.scroll.mangekyou_personal_family").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(ModText.text("tooltip.scroll.susanoo_stages", "900 / 1200 / 1600 / 2200 / 3000 / 4000 JP")
                .withStyle(ChatFormatting.DARK_PURPLE));
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
