package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.network.NetworkEvent;

/** Carries movement intent only; the Asena wolf remains fully server-authoritative. */
public record ServerboundAsenaControlPacket(float strafe, float forward, float yaw, boolean jump) {
    public static void encode(ServerboundAsenaControlPacket packet, FriendlyByteBuf buffer) {
        buffer.writeFloat(packet.strafe);
        buffer.writeFloat(packet.forward);
        buffer.writeFloat(packet.yaw);
        buffer.writeBoolean(packet.jump);
    }

    public static ServerboundAsenaControlPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundAsenaControlPacket(
                buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readBoolean());
    }

    public static void handle(ServerboundAsenaControlPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.getVehicle() instanceof AsenaWolfEntity wolf
                    && wolf.isFormOwner(player.getUUID())) {
                wolf.acceptControl(
                        Mth.clamp(packet.strafe, -1.0F, 1.0F),
                        Mth.clamp(packet.forward, -1.0F, 1.0F),
                        Mth.wrapDegrees(packet.yaw), packet.jump);
            }
        });
        context.setPacketHandled(true);
    }
}
