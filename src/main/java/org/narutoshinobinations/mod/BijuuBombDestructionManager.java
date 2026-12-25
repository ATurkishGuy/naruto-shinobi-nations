package org.narutoshinobinations.mod;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ExplosionEvent;

/** Filled sphere, resolved synchronously on the server. */
public final class BijuuBombDestructionManager {
    private BijuuBombDestructionManager() {}
    private static final class Profile { long loadNs,protectedChunks,emptySections; }
    /** Keep legacy vanilla damage at its original power, but constrain both affected lists to the new range. */
    public static void detonateLegacy(ServerLevel level,Vec3 center,float originalPower,Entity owner) {
        double radius=originalPower*.5;
        var interaction=net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(level,owner)
                ? (level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOB_EXPLOSION_DROP_DECAY)
                    ? Explosion.BlockInteraction.DESTROY_WITH_DECAY : Explosion.BlockInteraction.DESTROY)
                : Explosion.BlockInteraction.KEEP;
        Explosion explosion=new Explosion(level,owner,center.x,center.y,center.z,originalPower,false,interaction);
        if(MinecraftForge.EVENT_BUS.post(new ExplosionEvent.Start(level,explosion))) return;
        java.util.function.Consumer<ExplosionEvent.Detonate> constrain=event->{
            if(event.getExplosion()!=explosion) return;
            event.getAffectedBlocks().removeIf(pos->pos.getCenter().distanceToSqr(center)>radius*radius);
            // Vanilla entity range is twice explosion power; half that range is originalPower.
            event.getAffectedEntities().removeIf(entity->entity.position().distanceToSqr(center)>originalPower*originalPower);
        };
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,false,
                ExplosionEvent.Detonate.class,constrain);
        try { explosion.explode(); }
        finally {MinecraftForge.EVENT_BUS.unregister(constrain);}
        explosion.finalizeExplosion(false);
        if(interaction==Explosion.BlockInteraction.KEEP) explosion.clearToBlow();
        for(var player:level.players()) if(player.distanceToSqr(center)<4096)
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundExplodePacket(
                    center.x,center.y,center.z,(float)radius,explosion.getToBlow(),explosion.getHitPlayers().get(player)));
    }
    /** Runs of adjacent X positions keep a large filled sphere from allocating a long per block. */
    private static final class PackedBlocks extends AbstractList<BlockPos> {
        LongArrayList starts=new LongArrayList();
        it.unimi.dsi.fastutil.ints.IntArrayList ends=new it.unimi.dsi.fastutil.ints.IntArrayList();
        int count;
        public int size() { return count; }
        private int row(int index) {
            java.util.Objects.checkIndex(index,count);
            int low=0,high=ends.size()-1;
            while(low<high) { int mid=(low+high)>>>1; if(ends.getInt(mid)<=index) low=mid+1; else high=mid; }
            return low;
        }
        public BlockPos get(int index) {
            int r=row(index),before=r==0?0:ends.getInt(r-1);
            return BlockPos.of(starts.getLong(r)+((long)(index-before)<<38));
        }
        void append(long packed) {
            int r=starts.size()-1;
            if(r>=0) {
                int length=count-(r==0?0:ends.getInt(r-1));
                if(packed==starts.getLong(r)+((long)length<<38)) {
                    ends.set(r,++count); return;
                }
            }
            starts.add(packed); ends.add(++count);
        }
        public boolean add(BlockPos pos) { append(pos.asLong()); return true; }
        public void clear() { starts.clear();ends.clear();count=0; }
        private void replace(PackedBlocks result) { starts=result.starts;ends=result.ends;count=result.count; }
        public BlockPos set(int i,BlockPos pos) {
            BlockPos old=get(i);PackedBlocks result=new PackedBlocks();int index=0;
            for(BlockPos p:this) result.append((index++==i?pos:p).asLong());
            replace(result);return old;
        }
        public BlockPos remove(int i) {
            BlockPos old=get(i);PackedBlocks result=new PackedBlocks();int index=0;
            for(BlockPos p:this) if(index++!=i) result.append(p.asLong());
            replace(result);return old;
        }
        public void add(int i,BlockPos pos) {
            if(i==count) {add(pos);return;}
            java.util.Objects.checkIndex(i,count);
            PackedBlocks result=new PackedBlocks();int index=0;
            for(BlockPos p:this) { if(index++==i) result.append(pos.asLong());result.append(p.asLong()); }
            replace(result);
        }
        public java.util.Iterator<BlockPos> iterator() {
            return new java.util.Iterator<>() {
                int index,r,before;
                public boolean hasNext() {return index<count;}
                public BlockPos next() {
                    if(!hasNext()) throw new java.util.NoSuchElementException();
                    while(index>=ends.getInt(r)) {before=ends.getInt(r++);}
                    return BlockPos.of(starts.getLong(r)+((long)(index++-before)<<38));
                }
                public void remove() { if(index==0) throw new IllegalStateException();PackedBlocks.this.remove(--index);r=0;before=0; }
            };
        }
        public boolean removeIf(Predicate<? super BlockPos> test) {
            PackedBlocks result=new PackedBlocks();
            for(BlockPos p:this) if(!test.test(p)) result.append(p.asLong());
            boolean changed=result.count!=count;
            if(changed) replace(result);return changed;
        }
    }
    public static void detonateInstant(ServerLevel level, Vec3 center, double radius, float damage, Entity owner) {
        detonateInstant(level,center,radius,damage,owner,1.0);
    }
    public static void detonateInstant(ServerLevel level, Vec3 center, double radius, float damage, Entity owner, double strength) {
        long started=System.nanoTime();
        PackedBlocks blocks=new PackedBlocks();
        Explosion explosion=new Explosion(level,owner,center.x,center.y,center.z,(float)radius,false,Explosion.BlockInteraction.DESTROY) {
            @Override public List<BlockPos> getToBlow() { return blocks; }
        };
        if(MinecraftForge.EVENT_BUS.post(new ExplosionEvent.Start(level,explosion))) return;
        Profile profile=new Profile();
        long scanStart=System.nanoTime();
        collect(level,center,radius,blocks,ShinobiTerrainProtection.bombGuard(level),profile);
        long scanEnd=System.nanoTime();
        List<Entity> entities=new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,new AABB(center,center).inflate(radius),
                e->e.isAlive() && e!=owner));
        MinecraftForge.EVENT_BUS.post(new ExplosionEvent.Detonate(level,explosion,entities));
        var vanillaSource=level.damageSources().explosion(owner,owner);
        var source=new net.minecraft.world.damagesource.DamageSource(vanillaSource.typeHolder(),owner,owner,center);
        if(damage>0) for(Entity entity:entities) {   // Deidara's clay breaks blocks here and hurts on its own (damage 0)
            if(!(entity instanceof LivingEntity victim) || !victim.isAlive() || entity==owner
                    || owner!=null && VillageAffiliation.areProtectedAllies(level,owner,victim)) continue;
            double distance=victim.position().distanceTo(center);
            if(distance>radius) continue;
            double falloff=Math.max(.1,1-distance/radius);
            boolean hurt=victim instanceof net.minecraft.server.level.ServerPlayer p && SusanooManager.withstandsBomb(p,damage)
                    ? NinjutsuPower.plain(()->SusanooManager.takeBomb(p,source,damage,falloff)) : NinjutsuPower.plain(()->victim.hurt(source,(float)(damage*falloff)));
            if(!hurt) continue;
            Vec3 away=victim.position().subtract(center);
            if(away.lengthSqr()>.0001) {
                Vec3 push=away.normalize().scale((4.1*falloff+.45)*strength);
                victim.push(push.x,Math.max(.35*strength,push.y+.45*strength),push.z);
                victim.hurtMarked=true;
            }
        }
        long damageEnd=System.nanoTime(),changed=0,updateNs=0;
        var guard=ShinobiTerrainProtection.bombGuard(level);
        var protectedPosition=guard.positionFilter();
        LevelChunk cached=null;long cachedKey=Long.MIN_VALUE;
        for(BlockPos pos:blocks) {
            if(pos.getCenter().distanceToSqr(center)>radius*radius) continue;
            long key=net.minecraft.world.level.ChunkPos.asLong(pos.getX()>>4,pos.getZ()>>4);
            if(protectedPosition.test(pos)) continue;
            if(cachedKey!=key) { cached=level.getChunk(pos.getX()>>4,pos.getZ()>>4);cachedKey=key; }
            BlockState state=cached.getBlockState(pos);
            if(!state.isAir() && breakable(level,state,pos)
                    && cached.setBlockState(pos,Blocks.AIR.defaultBlockState(),false)!=null) {
                changed++;
                level.onBlockStateChange(pos,state,Blocks.AIR.defaultBlockState());
                long updateStart=System.nanoTime();
                // LevelChunk.setBlockState already schedules the necessary light updates.
                // Vanilla accumulates these into one section-update packet, rather than one packet per block.
                level.getChunkSource().blockChanged(pos);
                updateNs+=System.nanoTime()-updateStart;
            }
        }
        long ended=System.nanoTime();
        NarutoShinobiNationsMod.LOGGER.info("Bijuu sphere radius={} blocks={} loadMs={} scanMs={} entityMs={} blockMs={} updateEnqueueMs={} protectedChunks={} emptySections={} synchronousMs={}",
                radius,changed,profile.loadNs/1000000L,(scanEnd-scanStart-profile.loadNs)/1000000L,
                (damageEnd-scanEnd)/1000000L,(ended-damageEnd-updateNs)/1000000L,updateNs/1000000L,
                profile.protectedChunks,profile.emptySections,(ended-started)/1000000L);
    }
    private static void collect(ServerLevel level,Vec3 center,double radius,PackedBlocks result,ShinobiTerrainProtection.BombGuard guard,Profile profile) {
        double squared=radius*radius;
        int minX=(int)Math.floor(center.x-radius),maxX=(int)Math.floor(center.x+radius);
        int minZ=(int)Math.floor(center.z-radius),maxZ=(int)Math.floor(center.z+radius);
        int minY=Math.max(level.getMinBuildHeight(),(int)Math.floor(center.y-radius));
        int maxY=Math.min(level.getMaxBuildHeight()-1,(int)Math.floor(center.y+radius));
        if(minY>maxY) return;
        BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
        for(int cx=minX>>4;cx<=maxX>>4;cx++) for(int cz=minZ>>4;cz<=maxZ>>4;cz++) {
            double nearX=Math.max(cx*16+.5,Math.min(cx*16+15.5,center.x));
            double nearZ=Math.max(cz*16+.5,Math.min(cz*16+15.5,center.z));
            if((nearX-center.x)*(nearX-center.x)+(nearZ-center.z)*(nearZ-center.z)>squared) continue;
            if(guard.chunks().test(net.minecraft.world.level.ChunkPos.asLong(cx,cz))) {profile.protectedChunks++;continue;}
            long loadStart=System.nanoTime();
            LevelChunk chunk=level.getChunk(cx,cz);
            profile.loadNs+=System.nanoTime()-loadStart;
            for(int sy=minY>>4;sy<=maxY>>4;sy++) {
                LevelChunkSection section=chunk.getSection(chunk.getSectionIndex(sy<<4));
                if(section.hasOnlyAir()) {profile.emptySections++;continue;}
                for(int y=Math.max(minY,sy<<4);y<=Math.min(maxY,(sy<<4)+15);y++)
                    for(int z=Math.max(minZ,cz<<4);z<=Math.min(maxZ,(cz<<4)+15);z++) {
                        double dy=y+.5-center.y,dz=z+.5-center.z,remaining=squared-dy*dy-dz*dz;
                        if(remaining<0) continue;
                        double span=Math.sqrt(remaining);
                        int left=Math.max(Math.max(minX,cx<<4),(int)Math.ceil(center.x-span-.5));
                        int right=Math.min(Math.min(maxX,(cx<<4)+15),(int)Math.floor(center.x+span-.5));
                        for(int x=left;x<=right;x++) {
                            BlockState state=section.getBlockState(x&15,y&15,z&15);
                            if(state.isAir()) continue;
                            pos.set(x,y,z);
                            if(!guard.protectsPartial(pos) && breakable(level,state,pos)) result.append(pos.asLong());
                        }
                    }
            }
        }
    }
    static boolean breakable(ServerLevel level,BlockState state,BlockPos pos) {
        return !state.is(Blocks.BEDROCK) && !state.is(Blocks.BARRIER) && !state.is(Blocks.COMMAND_BLOCK)
                && !state.is(Blocks.CHAIN_COMMAND_BLOCK) && !state.is(Blocks.REPEATING_COMMAND_BLOCK)
                && !state.is(Blocks.STRUCTURE_BLOCK) && !state.is(Blocks.JIGSAW) && state.getDestroySpeed(level,pos)>=0;
    }
}
