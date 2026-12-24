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
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** One art of the later Ōtsutsuki lines (OtsutsukiTechniques): right click puts it on the jutsu bar or takes it out,
 * Shift + right click casts it from the hand. */
public class OtsutsukiArtItem extends Item {
    private final OtsutsukiTechniques.Art art;

    public OtsutsukiArtItem(OtsutsukiTechniques.Art art) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        this.art = art;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            if (!sp.isShiftKeyDown()) KinshikiFormItem.assign(sp, art.action(), stack);
            else OtsutsukiTechniques.cast(sp, art, false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.otsutsuki." + art.id()).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(ModText.text("tooltip.otsutsuki.art_controls").withStyle(ChatFormatting.GRAY));
        OtsutsukiArts.tooltip(tooltip, art.action());
    }
}
