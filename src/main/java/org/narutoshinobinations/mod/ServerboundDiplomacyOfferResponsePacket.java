package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundDiplomacyOfferResponsePacket(String sourceKey, VillageRelation relation,
                                                       Decision decision) {
    public enum Decision { REVIEW_ACCEPT, REVIEW_REJECT, APPLY }
    public static void encode(ServerboundDiplomacyOfferResponsePacket p,FriendlyByteBuf b){
        b.writeUtf(p.sourceKey,16);b.writeEnum(p.relation);b.writeEnum(p.decision);}
    public static ServerboundDiplomacyOfferResponsePacket decode(FriendlyByteBuf b){return new
            ServerboundDiplomacyOfferResponsePacket(b.readUtf(16),b.readEnum(VillageRelation.class),b.readEnum(Decision.class));}
    public static void handle(ServerboundDiplomacyOfferResponsePacket p,Supplier<NetworkEvent.Context> c){
        c.get().enqueueWork(()->{ServerPlayer player=c.get().getSender();if(player!=null)process(player,p);
        });c.get().setPacketHandled(true);}
    public static int reviewFromChat(ServerPlayer player,String payload){
        // the village's own key may hold a colon (custom:<id>): cut from the right
        int last=payload.lastIndexOf(':'),middle=last<0?-1:payload.lastIndexOf(':',last-1);if(middle<0)return 0;
        String[] parts={payload.substring(0,middle),payload.substring(middle+1,last),payload.substring(last+1)};
        ShinobiVillage source=ShinobiVillage.fromKey(parts[0]);VillageRelation relation;
        try{relation=VillageRelation.valueOf(parts[1].toUpperCase(java.util.Locale.ROOT));}
        catch(IllegalArgumentException ex){return 0;}
        Decision decision="review_accept".equals(parts[2])?Decision.REVIEW_ACCEPT:
                "review_reject".equals(parts[2])?Decision.REVIEW_REJECT:null;
        if(decision==null)return 0;
        DiplomacyVillageRef own=DiplomacyVillageRef.forPlayer(player),from=DiplomacyVillageRef.resolve(player.serverLevel(),parts[0]);
        if(own!=null&&from!=null&&!(own.isEstablished()&&from.isEstablished())){
            boolean accept=decision==Decision.REVIEW_ACCEPT;
            boolean done=own.isActiveKage(player)&&DynamicVillageDiplomacyData.get(player.serverLevel())
                    .answer(from.key(),own.key(),relation,accept,player.getServer().overworld().getGameTime());
            if(!done){player.sendSystemMessage(ModText.text("message.diplomacy.offer_expired"));return 0;}
            String text=accept?"message.diplomacy.confirmed":"message.diplomacy.rejected_confirmed";
            player.sendSystemMessage(ModText.text(text,from.displayComponent()));
            java.util.UUID asked=from.activePlayerKage(player.serverLevel());
            ServerPlayer asker=asked==null?null:player.getServer().getPlayerList().getPlayer(asked);
            if(asker!=null)asker.sendSystemMessage(ModText.text(text,own.displayComponent()));
            ModNetworking.syncVillageManagement(player,from.key());return 1;
        }
        if(source==null)return 0;
        process(player,new ServerboundDiplomacyOfferResponsePacket(source.key(),relation,decision));return 1;
    }
    private static void process(ServerPlayer player,ServerboundDiplomacyOfferResponsePacket p){
            ShinobiVillage source=ShinobiVillage.fromKey(p.sourceKey),target=PlayerNinjaProgressData.village(player);
            VillageDiplomacyData data=VillageDiplomacyData.get(player.serverLevel());
            if(source==null||target==null||!VillageGovernanceData.get(player.serverLevel()).isActiveKage(player)
                    ||!data.hasOffer(source,target,p.relation)){
                player.sendSystemMessage(ModText.text("message.diplomacy.offer_expired"));return;}
            long now=player.getServer().overworld().getGameTime();
            if(p.decision!=Decision.APPLY){boolean accept=p.decision==Decision.REVIEW_ACCEPT;
                data.requestConfirmation(player.getUUID(),source,target,p.relation,accept,now+600L);
                ModNetworking.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(()->player),
                        new ClientboundDiplomacyConfirmationPacket(source.key(),p.relation.name(),accept));return;}
            VillageDiplomacyData.Confirmation confirmation=data.confirmation(player.getUUID(),now);
            if(confirmation==null||confirmation.proposer()!=source||confirmation.desired()!=p.relation){
                player.sendSystemMessage(ModText.text("message.diplomacy.offer_expired"));return;}
            boolean changed=confirmation.accept()?data.acceptOffer(source,target,p.relation,now):data.rejectOffer(source,target,p.relation);
            data.clearConfirmation(player.getUUID());
            if(!changed){player.sendSystemMessage(ModText.text("message.diplomacy.offer_expired"));return;}
            player.sendSystemMessage(ModText.text(confirmation.accept()?"message.diplomacy.confirmed":"message.diplomacy.rejected_confirmed",
                    source.displayComponent()));
            DiplomacyMessageService.notifyResolution(player,source,target,confirmation.accept());
            ModNetworking.syncVillageManagement(player,source);
    }
}
