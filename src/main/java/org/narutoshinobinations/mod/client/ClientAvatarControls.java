package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.narutoshinobinations.mod.*;

public final class ClientAvatarControls {
    private static boolean attack,left;
    private static int sequence;
    private ClientAvatarControls(){}
    private static boolean active(Minecraft m){return m.player!=null&&m.level!=null&&(m.player.getVehicle() instanceof WoodHumanEntity||susanoo(m)!=null);}
    private static SusanooEntity susanoo(Minecraft m){
        return m.level.getEntitiesOfClass(SusanooEntity.class,m.player.getBoundingBox().inflate(2),e->e.isOwnedBy(m.player)).stream().findFirst().orElse(null);
    }
    public static void tick(){
        Minecraft m=Minecraft.getInstance();if(!active(m)){attack=left=false;return;}
        if(m.screen!=null||!m.isWindowActive())attack=left=false;
        if(m.player.tickCount%2==0)send(left);
        if(m.player.getVehicle() instanceof WoodHumanEntity)m.player.setShiftKeyDown(false);
    }
    public static boolean mouse(int button,int action){
        Minecraft m=Minecraft.getInstance();if(m.screen!=null||!active(m))return false;
        if(button==GLFW.GLFW_MOUSE_BUTTON_LEFT){
            attack=action!=GLFW.GLFW_RELEASE;
            if(action==GLFW.GLFW_PRESS&&net.minecraft.client.gui.screens.Screen.hasControlDown()&&susanoo(m)!=null&&susanoo(m).stage()==6){
                attack=false;send(false,true);return true;
            }
            send(left);return true;
        }
        if(button==GLFW.GLFW_MOUSE_BUTTON_RIGHT&&susanoo(m)!=null){
            if(action==GLFW.GLFW_RELEASE){boolean was=left;left=false;if(was)send(false);return was;}
            var giant=susanoo(m);if(giant.stage()<3||SusanooLook.of(giant.variant()).grip()!=SusanooLook.Grip.ITEM)return false;
            int slot=ClientJutsuBarData.getSelectedSlot();
            // A selected jutsu casts as ever; Ctrl, an empty slot or the finished Susanoo's own slot means what the left hand holds.
            if(ClientJutsuBarData.isSlotUsable(slot)&&!net.minecraft.client.gui.screens.Screen.hasControlDown()&&!(giant.stage()==6&&ClientJutsuBarData.getSlotJutsu(slot)==JutsuType.UCHIHA_SUSANOO))return false;
            left=true;send(true);return true;
        }
        if(button==GLFW.GLFW_MOUSE_BUTTON_RIGHT&&m.player.getVehicle() instanceof WoodHumanEntity){
            int slot=ClientJutsuBarData.getSelectedSlot();
            boolean usable=ClientJutsuBarData.isSlotUsable(slot);
            // Another selected jutsu casts normally; the selected Wood Human jutsu closes the form; an empty slot sends the dragon.
            if(usable&&ClientJutsuBarData.getSlotJutsu(slot)!=JutsuType.WOOD_HUMAN&&!net.minecraft.client.gui.screens.Screen.hasControlDown())return false;
            if(action==GLFW.GLFW_PRESS){
                if(usable||net.minecraft.client.gui.screens.Screen.hasControlDown())ModNetworking.CHANNEL.sendToServer(new ServerboundAvatarInputPacket(
                        new AvatarInput(0,0,m.player.getYRot(),m.player.getXRot(),false,false,false,false,sequence++),true));
                else send(true);
            }return true;
        }
        return false;
    }
    private static void send(boolean dragon){send(dragon,false);}
    private static void send(boolean dragon,boolean cut){
        Minecraft m=Minecraft.getInstance();if(m.player==null)return;
        boolean focused=m.screen==null&&m.isWindowActive();
        ModNetworking.CHANNEL.sendToServer(new ServerboundAvatarInputPacket(new AvatarInput(
                focused?((m.options.keyLeft.isDown()?1:0)-(m.options.keyRight.isDown()?1:0)):0,
                focused?((m.options.keyUp.isDown()?1:0)-(m.options.keyDown.isDown()?1:0)):0,
                m.player.getYRot(),m.player.getXRot(),focused&&m.options.keyJump.isDown(),focused&&attack,
                focused&&m.options.keyShift.isDown(),focused&&dragon,sequence++,cut)));
    }
}
