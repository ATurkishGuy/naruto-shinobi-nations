package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundJuubiOrbPacket(int action, int index, float strafe, float forward, boolean up, boolean down) {
    public static void encode(ServerboundJuubiOrbPacket p,FriendlyByteBuf b) {
        b.writeVarInt(p.action); b.writeVarInt(p.index); b.writeFloat(p.strafe); b.writeFloat(p.forward); b.writeBoolean(p.up); b.writeBoolean(p.down);
    }
    public static ServerboundJuubiOrbPacket decode(FriendlyByteBuf b) {
        return new ServerboundJuubiOrbPacket(b.readVarInt(),b.readVarInt(),b.readFloat(),b.readFloat(),b.readBoolean(),b.readBoolean());
    }
    public static void handle(ServerboundJuubiOrbPacket p,Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();
        var player=context.getSender();
        if(player!=null) context.enqueueWork(()->JuubiOrbManager.action(player,p));
        context.setPacketHandled(true);
    }
}
