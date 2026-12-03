package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundEyeAppearancePacket(int x, int y, int size) {
    public static void encode(ServerboundEyeAppearancePacket packet, FriendlyByteBuf buffer) {
        buffer.writeByte(packet.x); buffer.writeByte(packet.y); buffer.writeByte(packet.size);
    }
    public static ServerboundEyeAppearancePacket decode(FriendlyByteBuf buffer) {
        return new ServerboundEyeAppearancePacket(buffer.readByte(), buffer.readByte(), buffer.readByte());
    }
    public static void handle(ServerboundEyeAppearancePacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) context.enqueueWork(() -> PlayerEyeAppearanceData.set(player, packet.x, packet.y, packet.size));
        context.setPacketHandled(true);
    }
}
