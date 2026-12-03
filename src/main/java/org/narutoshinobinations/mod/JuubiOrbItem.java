package org.narutoshinobinations.mod;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.UseAnim;

/** Session-owned inventory representation; never an independently collectible orb. */
public final class JuubiOrbItem extends Item {
    private final boolean shield;
    public JuubiOrbItem(boolean shield) { super(new Item.Properties().stacksTo(1)); this.shield=shield; }
    @Override public boolean onDroppedByPlayer(ItemStack stack, Player player) { return false; }
    @Override public boolean canFitInsideContainerItems() { return false; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return shield ? UseAnim.BLOCK : UseAnim.NONE; }
    @Override public int getUseDuration(ItemStack stack) { return shield ? 72000 : 0; }
    @Override public void inventoryTick(ItemStack stack, net.minecraft.world.level.Level level,
            net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
        if(entity instanceof net.minecraft.server.level.ServerPlayer p
                && (!JuubiOrbManager.active(p) || !stack.hasTag()
                    || !stack.getTag().hasUUID("OrbOwner")
                    || !p.getUUID().equals(stack.getTag().getUUID("OrbOwner"))
                    || !JuubiOrbEquipment.ownsSlot(p,stack,slot))) stack.setCount(0);
    }
}
