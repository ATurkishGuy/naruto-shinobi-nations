package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.VillageStorageAccessScreen;

public record ClientboundVillageStorageAccessPacket(String storageName, int maxTier,
                                                     List<VillageStorageData.AccessEntry> entries,
                                                     String builtInOrganizationKey) {
    public static void encode(ClientboundVillageStorageAccessPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.storageName, 64);
        buffer.writeVarInt(packet.maxTier);
        buffer.writeVarInt(packet.entries.size());
        for (VillageStorageData.AccessEntry entry : packet.entries) {
            buffer.writeUUID(entry.uuid());
            buffer.writeUtf(entry.name(), 64);
            buffer.writeBoolean(entry.manager());
            buffer.writeVarInt(entry.tier());
            buffer.writeBoolean(entry.work());
        }
        buffer.writeUtf(packet.builtInOrganizationKey, 32);
    }
    public static ClientboundVillageStorageAccessPacket decode(FriendlyByteBuf buffer) {
        String name = buffer.readUtf(64);
        int maxTier = buffer.readVarInt();
        int size = buffer.readVarInt();
        if (size < 0 || size > buffer.readableBytes() / 20) throw new io.netty.handler.codec.DecoderException("Invalid storage access entry count");
        List<VillageStorageData.AccessEntry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            entries.add(new VillageStorageData.AccessEntry(buffer.readUUID(), buffer.readUtf(64),
                    buffer.readBoolean(), buffer.readVarInt(), buffer.readBoolean()));
        }
        return new ClientboundVillageStorageAccessPacket(name, maxTier, entries, buffer.readUtf(32));
    }
    public static void handle(ClientboundVillageStorageAccessPacket packet,
                              Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> ClientHandler.open(packet));
        context.get().setPacketHandled(true);
    }
    private static final class ClientHandler {
        static void open(ClientboundVillageStorageAccessPacket packet) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new VillageStorageAccessScreen(packet));
        }
    }
}
