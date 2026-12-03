package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.VillageManagementScreen;

public record ClientboundVillageManagementPacket(boolean activeKage, String[] keys, String[] names,
                                                  String[] relations, int[] scores, int[] treatyDays,
                                                  boolean[] self, String selectedKey,
                                                  boolean hasStorage, boolean canAccessStorage,
                                                  boolean canManageStorage, boolean mobilized) {
    public static void encode(ClientboundVillageManagementPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.activeKage);
        buffer.writeVarInt(packet.keys.length);
        for (String key : packet.keys) buffer.writeUtf(key, 64);
        for (String name : packet.names) buffer.writeUtf(name, 64);
        for (String relation : packet.relations) buffer.writeUtf(relation, 16);
        for (int score : packet.scores) buffer.writeVarInt(score + 100);
        for (int days : packet.treatyDays) buffer.writeVarInt(days);
        for (boolean ownVillage : packet.self) buffer.writeBoolean(ownVillage);
        buffer.writeUtf(packet.selectedKey, 64);
        buffer.writeBoolean(packet.hasStorage);
        buffer.writeBoolean(packet.canAccessStorage);
        buffer.writeBoolean(packet.canManageStorage);
        buffer.writeBoolean(packet.mobilized);
    }

    public static ClientboundVillageManagementPacket decode(FriendlyByteBuf buffer) {
        boolean activeKage = buffer.readBoolean();
        int size = buffer.readVarInt();
        String[] keys = new String[size];
        String[] names = new String[size];
        String[] relations = new String[size];
        int[] scores = new int[size];
        int[] treatyDays = new int[size];
        boolean[] self = new boolean[size];
        for (int i = 0; i < size; i++) keys[i] = buffer.readUtf(64);
        for (int i = 0; i < size; i++) names[i] = buffer.readUtf(64);
        for (int i = 0; i < size; i++) relations[i] = buffer.readUtf(16);
        for (int i = 0; i < size; i++) scores[i] = buffer.readVarInt() - 100;
        for (int i = 0; i < size; i++) treatyDays[i] = buffer.readVarInt();
        for (int i = 0; i < size; i++) self[i] = buffer.readBoolean();
        String selectedKey = buffer.readUtf(64);
        return new ClientboundVillageManagementPacket(activeKage, keys, names, relations, scores,
                treatyDays, self, selectedKey, buffer.readBoolean(), buffer.readBoolean(),
                buffer.readBoolean(), buffer.readBoolean());
    }

    public static void handle(ClientboundVillageManagementPacket packet,
                              Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> ClientHandler.open(packet));
        context.get().setPacketHandled(true);
    }
    private static final class ClientHandler {
        static void open(ClientboundVillageManagementPacket packet) {
            ClientVillageManagementData.set(packet.activeKage, packet.keys, packet.names,
                    packet.relations, packet.scores, packet.treatyDays, packet.self, packet.selectedKey,
                    packet.hasStorage, packet.canAccessStorage, packet.canManageStorage);
            ClientVillageManagementData.setMobilized(packet.mobilized);
            net.minecraft.client.Minecraft.getInstance().setScreen(new VillageManagementScreen());
        }
    }
}
