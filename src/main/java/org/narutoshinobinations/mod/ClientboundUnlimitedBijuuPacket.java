package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.ClientBijuuData;

public record ClientboundUnlimitedBijuuPacket(boolean enabled) {
    public static void encode(ClientboundUnlimitedBijuuPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.enabled);
    }
    public static ClientboundUnlimitedBijuuPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundUnlimitedBijuuPacket(buffer.readBoolean());
    }
    public static void handle(ClientboundUnlimitedBijuuPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientBijuuData.setUnlimited(packet.enabled)));
        context.setPacketHandled(true);
    }
}
