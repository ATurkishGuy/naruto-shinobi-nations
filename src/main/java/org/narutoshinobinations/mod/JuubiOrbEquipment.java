package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Persistent escrow for the selected slot. Copies confer no orb ownership. */
@Mod.EventBusSubscriber(modid=NarutoShinobiNationsMod.MOD_ID)
public final class JuubiOrbEquipment {
    private static final String KEY="JuubiOrbEquipmentEscrow";
    private JuubiOrbEquipment() {}
    static boolean temporary(ItemStack stack) { return stack.getItem() instanceof JuubiOrbItem; }
    private static void purge(ServerPlayer p) {
        for(int i=0;i<p.getInventory().getContainerSize();i++)
            if(temporary(p.getInventory().getItem(i))) p.getInventory().setItem(i,ItemStack.EMPTY);
        if(temporary(p.containerMenu.getCarried())) p.containerMenu.setCarried(ItemStack.EMPTY);
        for(var slot:p.containerMenu.slots) if(temporary(slot.getItem())) slot.set(ItemStack.EMPTY);
    }
    public static boolean slotChanged(ServerPlayer p) {
        return p.getPersistentData().contains(KEY)
                && p.getInventory().selected!=p.getPersistentData().getCompound(KEY).getInt("Slot");
    }
    public static boolean ownsSlot(ServerPlayer p,ItemStack stack,int slot) {
        return p.getPersistentData().contains(KEY)
                && p.getPersistentData().getCompound(KEY).getInt("Slot")==slot
                && p.getInventory().getItem(slot)==stack;
    }
    public static void restore(ServerPlayer p) {
        var data=p.getPersistentData();
        if(temporary(p.getUseItem())) p.stopUsingItem();
        purge(p);
        if(!data.contains(KEY)) return;
        CompoundTag escrow=data.getCompound(KEY);
        int slot=Math.max(0,Math.min(8,escrow.getInt("Slot")));
        ItemStack saved=ItemStack.of(escrow.getCompound("Stack"));
        ItemStack displaced=p.getInventory().getItem(slot);
        p.getInventory().setItem(slot,saved);
        data.remove(KEY);
        if(!displaced.isEmpty() && !p.getInventory().add(displaced)) p.drop(displaced,false);
        p.inventoryMenu.broadcastChanges();
    }
    public static void equip(ServerPlayer p,int index,boolean shield) {
        CompoundTag data=p.getPersistentData();
        ItemStack current=data.contains(KEY)
                ?p.getInventory().getItem(data.getCompound(KEY).getInt("Slot")):p.getMainHandItem();
        if(data.contains(KEY) && current.is(shield?ModItems.JUUBI_ORB_SHIELD.get():ModItems.JUUBI_ORB_ROD.get())
                && current.hasTag() && current.getTag().hasUUID("OrbOwner")
                && p.getUUID().equals(current.getTag().getUUID("OrbOwner"))
                && current.getTag().getInt("OrbIndex")==index) return;
        if(p.containerMenu!=p.inventoryMenu) p.closeContainer();
        if(!data.contains(KEY)) {
            CompoundTag escrow=new CompoundTag();
            escrow.putInt("Slot",p.getInventory().selected);
            escrow.put("Stack",p.getMainHandItem().save(new CompoundTag()));
            data.put(KEY,escrow);
            p.getInventory().setItem(p.getInventory().selected,ItemStack.EMPTY);
        }
        int slot=data.getCompound(KEY).getInt("Slot");
        ItemStack old=p.getInventory().getItem(slot);
        // Any ordinary item moved into this occupied slot is returned, never overwritten.
        if(!old.isEmpty() && !temporary(old)) {
            p.getInventory().setItem(slot,ItemStack.EMPTY);
            if(!p.getInventory().add(old)) p.drop(old,false);
        }
        purge(p);
        ItemStack stack=new ItemStack(shield?ModItems.JUUBI_ORB_SHIELD.get():ModItems.JUUBI_ORB_ROD.get());
        stack.getOrCreateTag().putUUID("OrbOwner",p.getUUID());
        stack.getOrCreateTag().putInt("OrbIndex",index);
        p.getInventory().setItem(slot,stack);
        p.inventoryMenu.broadcastChanges();
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void death(LivingDeathEvent e) {
        if(e.getEntity() instanceof ServerPlayer p) restore(p);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if(e.getEntity() instanceof ServerPlayer p) restore(p);
    }
    @SubscribeEvent public static void clone(PlayerEvent.Clone e) {
        if(e.getEntity() instanceof ServerPlayer p && e.getOriginal().getPersistentData().contains(KEY)) {
            p.getPersistentData().put(KEY,e.getOriginal().getPersistentData().getCompound(KEY).copy());
            restore(p);
        }
    }
}
