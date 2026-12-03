package org.narutoshinobinations.mod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.*;

public final class NonAggressionDurationScreen extends Screen {
    private final String targetKey;
    private final String targetName;
    public NonAggressionDurationScreen(String targetKey, String targetName) {
        super(ModText.text("screen.village_management.non_aggression_duration"));
        this.targetKey = targetKey;
        this.targetName = targetName;
    }
    @Override protected void init() {
        int cx=width/2, cy=height/2;
        int[] days={10,30,60,100,150,200};
        for(int i=0;i<days.length;i++) {
            int d=days[i], x=cx-156+(i%3)*106, y=cy-24+(i/3)*28;
            addRenderableWidget(Button.builder(ModText.text("screen.village_management.duration_days",d), b->{
                ModNetworking.CHANNEL.sendToServer(new ServerboundVillageDiplomacyPacket(targetKey, VillageRelation.NON_AGGRESSION,d));
                minecraft.setScreen(new VillageManagementScreen());
            }).bounds(x,y,100,22).build());
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK,b->minecraft.setScreen(new VillageManagementScreen()))
                .bounds(cx-50,cy+42,100,22).build());
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt){renderBackground(g);int cx=width/2,cy=height/2;
        g.fill(cx-180,cy-65,cx+180,cy+75,0xE8121720);g.drawCenteredString(font,title,cx,cy-52,0xFFFFFF);
        g.drawCenteredString(font,Component.literal(targetName),cx,cy-38,0x65C7FF);super.render(g,mx,my,pt);}
    @Override public boolean isPauseScreen(){return false;}
}
