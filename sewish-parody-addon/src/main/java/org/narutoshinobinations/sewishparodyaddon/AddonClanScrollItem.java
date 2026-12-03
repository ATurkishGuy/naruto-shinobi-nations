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
import org.narutoshinobinations.mod.PlayerShinobiData;
import org.narutoshinobinations.mod.PlayerJutsuUnlockData;
import org.narutoshinobinations.mod.PlayerSkillData;
import org.narutoshinobinations.mod.ShinobiClan;
import org.narutoshinobinations.mod.SkillType;
import org.narutoshinobinations.mod.JutsuType;

public final class AddonClanScrollItem extends Item {
    public AddonClanScrollItem(Properties properties) {
        super(properties);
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
        if (!PlayerJutsuUnlockData.hasUnlocked(serverPlayer, JutsuType.SEWISH_COUNCIL_SESSION)) {
            if (PlayerSkillData.get(serverPlayer, SkillType.GENJUTSU) < 250) {
                serverPlayer.displayClientMessage(Component.translatable("message.sewish_parody_addon.genjutsu_required", 250), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!PlayerJutsuUnlockData.unlockForCost(serverPlayer, JutsuType.SEWISH_COUNCIL_SESSION)) return InteractionResultHolder.fail(stack);
            AddonPlayerData.unlockCouncil(serverPlayer);
            give(serverPlayer, AddonItems.COUNCIL_SEAL.get().getDefaultInstance());
            serverPlayer.sendSystemMessage(Component.translatable("message.sewish_parody_addon.unlocked",
                    Component.translatable("jutsu.sewish_parody_addon.council_genjutsu")));
            return InteractionResultHolder.success(stack);
        }
        if (!PlayerJutsuUnlockData.hasUnlocked(serverPlayer, JutsuType.SEWISH_PROMISED_LAND)) {
            if (PlayerSkillData.get(serverPlayer, SkillType.NINJUTSU) < 500) {
                serverPlayer.displayClientMessage(Component.translatable("message.sewish_parody_addon.ninjutsu_required", 500), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!PlayerJutsuUnlockData.unlockForCost(serverPlayer, JutsuType.SEWISH_PROMISED_LAND)) return InteractionResultHolder.fail(stack);
            AddonPlayerData.unlockLand(serverPlayer);
            give(serverPlayer, AddonItems.PROMISED_LAND_SEAL.get().getDefaultInstance());
            serverPlayer.sendSystemMessage(Component.translatable("message.sewish_parody_addon.unlocked",
                    Component.translatable("jutsu.sewish_parody_addon.promised_land_genjutsu")));
            return InteractionResultHolder.success(stack);
        }
        serverPlayer.displayClientMessage(Component.translatable("message.sewish_parody_addon.all_unlocked"), true);
        return InteractionResultHolder.pass(stack);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sewish_parody_addon.scroll").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.sewish_parody_addon.scroll_progression").withStyle(ChatFormatting.GRAY));
    }
}
