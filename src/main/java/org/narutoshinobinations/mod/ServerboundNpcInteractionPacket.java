package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundNpcInteractionPacket(int entityId, Action action, String missionKey) {
    public enum Action { ACCEPT_MISSION, FOLLOW, STOP_FOLLOW, ARMOR_MASTER, RENAME, ALCHEMY }

    public static void encode(ServerboundNpcInteractionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.entityId);
        buffer.writeEnum(packet.action);
        buffer.writeUtf(packet.missionKey, 64);
    }

    public static ServerboundNpcInteractionPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundNpcInteractionPacket(buffer.readVarInt(), buffer.readEnum(Action.class), buffer.readUtf(64));
    }

    public static void handle(ServerboundNpcInteractionPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) return;
            Entity entity = player.level().getEntity(packet.entityId);
            if (!(entity instanceof NarutoNpcEntity npc) || player.distanceToSqr(npc) > 64.0D) return;
            if (packet.action == Action.ALCHEMY) {
                if (AlchemyMentor.isMentor(npc)) AlchemyMentor.open(player, npc);
                return;
            }
            if (packet.action == Action.ARMOR_MASTER) {
                if (ArmorMaster.isMaster(npc) && !npc.isHostileTo(player)) ArmorMaster.open(player, npc);
                return;
            }
            if (packet.action == Action.RENAME) {
                String name = packet.missionKey.strip();
                if (!canRename(player, npc) || name.isEmpty()) return;
                npc.setCustomName(net.minecraft.network.chat.Component.literal(name.length() > 32 ? name.substring(0, 32) : name));
                player.displayClientMessage(ModText.text("message.work_zone.renamed"), true);
                return;
            }
            MissionManager.handleSelection(player, npc, packet.action, packet.missionKey);
        });
        context.get().setPacketHandled(true);
    }

    /** Its owner, or the Kage and those the Kage gave the right, for a shinobi of their own village; never a named character. */
    static boolean canRename(ServerPlayer player, NarutoNpcEntity npc) {
        if (npc.getVariant().unique() || npc.getVariant().hostile()) return false;
        if (npc.isOwnedBy(player)) return true;
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        boolean ownVillage = village != null && village == VillageAffiliation.of(npc.getVariant())
                || npc.villageKey() != null && npc.villageKey().equals(ShinobiWorkforceData.villageKey(player));
        return ownVillage && (player.hasPermissions(2) || VillageStorageData.context(player) != null && WorkZones.canManageWork(player));
    }
}
