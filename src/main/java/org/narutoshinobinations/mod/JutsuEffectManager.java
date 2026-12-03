package org.narutoshinobinations.mod;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class JutsuEffectManager {
    private static final List<ActiveTornado> TORNADOES = new LinkedList<>();
    private static final List<ActiveThunderAura> THUNDER_AURAS = new LinkedList<>();

    private static final java.util.Map<ServerLevel, List<ZoneTick>> NPC_ZONES = new java.util.IdentityHashMap<>();

    record NpcZone(UUID ownerUuid, long encounterId, Vec3 center, double radius, double height,
                   long startsAt, long expiresAt, int pulseInterval, RosterJutsuFxEntity visual,
                   NpcMoveController.ComboToken comboToken, java.util.function.BiConsumer<NpcMoveController, NpcZone> pulseHandler) {
        AABB bounds() {
            return new AABB(center.x - radius, center.y - 0.25, center.z - radius,
                    center.x + radius, center.y - 0.25 + height, center.z + radius);
        }

        void discard() {
            if (visual != null) visual.discard();
        }
    }

    private static final class ZoneTick {
        final NpcZone zone;
        long processed = Long.MIN_VALUE;

        ZoneTick(NpcZone zone) { this.zone = zone; }
    }

    static void startNpcZone(ServerLevel level, NpcZone zone) {
        if (NpcMoveController.resolve(level, zone.ownerUuid(), zone.encounterId()) == null
                || !NpcCombatHit.loaded(level, zone.bounds())) {
            zone.discard();
            return;
        }
        NPC_ZONES.computeIfAbsent(level, ignored -> new LinkedList<>()).add(new ZoneTick(zone));
    }

    static boolean hasNpcZone(ServerLevel level, UUID owner, long encounter) {
        return NPC_ZONES.getOrDefault(level, List.of()).stream()
                .anyMatch(tick -> tick.zone.ownerUuid().equals(owner) && tick.zone.encounterId() == encounter);
    }

    static void clearNpcEncounter(ServerLevel level, UUID owner, long encounter) {
        List<ZoneTick> ticks = NPC_ZONES.get(level);
        if (ticks == null) return;
        ticks.removeIf(tick -> {
            if (!tick.zone.ownerUuid().equals(owner) || tick.zone.encounterId() != encounter) return false;
            tick.zone.discard();
            return true;
        });
        if (ticks.isEmpty()) NPC_ZONES.remove(level);
    }

    private static void tickNpcZones(ServerLevel level) {
        List<ZoneTick> ticks = NPC_ZONES.get(level);
        if (ticks == null) return;
        long now = level.getGameTime();
        // Snapshot because a pulse can trigger an encounter close through hurt.
        for (ZoneTick tick : List.copyOf(ticks)) {
            NpcZone zone = tick.zone;
            NpcMoveController owner = NpcMoveController.resolve(level, zone.ownerUuid(), zone.encounterId());
            if (owner == null || now >= zone.expiresAt() || !NpcCombatHit.loaded(level, zone.bounds())) {
                zone.discard();
                ticks.remove(tick);
            } else if (now >= zone.startsAt() && now != tick.processed && (now - zone.startsAt()) % zone.pulseInterval() == 0) {
                tick.processed = now;
                zone.pulseHandler().accept(owner, zone);
            }
        }
        if (ticks.isEmpty()) NPC_ZONES.remove(level, ticks);
    }

    private JutsuEffectManager() {
    }

    public static void startTornado(ServerLevel level, ServerPlayer caster, Vec3 center) {
        TORNADOES.add(new ActiveTornado(level.dimension(), caster.getUUID(), center, level.getGameTime(), level.getGameTime() + 20 * 7));
        level.playSound(null, center.x, center.y, center.z, SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 1.2F, 1.45F);
    }

    public static void startThunderAura(ServerLevel level, ServerPlayer caster) {
        THUNDER_AURAS.add(new ActiveThunderAura(level.dimension(), caster.getUUID(), level.getGameTime(), level.getGameTime() + 20 * 12));
        level.playSound(null, caster.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 1.1F, 1.25F);
    }

    public static void tick(ServerLevel level) {
        tickTornadoes(level);
        tickThunderAuras(level);
        tickNpcZones(level);
    }

    public static void clear(ServerLevel level) {
        NpcMoveController.clearLevel(level);
        List<ZoneTick> zones = NPC_ZONES.remove(level);
        if (zones != null) zones.forEach(tick -> tick.zone.discard());
        TORNADOES.removeIf(tornado -> tornado.dimension.equals(level.dimension()));
        THUNDER_AURAS.removeIf(aura -> aura.dimension.equals(level.dimension()));
    }

    private static void tickTornadoes(ServerLevel level) {
        long now = level.getGameTime();
        Iterator<ActiveTornado> iterator = TORNADOES.iterator();

        while (iterator.hasNext()) {
            ActiveTornado tornado = iterator.next();

            if (!tornado.dimension.equals(level.dimension())) {
                continue;
            }

            if (now >= tornado.expiresAt) {
                iterator.remove();
                continue;
            }

            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(tornado.casterId);

            if (caster == null) {
                iterator.remove();
                continue;
            }

            double age = now - tornado.startedAt;
            double radius = 7.5D;
            int points = 18;

            if (now % 2 == 0) {
                for (int i = 0; i < points; i++) {
                    double angle = age * 0.32D + (Math.PI * 2.0D * i) / points;
                    double height = (i % 6) * 0.9D;
                    double swirlRadius = radius * (0.35D + height * 0.08D);
                    double x = tornado.center.x + Math.cos(angle) * swirlRadius;
                    double z = tornado.center.z + Math.sin(angle) * swirlRadius;
                    double y = tornado.center.y + 0.35D + height;
                    level.sendParticles(ParticleTypes.CLOUD, x, y, z, 1, 0.05D, 0.04D, 0.05D, 0.025D);
                }
            }

            AABB area = new AABB(tornado.center, tornado.center).inflate(radius, 5.5D, radius);

            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.isAlive() && entity != caster && !entity.isSpectator())) {
                Vec3 toCenter = tornado.center.add(0.0D, 2.2D, 0.0D).subtract(target.position());
                Vec3 tangent = new Vec3(-toCenter.z, 0.0D, toCenter.x);

                if (tangent.lengthSqr() < 0.0001D) {
                    tangent = new Vec3(1.0D, 0.0D, 0.0D);
                }

                Vec3 pull = toCenter.normalize().scale(0.22D).add(tangent.normalize().scale(0.18D)).add(0.0D, 0.11D, 0.0D);
                target.setDeltaMovement(target.getDeltaMovement().scale(0.35D).add(pull));
                target.hasImpulse = true;
                target.fallDistance = 0.0F;

                if (now % 10 == 0) {
                    target.hurt(level.damageSources().playerAttack(caster), 3.0F);
                }
            }
        }
    }

    private static void tickThunderAuras(ServerLevel level) {
        long now = level.getGameTime();
        Iterator<ActiveThunderAura> iterator = THUNDER_AURAS.iterator();

        while (iterator.hasNext()) {
            ActiveThunderAura aura = iterator.next();

            if (!aura.dimension.equals(level.dimension())) {
                continue;
            }

            if (now >= aura.expiresAt) {
                iterator.remove();
                continue;
            }

            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(aura.casterId);

            if (caster == null) {
                iterator.remove();
                continue;
            }

            double radius = 6.0D;

            if (now % 2 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, caster.getX(), caster.getY() + 1.0D, caster.getZ(), 12, radius * 0.45D, 0.75D, radius * 0.45D, 0.12D);
            }

            if (now % 20 != 0) {
                continue;
            }

            level.playSound(null, caster.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.65F, 1.35F);
            AABB area = caster.getBoundingBox().inflate(radius, 2.5D, radius);

            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.isAlive() && entity != caster && !entity.isSpectator())) {
                target.hurt(level.damageSources().playerAttack(caster), 6.0F);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 2, 1));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(), 18, 0.35D, 0.45D, 0.35D, 0.16D);
            }
        }
    }

    private record ActiveTornado(ResourceKey<Level> dimension, UUID casterId, Vec3 center, long startedAt, long expiresAt) {
    }

    private record ActiveThunderAura(ResourceKey<Level> dimension, UUID casterId, long startedAt, long expiresAt) {
    }
}
