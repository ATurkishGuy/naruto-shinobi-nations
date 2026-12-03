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

public final class SignatureJutsuManager {
    private static final List<ActiveStrike> ACTIVE_STRIKES = new LinkedList<>();

    private SignatureJutsuManager() {
    }

    public static void startRasengan(ServerPlayer player) {
        start(player, StrikeType.RASENGAN);
    }

    public static void startChidori(ServerPlayer player) {
        start(player, StrikeType.CHIDORI);
    }

    public static void tick(ServerLevel level) {
        Iterator<ActiveStrike> iterator = ACTIVE_STRIKES.iterator();
        long now = level.getGameTime();

        while (iterator.hasNext()) {
            ActiveStrike strike = iterator.next();
            if (!strike.dimension.equals(level.dimension())) {
                continue;
            }

            ServerPlayer player = level.getServer().getPlayerList().getPlayer(strike.ownerId);
            if (player == null || !player.isAlive() || player.serverLevel() != level || now >= strike.expiresAt) {
                iterator.remove();
                continue;
            }

            Vec3 look = player.getLookAngle().normalize();
            double speed = strike.type == StrikeType.CHIDORI ? 1.45D : 1.12D;
            player.setSprinting(true);
            player.setDeltaMovement(look.x * speed, Math.max(-0.08D, look.y * speed * 0.55D), look.z * speed);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;

            if (strike.type == StrikeType.CHIDORI) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 0.9D, player.getZ(), 15, 0.38D, 0.55D, 0.38D, 0.16D);
            } else {
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.9D, player.getZ(), 8, 0.3D, 0.45D, 0.3D, 0.05D);
            }

            AABB hitArea = player.getBoundingBox().expandTowards(look.scale(1.8D)).inflate(0.75D);
            LivingEntity target = NpcCombatHit.candidates(
                            level,
                            hitArea,
                            entity -> entity.isAlive()
                                    && entity != player
                                    && !entity.isSpectator()
                                    && !player.isAlliedTo(entity)
                    ).stream()
                    .min(java.util.Comparator.comparingDouble(player::distanceToSqr))
                    .orElse(null);

            if (target != null) {
                impact(level, player, target, strike.type, look);
                iterator.remove();
                continue;
            }

            if (player.horizontalCollision && now > strike.startedAt + 2) {
                iterator.remove();
            }
        }
    }

    public static void clear(ServerLevel level) {
        ACTIVE_STRIKES.removeIf(strike -> strike.dimension.equals(level.dimension()));
    }

    private static void start(ServerPlayer player, StrikeType type) {
        ACTIVE_STRIKES.removeIf(strike -> strike.ownerId.equals(player.getUUID()));
        long now = player.level().getGameTime();
        ACTIVE_STRIKES.add(new ActiveStrike(
                player.serverLevel().dimension(),
                player.getUUID(),
                type,
                now,
                now + (type == StrikeType.CHIDORI ? 14 : 17)
        ));

        if (type == StrikeType.CHIDORI) {
            SasukeJutsuFxEntity.spawnChidori(player.serverLevel(), player, 16);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.0F, 1.55F);
        } else {
            NarutoJutsuFxEntity.spawnRasengan(player.serverLevel(), player, 19);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85F, 1.75F);
        }
    }

    private static void impact(
            ServerLevel level,
            ServerPlayer player,
            LivingEntity target,
            StrikeType type,
            Vec3 direction
    ) {
        if (type == StrikeType.CHIDORI) {
            target.hurt(level.damageSources().playerAttack(player), 26.0F);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 2));
            target.setDeltaMovement(direction.scale(1.15D).add(0.0D, 0.22D, 0.0D));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0D, target.getZ(), 65, 0.7D, 0.9D, 0.7D, 0.22D);
            level.playSound(null, target.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 1.1F, 1.35F);
        } else {
            target.hurt(level.damageSources().playerAttack(player), 20.0F);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
            target.setDeltaMovement(direction.scale(3.2D).add(0.0D, 0.58D, 0.0D));
            level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 1.0D, target.getZ(), 8, 0.65D, 0.65D, 0.65D, 0.04D);
            level.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY() + 1.0D, target.getZ(), 75, 1.1D, 0.9D, 1.1D, 0.16D);
            level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.9F, 1.45F);
        }

        target.hurtMarked = true;
        player.setDeltaMovement(direction.scale(0.18D));
        player.hurtMarked = true;
    }

    private enum StrikeType {
        RASENGAN,
        CHIDORI
    }

    private record ActiveStrike(
            ResourceKey<Level> dimension,
            UUID ownerId,
            StrikeType type,
            long startedAt,
            long expiresAt
    ) {
    }
}
