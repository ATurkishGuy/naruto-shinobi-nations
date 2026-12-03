package org.narutoshinobinations.story;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.NarutoNpcEntity;

/**
 * The heroines wear armour only to fight (user, 3 Dec 2026: "no armour outside of battle"): a few seconds after the last
 * fight it goes into a bundle on her, and back on the moment she takes a target or is hit. On death it is put back first,
 * so it drops as it always did.
 */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID)
public final class StoryWardrobe {
    private static final String KEPT = "NsnPeaceArmor", FOUGHT = "NsnLastFight";
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final long CALM = 100;   // ticks without a fight before it comes off

    private StoryWardrobe() {
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof NarutoNpcEntity npc) || npc.level().isClientSide || npc.tickCount % 10 != 0
                || StoryRomance.of(npc.getVariant()) == null) return;
        long now = npc.level().getGameTime();
        CompoundTag data = npc.getPersistentData();
        boolean fighting = npc.getTarget() != null && npc.getTarget().isAlive() || npc.tickCount - npc.getLastHurtByMobTimestamp() < 60 && npc.getLastHurtByMob() != null;
        if (fighting) {
            data.putLong(FOUGHT, now);
            wear(npc);
        } else if (now - data.getLong(FOUGHT) > CALM) {
            putAway(npc);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void died(LivingDeathEvent event) {
        if (event.getEntity() instanceof NarutoNpcEntity npc && !npc.level().isClientSide) wear(npc);
    }

    static void putAway(NarutoNpcEntity npc) {
        CompoundTag kept = npc.getPersistentData().getCompound(KEPT);
        boolean changed = false;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack worn = npc.getItemBySlot(slot);
            if (worn.isEmpty()) continue;
            if (kept.contains(slot.getName())) npc.spawnAtLocation(ItemStack.of(kept.getCompound(slot.getName())));   // never lose one
            kept.put(slot.getName(), worn.save(new CompoundTag()));
            npc.setItemSlot(slot, ItemStack.EMPTY);
            changed = true;
        }
        if (changed) npc.getPersistentData().put(KEPT, kept);
    }

    static void wear(NarutoNpcEntity npc) {
        if (!npc.getPersistentData().contains(KEPT)) return;
        CompoundTag kept = npc.getPersistentData().getCompound(KEPT);
        for (EquipmentSlot slot : ARMOR) {
            if (!kept.contains(slot.getName())) continue;
            ItemStack stack = ItemStack.of(kept.getCompound(slot.getName()));
            if (npc.getItemBySlot(slot).isEmpty()) npc.setItemSlot(slot, stack);
            else npc.spawnAtLocation(stack);   // something new was put on meanwhile: the old piece falls at her feet
        }
        npc.getPersistentData().remove(KEPT);
    }
}
