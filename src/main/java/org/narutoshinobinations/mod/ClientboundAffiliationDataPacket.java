package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundAffiliationDataPacket(String currentType, String currentKey, String currentName,
                                                boolean canCreate, List<GroupEntry> groups) {
    public static void encode(ClientboundAffiliationDataPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.currentType, 16);
        buffer.writeUtf(packet.currentKey, 64);
        buffer.writeUtf(packet.currentName, 32);
        buffer.writeBoolean(packet.canCreate);
        buffer.writeVarInt(Math.min(128, packet.groups.size()));
        for (int i = 0; i < Math.min(128, packet.groups.size()); i++) {
            GroupEntry group = packet.groups.get(i);
            buffer.writeUUID(group.id);
            buffer.writeUtf(group.name, 32);
            buffer.writeUtf(group.kind, 16);
            buffer.writeUtf(group.ownerName, 32);
            buffer.writeVarInt(group.memberCount);
        }
    }

    public static ClientboundAffiliationDataPacket decode(FriendlyByteBuf buffer) {
        String currentType = buffer.readUtf(16);
        String currentKey = buffer.readUtf(64);
        String currentName = buffer.readUtf(32);
        boolean canCreate = buffer.readBoolean();
        int size = Math.min(128, buffer.readVarInt());
        List<GroupEntry> groups = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            groups.add(new GroupEntry(buffer.readUUID(), buffer.readUtf(32), buffer.readUtf(16),
                    buffer.readUtf(32), buffer.readVarInt()));
        }
        return new ClientboundAffiliationDataPacket(currentType, currentKey, currentName, canCreate, groups);
    }

    public static void handle(ClientboundAffiliationDataPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientHandler.open(packet));
        context.setPacketHandled(true);
    }
    private static final class ClientHandler {
        static void open(ClientboundAffiliationDataPacket packet) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new org.narutoshinobinations.mod.client.AffiliationScreen(packet));
        }
    }

    public record GroupEntry(UUID id, String name, String kind, String ownerName, int memberCount) { }
}
