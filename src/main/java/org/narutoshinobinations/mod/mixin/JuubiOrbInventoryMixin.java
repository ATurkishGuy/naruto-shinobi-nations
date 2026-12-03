package org.narutoshinobinations.mod.mixin;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.entity.player.Player;
import org.narutoshinobinations.mod.JuubiOrbItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevent carrying, swapping, dropping or creative cloning a session item. */
@Mixin(AbstractContainerMenu.class)
public abstract class JuubiOrbInventoryMixin {
    @Inject(method="clicked",at=@At("HEAD"),cancellable=true)
    private void protectOrb(int slot,int button,ClickType type,Player player,CallbackInfo ci) {
        AbstractContainerMenu menu=(AbstractContainerMenu)(Object)this;
        if(menu.getCarried().getItem() instanceof JuubiOrbItem
                || slot>=0 && slot<menu.slots.size() && menu.getSlot(slot).getItem().getItem() instanceof JuubiOrbItem
                || type==ClickType.SWAP && button>=0 && button<player.getInventory().getContainerSize()
                   && player.getInventory().getItem(button).getItem() instanceof JuubiOrbItem) ci.cancel();
    }
}
