package org.narutoshinobinations.mod;

import java.util.*;

/** Pure chunk-grid validation; no chunk loading or generation. */
public final class VillageLandRules {
    public static final int LIMIT = 1664;
    private VillageLandRules() {}
    public static long pack(int x,int z) { return (x & 0xffffffffL) | ((z & 0xffffffffL) << 32); }
    public static int x(long p) { return (int)p; }
    public static int z(long p) { return (int)(p >> 32); }
    public static boolean withinMap(long p) { return x(p)>=-96 && x(p)<=159 && z(p)>=-192 && z(p)<=-1; }
    public static long[] neighbors(long p) {
        return new long[]{pack(x(p)-1,z(p)),pack(x(p)+1,z(p)),pack(x(p),z(p)-1),pack(x(p),z(p)+1)};
    }
    /** Client preview and server transaction use identical geometry and limit rules. */
    public static String purchaseProblem(Set<Long> existing,Set<Long> selected,Long center,
                                         java.util.function.LongPredicate unavailable) {
        if(selected.isEmpty() || selected.size()>LIMIT) return "selection";
        Set<Long> additions=new HashSet<>(selected);additions.removeAll(existing);
        if(additions.isEmpty()) return "already_owned";
        if(existing.size()+additions.size()>LIMIT) return "limit";
        for(long p:additions) if(!withinMap(p) || unavailable.test(p)) return "occupied";
        if(center==null) {
            if(additions.size()!=1) return "first_center";
            center=additions.iterator().next();
        }
        return connected(existing,additions,center)?"ok":"disconnected";
    }
    public static boolean connected(Set<Long> existing,Set<Long> additions,long center) {
        Set<Long> all=new HashSet<>(existing); all.addAll(additions);
        if(!all.contains(center)) return false;
        Set<Long> visited=new HashSet<>(); ArrayDeque<Long> queue=new ArrayDeque<>();
        visited.add(center); queue.add(center);
        while(!queue.isEmpty()) for(long n:neighbors(queue.removeFirst()))
            if(all.contains(n) && visited.add(n)) queue.addLast(n);
        return visited.size()==all.size();
    }
}
