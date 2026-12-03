package org.narutoshinobinations.mod.client;

import org.narutoshinobinations.mod.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=NarutoShinobiNationsMod.MOD_ID,value=Dist.CLIENT)
public final class AvatarClientEvents {
    @SubscribeEvent public static void input(net.minecraftforge.client.event.MovementInputUpdateEvent e){
        if(e.getEntity().getVehicle() instanceof WoodHumanEntity)e.getInput().shiftKeyDown=false;
    }
    @Mod.EventBusSubscriber(modid=NarutoShinobiNationsMod.MOD_ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Resources {
        @SubscribeEvent public static void reload(net.minecraftforge.client.event.RegisterClientReloadListenersEvent e){
            e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)manager->{AvatarAnimationState.clear();});
        }
    }
}
