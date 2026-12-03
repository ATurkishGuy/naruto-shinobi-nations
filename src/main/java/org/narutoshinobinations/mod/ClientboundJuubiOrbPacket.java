package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ClientboundJuubiOrbPacket(int[] states,int defense,int rods,int extractionTicks,boolean flight,int held,boolean shield) {
    public static void encode(ClientboundJuubiOrbPacket p,FriendlyByteBuf b) {
        for(int i=0;i<6;i++) b.writeVarInt(p.states[i]);
        b.writeVarInt(p.defense); b.writeVarInt(p.rods); b.writeVarInt(p.extractionTicks);
        b.writeBoolean(p.flight); b.writeVarInt(p.held); b.writeBoolean(p.shield);
    }
    public static ClientboundJuubiOrbPacket decode(FriendlyByteBuf b) {
        int[] states=new int[6]; for(int i=0;i<6;i++) states[i]=b.readVarInt();
        return new ClientboundJuubiOrbPacket(states,b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readBoolean(),b.readVarInt(),b.readBoolean());
    }
    public static void handle(ClientboundJuubiOrbPacket p,Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();
        context.enqueueWork(()->org.narutoshinobinations.mod.client.ClientJuubiOrbs.receive(p));
        context.setPacketHandled(true);
    }
}
