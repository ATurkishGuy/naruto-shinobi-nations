package org.narutoshinobinations.mod.client;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.*;

@Mod.EventBusSubscriber(modid=NarutoShinobiNationsMod.MOD_ID,value=Dist.CLIENT)
public final class ClientHandSealData{
    public record State(String jutsu,List<HandSealStep> steps,long startTick){}
    private static final Map<UUID,State> STATES=new HashMap<>();
    private static final Map<UUID,Integer> SPEED=new HashMap<>();
    private static final Map<UUID,Boolean> RUN=new HashMap<>();
    private static CompoundTag settings=new CompoundTag();
    private static boolean ready;
    private ClientHandSealData(){}
    public static State get(UUID id){return STATES.get(id);}
    public static boolean narutoRun(UUID id){return RUN.getOrDefault(id,true);}
    public static int speed(UUID id){return SPEED.getOrDefault(id,0);}
    public static float elapsedTicks(State s,float partial){var level=Minecraft.getInstance().level;return level==null?0:Math.max(0,level.getGameTime()-s.startTick()+partial);}
    public static boolean ready(){return ready;}
    public static CompoundTag settings(){return settings.copy();}
    public static void requestSettings(){ready=false;ModNetworking.CHANNEL.sendToServer(new ServerboundHandSealSettingsPacket(true,false,0,new CompoundTag()));}
    public static void saveSettings(boolean operator,CompoundTag patch){if(!ready)return;ready=false;ModNetworking.CHANNEL.sendToServer(new ServerboundHandSealSettingsPacket(false,operator,settings.getInt("revision"),patch));}
    public static void accept(boolean isSettings,CompoundTag tag){
        if(isSettings){settings=tag.copy();ready=true; if(Minecraft.getInstance().screen instanceof HandSealSettingsScreen screen)screen.refreshSnapshot();return;}
        if(!tag.hasUUID("owner"))return;UUID id=tag.getUUID("owner");SPEED.put(id,tag.getInt("speed"));RUN.put(id,tag.getBoolean("narutoRun"));
        if(tag.getString("jutsu").isEmpty()){STATES.remove(id);return;}
        var list=tag.getList("steps",Tag.TAG_COMPOUND);if(list.size()>64)return;
        var steps=new ArrayList<HandSealStep>();try{for(int i=0;i<list.size();i++)steps.add(HandSealStep.load(list.getCompound(i)));}catch(IllegalArgumentException e){return;}
        STATES.put(id,new State(tag.getString("jutsu"),List.copyOf(steps),tag.getLong("startTick")));
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){STATES.clear();SPEED.clear();RUN.clear();settings=new CompoundTag();ready=false;}
    @SubscribeEvent public static void login(ClientPlayerNetworkEvent.LoggingIn e){STATES.clear();SPEED.clear();RUN.clear();ready=false;}
}
