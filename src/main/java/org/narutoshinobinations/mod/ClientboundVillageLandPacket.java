package org.narutoshinobinations.mod;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;
import org.narutoshinobinations.mod.client.SquadCommandScreen;

public record ClientboundVillageLandPacket(String ownKey,boolean manager,boolean custom,List<Entry> entries) {
    public record Entry(String key,String name,int color,List<Long> chunks,List<Long> releasable) {}
    static final int UNION_COLOR=0xF2E3B3;   // the Union's parchment gold
    private static String trim(String s) { return s.length()>96?s.substring(0,96):s; }
    public static void send(ServerPlayer p) {
        var ref=DiplomacyVillageRef.forPlayer(p);
        boolean manager=ref!=null && ref.isActiveKage(p) && ShinobiDimensions.isShinobiWorld(p.serverLevel());
        List<Entry> entries=VillageLandData.get(p.serverLevel()).snapshot(p.serverLevel());
        String union=VillageUnion.union(p);
        if(!union.isEmpty()) {   // the Union's Kage sees the five as one: one colour, the Union's name before each
            List<Entry> joined=new ArrayList<>();
            for(Entry e:entries) joined.add(ShinobiVillage.fromKey(e.key())==null?e:new Entry(e.key(),trim(union+" · "+e.name()),UNION_COLOR,e.chunks(),e.releasable()));
            entries=joined;
        }
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new ClientboundVillageLandPacket(
                ref==null?"":ref.key(),manager,ref!=null && !ref.isEstablished(),entries));
    }
    public static void encode(ClientboundVillageLandPacket p,FriendlyByteBuf b) {
        b.writeUtf(p.ownKey,64);b.writeBoolean(p.manager);b.writeBoolean(p.custom);
        b.writeCollection(p.entries,(buf,e)->{buf.writeUtf(e.key,64);buf.writeUtf(e.name,96);buf.writeInt(e.color);buf.writeCollection(e.chunks,FriendlyByteBuf::writeLong);buf.writeCollection(e.releasable,FriendlyByteBuf::writeLong);});
    }
    public static ClientboundVillageLandPacket decode(FriendlyByteBuf b) {
        return new ClientboundVillageLandPacket(b.readUtf(64),b.readBoolean(),b.readBoolean(),b.readList(buf->
                new Entry(buf.readUtf(64),buf.readUtf(96),buf.readInt(),buf.readList(FriendlyByteBuf::readLong),buf.readList(FriendlyByteBuf::readLong))));
    }
    public static void handle(ClientboundVillageLandPacket p,Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(()->SquadCommandScreen.receiveLand(p));c.get().setPacketHandled(true);
    }
}
