package org.narutoshinobinations.mod;

import java.util.Set;

/** Shared, bounded rectangle selection without client or world dependencies. */
public final class VillageLandSelection {
    private VillageLandSelection() {}

    public static void rectangle(Set<Long> selected, int minX, int maxX, int minZ, int maxZ,
                                 boolean remove) {
        if (remove) {
            selected.removeIf(p -> VillageLandRules.x(p)>=minX && VillageLandRules.x(p)<=maxX
                    && VillageLandRules.z(p)>=minZ && VillageLandRules.z(p)<=maxZ);
            return;
        }
        for (int x=minX; x<=maxX; x++) for (int z=minZ; z<=maxZ; z++) {
            if (selected.size()>=8192) return;
            long chunk=VillageLandRules.pack(x,z);
            selected.add(chunk);
        }
    }
}
