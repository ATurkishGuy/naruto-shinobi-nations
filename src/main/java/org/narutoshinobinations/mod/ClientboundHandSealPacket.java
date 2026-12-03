package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;

public record ClientboundHandSealPacket(boolean settings,CompoundTag data){
    public static void settings(ServerPlayer p){
        if(p instanceof net.minecraftforge.common.util.FakePlayer)return;
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new ClientboundHandSealPacket(true,HandSealSettings.get(p.serverLevel()).snapshot(p.getUUID())));
    }
    public static void encode(ClientboundHandSealPacket p,FriendlyByteBuf b){b.writeBoolean(p.settings);b.writeNbt(p.data);}
    public static ClientboundHandSealPacket decode(FriendlyByteBuf b){return new ClientboundHandSealPacket(b.readBoolean(),java.util.Objects.requireNonNullElseGet(b.readNbt(),CompoundTag::new));}
    public static void handle(ClientboundHandSealPacket p,Supplier<NetworkEvent.Context> c){
        c.get().enqueueWork(()->org.narutoshinobinations.mod.client.ClientHandSealData.accept(p.settings,p.data));c.get().setPacketHandled(true);
    }
}
