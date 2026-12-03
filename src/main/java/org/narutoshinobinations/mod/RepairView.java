package org.narutoshinobinations.mod;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * One of the village's three repair saves seen from above, for the repair map (N): each piece of the save as a map
 * picture (the top block of every column, in its map colour, shaded by height like a vanilla map), with the columns
 * whose top differs from the world now marked (only where the world is loaded). One piece is drawn a tick, so
 * a big village never stalls the server.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class RepairView {
    private record Job(int slot, ArrayDeque<Integer> zones) { }

    private static final Map<UUID, Job> JOBS = new HashMap<>();

    private RepairView() {
    }

    static void ask(ServerPlayer player, int slot) {
        if (!WorkZones.canManageWork(player) || slot < 1 || slot > 3) return;
        ServerLevel level = player.serverLevel();
        String village = ShinobiWorkforceData.villageKey(player);
        String name = RepairJob.slot(slot);
        ArrayDeque<Integer> zones = new ArrayDeque<>();
        for (WorkZoneData.Zone zone : WorkZoneData.get(level.getServer()).zonesOf(village)) {
            if (zone.job == WorkZoneData.Job.REPAIR && zone.villageLand && zone.dimension.equals(level.dimension())
                    && RepairJob.snapshots(level, zone).contains(name)) zones.add(zone.id);
        }
        JOBS.put(player.getUUID(), new Job(slot, zones));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || JOBS.isEmpty()) return;
        for (Iterator<Map.Entry<UUID, Job>> it = JOBS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Job> entry = it.next();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            Integer id = entry.getValue().zones.poll();
            if (player == null || id == null) {
                it.remove();
                continue;
            }
            WorkZoneData.Zone zone = WorkZoneData.get(event.getServer()).zone(id);
            ServerLevel level = zone == null ? null : event.getServer().getLevel(zone.dimension);
            Piece piece = level == null ? null : picture(level, zone, entry.getValue().slot);
            if (piece != null) ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), piece);
        }
    }

    /** The save's top blocks over the piece, with the columns that differ from the world now. */
    static Piece picture(ServerLevel level, WorkZoneData.Zone zone, int slot) {
        RepairJob.Snapshot snapshot = RepairJob.load(level, zone, RepairJob.slot(slot));
        if (snapshot == null) return null;
        BoundingBox box = snapshot.box();
        int w = box.getXSpan(), d = box.getZSpan();
        if (w > 256 || d > 256) return null;
        int[] blocks = snapshot.blocks();
        int layers = blocks.length / (w * d);
        byte[] colors = new byte[w * d], diff = new byte[w * d];
        int[] heights = new int[w * d];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        WorkZoneData data = WorkZoneData.get(level.getServer());
        for (int z = 0; z < d; z++) {
            for (int x = 0; x < w; x++) {
                int i = z * w + x;
                BlockState top = null;
                int y = layers - 1;
                for (; y >= 0; y--) {
                    BlockState state = snapshot.palette().get(blocks[(y * d + z) * w + x]);
                    if (!state.isAir() && !state.is(Blocks.STRUCTURE_VOID)) {
                        top = state;
                        break;
                    }
                }
                heights[i] = y;
                if (top == null) continue;
                int wx = box.minX() + x, wz = box.minZ() + z, wy = box.minY() + y;
                pos.set(wx, wy, wz);
                MapColor color = top.getMapColor(level, pos);
                if (color == MapColor.NONE) continue;
                int north = z > 0 ? heights[i - w] : y;
                int shade = y > north ? 2 : y < north ? 0 : 1;   // brighter where it rises, darker where it falls
                colors[i] = (byte) (color.id * 4 + shade);
                if (level.hasChunk(wx >> 4, wz >> 4) && !data.untouchableColumn(zone.village, wx, wz)) {
                    int nowY = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;
                    BlockState now = level.getBlockState(pos.set(wx, nowY, wz));
                    if (nowY != wy || now.getBlock() != top.getBlock()) diff[i] = 1;
                }
            }
        }
        return new Piece(slot, box.minX(), box.minZ(), w, d, colors, diff);
    }

    /** Client to server: show this save (1-3) on the map. */
    public record Ask(int slot) {
        public static void encode(Ask p, FriendlyByteBuf buf) { buf.writeVarInt(p.slot); }
        public static Ask decode(FriendlyByteBuf buf) { return new Ask(buf.readVarInt()); }
        public static void handle(Ask p, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                if (context.get().getSender() != null) ask(context.get().getSender(), p.slot);
            });
            context.get().setPacketHandled(true);
        }
    }

    /** Server to client: one piece of a save seen from above (packed map colours; 1 where it differs from now). */
    public record Piece(int slot, int minX, int minZ, int w, int d, byte[] colors, byte[] diff) {
        public static void encode(Piece p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.slot);
            buf.writeInt(p.minX);
            buf.writeInt(p.minZ);
            buf.writeVarInt(p.w);
            buf.writeVarInt(p.d);
            buf.writeByteArray(p.colors);
            buf.writeByteArray(p.diff);
        }

        public static Piece decode(FriendlyByteBuf buf) {
            return new Piece(buf.readVarInt(), buf.readInt(), buf.readInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readByteArray(65536), buf.readByteArray(65536));
        }

        public static void handle(Piece p, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> org.narutoshinobinations.mod.client.RepairPreview.receive(p));
            context.get().setPacketHandled(true);
        }
    }
}
