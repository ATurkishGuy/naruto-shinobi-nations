package org.narutoshinobinations.mod;

import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundJumpScarsPacket(boolean clear, ResourceLocation dimension, ChunkPos chunk, List<Entry> marks) {
    public record Entry(BlockPos position, int stateId, long start, long end, int stage, Vec3 center, float radius) {}

    static ClientboundJumpScarsPacket clearAll() {
        return new ClientboundJumpScarsPacket(true, null, null, List.of());
    }

    public static int stageAt(long start, long end, int stage, long now) {
        if (now >= end) return -1;
        float heal = Mth.clamp((float) (end - now) / Math.max(1, end - start), 0, 1);
        return Math.max(1, Mth.ceil(stage * heal));
    }

    public static void encode(ClientboundJumpScarsPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.clear());
        if (packet.clear()) return;
        buffer.writeResourceLocation(packet.dimension());
        buffer.writeLong(packet.chunk().toLong());
        buffer.writeVarInt(packet.marks().size());
        for (Entry mark : packet.marks()) {
            buffer.writeBlockPos(mark.position());
            buffer.writeVarInt(mark.stateId());
            buffer.writeVarLong(mark.start());
            buffer.writeVarLong(mark.end());
            buffer.writeByte(mark.stage());
            buffer.writeDouble(mark.center().x);
            buffer.writeDouble(mark.center().z);
            buffer.writeFloat(mark.radius());
        }
    }

    public static ClientboundJumpScarsPacket decode(FriendlyByteBuf buffer) {
        if (buffer.readBoolean()) return clearAll();
        ResourceLocation dimension = buffer.readResourceLocation();
        ChunkPos chunk = new ChunkPos(buffer.readLong());
        int size = buffer.readVarInt();
        if (size < 0 || size > JumpScars.PER_CHUNK) throw new DecoderException("Too many jump scars");
        var marks = new ArrayList<Entry>(size);
        for (int i = 0; i < size; i++) {
            BlockPos pos = buffer.readBlockPos();
            marks.add(new Entry(pos, buffer.readVarInt(), buffer.readVarLong(),
                    buffer.readVarLong(), buffer.readUnsignedByte(), new Vec3(buffer.readDouble(), pos.getY(), buffer.readDouble()), buffer.readFloat()));
        }
        return new ClientboundJumpScarsPacket(false, dimension, chunk, List.copyOf(marks));
    }

    public static void handle(ClientboundJumpScarsPacket packet, Supplier<NetworkEvent.Context> supplier) {
        org.narutoshinobinations.mod.client.ClientJumpScars.receive(packet);
        supplier.get().setPacketHandled(true);
    }
}
