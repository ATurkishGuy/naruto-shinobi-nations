package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/**
 * Tells a client how a Yamanaka technique holds it: {@link #NONE}; {@link #SPIRIT}, its spirit is out and the
 * camera rides on entity {@code entityId}; {@link #POSSESS}, it controls entity {@code entityId}, so its view is
 * that body's and its keys move that body; {@link #LOCKED}, someone else controls it and it can only watch (through
 * entity {@code entityId}, if not 0); {@link #SWAPPED}, it wears another player's body and plays normally.
 */
public record ClientboundMindControlPacket(int mode, int entityId) {
    public static final int NONE = 0, SPIRIT = 1, POSSESS = 2, LOCKED = 3, SWAPPED = 4;
    /** Client copy, read by {@code client.ClientMindControl}. */
    public static volatile int clientMode, clientEntity;

    public static void encode(ClientboundMindControlPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.mode);
        buffer.writeVarInt(packet.entityId);
    }

    public static ClientboundMindControlPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundMindControlPacket(buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(ClientboundMindControlPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            clientMode = packet.mode;
            clientEntity = packet.entityId;
        });
        context.setPacketHandled(true);
    }
}
