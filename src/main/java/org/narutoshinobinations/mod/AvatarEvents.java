package org.narutoshinobinations.mod;

import net.minecraft.server.level.*;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=NarutoShinobiNationsMod.MOD_ID)
public final class AvatarEvents {
    @SubscribeEvent public static void fall(LivingFallEvent e){if(e.getEntity() instanceof ServerPlayer p&&AvatarCombatManager.diving(p)){e.setDistance(0);e.setDamageMultiplier(0);}}
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent e){if(e.phase==TickEvent.Phase.END&&e.level instanceof ServerLevel l){AvatarCombatManager.tick(l);AvatarImpactQueue.tick(l);}}
    private static void clear(ServerPlayer p){WoodHumanManager.deactivate(p);WoodHumanDragonEntity.releasePlayer(p.getUUID());AvatarCombatManager.clear(p.getUUID());}
    @SubscribeEvent public static void death(LivingDeathEvent e){if(e.getEntity() instanceof ServerPlayer p)clear(p);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)clear(p);}
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)clear(p);}
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST) public static void jump(LivingEvent.LivingJumpEvent e){if(!e.getEntity().level().isClientSide)WoodHumanDragonEntity.onJump(e.getEntity());}
    @SubscribeEvent public static void stopped(net.minecraftforge.event.server.ServerStoppedEvent e){WoodHumanManager.stop();AvatarCombatManager.stop();}
}
