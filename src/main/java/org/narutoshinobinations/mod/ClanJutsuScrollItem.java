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

public class ClanJutsuScrollItem extends Item {
    private final ShinobiClan clan;
    private final List<JutsuType> jutsus;

    public ClanJutsuScrollItem(Properties properties, ShinobiClan clan, List<JutsuType> jutsus) {
        super(properties);
        this.clan = clan;
        this.jutsus = jutsus;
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

        if (!PlayerShinobiData.getClans(serverPlayer).contains(clan)) {
            serverPlayer.displayClientMessage(ModText.text("message.clan_required", clan.displayComponent()), true);
            return InteractionResultHolder.fail(stack);
        }

        if (clan == ShinobiClan.UCHIHA) {
            unlockUchihaProgression(serverPlayer);
            return InteractionResultHolder.success(stack);
        }

        boolean otsutsuki = clan == ShinobiClan.OUTSUSUKI;
        if (otsutsuki) {   // the line's arts (OtsutsukiArts), unlocked the same way
            OtsutsukiArts.scroll(serverPlayer);
            return InteractionResultHolder.success(stack);
        }
        OtsutsukiLineage line = otsutsuki ? OtsutsukiLineage.of(serverPlayer) : null;
        JutsuType nextJutsu = PlayerJutsuUnlockData.nextLocked(serverPlayer, line != null ? line.jutsus() : jutsus);

        if (nextJutsu == null) {
            serverPlayer.displayClientMessage(ModText.text("message.clan_all_unlocked", clan.displayComponent()), true);
            return InteractionResultHolder.success(stack);
        }

        int unlockCost = PlayerJutsuUnlockData.unlockCost(nextJutsu);
        if (!nextJutsu.hasRequirements(serverPlayer, true, false)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!PlayerJutsuUnlockData.unlockForCost(serverPlayer, nextJutsu)) {
            return InteractionResultHolder.fail(stack);
        }

        if (nextJutsu == JutsuType.ENGLISH_MISTWOOD_LONGBOW_PIERCING_GALE) {
            giveMistwoodLongbow(serverPlayer);
        } else if (!nextJutsu.isEyeAbility()) {
            giveJutsuItem(serverPlayer, nextJutsu);
        }

        serverPlayer.displayClientMessage(ModText.text("message.jutsu_unlocked", nextJutsu.displayComponent(), unlockCost), true);
        return InteractionResultHolder.success(stack);
    }

    private void unlockUchihaProgression(ServerPlayer player) {
        JutsuType[] tomoeStages = {
                JutsuType.UCHIHA_SHARINGAN,
                JutsuType.UCHIHA_SHARINGAN_2_TOMOE,
                JutsuType.UCHIHA_SHARINGAN_3_TOMOE
        };

        for (JutsuType stage : tomoeStages) {
            if (!PlayerJutsuUnlockData.hasUnlocked(player, stage)) {
                unlockEyeStageForCost(player, stage);
                return;
            }
        }

        JutsuType nextJutsu = PlayerJutsuUnlockData.nextLocked(player, jutsus);
        if (nextJutsu != null) {
            int unlockCost = PlayerJutsuUnlockData.unlockCost(nextJutsu);
            if (!nextJutsu.hasRequirements(player, true, false)
                    || !PlayerJutsuUnlockData.unlockForCost(player, nextJutsu)) {
                return;
            }

            giveJutsuItem(player, nextJutsu);
            player.displayClientMessage(
                    ModText.text("message.jutsu_unlocked", nextJutsu.displayComponent(), unlockCost),
                    true
            );
            return;
        }

        if (!PlayerShinobiData.hasKekkeiGenkai(player, KekkeiGenkai.MANGEKYOU_SHARINGAN)) {
            unlockKekkeiForCost(player, KekkeiGenkai.MANGEKYOU_SHARINGAN,
                    PlayerJutsuUnlockData.MANGEKYOU_UNLOCK_COST);
            return;
        }

        if (!PlayerShinobiData.hasKekkeiGenkai(player, KekkeiGenkai.RINNEGAN)) {
            if (!PlayerMangekyouData.hasEternal(player)) {
                player.displayClientMessage(ModText.text("message.rinnegan.requires_eternal"), true);
                return;
            }
            unlockKekkeiForCost(player, KekkeiGenkai.RINNEGAN,
                    PlayerJutsuUnlockData.RINNEGAN_EYE_UNLOCK_COST);
            return;
        }

        player.displayClientMessage(ModText.text("message.clan_all_unlocked", clan.displayComponent()), true);
    }

    private static void unlockEyeStageForCost(ServerPlayer player, JutsuType jutsu) {
        if (!jutsu.hasRequirements(player, true, false)) {
            return;
        }

        int cost = PlayerJutsuUnlockData.unlockCost(jutsu);
        if (PlayerJutsuUnlockData.unlockForCost(player, jutsu)) {
            player.displayClientMessage(ModText.text("message.eye_unlocked", jutsu.displayComponent(), cost), true);
        }
    }

    private static void unlockKekkeiForCost(ServerPlayer player, KekkeiGenkai kekkeiGenkai, int cost) {
        if (kekkeiGenkai == KekkeiGenkai.MANGEKYOU_SHARINGAN && MangekyouLoss.on(player.level())) {
            player.displayClientMessage(ModText.text("message.mangekyou.only_by_loss"), true);
            return;
        }
        if (!JutsuSkillGate.checkEyeUnlock(player, kekkeiGenkai, true)) {
            return;
        }

        if (!PlayerShinobiData.spendJutsuPoints(player, cost)) {
            player.displayClientMessage(ModText.text(
                    "message.jutsu_points_required_have", cost, PlayerShinobiData.getJutsuPoints(player)
            ), true);
            return;
        }

        if (!PlayerShinobiData.addKekkeiGenkai(player, kekkeiGenkai)) {
            PlayerShinobiData.addJutsuPoints(player, cost);
            return;
        }

        player.displayClientMessage(ModText.text("message.eye_unlocked", kekkeiGenkai.displayComponent(), cost), true);
    }

    private static void giveJutsuItem(ServerPlayer player, JutsuType jutsu) {
        ItemStack jutsuItem = new ItemStack(ModItems.itemFor(jutsu));

        if (!player.getInventory().add(jutsuItem)) {
            player.drop(jutsuItem, false);
        }
    }

    private static void giveMistwoodLongbow(ServerPlayer player) {
        ItemStack bow = new ItemStack(ModItems.MISTWOOD_LONGBOW.get());
        if (!player.getInventory().contains(bow) && !player.getMainHandItem().is(bow.getItem())
                && !player.getOffhandItem().is(bow.getItem()) && !player.getInventory().add(bow)) {
            player.drop(bow, false);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.scroll.clan_unlock_next").withStyle(ChatFormatting.GRAY));
        tooltip.add(ModText.text("tooltip.requires.clan", clan.displayComponent()).withStyle(ChatFormatting.GOLD));
        if (clan == ShinobiClan.OUTSUSUKI) {
            OtsutsukiArts.scrollTooltip(tooltip);
        } else if (clan == ShinobiClan.UCHIHA) {
            ScrollTooltipHelper.addUchihaNextUnlockCost(tooltip, jutsus);
        } else {
            ScrollTooltipHelper.addNextUnlockCost(tooltip, jutsus);
        }
        tooltip.add(ModText.text("tooltip.progressive_cost").withStyle(ChatFormatting.AQUA));
        tooltip.add(ModText.text("tooltip.scroll.clan_count", jutsus.size()).withStyle(ChatFormatting.DARK_AQUA));
    }
}
