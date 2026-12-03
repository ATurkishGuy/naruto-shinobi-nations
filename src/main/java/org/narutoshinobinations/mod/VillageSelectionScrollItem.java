package org.narutoshinobinations.mod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;

public final class VillageSelectionScrollItem extends Item {
    public VillageSelectionScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResultHolder.success(stack);
        }

        ServerPlayer serverPlayer = (ServerPlayer) player;
        if (PlayerNinjaProgressData.village(serverPlayer) != null) {
            serverPlayer.sendSystemMessage(ModText.text("message.village_already_selected"));
            return InteractionResultHolder.fail(stack);
        }

        ModNetworking.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> serverPlayer),
                new ClientboundOpenVillageSelectionPacket()
        );
        return InteractionResultHolder.consume(stack);
    }
}
