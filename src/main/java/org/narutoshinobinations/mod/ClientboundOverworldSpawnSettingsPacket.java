package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.ClientOverworldSpawnSettings;

public record ClientboundOverworldSpawnSettingsPacket(boolean shinobiSpawns, boolean hostileShinobiSpawns,
                                                       boolean shinobiWorldSpawns, boolean shinobiWorldHostileSpawns,
                                                       boolean villageTerrainProtection,
                                                       boolean mapTerrainProtection, boolean permanentKage,
                                                       boolean npcRespawn, boolean workerRespawn, int npcCap, int workerCap,
                                                       boolean depotOpen, boolean depotBreakable, boolean sleepSkip,
                                                       int armorDrop, boolean villageArmor, int hostileRate, int civilianCap) {
    public static void encode(ClientboundOverworldSpawnSettingsPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.shinobiSpawns);
        buffer.writeBoolean(packet.hostileShinobiSpawns);
        buffer.writeBoolean(packet.shinobiWorldSpawns);
        buffer.writeBoolean(packet.shinobiWorldHostileSpawns);
        buffer.writeBoolean(packet.villageTerrainProtection);
        buffer.writeBoolean(packet.mapTerrainProtection);
        buffer.writeBoolean(packet.permanentKage);
        buffer.writeBoolean(packet.npcRespawn);
        buffer.writeBoolean(packet.workerRespawn);
        buffer.writeVarInt(packet.npcCap);
        buffer.writeVarInt(packet.workerCap);
        buffer.writeBoolean(packet.depotOpen);
        buffer.writeBoolean(packet.depotBreakable);
        buffer.writeBoolean(packet.sleepSkip);
        buffer.writeVarInt(packet.armorDrop);
        buffer.writeBoolean(packet.villageArmor);
        buffer.writeVarInt(packet.hostileRate);
        buffer.writeVarInt(packet.civilianCap);
    }

    public static ClientboundOverworldSpawnSettingsPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundOverworldSpawnSettingsPacket(buffer.readBoolean(), buffer.readBoolean(),
                buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(),
                buffer.readBoolean(), buffer.readBoolean(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(), buffer.readVarInt(), buffer.readBoolean(), buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(ClientboundOverworldSpawnSettingsPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientOverworldSpawnSettings.set(
                packet.shinobiSpawns, packet.hostileShinobiSpawns,
                packet.shinobiWorldSpawns, packet.shinobiWorldHostileSpawns,
                packet.villageTerrainProtection, packet.mapTerrainProtection, packet.permanentKage,
                packet.npcRespawn, packet.workerRespawn, packet.npcCap, packet.workerCap,
                packet.depotOpen, packet.depotBreakable, packet.sleepSkip, packet.armorDrop, packet.villageArmor, packet.hostileRate, packet.civilianCap));
        context.setPacketHandled(true);
    }
}
