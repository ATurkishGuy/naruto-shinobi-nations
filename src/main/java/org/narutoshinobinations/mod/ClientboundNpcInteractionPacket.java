package org.narutoshinobinations.mod;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.NpcInteractionScreen;

public record ClientboundNpcInteractionPacket(int entityId, String npcName, String npcRank,
                                               boolean commandMode, boolean following,
                                               List<String> missions, boolean canRename, boolean mentor) {
    public static void encode(ClientboundNpcInteractionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.entityId);
        buffer.writeUtf(packet.npcName, 96);
        buffer.writeUtf(packet.npcRank, 24);
        buffer.writeBoolean(packet.commandMode);
        buffer.writeBoolean(packet.following);
        buffer.writeCollection(packet.missions, (buf, key) -> buf.writeUtf(key, 64));
        buffer.writeBoolean(packet.canRename);
        buffer.writeBoolean(packet.mentor);
    }

    public static ClientboundNpcInteractionPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundNpcInteractionPacket(buffer.readVarInt(), buffer.readUtf(96), buffer.readUtf(24),
                buffer.readBoolean(), buffer.readBoolean(), buffer.readList(buf -> buf.readUtf(64)), buffer.readBoolean(), buffer.readBoolean());
    }

    public static void handle(ClientboundNpcInteractionPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> ClientHandler.open(packet));
        context.get().setPacketHandled(true);
    }
    private static final class ClientHandler {
        static void open(ClientboundNpcInteractionPacket packet) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new NpcInteractionScreen(packet.entityId,packet.npcName,packet.npcRank,packet.commandMode,packet.following,packet.missions,packet.canRename,packet.mentor));
        }
    }
}
