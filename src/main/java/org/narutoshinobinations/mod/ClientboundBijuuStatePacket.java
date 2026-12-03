package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.narutoshinobinations.mod.client.ClientBijuuData;

public record ClientboundBijuuStatePacket(int entityId, int typeId, int activeStage, int unlockedStage,
                                          int sealedCount, boolean juubiSealed, boolean controlled) {
    public ClientboundBijuuStatePacket(int entityId, BijuuType type, int activeStage, int unlockedStage,
                                       int sealedCount, boolean juubiSealed, boolean controlled) {
        this(entityId, type == null ? 0 : type.legacyId(), activeStage, unlockedStage, sealedCount, juubiSealed, controlled);
    }
    public static void encode(ClientboundBijuuStatePacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.entityId); buffer.writeVarInt(packet.typeId);
        buffer.writeVarInt(packet.activeStage); buffer.writeVarInt(packet.unlockedStage);
        buffer.writeVarInt(packet.sealedCount);
        buffer.writeBoolean(packet.juubiSealed);
        buffer.writeBoolean(packet.controlled);
    }
    public static ClientboundBijuuStatePacket decode(FriendlyByteBuf buffer) {
        return new ClientboundBijuuStatePacket(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean(), buffer.readBoolean());
    }
    public static void handle(ClientboundBijuuStatePacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientBijuuData.update(packet.entityId, packet.typeId, packet.activeStage, packet.unlockedStage,
                        packet.sealedCount, packet.juubiSealed, packet.controlled)));
        context.setPacketHandled(true);
    }
}
