package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A village defends itself. Every two seconds, for each village with someone hostile on its land (a monster, an
 * enemy shinobi, a player who attacks it), the threat is weighed (a zombie 1, a Jonin 3, a Kage 8, a player 4...)
 * and the village sends about one and a half times that many of its idle guards, nearest first: those already
 * close fight anyway, these come from further off (blinking ahead while far). A third of the guards are never sent:
 * they keep watching the rest of the village, in case the attack is a feint.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class VillageDefense {
    private VillageDefense() {
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 40 != 0) return;
        for (ServerLevel level : event.getServer().getAllLevels()) defend(level);
    }

    static void defend(ServerLevel level) {
        VillageLandData land = VillageLandData.get(level);
        Map<String, List<LivingEntity>> threats = new HashMap<>();
        Map<String, List<NarutoNpcEntity>> guards = new HashMap<>();
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) continue;
            if (living instanceof NarutoNpcEntity npc && npc.villageGuard() && !npc.isShadowClone() && npc.giftCaravan == 0) {
                guards.computeIfAbsent(npc.villageKey(), k -> new ArrayList<>()).add(npc);
            }
            String owner = land.ownerAt(living.blockPosition());
            if (owner != null && threat(level, owner, living)) threats.computeIfAbsent(owner, k -> new ArrayList<>()).add(living);
        }
        threats.forEach((village, enemies) -> {
            List<NarutoNpcEntity> ours = guards.get(village);
            if (ours != null && !ours.isEmpty()) send(level, enemies, ours);
        });
    }

    /** Someone hostile to this village: a monster, an enemy or attacking shinobi, a player attacking it or at war. */
    static boolean threat(ServerLevel level, String village, LivingEntity living) {
        if (living instanceof NarutoNpcEntity npc) {
            if (npc.isShadowClone() || village.equals(npc.villageKey())) return false;
            return npc.getVariant().hostile() || npc.getTarget() != null && ours(village, npc.getTarget());
        }
        if (living instanceof ServerPlayer player) {
            if (player.isCreative() || player.isSpectator() || village.equals(ShinobiWorkforceData.villageKey(player))) return false;
            boolean hurtOurs = player.getLastHurtMob() != null && ours(village, player.getLastHurtMob())
                    && player.tickCount - player.getLastHurtMobTimestamp() < 200;
            ShinobiVillage standard = ShinobiVillage.fromKey(village);
            return hurtOurs || standard != null && VillageBoundaryManager.shouldVillageNpcAttack(player, standard);
        }
        return living instanceof Enemy;
    }

    private static boolean ours(String village, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) return village.equals(ShinobiWorkforceData.villageKey(player));
        return entity instanceof NarutoNpcEntity npc && village.equals(npc.villageKey());
    }

    /** How hard someone is to beat, in guards: by rank for shinobi, by health for monsters. */
    static double weight(LivingEntity enemy) {
        if (enemy instanceof NarutoNpcEntity npc) {
            return switch (npc.getVariant().rank()) {
                case ACADEMY_STUDENT -> 0.5;
                case GENIN -> 1;
                case CHUNIN -> 2;
                case JONIN -> 3;
                case ANBU -> 4;
                case HALF_KAGE -> 6;
                case KAGE -> 8;
            };
        }
        if (enemy instanceof ServerPlayer) return 4;
        // a monster: by health, and by size (a zombie 1, a ravager about 20)
        double size = enemy.getBbWidth() * enemy.getBbWidth() * enemy.getBbHeight() / 0.7;
        return Math.min(20, Math.max(0.5, enemy.getMaxHealth() / 20.0) * Math.max(1, Math.min(4, size)));
    }

    /** Sends guards at the enemies: the strongest enemy first, the nearest free guards to each; a third stay on watch. */
    static void send(ServerLevel level, List<LivingEntity> enemies, List<NarutoNpcEntity> guards) {
        Set<LivingEntity> enemySet = new HashSet<>(enemies);
        int watch = guards.size() >= 3 ? guards.size() / 3 : 0;
        int engaged = 0;
        Map<LivingEntity, Integer> on = new HashMap<>();
        List<NarutoNpcEntity> free = new ArrayList<>();
        for (NarutoNpcEntity guard : guards) {
            LivingEntity target = guard.getTarget();
            if (target != null && enemySet.contains(target)) {
                engaged++;
                on.merge(target, 1, Integer::sum);
            } else if (target == null) {
                free.add(guard);
            }
        }
        // those already sent but still far (sent last time): keep hurrying them along
        for (NarutoNpcEntity guard : guards) {
            LivingEntity target = guard.getTarget();
            if (target == null || !enemySet.contains(target)) continue;
            double distance = Math.sqrt(guard.distanceToSqr(target));
            if (distance > 40) guard.blinkToward(level, target.blockPosition(), distance);
        }
        int room = guards.size() - watch - engaged;
        if (room <= 0) return;
        enemies.sort(Comparator.comparingDouble(VillageDefense::weight).reversed());
        for (LivingEntity enemy : enemies) {
            int want = (int) Math.ceil(weight(enemy) * 1.5) - on.getOrDefault(enemy, 0);
            free.sort(Comparator.comparingDouble(g -> g.distanceToSqr(enemy)));
            while (want-- > 0 && room > 0 && !free.isEmpty()) {
                NarutoNpcEntity guard = free.remove(0);
                if (guard.isSleeping()) guard.stopSleeping();
                guard.setTarget(enemy);
                double distance = Math.sqrt(guard.distanceToSqr(enemy));
                if (distance > 40) guard.blinkToward(level, enemy.blockPosition(), distance);   // far: hurry
                room--;
            }
            if (room <= 0 || free.isEmpty()) return;
        }
    }
}
