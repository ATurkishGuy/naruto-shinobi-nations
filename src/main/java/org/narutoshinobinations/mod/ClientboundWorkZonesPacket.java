package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** The work zones of the player's village (for the work screen and the map), and what their wand holds. */
public record ClientboundWorkZonesPacket(List<View> zones, int[] wandBox, boolean wandChest, List<Worker> workers,
                                         List<Guard> guards, boolean manage, boolean storage, boolean storageAccess, boolean storageManage,
                                         boolean autoWatch, List<int[]> untouchable, boolean repairOn, int returning,
                                         long[] slots, int activeSlot, int beds, int bedsTaken) {
    public record View(int id, String name, String job, int workers, int maxWorkers, List<Long> chunks, int[] box,
                       boolean toDepot, int animalCap, boolean cull, int untouchable, String snapshot,
                       List<String> snapshots, String summary, boolean manage, List<String> crops, boolean buildFarm,
                       List<String> animals, int[] animalCaps, int totalCap, boolean localChest) { }   // ranch: kinds kept (entity ids) and their caps

    /**
     * Someone of the village (a shinobi or a villager), near or far: rank, where it works (0: nowhere) and what it was
     * last doing; a guard and its watch; in a player's squad; a named character (never put to work); far away (unloaded).
     */
    public record Worker(java.util.UUID id, String name, int zone, String status, String rank, boolean villager, boolean guard,
                         boolean night, boolean squad, boolean fixed, boolean away, long pos) { }   // pos: where it was last seen (BlockPos.asLong)

    /** A guard of the village and its watch (night or day). */
    public record Guard(java.util.UUID id, String name, boolean night) { }

    public static void encode(ClientboundWorkZonesPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.zones.size());
        for (View view : packet.zones) {
            buffer.writeVarInt(view.id);
            buffer.writeUtf(view.name, 64);
            buffer.writeUtf(view.job, 16);
            buffer.writeVarInt(view.workers);
            buffer.writeVarInt(view.maxWorkers);
            buffer.writeVarInt(view.chunks.size());
            view.chunks.forEach(buffer::writeLong);
            buffer.writeVarIntArray(view.box);
            buffer.writeBoolean(view.toDepot);
            buffer.writeVarInt(view.animalCap);
            buffer.writeBoolean(view.cull);
            buffer.writeVarInt(view.untouchable);
            buffer.writeUtf(view.snapshot, 64);
            buffer.writeVarInt(view.snapshots.size());
            view.snapshots.forEach(name -> buffer.writeUtf(name, 64));
            buffer.writeUtf(view.summary, 256);
            buffer.writeBoolean(view.manage);
            buffer.writeVarInt(view.crops.size());
            view.crops.forEach(item -> buffer.writeUtf(item, 128));
            buffer.writeBoolean(view.buildFarm);
            buffer.writeVarInt(view.animals.size());
            view.animals.forEach(kind -> buffer.writeUtf(kind, 128));
            buffer.writeVarIntArray(view.animalCaps);
            buffer.writeVarInt(view.totalCap);
            buffer.writeBoolean(view.localChest);
        }
        buffer.writeVarIntArray(packet.wandBox);
        buffer.writeBoolean(packet.wandChest);
        buffer.writeVarInt(packet.workers.size());
        for (Worker worker : packet.workers) {
            buffer.writeUUID(worker.id);
            buffer.writeUtf(worker.name, 64);
            buffer.writeVarInt(worker.zone);
            buffer.writeUtf(worker.status, 32);
            buffer.writeUtf(worker.rank, 32);
            buffer.writeBoolean(worker.villager);
            buffer.writeBoolean(worker.guard);
            buffer.writeBoolean(worker.night);
            buffer.writeBoolean(worker.squad);
            buffer.writeBoolean(worker.fixed);
            buffer.writeBoolean(worker.away);
            buffer.writeLong(worker.pos);
        }
        buffer.writeVarInt(packet.guards.size());
        for (Guard guard : packet.guards) {
            buffer.writeUUID(guard.id);
            buffer.writeUtf(guard.name, 64);
            buffer.writeBoolean(guard.night);
        }
        buffer.writeBoolean(packet.manage);
        buffer.writeBoolean(packet.storage);
        buffer.writeBoolean(packet.storageAccess);
        buffer.writeBoolean(packet.storageManage);
        buffer.writeBoolean(packet.autoWatch);
        buffer.writeVarInt(packet.untouchable.size());
        for (int[] area : packet.untouchable) buffer.writeVarIntArray(area);
        buffer.writeBoolean(packet.repairOn);
        buffer.writeVarInt(packet.returning);
        buffer.writeLongArray(packet.slots);
        buffer.writeVarInt(packet.activeSlot);
        buffer.writeVarInt(packet.beds);
        buffer.writeVarInt(packet.bedsTaken);
    }

    public static ClientboundWorkZonesPacket decode(FriendlyByteBuf buffer) {
        int count = Math.min(buffer.readVarInt(), 256);
        List<View> zones = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int id = buffer.readVarInt();
            String name = buffer.readUtf(64), job = buffer.readUtf(16);
            int workers = buffer.readVarInt(), maxWorkers = buffer.readVarInt();
            int chunkCount = Math.min(buffer.readVarInt(), 4096);
            List<Long> chunks = new ArrayList<>(chunkCount);
            for (int c = 0; c < chunkCount; c++) chunks.add(buffer.readLong());
            int[] box = buffer.readVarIntArray(6);
            boolean toDepot = buffer.readBoolean();
            int animalCap = buffer.readVarInt();
            boolean cull = buffer.readBoolean();
            int untouchable = buffer.readVarInt();
            String snapshot = buffer.readUtf(64);
            int snapshotCount = Math.min(buffer.readVarInt(), 64);
            List<String> snapshots = new ArrayList<>(snapshotCount);
            for (int s = 0; s < snapshotCount; s++) snapshots.add(buffer.readUtf(64));
            String summary = buffer.readUtf(256);
            boolean manage = buffer.readBoolean();
            zones.add(new View(id, name, job, workers, maxWorkers, chunks, box, toDepot, animalCap, cull, untouchable,
                    snapshot, snapshots, summary, manage, readCrops(buffer), buffer.readBoolean(), readCrops(buffer), buffer.readVarIntArray(128),
                    buffer.readVarInt(), buffer.readBoolean()));
        }
        int[] wandBox = buffer.readVarIntArray(6);
        boolean wandChest = buffer.readBoolean();
        int workerCount = Math.min(buffer.readVarInt(), 4096);
        List<Worker> workers = new ArrayList<>(workerCount);
        for (int i = 0; i < workerCount; i++) {
            workers.add(new Worker(buffer.readUUID(), buffer.readUtf(64), buffer.readVarInt(), buffer.readUtf(32), buffer.readUtf(32),
                    buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(),
                    buffer.readLong()));
        }
        int guardCount = Math.min(buffer.readVarInt(), 4096);
        List<Guard> guards = new ArrayList<>(guardCount);
        for (int i = 0; i < guardCount; i++) guards.add(new Guard(buffer.readUUID(), buffer.readUtf(64), buffer.readBoolean()));
        boolean manage = buffer.readBoolean(), storage = buffer.readBoolean(), storageAccess = buffer.readBoolean(),
                storageManage = buffer.readBoolean(), autoWatch = buffer.readBoolean();
        int areaCount = Math.min(buffer.readVarInt(), 1024);
        List<int[]> untouchable = new ArrayList<>(areaCount);
        for (int i = 0; i < areaCount; i++) untouchable.add(buffer.readVarIntArray(4));
        boolean repairOn = buffer.readBoolean();
        int returning = buffer.readVarInt();
        long[] slots = buffer.readLongArray(new long[3]);
        return new ClientboundWorkZonesPacket(zones, wandBox, wandChest, workers, guards, manage, storage, storageAccess, storageManage,
                autoWatch, untouchable, repairOn, returning, slots, buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    private static List<String> readCrops(FriendlyByteBuf buffer) {
        int n = Math.min(buffer.readVarInt(), 128);
        List<String> crops = new ArrayList<>(n);
        for (int i = 0; i < n; i++) crops.add(buffer.readUtf(128));
        return crops;
    }

    public static void handle(ClientboundWorkZonesPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            org.narutoshinobinations.mod.client.WorkZoneScreen.receive(packet);
            org.narutoshinobinations.mod.client.WorkforceScreen.receive(packet);
            org.narutoshinobinations.mod.client.WorkSiteScreen.receive(packet);
            org.narutoshinobinations.mod.client.WorkWandOverlay.receive(packet);
        });
        context.get().setPacketHandled(true);
    }
}
