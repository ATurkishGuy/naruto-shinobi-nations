package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.VillageSelectionScreen;

public record ClientboundOpenVillageSelectionPacket() {
    public static void encode(ClientboundOpenVillageSelectionPacket packet, FriendlyByteBuf buffer) {
    }

    public static ClientboundOpenVillageSelectionPacket decode(FriendlyByteBuf buffer) {
        return new ClientboundOpenVillageSelectionPacket();
    }

    public static void handle(ClientboundOpenVillageSelectionPacket packet,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientHandler.open());
        context.setPacketHandled(true);
    }
    private static final class ClientHandler {
        static void open() { net.minecraft.client.Minecraft.getInstance().setScreen(new VillageSelectionScreen()); }
    }
}
