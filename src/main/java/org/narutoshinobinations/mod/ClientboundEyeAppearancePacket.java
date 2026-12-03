package org.narutoshinobinations.mod;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundEyeAppearancePacket(UUID playerId, int x, int y, int size) {
    public static void encode(ClientboundEyeAppearancePacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerId); buffer.writeByte(packet.x); buffer.writeByte(packet.y); buffer.writeByte(packet.size);
    }
    public static ClientboundEyeAppearancePacket decode(FriendlyByteBuf buffer) {
        return new ClientboundEyeAppearancePacket(buffer.readUUID(), buffer.readByte(), buffer.readByte(), buffer.readByte());
    }
    public static void handle(ClientboundEyeAppearancePacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> org.narutoshinobinations.mod.client.ClientEyeAppearanceData.set(
                packet.playerId, packet.x, packet.y, packet.size));
        context.setPacketHandled(true);
    }
}
