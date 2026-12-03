package org.narutoshinobinations.mod;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.*;

/** The server derives the village; the client can never choose who owns a purchase. */
public record ServerboundVillageLandPacket(int action,List<Long> chunks,int color) {
    public static void encode(ServerboundVillageLandPacket p,FriendlyByteBuf b) {
        b.writeVarInt(p.action);b.writeCollection(p.chunks,FriendlyByteBuf::writeLong);b.writeInt(p.color);
    }
    public static ServerboundVillageLandPacket decode(FriendlyByteBuf b) {
        int action=b.readVarInt(),count=b.readVarInt();
        if(count<0 || count>VillageLandRules.LIMIT) throw new IllegalArgumentException("Invalid land selection size");
        List<Long> chunks=new ArrayList<>();for(int i=0;i<count;i++) chunks.add(b.readLong());
        return new ServerboundVillageLandPacket(action,chunks,b.readInt());
    }
    public static void handle(ServerboundVillageLandPacket p,Supplier<NetworkEvent.Context> c) {
        var ctx=c.get();ctx.enqueueWork(()->{
            var player=ctx.getSender();if(player==null) return;
            var data=VillageLandData.get(player.serverLevel());
            if(p.action!=0) {
                Set<Long> chunks=new LinkedHashSet<>(p.chunks);
                var outcome=p.chunks.size()!=chunks.size()?new VillageLandData.Outcome("selection",0,0):switch(p.action) {
                    case 1 -> data.buyResult(player,chunks);
                    case 3 -> data.releaseResult(player,chunks);
                    case 4 -> new VillageLandData.Outcome(data.setColor(player,p.color),0,0);
                    default -> new VillageLandData.Outcome("selection",0,0);
                };
                String result=outcome.code();
                if(result.equals("ok") && p.action>=1 && p.action<=3)
                    player.sendSystemMessage(ModText.text(p.action==3?"land.result.release_summary":"land.result.purchase_summary",outcome.changed(),outcome.skipped()));
                else player.sendSystemMessage(ModText.text("land.result."+result));
                if(result.equals("ok")) {
                    for(var viewer:player.getServer().getPlayerList().getPlayers()) ClientboundVillageLandPacket.send(viewer);
                    return;
                }
            }
            ClientboundVillageLandPacket.send(player);
        });ctx.setPacketHandled(true);
    }
}
