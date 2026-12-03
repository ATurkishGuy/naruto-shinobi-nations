package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/** The storage screen's courier list: who carries for the village, how busy each is, and which one the player picked. */
public final class CourierPackets {
    private CourierPackets() {
    }

    public record Entry(UUID id, String name, int queue, String status) { }

    /** Server → client, about once a second while a depot storage screen is open. */
    public record Status(List<Entry> couriers, UUID chosen) {
        public static void encode(Status packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.couriers.size());
            for (Entry entry : packet.couriers) {
                buffer.writeUUID(entry.id);
                buffer.writeUtf(entry.name, 64);
                buffer.writeVarInt(entry.queue);
                buffer.writeUtf(entry.status, 32);
            }
            buffer.writeBoolean(packet.chosen != null);
            if (packet.chosen != null) buffer.writeUUID(packet.chosen);
        }

        public static Status decode(FriendlyByteBuf buffer) {
            int size = Math.min(buffer.readVarInt(), 128);
            List<Entry> couriers = new ArrayList<>(size);
            for (int i = 0; i < size; i++) couriers.add(new Entry(buffer.readUUID(), buffer.readUtf(64), buffer.readVarInt(), buffer.readUtf(32)));
            return new Status(couriers, buffer.readBoolean() ? buffer.readUUID() : null);
        }

        public static void handle(Status packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> org.narutoshinobinations.mod.client.ClientCourierStatus.set(packet.couriers, packet.chosen));
            context.get().setPacketHandled(true);
        }
    }

    /** Client → server: the courier the player wants (none: whoever is free). */
    public record Select(UUID courier) {
        public static void encode(Select packet, FriendlyByteBuf buffer) {
            buffer.writeBoolean(packet.courier != null);
            if (packet.courier != null) buffer.writeUUID(packet.courier);
        }

        public static Select decode(FriendlyByteBuf buffer) {
            return new Select(buffer.readBoolean() ? buffer.readUUID() : null);
        }

        public static void handle(Select packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null) return;
                CourierService.choose(player, packet.courier);
                send(player);
            });
            context.get().setPacketHandled(true);
        }
    }

    static void send(ServerPlayer player) {
        String village = ShinobiWorkforceData.villageKey(player);
        CourierService service = CourierService.get(player.getServer());
        List<Entry> entries = new ArrayList<>();
        for (NarutoNpcEntity npc : CourierService.couriers(player.getServer(), village)) {
            entries.add(new Entry(npc.getUUID(), npc.getDisplayName().getString(), service.queueLength(npc.getUUID(), village),
                    npc.workState().status));
        }
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Status(entries, CourierService.chosen(player)));
    }
}
