package org.narutoshinobinations.mod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import org.narutoshinobinations.mod.*;

public final class DiplomacyConfirmationScreen extends Screen {
    private final ShinobiVillage source; private final VillageRelation relation; private final boolean accept;
    public DiplomacyConfirmationScreen(ShinobiVillage source,VillageRelation relation,boolean accept){
        super(ModText.text("screen.diplomacy_confirmation.title"));this.source=source;this.relation=relation;this.accept=accept;
    }
    @Override protected void init(){int cx=width/2,cy=height/2;
        addRenderableWidget(Button.builder(ModText.text("screen.diplomacy_confirmation.yes"),b->{
            ModNetworking.CHANNEL.sendToServer(new ServerboundDiplomacyOfferResponsePacket(source.key(),relation,
                    ServerboundDiplomacyOfferResponsePacket.Decision.APPLY));
            onClose();}).bounds(cx-106,cy+22,100,22).build());
        addRenderableWidget(Button.builder(ModText.text("screen.diplomacy_confirmation.no"),b->onClose())
                .bounds(cx+6,cy+22,100,22).build());}
    @Override public void render(GuiGraphics g,int mx,int my,float pt){renderBackground(g);int cx=width/2,cy=height/2;
        g.fill(cx-190,cy-70,cx+190,cy+58,0xE8121720);g.drawCenteredString(font,title,cx,cy-54,0xFFFFFF);
        if(source!=null)g.drawCenteredString(font,ModText.text(accept?"message.diplomacy.confirm_accept":"message.diplomacy.confirm_reject",
                source.displayComponent(),ModText.text("relation."+relation.name().toLowerCase(java.util.Locale.ROOT))),cx,cy-22,accept?0x62DF8B:0xFF6666);
        super.render(g,mx,my,pt);}
    @Override public boolean isPauseScreen(){return false;}
}
