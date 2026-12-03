package org.narutoshinobinations.mod;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;

/** Fair per-level block work; never a radius-cubed explosion on the server tick. */
public final class AvatarImpactQueue {
    private record Work(ServerPlayer player,long expires,ArrayDeque<BlockPos> positions){}
    private static final Map<ServerLevel,ArrayDeque<Work>> QUEUES=new IdentityHashMap<>();
    private static final Map<ServerLevel,ArrayDeque<Crater>> CRATERS=new IdentityHashMap<>();
    /** Dive craters: per tick at most this many positions looked at and this many blocks removed, per level. */
    static final int CRATER_EXAMINE_PER_TICK=4096,CRATER_REMOVE_PER_TICK=512;
    private static final Map<UUID,Long> LAST_ACTION=new HashMap<>();
    private AvatarImpactQueue(){}
    public static void enqueue(ServerLevel level,ServerPlayer owner,Vec3 center,int radius,long actionId){
        if(Objects.equals(LAST_ACTION.get(owner.getUUID()),actionId))return;
        LAST_ACTION.put(owner.getUUID(),actionId);
        var queue=QUEUES.computeIfAbsent(level,l->new ArrayDeque<>());
        int pending=queue.stream().mapToInt(w->w.positions.size()).sum();
        if(pending>=4096)return;
        radius=Math.max(0,Math.min(5,radius));BlockPos origin=BlockPos.containing(center);
        var candidates=new ArrayList<BlockPos>();
        for(int x=-radius;x<=radius;x++)for(int y=-radius;y<=radius;y++)for(int z=-radius;z<=radius;z++)
            if(x*x+y*y+z*z<=radius*radius){BlockPos pos=origin.offset(x,y,z);if(allowed(level,pos))candidates.add(pos);}
        candidates.sort(Comparator.comparingDouble(p->p.distSqr(origin)));
        int count=Math.min(Math.min(512,4096-pending),candidates.size());
        if(count>0)queue.add(new Work(owner,level.getGameTime()+40,new ArrayDeque<>(candidates.subList(0,count))));
    }
    /**
     * A bowl (depth R/3) plus a dome above it (R/2) that clears trees and hills, carved column by column from the
     * centre outwards. Positions are generated lazily, so a 48-block crater never builds a list on the server tick.
     */
    public static void crater(ServerLevel level,ServerPlayer owner,Vec3 center,int radius,long actionId){
        if(Objects.equals(LAST_ACTION.get(owner.getUUID()),actionId))return;
        LAST_ACTION.put(owner.getUUID(),actionId);
        radius=Math.max(1,Math.min(48,radius));
        var columns=new ArrayList<int[]>();
        for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++)if(x*x+z*z<=radius*radius)columns.add(new int[]{x,z});
        columns.sort(Comparator.comparingInt(c->c[0]*c[0]+c[1]*c[1]));
        int depth=Math.max(2,radius/3),dome=radius/2;
        long volume=(long)columns.size()*(depth+dome);
        CRATERS.computeIfAbsent(level,l->new ArrayDeque<>()).add(new Crater(owner,level.getGameTime()+60+volume/1024,
                BlockPos.containing(center),radius,depth,dome,columns));
    }
    private static final class Crater{
        final ServerPlayer player;final long expires;final BlockPos origin;final int radius,depth,dome;final List<int[]> columns;
        int column=-1,y,bottom;
        Crater(ServerPlayer player,long expires,BlockPos origin,int radius,int depth,int dome,List<int[]> columns){
            this.player=player;this.expires=expires;this.origin=origin;this.radius=radius;this.depth=depth;this.dome=dome;this.columns=columns;
        }
        /** Next position top-down in the current column, moving outwards; null when done. */
        BlockPos next(){
            while(column<0||y<bottom){
                if(++column>=columns.size())return null;
                int[] c=columns.get(column);double f=Math.sqrt(Math.max(0,1-(c[0]*c[0]+c[1]*c[1])/(double)(radius*radius)));
                y=(int)Math.round(dome*f);bottom=-(int)Math.round(depth*f);
            }
            int[] c=columns.get(column);return origin.offset(c[0],y--,c[1]);
        }
    }
    static boolean allowed(ServerLevel level,BlockPos pos){
        if(!level.hasChunkAt(pos)||!ShinobiTerrainProtection.canDamage(level,pos))return false;
        var state=level.getBlockState(pos);
        return !state.isAir()&&state.getFluidState().isEmpty()&&!state.hasBlockEntity()&&state.getDestroySpeed(level,pos)>=0;
    }
    public static void tick(ServerLevel level){
        tickCraters(level);
        var queue=QUEUES.get(level);if(queue==null)return;
        int examined=0;
        while(!queue.isEmpty()&&examined<128){
            Work w=queue.remove();ServerPlayer p=w.player;
            if(p.level()!=level||!p.isAlive()||p.isRemoved()||w.expires<level.getGameTime()||!AvatarCombatManager.eligible(p))continue;
            int slice=Math.min(16,128-examined);
            while(slice-->0&&!w.positions.isEmpty()){
                BlockPos pos=w.positions.remove();examined++;
                if(allowed(level,pos)&&ForgeHooks.onBlockBreakEvent(level,p.gameMode.getGameModeForPlayer(),p,pos)!=-1)
                    level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
            }
            if(!w.positions.isEmpty())queue.add(w);
        }
        if(queue.isEmpty())QUEUES.remove(level);
    }
    private static void tickCraters(ServerLevel level){
        var craters=CRATERS.get(level);if(craters==null)return;
        int examined=0,removed=0;
        while(!craters.isEmpty()&&examined<CRATER_EXAMINE_PER_TICK&&removed<CRATER_REMOVE_PER_TICK){
            Crater c=craters.remove();ServerPlayer p=c.player;
            if(p.level()!=level||!p.isAlive()||p.isRemoved()||c.expires<level.getGameTime()||!AvatarCombatManager.eligible(p))continue;
            int slice=Math.min(1024,CRATER_EXAMINE_PER_TICK-examined);BlockPos pos=null;
            while(slice-->0&&removed<CRATER_REMOVE_PER_TICK&&(pos=c.next())!=null){
                examined++;
                // Flag 2: client update without neighbour cascades, like the True Hands shatter.
                if(allowed(level,pos)&&ForgeHooks.onBlockBreakEvent(level,p.gameMode.getGameModeForPlayer(),p,pos)!=-1
                        &&level.setBlock(pos,Blocks.AIR.defaultBlockState(),2))removed++;
            }
            if(pos!=null)craters.add(c);
        }
        if(craters.isEmpty())CRATERS.remove(level);
    }
    public static void clear(UUID owner){
        for(var q:QUEUES.values())q.removeIf(w->w.player.getUUID().equals(owner));
        for(var q:CRATERS.values())q.removeIf(c->c.player.getUUID().equals(owner));
        LAST_ACTION.remove(owner);
    }
    public static void stop(){QUEUES.clear();CRATERS.clear();LAST_ACTION.clear();}
}
