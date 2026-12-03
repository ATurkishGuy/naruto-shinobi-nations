package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Changing a depot chest's tier (Kage, managers and operators), from its screen or the wand. */
public final class DepotActions {
    private DepotActions() {
    }

    /** Null when done, else why not: "not_manager", "locked", "full". */
    static String setTier(ServerPlayer player, VillageDepotBlockEntity chest, int tier) {
        ServerLevel level = player.serverLevel();
        VillageStorageData storage = VillageStorageData.get(level);
        VillageStorageData.Context context = VillageStorageData.contextByKey(level, chest.storageKey());
        boolean manager = player.hasPermissions(2) || context != null && VillageStorageData.isManager(player, context);
        if (!manager) return "not_manager";
        if (tier == chest.tier()) return null;
        if (context == null || tier < 1 || tier > storage.maximumTier(context) || !storage.isTierUnlocked(context, tier)) return "locked";
        VillageDepotData depots = VillageDepotData.get(level.getServer());
        // a joined group moves together
        java.util.List<VillageDepotBlockEntity> group = VillageDepotBlock.group(level, chest.getBlockPos(), VillageDepotBlock.GROUP_MAX);
        if (depots.count(chest.village(), tier) + group.size() > VillageDepotData.CHESTS_PER_TIER) return "full";
        for (VillageDepotBlockEntity member : group) {
            member.setTier(tier);
            depots.put(member.village(), level.dimension(), member.getBlockPos(), tier);
        }
        return null;
    }

    /** The depot chest screen's tier buttons. */
    public record TierPacket(BlockPos pos, int delta) {
        public static void encode(TierPacket packet, FriendlyByteBuf buffer) {
            buffer.writeBlockPos(packet.pos);
            buffer.writeByte(packet.delta);
        }

        public static TierPacket decode(FriendlyByteBuf buffer) {
            return new TierPacket(buffer.readBlockPos(), buffer.readByte());
        }

        public static void handle(TierPacket packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null || player.distanceToSqr(packet.pos.getCenter()) > 64.0D
                        || !(player.level().getBlockEntity(packet.pos) instanceof VillageDepotBlockEntity chest)) return;
                String problem = setTier(player, chest, chest.tier() + Integer.signum(packet.delta));
                if (problem != null) {
                    player.displayClientMessage(ModText.text("message.depot.tier_problem." + problem), true);
                    return;
                }
                player.closeContainer();
                player.displayClientMessage(ModText.text("message.depot.tier_set", chest.tier()), true);
            });
            context.get().setPacketHandled(true);
        }
    }
}
