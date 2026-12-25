package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import org.narutoshinobinations.mod.*;
import net.minecraft.network.chat.Component;

/** Input precedence, server snapshots and localized orb HUD. */
@Mod.EventBusSubscriber(modid=NarutoShinobiNationsMod.MOD_ID,value=Dist.CLIENT)
public final class ClientJuubiOrbs {
    private static ClientboundJuubiOrbPacket snapshot;
    private static boolean extracting;
    private static int keepAlive;
    private static boolean[] consumedNumbers=new boolean[6];
    public static void receive(ClientboundJuubiOrbPacket data) { snapshot=data; }
    public static double remainingFactor() { return JuubiOrbRules.remainingFactor(snapshot==null?0:snapshot.rods()); }
    public static void clear() { snapshot=null; extracting=false; keepAlive=0; consumedNumbers=new boolean[6]; }
    public static boolean active() {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.screen!=null) return false;
        if((org.narutoshinobinations.mod.Karma.kind(mc.player)==KinshikiForm.HAGOROMO || org.narutoshinobinations.mod.Karma.kind(mc.player)==KinshikiForm.HAMURA) && snapshot!=null && java.util.Arrays.stream(snapshot.states()).anyMatch(s->s!=-2)) return true;   // his six orbs are out
        var state=ClientBijuuData.get(mc.player.getId());
        return state!=null && state.type()==BijuuType.JUUBI && state.activeStage()==5 && state.controlled();
    }
    private static boolean down(int key) {
        var mc=Minecraft.getInstance(); return InputConstants.isKeyDown(mc.getWindow().getWindow(),key);
    }
    /** The Six Paths key (J by default, changeable in Controls) is held. */
    private static boolean z() { return SkillKeyMappings.held(SkillKeyMappings.SIX_PATHS); }
    public static boolean ownsKey(int key) {
        return active() && z() && key>=GLFW.GLFW_KEY_1 && key<=GLFW.GLFW_KEY_6;
    }
    public static boolean key(int key,int action,int modifiers) {
        if(key>=GLFW.GLFW_KEY_1 && key<=GLFW.GLFW_KEY_6) {
            int i=key-GLFW.GLFW_KEY_1;
            if(action==GLFW.GLFW_RELEASE && consumedNumbers[i]) { consumedNumbers[i]=false; return true; }
            if(consumedNumbers[i]) return true;
            if(ownsKey(key)) {
                if(action==GLFW.GLFW_PRESS) { send(0,i,false); consumedNumbers[i]=true; }
                return true;
            }
        }
        if(active() && SkillKeyMappings.isBoundTo(SkillKeyMappings.SIX_PATHS,key) && action==GLFW.GLFW_PRESS) {
            if((modifiers&GLFW.GLFW_MOD_CONTROL)!=0) { send(2,0,false); return true; }
            if((modifiers&GLFW.GLFW_MOD_SHIFT)!=0) { send(1,0,false); return true; }
        }
        return false;
    }
    private static void send(int action,int index,boolean up) {
        ModNetworking.CHANNEL.sendToServer(new ServerboundJuubiOrbPacket(action,index,0,0,up,false));
    }
    public static boolean mouse(int button,int action) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.screen!=null) return false;
        boolean right=button==GLFW.GLFW_MOUSE_BUTTON_RIGHT;
        if(right && extracting && action==GLFW.GLFW_RELEASE) { extracting=false; send(7,0,false); return true; }
        if(right && snapshot!=null && snapshot.rods()>0) {
            if(action==GLFW.GLFW_PRESS) { extracting=true; send(7,0,true); }
            return true;
        }
        if(!active() || snapshot==null || snapshot.held()<0
                || !(mc.player.getMainHandItem().getItem() instanceof JuubiOrbItem)) return false;
        if(button==GLFW.GLFW_MOUSE_BUTTON_LEFT && !snapshot.shield()) {
            if(action==GLFW.GLFW_PRESS) send(5,0,false);
            return true;
        }
        if(right) {
            if(action==GLFW.GLFW_PRESS && z()) send(3,0,false);
            else if(action==GLFW.GLFW_PRESS && !snapshot.shield()) send(4,0,false);
            // A shield is virtual equipment; blocking follows the physical right button.
            return true;
        }
        return false;
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        var mc=Minecraft.getInstance();
        if(mc.player==null) { clear(); return; }
        if(mc.screen!=null) {
            if(extracting) { extracting=false; send(7,0,false); }
            return;
        }
        if(extracting && !physicalRight()) { extracting=false; send(7,0,false); }
        if(active() && snapshot!=null && snapshot.flight()) {
            // Predict the authoritative platform velocity instead of waiting on network round-trips.
            mc.player.getAbilities().flying=true;mc.player.fallDistance=0;
            double yaw=Math.toRadians(mc.player.getYRot());
            double strafe=mc.player.input.leftImpulse,forward=mc.player.input.forwardImpulse;
            double x=strafe*Math.cos(yaw)-forward*Math.sin(yaw);
            double z=forward*Math.cos(yaw)+strafe*Math.sin(yaw);
            double length=Math.max(1,Math.sqrt(x*x+z*z)),factor=remainingFactor();
            double speed=Math.min(2.5*factor,Math.max(.15*factor,
                    mc.player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)*3));
            double vertical=((down(GLFW.GLFW_KEY_SPACE)?.35:0)
                    -(down(GLFW.GLFW_KEY_LEFT_SHIFT)||down(GLFW.GLFW_KEY_RIGHT_SHIFT)?.35:0))*factor;
            mc.player.setDeltaMovement(x/length*speed,vertical,z/length*speed);
        }
        if(++keepAlive%3!=0) return;
        if(extracting) send(7,0,true);
        if(active() && snapshot!=null) {
            boolean block=snapshot.shield() && mc.player.getMainHandItem().is(ModItems.JUUBI_ORB_SHIELD.get())
                    && physicalRight() && !z() && !extracting;
            ModNetworking.CHANNEL.sendToServer(new ServerboundJuubiOrbPacket(6,block?1:0,
                    mc.player.input.leftImpulse,mc.player.input.forwardImpulse,
                    down(GLFW.GLFW_KEY_SPACE),down(GLFW.GLFW_KEY_LEFT_SHIFT)||down(GLFW.GLFW_KEY_RIGHT_SHIFT)));
        }
    }
    private static boolean physicalRight() {
        var mc=Minecraft.getInstance();
        return GLFW.glfwGetMouseButton(mc.getWindow().getWindow(),GLFW.GLFW_MOUSE_BUTTON_RIGHT)==GLFW.GLFW_PRESS;
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post event) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.options.hideGui || snapshot==null) return;
        var g=event.getGuiGraphics(); int w=g.guiWidth(),h=g.guiHeight();
        // Draw once per GUI frame, not once for every registered HUD overlay.
        if(active()) {
            int x=OrbHudLayout.left(w),slotY=OrbHudLayout.top(h);
            // On very narrow GUI scales, shrink only this strip to keep it beside the hotbar.
            float stripScale=Math.min(1F,Math.max(.1F,(w/2F-97F)/120F));
            int stripLeft=Math.max(0,x);
            g.pose().pushPose();
            g.pose().translate(stripLeft,slotY,0);
            g.pose().scale(stripScale,stripScale,1);
            for(int i=0;i<6;i++) {
                int state=snapshot.states()[i];
                String key=switch(state) {
                    case -1 -> "unknown_short"; case 0 -> "back_short"; case 1 -> "defense_short";
                    case 2 -> "platform_short"; case 3 -> "hand_short"; case 4 -> "shield_short";
                    case 5 -> "flying_short"; case 7 -> "ground_short"; case 8 -> "player_short";
                    case 9 -> "living_short"; default -> "inactive_short";
                };
                Component stateText=Component.translatable("hud.naruto_shinobi_nations.orb."+key);
                int slotX=i*20;
                float textScale=Math.min(1F,18F/Math.max(1,mc.font.width(stateText)));
                g.pose().pushPose();
                g.pose().translate(slotX+10,-11,0);
                g.pose().scale(textScale,textScale,1);
                g.drawString(mc.font,stateText,-mc.font.width(stateText)/2,0,0xEEEEEE,true);
                g.pose().popPose();
                drawOrbSlot(g,slotX,0);
            }
            g.pose().popPose();
            if(snapshot.defense()>0) {
                var line=Component.translatable("hud.naruto_shinobi_nations.orb.protection",snapshot.defense(),
                        Math.round(JuubiOrbRules.protection(snapshot.defense())*100));
                g.drawString(mc.font,line,Math.max(4,w-mc.font.width(line)-6),h-85,0xDDDDDD);
            }
        }
        if(snapshot.rods()>0) {
            Component line=Component.translatable("hud.naruto_shinobi_nations.orb.extract",snapshot.rods());
            g.drawCenteredString(mc.font,line,w/2,h-114,0xFF5555);
            g.fill(w/2-50,h-102,w/2+50,h-98,0xAA000000);
            g.fill(w/2-50,h-102,w/2-50+Math.min(100,snapshot.extractionTicks()*5),h-98,0xFFDDDDDD);
        }
    }
    private static void drawOrbSlot(net.minecraft.client.gui.GuiGraphics g,int x,int y) {
        // Just the orb: no slot square, background or rectangular border.
        for(int py=-8;py<=8;py++) for(int px=-8;px<=8;px++) {
            int distance=px*px+py*py;
            if(distance<=64) {
                int color=distance<=49?0xFF000000:0xFF080808;
                g.fill(x+10+px,y+10+py,x+11+px,y+11+py,color);
            }
        }
    }
}
