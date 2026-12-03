package org.narutoshinobinations.mod;

import java.util.HashSet;
import java.util.Set;

/** Dependency-free regression runner, also executable without a Minecraft client. */
public final class VillageLandRegressionTest {
    private static void check(boolean value,String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        Set<Long> selection=new HashSet<>(Set.of(VillageLandRules.pack(-70,-180)));
        VillageLandSelection.rectangle(selection,-70,-68,-180,-180,false);
        check(selection.size()==3,"Overlapping drag must add chunks, not silently erase the selection");
        VillageLandSelection.rectangle(selection,-69,-69,-180,-180,true);
        check(selection.equals(Set.of(VillageLandRules.pack(-70,-180),VillageLandRules.pack(-68,-180))),
                "Explicit removal must affect only the rectangle");
        VillageLandSelection.rectangle(selection,-70,-68,-180,-180,false);
        check(selection.size()==3,"Repeated additive drag must be idempotent");
        check(VillageLandRules.connected(Set.of(VillageLandRules.pack(-70,-180)),
                Set.of(VillageLandRules.pack(-69,-180),VillageLandRules.pack(-68,-180)),VillageLandRules.pack(-70,-180)),
                "Connected batch should reach the center");
        check(!VillageLandRules.connected(Set.of(VillageLandRules.pack(-70,-180)),
                Set.of(VillageLandRules.pack(-69,-179)),VillageLandRules.pack(-70,-180)),
                "Diagonal contact must not count as an edge");
        var preview=VillageLandPreview.of(selection,Set.of(VillageLandRules.pack(-70,-180)),Set.of());
        check(preview.ryoCost()==64,"Only two new chunks should be charged");
        long center=VillageLandRules.pack(-70,-180),next=VillageLandRules.pack(-69,-180);
        check(VillageLandRules.purchaseProblem(Set.of(center),Set.of(center,next),center,p->p==center).equals("ok"),
                "Own land in a mixed selection must not be treated as occupied");
        check(VillageLandRules.purchaseProblem(Set.of(center),Set.of(center),center,p->true).equals("already_owned"),
                "Duplicate purchase must be a no-op");
        check(VillageLandRules.purchaseProblem(Set.of(center),Set.of(next),center,p->true).equals("occupied"),
                "Foreign or reserved land must block the entire transaction");
        check(VillageLandRules.purchaseProblem(Set.of(),Set.of(center,next),null,p->false).equals("first_center"),
                "New villages must select one center before expanding");
        check(VillageLandRules.purchaseProblem(Set.of(center),Set.of(VillageLandRules.pack(-69,-179)),center,p->false)
                .equals("disconnected"),"Preview must explain diagonal rejection");
        check(VillageLandRules.purchaseProblem(Set.of(),Set.of(VillageLandRules.pack(160,-1)),null,p->false)
                .equals("occupied"),"Map boundary must apply before any transaction");
        Set<Long> full=new HashSet<>();
        for(int x=-96;x<-64;x++) for(int z=-192;z<-140;z++) full.add(VillageLandRules.pack(x,z));
        check(VillageLandRules.purchaseProblem(full,Set.of(VillageLandRules.pack(-64,-192)),center,p->false)
                .equals("limit"),"1664 owned chunks must reject any further purchase");
        for(int height:new int[]{210,220,240,300,470,650}) {
            var layout=VillageLandUiLayout.squad(height);
            check(layout.rosterLabel()>=52+4*layout.rankStep()+layout.rankHeight(),"Rank rows must not cover roster label");
            check(layout.rosterLabel()+9<=height-82,"Roster label must not cover Buy Land");
            check(layout.rosterHeight()==0 || layout.rosterTop()+layout.rosterHeight()<=height-90,
                    "Roster buttons must end above land actions");
        }
        Set<Long> huge=new HashSet<>();
        VillageLandSelection.rectangle(huge,-1000,1000,-1000,1000,false);
        check(huge.size()==8192,"Large rectangle selection must be bounded");
        VillageLandSelection.rectangle(huge,-1000,1000,-1000,1000,true);
        check(huge.isEmpty(),"Large removal must finish without iterating all map chunks");
        System.out.println("Village land regression checks passed");
    }
}
