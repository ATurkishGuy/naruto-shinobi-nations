package org.narutoshinobinations.mod;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.AffiliationRosterScreen;

public record ClientboundAffiliationRosterPacket(String affiliationName, boolean organization,
                                                  List<PlayerEntry> players, List<NpcEntry> npcs,
                                                  String builtInOrganizationKey) {
    public static void encode(ClientboundAffiliationRosterPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.affiliationName, 64);
        buffer.writeBoolean(packet.organization);
        buffer.writeCollection(packet.players, (buf, entry) -> {
            buf.writeUUID(entry.uuid); buf.writeUtf(entry.name, 64);
        });
        buffer.writeCollection(packet.npcs, (buf, entry) -> {
            buf.writeUtf(entry.variantKey, 64); buf.writeBoolean(entry.unique);
        });
        buffer.writeUtf(packet.builtInOrganizationKey, 32);
    }
    public static ClientboundAffiliationRosterPacket decode(FriendlyByteBuf buffer) {
        String name = buffer.readUtf(64);
        boolean organization = buffer.readBoolean();
        List<PlayerEntry> players = buffer.readList(buf -> new PlayerEntry(buf.readUUID(), buf.readUtf(64)));
        List<NpcEntry> npcs = buffer.readList(buf -> new NpcEntry(buf.readUtf(64), buf.readBoolean()));
        return new ClientboundAffiliationRosterPacket(name, organization, players, npcs, buffer.readUtf(32));
    }
    public static void handle(ClientboundAffiliationRosterPacket packet,
                              Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> ClientHandler.open(packet));
        context.get().setPacketHandled(true);
    }
    private static final class ClientHandler {
        static void open(ClientboundAffiliationRosterPacket packet) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new AffiliationRosterScreen(packet));
        }
    }
    public record PlayerEntry(UUID uuid, String name) { }
    public record NpcEntry(String variantKey, boolean unique) { }
}
