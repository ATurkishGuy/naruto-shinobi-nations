package org.narutoshinobinations.sewishparodyaddon;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundClanChoicePacket(int phase) {
    public static void encode(ClientboundClanChoicePacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.phase);
    }

    public static ClientboundClanChoicePacket decode(FriendlyByteBuf buffer) {
        return new ClientboundClanChoicePacket(buffer.readVarInt());
    }

    public static void handle(ClientboundClanChoicePacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientClanChoiceScreen.open(packet.phase)));
        context.setPacketHandled(true);
    }
}
