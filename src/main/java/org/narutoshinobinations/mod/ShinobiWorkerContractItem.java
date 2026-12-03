package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Worker contract (bread + water bucket + iron pickaxe): used on a block, calls a shinobi worker there who works
 * for whoever used it. Workers never fight. NPC spawn settings do not affect them; the village worker cap does.
 */
public final class ShinobiWorkerContractItem extends Item {
    public ShinobiWorkerContractItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        }
        NarutoNpcEntity worker = hire(level, player, context.getClickedPos().relative(context.getClickedFace()));
        if (worker != null && !player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    /** Calls a worker for this player at a spot, if their village has room; tells them why not otherwise. */
    static NarutoNpcEntity hire(ServerLevel level, ServerPlayer player, BlockPos at) {
        String village = ShinobiWorkforceData.villageKey(player);
        ShinobiWorkforceData workforce = ShinobiWorkforceData.get(level.getServer());
        int cap = ShinobiWorldSettingsData.get(level).workerVillageCap();
        if (cap > 0 && workforce.workerCount(village) >= cap) {
            player.displayClientMessage(ModText.text("message.worker.cap_full", cap), true);
            return null;
        }
        NarutoNpcEntity worker = ModEntities.NARUTO_NPC.get().create(level);
        if (worker == null) return null;
        worker.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, player.getYRot() + 180.0F, 0.0F);
        worker.setVariant(NarutoNpcVariant.SHINOBI_WORKER);
        worker.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.MOB_SUMMONED, null, null);
        worker.setSkinVariant(level.random.nextInt(5));
        worker.makeVillageWorker(village); // a local worker of the village, not the player's
        if (!level.addFreshEntity(worker)) return null;
        workforce.registerWorker(village, worker.getUUID());
        player.displayClientMessage(ModText.text("message.worker.hired"), true);
        return worker;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.worker_contract").withStyle(ChatFormatting.GRAY));
    }
}
