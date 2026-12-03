package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/**
 * Every Shintenshin body trade going on, as caster/held pairs: each wears the other's skin and name. A full table
 * each time; an empty one means no one is swapped.
 */
public record ClientboundBodySwapPacket(List<UUID> pairs) {
    /** Client copy: player id -> the player whose skin and name they show. */
    public static final java.util.Map<UUID, UUID> CLIENT_LOOKS = new java.util.concurrent.ConcurrentHashMap<>();

    public static void encode(ClientboundBodySwapPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.pairs.size());
        packet.pairs.forEach(buffer::writeUUID);
    }

    public static ClientboundBodySwapPacket decode(FriendlyByteBuf buffer) {
        int size = Math.min(buffer.readVarInt(), 512) & ~1;
        List<UUID> pairs = new ArrayList<>(size);
        for (int i = 0; i < size; i++) pairs.add(buffer.readUUID());
        return new ClientboundBodySwapPacket(pairs);
    }

    public static void handle(ClientboundBodySwapPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            CLIENT_LOOKS.clear();
            for (int i = 0; i + 1 < packet.pairs.size(); i += 2) {
                CLIENT_LOOKS.put(packet.pairs.get(i), packet.pairs.get(i + 1));
                CLIENT_LOOKS.put(packet.pairs.get(i + 1), packet.pairs.get(i));
            }
        });
        context.setPacketHandled(true);
    }
}
