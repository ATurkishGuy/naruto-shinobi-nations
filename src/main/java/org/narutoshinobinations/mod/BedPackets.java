package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/** The bed scroll's screen: who of the village's shinobi and workers sleeps in this bed, or nobody (kept for players). */
public final class BedPackets {
    private BedPackets() {
    }

    public record Entry(UUID id, String name, boolean worker) { }

    /** Server → client: the bed, who has it now, whether it is kept free, and the village's shinobi and workers. */
    public record Open(BlockPos bed, UUID owner, boolean closed, List<Entry> entries) {
        public static void encode(Open packet, FriendlyByteBuf buffer) {
            buffer.writeBlockPos(packet.bed);
            buffer.writeBoolean(packet.owner != null);
            if (packet.owner != null) buffer.writeUUID(packet.owner);
            buffer.writeBoolean(packet.closed);
            buffer.writeVarInt(packet.entries.size());
            for (Entry entry : packet.entries) {
                buffer.writeUUID(entry.id);
                buffer.writeUtf(entry.name, 64);
                buffer.writeBoolean(entry.worker);
            }
        }

        public static Open decode(FriendlyByteBuf buffer) {
            BlockPos bed = buffer.readBlockPos();
            UUID owner = buffer.readBoolean() ? buffer.readUUID() : null;
            boolean closed = buffer.readBoolean();
            int count = Math.min(buffer.readVarInt(), 400);
            List<Entry> entries = new ArrayList<>(count);
            for (int i = 0; i < count; i++) entries.add(new Entry(buffer.readUUID(), buffer.readUtf(64), buffer.readBoolean()));
            return new Open(bed, owner, closed, entries);
        }

        public static void handle(Open packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> ClientHandler.open(packet));
            context.get().setPacketHandled(true);
        }
    }

    /** Kept apart so a dedicated server never loads client classes. */
    private static final class ClientHandler {
        static void open(Open packet) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new org.narutoshinobinations.mod.client.BedAssignScreen(packet));
        }
    }

    /** Client → server: this one sleeps here (null with keep=true: nobody, the bed is kept for players; keep=false: open again). */
    public record Choose(BlockPos bed, UUID npc, boolean keep) {
        public static void encode(Choose packet, FriendlyByteBuf buffer) {
            buffer.writeBlockPos(packet.bed);
            buffer.writeBoolean(packet.npc != null);
            if (packet.npc != null) buffer.writeUUID(packet.npc);
            buffer.writeBoolean(packet.keep);
        }

        public static Choose decode(FriendlyByteBuf buffer) {
            BlockPos bed = buffer.readBlockPos();
            UUID npc = buffer.readBoolean() ? buffer.readUUID() : null;
            return new Choose(bed, npc, buffer.readBoolean());
        }

        public static void handle(Choose packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null || !allowed(player, packet.bed) || player.distanceToSqr(packet.bed.getCenter()) > 100.0D) return;
                BedData beds = BedData.get(player.getServer());
                if (packet.npc != null) {
                    beds.assign(packet.bed, packet.npc);
                    player.displayClientMessage(ModText.text("message.bed_scroll.assigned_one"), true);
                } else if (packet.keep) {
                    beds.free(packet.bed);
                    if (!beds.closed(packet.bed)) beds.toggleClosed(packet.bed);
                    player.displayClientMessage(ModText.text("message.bed_scroll.closed"), true);
                } else {
                    beds.clear(packet.bed);
                    player.displayClientMessage(ModText.text("message.bed_scroll.freed"), true);
                }
            });
            context.get().setPacketHandled(true);
        }
    }

    /** The Kage and those who run the workers set the beds on their own village's land (operators anywhere). */
    static boolean allowed(ServerPlayer player, BlockPos bed) {
        if (player.hasPermissions(2)) return true;
        String village = VillageLandData.get(player.serverLevel()).ownerAt(bed);
        return village != null && village.equals(ShinobiWorkforceData.villageKey(player)) && WorkZones.canManageWork(player)
                && VillageStorageData.context(player) != null;
    }

    /** Opens the screen for a bed: the village's shinobi (guards first) and its local workers that are loaded. */
    static void open(ServerPlayer player, BlockPos bed) {
        String village = ShinobiWorkforceData.villageKey(player);
        List<Entry> entries = new ArrayList<>();
        for (ServerLevel level : player.getServer().getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof NarutoNpcEntity npc) || !npc.isAlive() || npc.isShadowClone()) continue;
                if (!village.equals(npc.villageKey()) || npc.getVariant().hostile()) continue;
                String name = npc.getDisplayName().getString();
                WorkZoneData.Zone zone = npc.workZone() == 0 ? null : WorkZoneData.get(player.getServer()).zone(npc.workZone());
                if (zone != null) name += " - " + zone.name; // workers look alike: say where each works
                entries.add(new Entry(npc.getUUID(), name.length() > 64 ? name.substring(0, 64) : name, npc.villageWorker()));
                if (entries.size() >= 400) break;
            }
        }
        entries.sort(java.util.Comparator.comparing(Entry::worker).thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER));
        BedData beds = BedData.get(player.getServer());
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Open(bed, beds.ownerOf(bed), beds.closed(bed), entries));
    }
}
