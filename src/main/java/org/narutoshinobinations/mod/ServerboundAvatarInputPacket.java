package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ServerboundAvatarInputPacket(AvatarInput input,boolean dismiss) {
    public ServerboundAvatarInputPacket(AvatarInput input){this(input,false);}
    public static void encode(ServerboundAvatarInputPacket p,FriendlyByteBuf b){
        AvatarInput i=p.input;b.writeFloat(i.strafe());b.writeFloat(i.forward());b.writeFloat(i.yaw());b.writeFloat(i.pitch());
        b.writeBoolean(i.jump());b.writeBoolean(i.attackHeld());b.writeBoolean(i.shiftHeld());b.writeBoolean(i.dragonPressed());b.writeVarInt(i.sequence());b.writeBoolean(i.cut());b.writeBoolean(p.dismiss);
    }
    public static ServerboundAvatarInputPacket decode(FriendlyByteBuf b){return new ServerboundAvatarInputPacket(new AvatarInput(
            b.readFloat(),b.readFloat(),b.readFloat(),b.readFloat(),b.readBoolean(),b.readBoolean(),b.readBoolean(),b.readBoolean(),b.readVarInt(),b.readBoolean()),b.readBoolean());}
    public static void handle(ServerboundAvatarInputPacket p,Supplier<NetworkEvent.Context> supplier){
        var c=supplier.get();var player=c.getSender();if(player!=null)c.enqueueWork(()->{
            boolean accepted=AvatarCombatManager.acceptInput(player,p.input);
            if(accepted&&p.dismiss&&WoodHumanManager.active(player)!=null)WoodHumanManager.deactivate(player);
        });c.setPacketHandled(true);
    }
}
