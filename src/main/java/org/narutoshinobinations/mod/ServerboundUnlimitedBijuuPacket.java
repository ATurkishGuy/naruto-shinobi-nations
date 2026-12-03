package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

public record ServerboundUnlimitedBijuuPacket(boolean toggle) {
    public static void encode(ServerboundUnlimitedBijuuPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.toggle);
    }
    public static ServerboundUnlimitedBijuuPacket decode(FriendlyByteBuf buffer) {
        return new ServerboundUnlimitedBijuuPacket(buffer.readBoolean());
    }
    public static void handle(ServerboundUnlimitedBijuuPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            BijuuWorldData data = BijuuWorldData.get(player.serverLevel());
            if (packet.toggle && player.hasPermissions(2)) {
                data.setUnlimited(!data.unlimited());
                player.sendSystemMessage(ModText.text(data.unlimited()
                        ? "message.unlimited_bijuu_on" : "message.unlimited_bijuu_off"));
            }
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new ClientboundUnlimitedBijuuPacket(data.unlimited()));
        });
        context.setPacketHandled(true);
    }
}
