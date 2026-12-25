package org.narutoshinobinations.mod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Ammo-free, fully drawn longbow granted by the English clan technique. */
public final class MistwoodLongbowItem extends BowItem {
    public MistwoodLongbowItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack bow = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(bow);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remainingTicks) {
        if (!(user instanceof ServerPlayer player)) return;
        int used = getUseDuration(stack) - remainingTicks;
        float charge = BowItem.getPowerForTime(used);
        if (charge < 0.1F) return;

        float damage = HeritageClanJutsuManager.mistwoodArrowDamage(player, charge);
        // the arrow leaves a little below the eye: aim it at what the crosshair is on, not parallel to the look
        net.minecraft.world.phys.Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        net.minecraft.world.phys.Vec3 aim = level.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(look.scale(96)),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getLocation();
        net.minecraft.world.phys.Vec3 start = new net.minecraft.world.phys.Vec3(player.getX() + look.x * 1.15D, player.getEyeY() - 0.12D + look.y * 1.15D, player.getZ() + look.z * 1.15D);
        ClanProjectileEntity arrow = new ClanProjectileEntity(level, player, aim.subtract(start),
                "mistwood_arrow", 1.55D + charge * 1.65D, damage, 0.45D + charge, null, false);
        level.addFreshEntity(arrow);
        JutsuModelEntity.on((net.minecraft.server.level.ServerLevel) level, "nation_en_arrow", arrow, 0.6F, 100);
        level.playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS,
                0.85F + charge * 0.3F, 1.08F - charge * 0.24F);
        stack.hurtAndBreak(1, player, brokenPlayer -> brokenPlayer.broadcastBreakEvent(player.getUsedItemHand()));
        player.awardStat(Stats.ITEM_USED.get(this));
        player.getCooldowns().addCooldown(this, Mth.ceil(5.0F - charge * 2.0F));
    }
}
