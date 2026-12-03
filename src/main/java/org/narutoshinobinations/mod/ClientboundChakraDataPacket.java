package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public class ClientboundChakraDataPacket {
    private final int chakra;
    private final int maxChakra;

    public ClientboundChakraDataPacket(int chakra, int maxChakra) {
        this.chakra = chakra;
        this.maxChakra = maxChakra;
    }

    public static void encode(ClientboundChakraDataPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.chakra);
        buffer.writeVarInt(packet.maxChakra);
    }

    public static ClientboundChakraDataPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundChakraDataPacket(buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(ClientboundChakraDataPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientSkillData.setChakra(packet.chakra, packet.maxChakra));
        context.setPacketHandled(true);
    }
}
