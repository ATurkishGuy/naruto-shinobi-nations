package org.narutoshinobinations.mod;

import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Bed scroll (for the Kage and those who run the workers): right-click a shinobi to pick it, then right-click a
 * bed to make it that shinobi's bed. Right-click a bed with nobody picked: nobody may sleep there (again: open).
 * Shift + right-click a bed: free it. Shift + right-click the air: let go of the picked shinobi.
 */
public final class BedScrollItem extends Item {
    public BedScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof NarutoNpcEntity npc) || !(player instanceof ServerPlayer server)) return InteractionResult.sidedSuccess(player.level().isClientSide);
        if (!WorkZones.canManageWork(server) || !npc.isOwnedBy(server) && !WorkZones.canDirect(server, npc)) {
            server.displayClientMessage(ModText.text("message.bed_scroll.not_yours"), true);
            return InteractionResult.CONSUME;
        }
        // the item in hand, not the copy the event hands over
        ItemStack held = player.getItemInHand(hand);
        CompoundTag tag = held.getOrCreateTag();
        tag.putUUID("Npc", npc.getUUID());
        tag.putString("NpcName", npc.getDisplayName().getString());
        server.displayClientMessage(ModText.text("message.bed_scroll.picked", npc.getDisplayName()), true);
        return InteractionResult.CONSUME;
    }

    /** Before the bed's own use (which would try to sleep). */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return BedData.headClient(context) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        BlockPos head = BedData.head(level, context.getClickedPos());
        if (head == null) return InteractionResult.PASS;
        if (!BedPackets.allowed(player, head)) {
            player.displayClientMessage(ModText.text("message.bed_scroll.not_allowed"), true);
            return InteractionResult.CONSUME;
        }
        BedData beds = BedData.get(level.getServer());
        CompoundTag tag = stack.getTag();
        if (player.isShiftKeyDown()) {
            beds.clear(head);
            player.displayClientMessage(ModText.text("message.bed_scroll.freed"), true);
        } else if (tag != null && tag.hasUUID("Npc")) {
            UUID npc = tag.getUUID("Npc");
            beds.assign(head, npc);
            player.displayClientMessage(ModText.text("message.bed_scroll.assigned", tag.getString("NpcName")), true);
        } else {
            BedPackets.open(player, head); // who sleeps here: pick from the list
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && stack.hasTag()) {
            stack.getTag().remove("Npc");
            stack.getTag().remove("NpcName");
            if (!level.isClientSide) player.displayClientMessage(ModText.text("message.bed_scroll.unpicked"), true);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.bed_scroll").withStyle(ChatFormatting.GRAY));
        if (stack.hasTag() && stack.getTag().contains("NpcName")) {
            tooltip.add(ModText.text("tooltip.bed_scroll.picked", stack.getTag().getString("NpcName")).withStyle(ChatFormatting.AQUA));
        }
    }
}
