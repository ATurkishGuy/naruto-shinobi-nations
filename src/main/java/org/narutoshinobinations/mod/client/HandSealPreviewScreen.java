package org.narutoshinobinations.mod.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.HandSealStep;

/** Large preview independent of the compact step editor; returning retains the unsaved draft. */
public final class HandSealPreviewScreen extends Screen {
    private final List<HandSealStep> steps;
    private final Runnable back;
    private long start;
    public HandSealPreviewScreen(List<HandSealStep> steps,Runnable back){
        super(HandSealSettingsScreen.text("preview"));this.steps=List.copyOf(steps);this.back=back;
    }
    @Override protected void init(){
        start=System.currentTimeMillis();
        addRenderableWidget(Button.builder(HandSealSettingsScreen.text("preview"),b->start=System.currentTimeMillis())
                .bounds(width/2-104,height-32,100,20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b->onClose())
                .bounds(width/2+4,height-32,100,20).build());
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){
        renderBackground(g);AdminPanelScreen.frame(g,8,8,width-16,height-16);
        g.drawCenteredString(font,title,width/2,18,0x68E4EC);
        long elapsed=System.currentTimeMillis()-start;
        HandSealStep showing=null;int index=0;
        for(int i=0;i<steps.size();i++){
            var step=steps.get(i);int ms=step.ticks()*50;
            if(ms>0){showing=step;index=i;if(elapsed<ms)break;elapsed-=ms;}
        }
        if(showing!=null){
            g.drawCenteredString(font,Component.literal((index+1)+" / "+steps.size()+" — ")
                    .append(HandSealSettingsScreen.text("seal."+showing.seal())),width/2,34,0xFFFFFF);
            HandSealVisuals.renderSettingsPreview(g,20,52,width-40,Math.max(20,height-96),showing.seal(),showing.durationMs(),(int)Math.min(Integer.MAX_VALUE,elapsed),partial);
        }
        super.render(g,mouseX,mouseY,partial);
    }
    @Override public void onClose(){back.run();}
    @Override public boolean isPauseScreen(){return false;}
}
