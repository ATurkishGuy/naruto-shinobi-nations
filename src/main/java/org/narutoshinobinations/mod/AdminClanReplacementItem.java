package org.narutoshinobinations.mod;

import java.util.Arrays;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** A bound, one-use compensation scroll; does not replace the player's other clans. */
public final class AdminClanReplacementItem extends Item {
    public AdminClanReplacementItem() { super(new Properties().stacksTo(1)); }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
        ItemStack stack=player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer p)) return InteractionResultHolder.sidedSuccess(stack,true);
        if (stack.getTag()==null || !stack.getTag().hasUUID("Owner")
                || !stack.getTag().getUUID("Owner").equals(p.getUUID())) return InteractionResultHolder.fail(stack);
        var pool=Arrays.stream(ShinobiClan.values()).filter(c->c!=ShinobiClan.SEWISH_PARODY || ShinobiAddonRegistry.isClanAvailable(c))
                .filter(c->AdminContentPolicy.get(p.serverLevel()).canAcquire("clan",c.key()))
                .filter(c->!PlayerShinobiData.getOwnedClans(p).contains(c)).toList();
        if (pool.isEmpty()) { p.sendSystemMessage(ModText.text("admin.content.no_clans")); return InteractionResultHolder.fail(stack); }
        // Token serials are consumed server-side, including creative copies.
        var serial=stack.getTag().getString("Token");
        var policy=AdminContentPolicy.get(p.serverLevel());
        if (serial.isEmpty() || policy.tokenSpent(serial)) return InteractionResultHolder.fail(stack);
        if (!PlayerShinobiData.addClan(p,pool.get(p.getRandom().nextInt(pool.size())))) return InteractionResultHolder.fail(stack);
        policy.spendToken(serial);
        stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }
}
