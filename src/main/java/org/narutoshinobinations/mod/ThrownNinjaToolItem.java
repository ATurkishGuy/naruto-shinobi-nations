package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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

public class ThrownNinjaToolItem extends Item {
    private final ToolType toolType;

    public ThrownNinjaToolItem(ToolType toolType, Properties properties) {
        super(properties);
        this.toolType = toolType;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                toolType == ToolType.SHURIKEN ? SoundEvents.SNOWBALL_THROW : SoundEvents.TRIDENT_THROW,
                SoundSource.PLAYERS,
                0.65F,
                0.9F + level.random.nextFloat() * 0.2F
        );

        if (!level.isClientSide) {
            NinjaToolProjectileEntity projectile = new NinjaToolProjectileEntity(level, player, toolType);
            projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, toolType.speed(), 0.6F);
            level.addFreshEntity(projectile);
        }

        player.awardStat(Stats.ITEM_USED.get(this));
        player.getCooldowns().addCooldown(this, toolType == ToolType.EXPLOSIVE_KUNAI ? 10 : 6);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("text.naruto_shinobi_nations.tooltip.ninja_tool." + toolType.key())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("text.naruto_shinobi_nations.tooltip.ninja_tool.damage", toolType.damage())
                .withStyle(ChatFormatting.RED));
    }

    public enum ToolType {
        SHURIKEN("shuriken", 5.0F, 2.35F),
        KUNAI("kunai", 4.0F, 2.55F),
        EXPLOSIVE_KUNAI("explosive_kunai", 6.0F, 1.95F);

        private final String key;
        private final float damage;
        private final float speed;

        ToolType(String key, float damage, float speed) {
            this.key = key;
            this.damage = damage;
            this.speed = speed;
        }

        public String key() {
            return key;
        }

        public float damage() {
            return damage;
        }

        public float speed() {
            return speed;
        }
    }
}
