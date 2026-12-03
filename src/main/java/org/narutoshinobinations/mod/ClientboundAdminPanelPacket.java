package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;

public record ClientboundAdminPanelPacket(CompoundTag data) {
    public static void send(ServerPlayer p) {
        if (!p.hasPermissions(2)) return;
        CompoundTag data = AdminContentPolicy.get(p.serverLevel()).snapshot();
        data.put("perf", PerformanceSettings.get(p.server).snapshot());
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(()->p), new ClientboundAdminPanelPacket(data));
    }
    public static void encode(ClientboundAdminPanelPacket p,FriendlyByteBuf b) { b.writeNbt(p.data); }
    public static ClientboundAdminPanelPacket decode(FriendlyByteBuf b) {
        CompoundTag tag=b.readNbt(); return new ClientboundAdminPanelPacket(tag==null?new CompoundTag():tag);
    }
    public static void handle(ClientboundAdminPanelPacket p,Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(()->org.narutoshinobinations.mod.client.ClientAdminPanelData.accept(p.data));
        c.get().setPacketHandled(true);
    }
}
