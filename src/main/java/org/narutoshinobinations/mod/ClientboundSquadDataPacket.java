package org.narutoshinobinations.mod;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.SquadCommandScreen;

public record ClientboundSquadDataPacket(String playerRank, List<Long> selectedChunks,
                                         List<Member> members, boolean openScreen, boolean canManageAffiliation) {
    public static void encode(ClientboundSquadDataPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.playerRank, 24);
        buffer.writeCollection(packet.selectedChunks, FriendlyByteBuf::writeLong);
        buffer.writeCollection(packet.members, (buf, member) -> {
            buf.writeUUID(member.id);
            buf.writeUtf(member.name, 96);
            buf.writeUtf(member.rank, 24);
            buf.writeUtf(member.order, 32);
        });
        buffer.writeBoolean(packet.openScreen);
        buffer.writeBoolean(packet.canManageAffiliation);
    }

    public static ClientboundSquadDataPacket decode(FriendlyByteBuf buffer) {
        String rank = buffer.readUtf(24);
        List<Long> selectedChunks = buffer.readList(FriendlyByteBuf::readLong);
        List<Member> members = buffer.readList(buf -> new Member(buf.readUUID(), buf.readUtf(96),
                buf.readUtf(24), buf.readUtf(32)));
        return new ClientboundSquadDataPacket(rank, selectedChunks, members, buffer.readBoolean(), buffer.readBoolean());
    }

    public static void handle(ClientboundSquadDataPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> SquadCommandScreen.receive(packet));
        context.get().setPacketHandled(true);
    }

    public record Member(UUID id, String name, String rank, String order) {
    }
}
