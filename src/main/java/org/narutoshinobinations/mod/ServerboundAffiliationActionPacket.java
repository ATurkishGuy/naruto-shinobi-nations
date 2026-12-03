package org.narutoshinobinations.mod;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundAffiliationActionPacket(Action action, String value) {
    public enum Action {
        JOIN_VILLAGE, JOIN_AKATSUKI, JOIN_CUSTOM, CREATE_VILLAGE, CREATE_ORGANIZATION,
        LEAVE_NON_VILLAGE, JOIN_SEVEN_SWORDSMEN, JOIN_SOUND
    }

    public static void encode(ServerboundAffiliationActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeEnum(packet.action);
        buffer.writeUtf(packet.value == null ? "" : packet.value, 64);
    }

    public static ServerboundAffiliationActionPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundAffiliationActionPacket(buffer.readEnum(Action.class), buffer.readUtf(64));
    }

    public static void handle(ServerboundAffiliationActionPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            switch (packet.action) {
                case JOIN_VILLAGE -> AffiliationManager.requestVillageJoin(player,
                        ShinobiVillage.fromKey(packet.value));
                case JOIN_AKATSUKI -> AffiliationManager.joinAkatsuki(player);
                case JOIN_SEVEN_SWORDSMEN -> AffiliationManager.joinOrganization(player, BuiltInOrganization.SEVEN_SWORDSMEN);
                case JOIN_SOUND -> AffiliationManager.joinOrganization(player, BuiltInOrganization.SOUND);
                case JOIN_CUSTOM -> {
                    try {
                        AffiliationManager.requestCustomJoin(player, UUID.fromString(packet.value));
                    } catch (IllegalArgumentException ignored) {
                        player.sendSystemMessage(ModText.text("message.affiliation.group_missing"));
                    }
                }
                case CREATE_VILLAGE -> AffiliationManager.createGroup(player, packet.value,
                        AffiliationWorldData.GroupKind.VILLAGE);
                case CREATE_ORGANIZATION -> AffiliationManager.createGroup(player, packet.value,
                        AffiliationWorldData.GroupKind.ORGANIZATION);
                case LEAVE_NON_VILLAGE -> AffiliationManager.leaveNonVillageAffiliation(player);
            }
        });
        context.setPacketHandled(true);
    }
}
