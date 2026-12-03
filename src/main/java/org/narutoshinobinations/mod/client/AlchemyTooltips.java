package org.narutoshinobinations.mod.client;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.AlchemyTraits;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * An alchemist sees the essences of what they have found out in every tooltip, and "???" for the rest (only once
 * they have found out at least one: others are not bothered). A poisoned blade says how many cuts it has left.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AlchemyTooltips {
    private AlchemyTooltips() {
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.hasTag() && stack.getTag().getInt("NsnPoison") > 0) {
            event.getToolTip().add(ModText.text("tooltip.alchemy.poisoned", stack.getTag().getInt("NsnPoison")).withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (org.narutoshinobinations.mod.AlchemyLab.isDried(stack)) {
            event.getToolTip().add(ModText.text("tooltip.alchemy.dried").withStyle(ChatFormatting.GOLD));
        }
        if (AlchemyTraits.CLIENT_KNOWN.isEmpty() || !AlchemyTraits.has(stack)) return;
        if (AlchemyTraits.clientKnows(stack)) {
            event.getToolTip().add(ModText.text("tooltip.alchemy.natures").withStyle(ChatFormatting.DARK_GRAY)
                    .append(AlchemyTraits.describe(AlchemyTraits.of(stack))));
        } else {
            event.getToolTip().add(ModText.text("tooltip.alchemy.natures_unknown").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
