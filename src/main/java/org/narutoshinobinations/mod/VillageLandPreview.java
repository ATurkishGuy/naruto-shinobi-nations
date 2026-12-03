package org.narutoshinobinations.mod;

import java.util.Set;

/** Advisory client counts; the server repeats all validation before payment. */
public record VillageLandPreview(int owned,int newChunks,int removable,int locked,int skippedRemoval) {
    public static VillageLandPreview of(Set<Long> selected,Set<Long> owned,Set<Long> releasable) {
        int existing=0,remove=0;
        for(long chunk:selected) {if(owned.contains(chunk)) existing++;if(releasable.contains(chunk)) remove++;}
        return new VillageLandPreview(existing,selected.size()-existing,remove,existing-remove,selected.size()-existing);
    }
    public int ryoCost() {return newChunks*32;}
}
