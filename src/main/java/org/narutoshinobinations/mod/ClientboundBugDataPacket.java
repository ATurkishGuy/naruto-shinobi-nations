package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** The Aburame insect count for the HUD; capacity 0 means the player has no hive and the bar hides. */
public record ClientboundBugDataPacket(int bugs, int capacity) {
    /** Client copy, read by the HUD. */
    public static volatile int clientBugs, clientCapacity;

    public static void encode(ClientboundBugDataPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.bugs);
        buffer.writeVarInt(packet.capacity);
    }

    public static ClientboundBugDataPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundBugDataPacket(buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(ClientboundBugDataPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            clientBugs = packet.bugs;
            clientCapacity = packet.capacity;
        });
        context.setPacketHandled(true);
    }
}
