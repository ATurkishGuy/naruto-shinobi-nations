package org.narutoshinobinations.mod;

import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/** Server-authoritative six-orb sessions. No orb items or duplicate inventory copies. */
@Mod.EventBusSubscriber(modid=NarutoShinobiNationsMod.MOD_ID)
public final class JuubiOrbManager {
    private static final Map<UUID,Session> SESSIONS=new HashMap<>();
    private static final Map<UUID,Integer> RODS=new HashMap<>();
    private static final Map<UUID,LivingEntity> AFFECTED=new HashMap<>();
    private static final Map<UUID,Hold> HOLDS=new HashMap<>();
    private record Extraction(UUID target,float amount) {}
    private static final ThreadLocal<Extraction> EXTRACTION=new ThreadLocal<>();
    private static final UUID SLOW_ID=UUID.fromString("92ae538f-41bb-4d71-a1aa-9a2c97b08006");
    private static final class Session {
        final JuubiOrbEntity[] orbs=new JuubiOrbEntity[6];
        boolean defense, blocking;
        boolean oldMayFly, oldFlying, flightEnabled;
        float strafe,forward; boolean up,down;
        long controlsAt,blockAt,blockStarted,shieldDisabledUntil;
    }
    private static final class Hold { int ticks; boolean used; long lastKeepAlive; }
    public static boolean active(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && (OtsutsukiTechniques.sixPaths(p) || PlayerBijuuData.type(p)==BijuuType.JUUBI
                && PlayerBijuuData.activeStage(p)==5 && BijuuManager.isControlledForm(p));
    }
    public static boolean isManaged(JuubiOrbEntity orb) {
        var s=SESSIONS.get(orb.ownerId());
        return s!=null && orb.index()>=0 && orb.index()<6 && s.orbs[orb.index()]==orb;
    }
    public static int rods(LivingEntity target) { return RODS.getOrDefault(target.getUUID(),0); }
    public static double factor(LivingEntity target) { return JuubiOrbRules.remainingFactor(rods(target)); }
    public static int capacity(ServerPlayer p,int base) { return (int)Math.floor(base*factor(p)); }
    private static boolean nearby(ServerPlayer p,JuubiOrbEntity o) {
        return JuubiOrbRules.inRange(p.distanceToSqr(o),p.level()==o.level());
    }
    private static JuubiOrbEntity first(Session s,int state) {
        for(var o:s.orbs) if(o!=null && o.state()==state) return o;
        return null;
    }
    private static int defenseCount(Session s) {
        int n=0; for(var o:s.orbs) if(o!=null && o.state()==JuubiOrbEntity.DEFENSE) n++; return n;
    }
    private static void create(ServerPlayer p) {
        var s=new Session(); SESSIONS.put(p.getUUID(),s);
        for(int i=0;i<6;i++) {
            var o=new JuubiOrbEntity(ModEntities.JUUBI_ORB.get(),p.level());
            o.initialize(p.getUUID(),i); o.setPos(p.position().add(0,1,0)); s.orbs[i]=o;
            p.serverLevel().addFreshEntity(o);
        }
    }
    public static void action(ServerPlayer p,ServerboundJuubiOrbPacket packet) {
        // Extraction belongs to any pierced player, not just Juubi hosts.
        if(packet.action()==7) {
            if(packet.up()) {
                var h=HOLDS.get(p.getUUID());
                if(h==null && rods(p)>0) { h=new Hold(); HOLDS.put(p.getUUID(),h); }
                if(h!=null) h.lastKeepAlive=p.serverLevel().getGameTime();
            } else HOLDS.remove(p.getUUID());
            return;
        }
        var s=SESSIONS.get(p.getUUID());
        if(s==null || !active(p)) return;
        switch(packet.action()) {
            case 0 -> {
                int i=packet.index(); if(i<0 || i>=6) return;
                var o=s.orbs[i]; if(o==null || !nearby(p,o)) return;
                if(o.state()==JuubiOrbEntity.BACK) {
                    for(var other:s.orbs) if(other.state()==JuubiOrbEntity.HAND || other.state()==JuubiOrbEntity.SHIELD) recall(p,s,other,true);
                    o.state(JuubiOrbEntity.HAND); s.blocking=false;
                } else recall(p,s,o,true);
            }
            case 1 -> {
                s.defense=!s.defense;
                for(var o:s.orbs) {
                    if(s.defense && o.state()==JuubiOrbEntity.BACK) o.state(JuubiOrbEntity.DEFENSE);
                    else if(!s.defense && o.state()==JuubiOrbEntity.DEFENSE) o.state(JuubiOrbEntity.BACK);
                }
                if(defenseCount(s)==0) s.defense=false;
            }
            case 2 -> {
                var o=first(s,JuubiOrbEntity.PLATFORM);
                if(o!=null) { recall(p,s,o,true); restoreFlight(p,s); }
                else if((o=first(s,JuubiOrbEntity.BACK))!=null) { o.state(JuubiOrbEntity.PLATFORM); enableFlight(p,s); }
            }
            case 3 -> {
                if(!(p.getMainHandItem().getItem() instanceof JuubiOrbItem)) return;
                var o=first(s,JuubiOrbEntity.HAND);
                if(o!=null) o.state(JuubiOrbEntity.SHIELD);
                else if((o=first(s,JuubiOrbEntity.SHIELD))!=null) o.state(JuubiOrbEntity.HAND);
                s.blocking=false;
            }
            case 4 -> {
                if(!p.getMainHandItem().is(ModItems.JUUBI_ORB_ROD.get())) return;
                var o=first(s,JuubiOrbEntity.HAND);
                if(o==null) return;
                o.state(JuubiOrbEntity.FLYING); o.launch=p.getEyePosition(); o.setPos(o.launch);
                o.setDeltaMovement(p.getLookAngle().scale(3.5)); o.wasOutside=false; o.actualHit=0;
            }
            case 5 -> {
                if(!p.getMainHandItem().is(ModItems.JUUBI_ORB_ROD.get())) return;
                if(first(s,JuubiOrbEntity.HAND)==null) return;
                var hit=ray(p,p.position().add(0,p.getEyeHeight(),0),p.getEyePosition().add(p.getLookAngle().scale(4.5)),null);
                if(hit!=null && hit.getEntity() instanceof LivingEntity target) {
                    target.hurt(p.damageSources().playerAttack(p),41);
                    p.swing(net.minecraft.world.InteractionHand.MAIN_HAND,true);
                }
            }
            case 6 -> {
                if(!Float.isFinite(packet.strafe()) || !Float.isFinite(packet.forward())) return;
                s.strafe=Math.max(-1,Math.min(1,packet.strafe())); s.forward=Math.max(-1,Math.min(1,packet.forward()));
                s.up=packet.up(); s.down=packet.down(); s.controlsAt=p.serverLevel().getGameTime();
                if(first(s,JuubiOrbEntity.SHIELD)!=null) {
                    boolean blocking=packet.index()==1 && p.getMainHandItem().is(ModItems.JUUBI_ORB_SHIELD.get());
                    if(blocking && !s.blocking) s.blockStarted=s.controlsAt;
                    s.blocking=blocking;s.blockAt=s.controlsAt;
                }
            }
            default -> {}
        }
        sync(p,s);
    }
    private static EntityHitResult ray(ServerPlayer p,Vec3 start,Vec3 end,JuubiOrbEntity projectile) {
        var level=p.serverLevel();
        Entity source=projectile==null?p:projectile;
        var block=level.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,source));
        if(block.getType()!=HitResult.Type.MISS) end=block.getLocation();
        return ProjectileUtil.getEntityHitResult(level,source,start,end,
                new AABB(start,end).inflate(1),
                e->e instanceof LivingEntity l && l.isAlive() && e!=p
                        && !VillageAffiliation.areProtectedAllies(level,p,l),.15f);
    }
    private static void extract(JuubiOrbEntity o,boolean damage) {
        if(o.state()!=JuubiOrbEntity.STUCK) return;
        var target=attachedTarget(o);
        o.target(-1);
        if(target instanceof LivingEntity living && damage && living.isAlive()) {
            float cost=JuubiOrbRules.extractionDamage(o.actualHit);
            int previousInvulnerability=living.invulnerableTime;
            float absorption=living.getAbsorptionAmount();
            var hurtAccess=(org.narutoshinobinations.mod.mixin.JuubiOrbLivingAccess)living;
            float previousHurt=hurtAccess.juubiOrbLastHurt();
            EXTRACTION.set(new Extraction(living.getUUID(),cost));
            try {
                living.invulnerableTime=0;
                living.setAbsorptionAmount(0);
                // An extraction cost, not a second armored attack. Preserve the recorded half-hit.
                living.hurt(living.damageSources().genericKill(),cost);
            } finally {
                living.invulnerableTime=previousInvulnerability;
                hurtAccess.juubiOrbLastHurt(previousHurt);living.setAbsorptionAmount(absorption);
                EXTRACTION.remove();
            }
        }
        o.actualHit=0;
    }
    private static void recall(ServerPlayer p,Session s,JuubiOrbEntity o,boolean damage) {
        extract(o,damage);
        if(o.state()==JuubiOrbEntity.PLATFORM) restoreFlight(p,s);
        if(o.isRemoved() || o.level()!=p.level()) o=migrate(p,s,o);
        o.state(JuubiOrbEntity.BACK); o.target(-1); o.wasOutside=false;
        o.setDeltaMovement(Vec3.ZERO); o.setPos(p.position().add(0,1,0));
        if(defenseCount(s)==0) s.defense=false;
        s.blocking=false;
    }
    private static void enableFlight(ServerPlayer p,Session s) {
        if(s.flightEnabled) return;
        s.oldMayFly=p.getAbilities().mayfly; s.oldFlying=p.getAbilities().flying; s.flightEnabled=true;
        p.getAbilities().mayfly=true; p.getAbilities().flying=true; p.onUpdateAbilities();
    }
    private static void restoreFlight(ServerPlayer p,Session s) {
        if(!s.flightEnabled) return;
        p.getAbilities().mayfly=s.oldMayFly || p.isCreative() || p.isSpectator();
        p.getAbilities().flying=s.oldFlying && p.getAbilities().mayfly;
        s.flightEnabled=false; p.onUpdateAbilities();
    }
    private static void remove(UUID id,MinecraftServer server) {
        var s=SESSIONS.remove(id); if(s==null) return;
        var p=server.getPlayerList().getPlayer(id);
        if(p!=null) { restoreFlight(p,s); JuubiOrbEquipment.restore(p); }
        for(var o:s.orbs) if(o!=null) { extract(o,false); o.discard(); }
    }
    private static JuubiOrbEntity migrate(ServerPlayer p,Session s,JuubiOrbEntity old) {
        return migrateTo(p.serverLevel(),s,old);
    }
    private static Entity attachedTarget(JuubiOrbEntity o) {
        if(o.targetUuid!=null && o.level() instanceof ServerLevel level) {
            for(var world:level.getServer().getAllLevels()) {
                var target=world.getEntity(o.targetUuid);if(target!=null) return target;
            }
            return level.getServer().getPlayerList().getPlayer(o.targetUuid);
        }
        return o.level().getEntity(o.targetId());
    }
    private static JuubiOrbEntity migrateTo(ServerLevel level,Session s,JuubiOrbEntity old) {
        var o=new JuubiOrbEntity(ModEntities.JUUBI_ORB.get(),level);
        o.initialize(old.ownerId(),old.index());o.state(old.state());o.target(old.targetId());
        o.targetUuid=old.targetUuid;o.actualHit=old.actualHit;o.impactOffset=old.impactOffset;
        o.launch=old.launch;o.wasOutside=old.wasOutside;o.setPos(old.position());
        o.setYRot(old.getYRot());o.setXRot(old.getXRot());o.setDeltaMovement(old.getDeltaMovement());
        s.orbs[old.index()]=o;old.discard();level.addFreshEntity(o);return o;
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        var server=net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer(); if(server==null) return;
        for(var id:new ArrayList<>(SESSIONS.keySet())) {
            var p=server.getPlayerList().getPlayer(id); if(p==null || !active(p)) remove(id,server);
        }
        for(var p:server.getPlayerList().getPlayers()) if(active(p) && !SESSIONS.containsKey(p.getUUID())) create(p);
        for(var entry:SESSIONS.entrySet()) {
            var p=server.getPlayerList().getPlayer(entry.getKey()); var s=entry.getValue();
            tickSession(p,s);
        }
        rebuildDebuffs();
        for(var p:server.getPlayerList().getPlayers()) {
            var h=HOLDS.get(p.getUUID());
            if(h!=null) {
                if(p.serverLevel().getGameTime()-h.lastKeepAlive>10 || !p.isAlive()) HOLDS.remove(p.getUUID());
                else if(rods(p)>0 && !h.used && ++h.ticks>=20) {
                    outer: for(var s:SESSIONS.values()) for(var o:s.orbs)
                        if(o.state()==JuubiOrbEntity.STUCK && o.level()==p.level() && o.targetId()==p.getId()) {
                            extract(o,true); o.state(JuubiOrbEntity.GROUND);
                            o.setPos(p.position().add(0,.1,0)); o.setDeltaMovement(new Vec3(0,-.1,0));
                            h.used=true; break outer;
                        }
                    rebuildDebuffs();
                }
            }
            if(p.tickCount%2==0) sync(p,SESSIONS.get(p.getUUID()));
        }
    }
    private static void tickSession(ServerPlayer p,Session s) {
        long now=p.serverLevel().getGameTime();
        if(now-s.blockAt>10) s.blocking=false;
        var platform=first(s,JuubiOrbEntity.PLATFORM);
        if(platform!=null) {
            enableFlight(p,s); p.fallDistance=0;
            if(!p.getAbilities().flying) { p.getAbilities().flying=true;p.onUpdateAbilities(); }
            if(now-s.controlsAt<=10) {
                double radians=Math.toRadians(p.getYRot());
                double x=s.strafe*Math.cos(radians)-s.forward*Math.sin(radians);
                double z=s.forward*Math.cos(radians)+s.strafe*Math.sin(radians);
                double length=Math.max(1,Math.sqrt(x*x+z*z));
                double remaining=factor(p);
                double speed=Math.min(2.5*remaining,Math.max(.15*remaining,p.getAttributeValue(Attributes.MOVEMENT_SPEED)*3));
                p.setDeltaMovement(x/length*speed,((s.up?.35:0)-(s.down?.35:0))*remaining,z/length*speed);
                p.hurtMarked=true;
            } else { p.setDeltaMovement(Vec3.ZERO); p.hurtMarked=true; }
        }
        int count=defenseCount(s);
        for(int i=0;i<6;i++) {
            var o=s.orbs[i];
            if(o.state()==JuubiOrbEntity.STUCK) {
                var target=attachedTarget(o);
                if(target!=null && target.level() instanceof ServerLevel world && (o.level()!=world || o.isRemoved())) {
                    o=migrateTo(world,s,o);o.target(target.getId());o.setPos(target.position().add(o.impactOffset));
                }
            }
            boolean follows=o.state()<=JuubiOrbEntity.SHIELD;
            if(follows && (o.level()!=p.level() || o.isRemoved())) o=migrate(p,s,o);
            if(follows) o.setYRot(p.yBodyRot);
            if(!follows) {
                boolean in=nearby(p,o);
                if(o.wasOutside && in) { recall(p,s,o,true); continue; }
                if(!in) o.wasOutside=true;
            }
            o.count(count);
            double yaw=Math.toRadians(p.yBodyRot);
            Vec3 forward=new Vec3(-Math.sin(yaw),0,Math.cos(yaw));
            Vec3 right=new Vec3(Math.cos(yaw),0,Math.sin(yaw));
            switch(o.state()) {
                case JuubiOrbEntity.BACK -> {
                    double angle=2*Math.PI*i/6;
                    o.setPos(p.position().add(forward.scale(-.7)).add(right.scale(Math.cos(angle)*.65))
                            .add(0,1.1+Math.sin(angle)*.6,0));
                }
                case JuubiOrbEntity.DEFENSE -> o.setPos(p.position().add(0,.9,0));
                case JuubiOrbEntity.PLATFORM -> o.setPos(p.position().add(0,-.08,0));
                case JuubiOrbEntity.HAND,JuubiOrbEntity.SHIELD -> o.setPos(p.position().add(right.scale(-.4)).add(forward.scale(.45)).add(0,1,0));
                case JuubiOrbEntity.FLYING -> {
                    Vec3 start=o.position(), movement=o.getDeltaMovement();
                    if(o.launch.distanceToSqr(start)>=4900) movement=movement.add(0,-.06,0);
                    Vec3 end=start.add(movement);
                    o.setYRot((float)Math.toDegrees(Math.atan2(-movement.x,movement.z)));
                    o.setXRot((float)-Math.toDegrees(Math.atan2(movement.y,movement.horizontalDistance())));
                    var block=o.level().clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,o));
                    Vec3 stop=block.getType()==HitResult.Type.MISS?end:block.getLocation();
                    EntityHitResult hit=null;
                    if(o.level() instanceof ServerLevel level) {
                        hit=ProjectileUtil.getEntityHitResult(level,o,start,stop,new AABB(start,stop).inflate(.4),
                                e->e instanceof LivingEntity l && l.isAlive() && e!=p
                                        && !VillageAffiliation.areProtectedAllies(level,p,l),.15f);
                    }
                    if(hit!=null && hit.getEntity() instanceof LivingEntity target) {
                        o.setPos(hit.getLocation()); o.actualHit=0;
                        float damage=(40+PlayerSkillData.taijutsuDamageBonus(p))*LegacySkillJutsuManager.gateDamageMultiplier(p)
                                *LegacySkillJutsuManager.outgoingDamageMultiplier(p);
                        if(target.hurt(p.damageSources().thrown(o,p),damage)) {
                            o.target(target.getId()); o.state(JuubiOrbEntity.STUCK);
                            o.targetUuid=target.getUUID();
                            o.impactOffset=hit.getLocation().subtract(target.position());
                        } else o.state(JuubiOrbEntity.GROUND);
                        o.setDeltaMovement(Vec3.ZERO);
                    } else if(block.getType()!=HitResult.Type.MISS) {
                        o.setPos(stop); o.state(JuubiOrbEntity.GROUND); o.setDeltaMovement(Vec3.ZERO);
                    } else { o.setPos(end); o.setDeltaMovement(movement); }
                }
                case JuubiOrbEntity.STUCK -> {
                    var target=attachedTarget(o);
                    if(target instanceof LivingEntity living && living.isAlive()) o.setPos(target.position().add(o.impactOffset));
                    else { o.target(-1); o.state(JuubiOrbEntity.GROUND); o.actualHit=0; }
                }
                case JuubiOrbEntity.GROUND -> {
                    Vec3 start=o.position(), end=start.add(0,-.15,0);
                    var hit=o.level().clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,o));
                    o.setPos(hit.getType()==HitResult.Type.MISS?end:hit.getLocation());
                }
            }
            if(o.getY()<o.level().getMinBuildHeight()-16) o.setPos(o.getX(),o.level().getMinBuildHeight(),o.getZ());
        }
    }
    private static void rebuildDebuffs() {
        Map<UUID,LivingEntity> targets=new HashMap<>(); Map<UUID,Integer> counts=new HashMap<>();
        for(var s:SESSIONS.values()) for(var o:s.orbs) if(o.state()==JuubiOrbEntity.STUCK) {
            var target=attachedTarget(o);
            if(target instanceof LivingEntity living && living.isAlive()) {
                targets.put(living.getUUID(),living); counts.merge(living.getUUID(),1,Integer::sum);
            }
        }
        for(var entry:new ArrayList<>(AFFECTED.entrySet())) if(!targets.containsKey(entry.getKey())) {
            var attribute=entry.getValue().getAttribute(Attributes.MOVEMENT_SPEED);
            if(attribute!=null) attribute.removeModifier(SLOW_ID);
            AFFECTED.remove(entry.getKey());
        }
        Set<UUID> changed=new HashSet<>(RODS.keySet()); changed.addAll(counts.keySet());
        changed.removeIf(id->Objects.equals(RODS.getOrDefault(id,0),counts.getOrDefault(id,0)));
        RODS.clear(); RODS.putAll(counts); AFFECTED.putAll(targets);
        var server=net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if(server!=null) for(var id:changed) {
            var player=server.getPlayerList().getPlayer(id);
            if(player!=null) ModNetworking.syncChakra(player,PlayerSkillData.getChakra(player),PlayerSkillData.getMaxChakra(player));
        }
        for(var target:targets.values()) {
            var attribute=target.getAttribute(Attributes.MOVEMENT_SPEED);
            if(attribute!=null) {
                double amount=factor(target)-1;
                var old=attribute.getModifier(SLOW_ID);
                if(old==null || old.getAmount()!=amount) {
                    attribute.removeModifier(SLOW_ID);
                    attribute.addTransientModifier(new AttributeModifier(SLOW_ID,"Juubi embedded rods",amount,AttributeModifier.Operation.MULTIPLY_TOTAL));
                }
            }
        }
    }
    private static void sync(ServerPlayer p,Session s) {
        int[] states=new int[6]; Arrays.fill(states,-2);
        int count=0,held=-1; boolean flight=false,shield=false;
        if(s!=null) {
            count=defenseCount(s);
            for(var o:s.orbs) {
                states[o.index()]=nearby(p,o)?o.state():-1;
                if(o.state()==JuubiOrbEntity.STUCK && nearby(p,o)) states[o.index()]=o.level().getEntity(o.targetId()) instanceof net.minecraft.world.entity.player.Player?8:9;
                if(o.state()==JuubiOrbEntity.HAND || o.state()==JuubiOrbEntity.SHIELD) {held=o.index();shield=o.state()==JuubiOrbEntity.SHIELD;}
                if(o.state()==JuubiOrbEntity.PLATFORM) flight=true;
            }
        }
        if(held>=0) {
            JuubiOrbEquipment.equip(p,held,shield);
            if(shield && s.blocking && p.getMainHandItem().is(ModItems.JUUBI_ORB_SHIELD.get()) && !p.isUsingItem()) p.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
            else if((!shield || !s.blocking) && p.getUseItem().getItem() instanceof JuubiOrbItem) p.stopUsingItem();
        }
        else JuubiOrbEquipment.restore(p);
        var h=HOLDS.get(p.getUUID());
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new ClientboundJuubiOrbPacket(states,count,rods(p),h==null?0:h.ticks,flight,held,shield));
    }
    private static boolean shieldBlocks(ServerPlayer p,Session s,DamageSource source) {
        long now=p.serverLevel().getGameTime();Vec3 origin=source.getSourcePosition();
        return p.getMainHandItem().is(ModItems.JUUBI_ORB_SHIELD.get()) && s.blocking && now-s.blockStarted>=5 && now>=s.shieldDisabledUntil
                && first(s,JuubiOrbEntity.SHIELD)!=null && origin!=null
                && !source.is(DamageTypeTags.BYPASSES_SHIELD)
                && !(source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow && arrow.getPierceLevel()>0)
                && origin.subtract(p.position()).normalize().dot(p.getLookAngle())>.1;
    }
    @SubscribeEvent(priority=EventPriority.HIGH) public static void shieldAttack(LivingAttackEvent event) {
        if(event.getEntity() instanceof ServerPlayer p && EXTRACTION.get()==null) {
            var s=SESSIONS.get(p.getUUID());
            if(s!=null && active(p) && shieldBlocks(p,s,event.getSource())) {
                if(Senjutsu.passesOrbShield(event.getSource(),p)) { s.shieldDisabledUntil=p.serverLevel().getGameTime()+100; return; }   // senjutsu cracks it
                event.setCanceled(true);
                if(event.getSource().getDirectEntity() instanceof LivingEntity attacker
                        && attacker.getMainHandItem().getItem() instanceof net.minecraft.world.item.AxeItem)
                    s.shieldDisabledUntil=p.serverLevel().getGameTime()+100;
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void extractionHurt(LivingHurtEvent event) {
        var cost=EXTRACTION.get();
        if(cost!=null && cost.target().equals(event.getEntity().getUUID())) event.setAmount(cost.amount());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void damage(LivingDamageEvent event) {
        var cost=EXTRACTION.get();
        if(cost!=null && cost.target().equals(event.getEntity().getUUID())) { event.setAmount(cost.amount()); return; }
        if(event.getEntity() instanceof ServerPlayer p) {
            var s=SESSIONS.get(p.getUUID());
            if(s!=null && active(p) && !event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD) && !event.getSource().is(DamageTypes.GENERIC_KILL)) {
                int count=defenseCount(s);
                Vec3 origin=event.getSource().getSourcePosition();
                if(count>0 && (origin==null || covered(p,count,origin))) event.setAmount((float)(event.getAmount()*(1-Senjutsu.orbProtection(JuubiOrbRules.protection(count),event.getSource(),p))));
                if(shieldBlocks(p,s,event.getSource()) && !Senjutsu.passesOrbShield(event.getSource(),p)) event.setAmount(0);
            }
        }
        if(event.getSource().getDirectEntity() instanceof JuubiOrbEntity o) o.actualHit=event.getAmount();
    }
    private static boolean covered(ServerPlayer p,int count,Vec3 origin) {
        Vec3 d=origin.subtract(p.position().add(0,.9,0)).normalize();
        double yaw=Math.toRadians(p.yBodyRot);
        Vec3 local=new Vec3((d.x*Math.cos(yaw)+d.z*Math.sin(yaw))/1.05,d.y/1.45,
                (-d.x*Math.sin(yaw)+d.z*Math.cos(yaw))/1.05).normalize();
        return JuubiOrbRules.covered(count,local.x,local.y,local.z);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void jump(LivingEvent.LivingJumpEvent event) {
        var target=event.getEntity(); if(!target.level().isClientSide && rods(target)>0) {
            target.setDeltaMovement(target.getDeltaMovement().multiply(1,factor(target),1)); target.hurtMarked=true;
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if(event.getEntity() instanceof ServerPlayer p) { JuubiOrbEquipment.restore(p); remove(p.getUUID(),p.server); HOLDS.remove(p.getUUID()); rebuildDebuffs(); }
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) {
        for(var id:new ArrayList<>(SESSIONS.keySet())) remove(id,event.getServer());
        rebuildDebuffs(); SESSIONS.clear(); RODS.clear(); AFFECTED.clear(); HOLDS.clear();
    }
}
