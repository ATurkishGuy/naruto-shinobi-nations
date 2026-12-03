package org.narutoshinobinations.mod;

import net.minecraft.nbt.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record ServerboundHandSealSettingsPacket(boolean request,boolean operator,int revision,CompoundTag patch){
    public static void encode(ServerboundHandSealSettingsPacket p,FriendlyByteBuf b){b.writeBoolean(p.request);b.writeBoolean(p.operator);b.writeInt(p.revision);b.writeNbt(p.patch);}
    public static ServerboundHandSealSettingsPacket decode(FriendlyByteBuf b){return new ServerboundHandSealSettingsPacket(b.readBoolean(),b.readBoolean(),b.readInt(),java.util.Objects.requireNonNullElseGet(b.readNbt(),CompoundTag::new));}
    public static void handle(ServerboundHandSealSettingsPacket p,Supplier<NetworkEvent.Context> c){
        c.get().enqueueWork(()->{
            ServerPlayer player=c.get().getSender();if(player==null)return;
            var settings=HandSealSettings.get(player.serverLevel());
            if(p.request){ClientboundHandSealPacket.settings(player);return;}
            if(settings.change(player,p.operator,p.patch,p.revision)){
                // Online editors receive fresh revisions; all observers receive updated run preferences.
                for(var viewer:player.server.getPlayerList().getPlayers())ClientboundHandSealPacket.settings(viewer);
                HandSealManager.sync(player);
            }else{
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.naruto_shinobi_nations.hand_seals.rejected"),true);
                ClientboundHandSealPacket.settings(player);
            }
        });c.get().setPacketHandled(true);
    }
}
