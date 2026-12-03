package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.network.NetworkEvent;

/** Carries only movement intent; the server remains authoritative over the giant. */
public record ServerboundTrueHandsControlPacket(float strafe, float forward, float yaw, float pitch) {
    public static void encode(ServerboundTrueHandsControlPacket packet, FriendlyByteBuf buffer) {
        buffer.writeFloat(packet.strafe);
        buffer.writeFloat(packet.forward);
        buffer.writeFloat(packet.yaw);
        buffer.writeFloat(packet.pitch);
    }

    public static ServerboundTrueHandsControlPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundTrueHandsControlPacket(
                buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
    }

    public static void handle(
            ServerboundTrueHandsControlPacket packet,
            Supplier<NetworkEvent.Context> contextSupplier
    ) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.getVehicle() instanceof TrueSeveralThousandHandsEntity hands
                    && hands.isOwnedBy(player.getUUID())) {
                hands.acceptControl(
                        Mth.clamp(packet.strafe, -1.0F, 1.0F),
                        Mth.clamp(packet.forward, -1.0F, 1.0F),
                        Mth.wrapDegrees(packet.yaw),
                        Mth.clamp(packet.pitch, -90.0F, 90.0F)
                );
            }
        });
        context.setPacketHandled(true);
    }
}
