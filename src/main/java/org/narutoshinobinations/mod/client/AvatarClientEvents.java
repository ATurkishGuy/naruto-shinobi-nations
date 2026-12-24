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
    /** Vanilla bodies have no knees: one forced down (MangekyouPowers.kneel) sinks and bows. Players crouch, our ninja kneel by themselves. */
    @SubscribeEvent public static void bow(net.minecraftforge.client.event.RenderLivingEvent.Pre<?,?> e){
        var body=e.getEntity();
        if(body.getPose()!=net.minecraft.world.entity.Pose.CROUCHING||!(body instanceof net.minecraft.world.entity.Mob)||body instanceof NarutoNpcEntity)return;
        float yaw=body.yBodyRot;
        e.getPoseStack().translate(0,-body.getBbHeight()*.18,0);
        e.getPoseStack().mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw));
        e.getPoseStack().mulPose(com.mojang.math.Axis.XP.rotationDegrees(22));
        e.getPoseStack().mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
    }
    @Mod.EventBusSubscriber(modid=NarutoShinobiNationsMod.MOD_ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Resources {
        @SubscribeEvent public static void reload(net.minecraftforge.client.event.RegisterClientReloadListenersEvent e){
            e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)manager->{AvatarAnimationState.clear();SusanooColours.clear();});
        }
    }
}
