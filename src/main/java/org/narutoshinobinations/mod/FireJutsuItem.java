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

public class FireJutsuItem extends Item implements JutsuItem {
    private final JutsuType jutsuType;

    public FireJutsuItem(Properties properties, JutsuType jutsuType) {
        super(properties);
        this.jutsuType = jutsuType;
    }

    @Override
    public JutsuType getJutsuType() {
        return jutsuType;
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

        if (jutsuType.isEyeAbility()) {
            serverPlayer.displayClientMessage(ModText.text("message.eye_controls"), true);
            return InteractionResultHolder.fail(stack);
        }

        if (HeritageClanJutsuManager.isRemovedLegacyJutsu(jutsuType)) {
            return InteractionResultHolder.fail(stack);
        }

        if (jutsuType == JutsuType.ENGLISH_MISTWOOD_LONGBOW_PIERCING_GALE) {
            ItemStack bow = new ItemStack(ModItems.MISTWOOD_LONGBOW.get());
            if (!serverPlayer.getInventory().contains(bow)
                    && !serverPlayer.getInventory().add(bow)) serverPlayer.drop(bow, false);
            // Consume obsolete jutsu-item copies from older saves. New unlocks
            // grant only the bow and never create this slot item.
            stack.shrink(1);
            return InteractionResultHolder.success(stack);
        }

        boolean purchasedKageBunshin = jutsuType.isKageBunshin()
                && !PlayerJutsuUnlockData.hasUnlocked(serverPlayer, jutsuType);
        // Moroz Needle is the entry technique for the Russia progression.  Its
        // Ninjutsu gate belongs to casting, not to arranging the player's bar;
        // otherwise a legitimately unlocked item cannot even be assigned.
        boolean deferMorozNeedleSkillGate = jutsuType == JutsuType.RUSSIA_MOROZ_NEEDLE;
        if (!deferMorozNeedleSkillGate
                && !jutsuType.hasRequirements(serverPlayer, true, !purchasedKageBunshin)) {
            return InteractionResultHolder.fail(stack);
        }
        if (purchasedKageBunshin) PlayerJutsuUnlockData.unlock(serverPlayer, jutsuType);

        if (jutsuType.isClanJutsu()
                && (!PlayerShinobiData.hasClan(serverPlayer, ClanJutsuManager.clanFor(jutsuType))
                || !PlayerJutsuUnlockData.hasUnlocked(serverPlayer, jutsuType))) {
            serverPlayer.displayClientMessage(ModText.text("message.unlock_from_clan_scroll"), true);
            return InteractionResultHolder.fail(stack);
        }

        PlayerJutsuData.assignSelectedSlot(serverPlayer, jutsuType);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        if (jutsuType.isEyeAbility()) {
            tooltip.add(ModText.text("tooltip.legacy_eye_item")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }

        tooltip.add(ModText.text("tooltip.jutsu.assign_or_remove")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(jutsuType.descriptionComponent().withStyle(ChatFormatting.GOLD));
        tooltip.add(ModText.text("tooltip.requires.generic", requirementText()).withStyle(ChatFormatting.RED));
        if (HeritageClanJutsuManager.isHeritage(jutsuType)) {
            tooltip.add(ModText.text("tooltip.jutsu_points_cost", PlayerJutsuUnlockData.unlockCost(jutsuType))
                    .withStyle(ChatFormatting.YELLOW));
        }
        int heritagePercentCost = HeritageClanJutsuManager.maximumChakraCostPercent(jutsuType);
        if (heritagePercentCost > 0) {
            tooltip.add(ModText.text("tooltip.max_chakra_cost", heritagePercentCost)
                    .withStyle(ChatFormatting.AQUA));
        } else if (jutsuType.isKageBunshin()) {
            tooltip.add(ModText.text(
                    "tooltip.max_chakra_cost",
                    jutsuType.kageBunshinMaxChakraPercent()
            ).withStyle(ChatFormatting.AQUA));
        } else if (LegacySkillJutsuManager.isLeeTaijutsu(jutsuType)) {
            tooltip.add(ModText.text("tooltip.no_chakra_cost").withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(ModText.text("tooltip.chakra_cost", jutsuType.chakraCost()).withStyle(ChatFormatting.AQUA));
        }

        int upkeep = HeritageClanJutsuManager.upkeepFor(jutsuType);
        if (upkeep > 0) {
            tooltip.add(ModText.text("tooltip.chakra_upkeep", upkeep).withStyle(ChatFormatting.DARK_AQUA));
        }

        if (jutsuType == JutsuType.WOOD_TRUE_SEVERAL_THOUSAND_HANDS) {
            tooltip.add(ModText.text("tooltip.true_hands.mode_control")
                    .withStyle(ChatFormatting.DARK_AQUA));
        }

        if (jutsuType == JutsuType.PALESTINE_SEVEN_ARCHED_SANCTUARY
                || jutsuType == JutsuType.PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY
                || jutsuType == JutsuType.PALESTINE_SUPREME_HEALING_SANCTUARY) {
            tooltip.add(ModText.text("tooltip.cooldown_seconds",
                    jutsuType == JutsuType.PALESTINE_SUPREME_HEALING_SANCTUARY ? 60
                            : jutsuType == JutsuType.PALESTINE_GRAND_SEVEN_ARCHED_SANCTUARY ? 20 : 2)
                    .withStyle(ChatFormatting.DARK_AQUA));
        } else if (jutsuType.isClanJutsu() && ClanJutsuManager.cooldownFor(jutsuType) > 0) {
            tooltip.add(ModText.text("tooltip.cooldown_seconds", ClanJutsuManager.cooldownFor(jutsuType))
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    private Component requirementText() {
        java.util.List<Component> requirements = new java.util.ArrayList<>();

        if (jutsuType.requiredNature() != null) {
            requirements.add(ModText.text("release_name", jutsuType.requiredNature().displayComponent()));
        }

        if (jutsuType.requiredKekkeiGenkai() != null) {
            requirements.add(jutsuType.requiredKekkeiGenkai().displayComponent());
        }

        if (jutsuType.requiredSkill() != null) {
            requirements.add(ModText.text("skill_requirement", jutsuType.requiredSkill().displayComponent(), jutsuType.requiredSkillPoints()));
        }

        for (JutsuSkillGate.Requirement requirement : JutsuSkillGate.requirements(jutsuType)) {
            requirements.add(requirement.displayComponent());
        }

        if (jutsuType.isClanJutsu() && ClanJutsuManager.clanFor(jutsuType) != null) {
            requirements.add(ModText.text("clan_name", ClanJutsuManager.clanFor(jutsuType).displayComponent()));
        }
        if (LegacySkillJutsuManager.isLeeTaijutsu(jutsuType)) {
            requirements.add(ModText.text("clan_name", ShinobiClan.LEE.displayComponent()));
        }

        return requirements.isEmpty() ? ModText.text("none") : ModText.commaSeparated(requirements);
    }
}
