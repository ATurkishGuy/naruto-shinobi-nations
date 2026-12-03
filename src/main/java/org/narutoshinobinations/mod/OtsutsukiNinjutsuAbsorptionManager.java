package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

public final class OtsutsukiNinjutsuAbsorptionManager {
    private static final int MAX_STORED_JUTSUS = 64;
    private static final Map<UUID, AbsorptionState> ACTIVE = new HashMap<>();

    private OtsutsukiNinjutsuAbsorptionManager() {
    }

    public static boolean toggle(ServerPlayer player, int activationCost) {
        AbsorptionState state = ACTIVE.remove(player.getUUID());
        if (state != null) {
            release(player, state.stored());
            player.displayClientMessage(ModText.text("message.otsutsuki.absorption_released", state.stored().size()), true);
            return true;
        }

        if (!PlayerSkillData.consumeChakra(player, activationCost)) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }
        ACTIVE.put(player.getUUID(), new AbsorptionState(new ArrayList<>()));
        player.displayClientMessage(ModText.text("message.otsutsuki.absorption_enabled"), true);
        burst(player.serverLevel(), player.position().add(0.0D, 1.0D, 0.0D), 32);
        return true;
    }

    public static void tick(ServerPlayer player) {
        AbsorptionState state = ACTIVE.get(player.getUUID());
        if (state == null) {
            return;
        }

        List<Entity> projectiles = player.serverLevel().getEntities(
                player,
                player.getBoundingBox().inflate(5.0D),
                entity -> isNinjutsuProjectile(entity) && isIncoming(player, entity)
        );
        for (Entity projectile : projectiles) {
            absorb(player, projectile, state);
        }
        if (player.tickCount % 8 == 0) {
            player.serverLevel().sendParticles(ModParticles.SPACE_RIFT_PARTICLE.get(),
                    player.getX(), player.getY() + 1.0D, player.getZ(),
                    6, 0.55D, 0.75D, 0.55D, 0.025D);
        }
    }

    public static boolean handleLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return false;
        }
        AbsorptionState state = ACTIVE.get(player.getUUID());
        Entity direct = event.getSource().getDirectEntity();
        if (state == null || direct == null || !isNinjutsuProjectile(direct)) {
            return false;
        }
        event.setCanceled(true);
        absorb(player, direct, state);
        return true;
    }

    public static void clearPlayer(ServerPlayer player) {
        ACTIVE.remove(player.getUUID());
    }

    public static void clear(ServerLevel level) {
        ACTIVE.keySet().removeIf(uuid -> level.getServer().getPlayerList().getPlayer(uuid) == null);
    }

    private static void absorb(ServerPlayer player, Entity projectile, AbsorptionState state) {
        if (projectile.isRemoved()) {
            return;
        }
        if (state.stored().size() < MAX_STORED_JUTSUS) {
            state.stored().add(new AbsorbedNinjutsu(estimatedDamage(projectile)));
        }
        Vec3 center = projectile.getBoundingBox().getCenter();
        projectile.discard();
        burst(player.serverLevel(), center, 18);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 0.55F, 1.65F);
    }

    private static void release(ServerPlayer player, List<AbsorbedNinjutsu> stored) {
        if (stored.isEmpty()) {
            burst(player.serverLevel(), player.position().add(0.0D, 1.0D, 0.0D), 22);
            return;
        }

        Vec3 look = player.getLookAngle().normalize();
        for (int i = 0; i < stored.size(); i++) {
            AbsorbedNinjutsu absorbed = stored.get(i);
            double spread = Math.min(0.24D, 0.025D * Math.sqrt(stored.size()));
            Vec3 direction = look.add(
                    player.getRandom().nextGaussian() * spread,
                    player.getRandom().nextGaussian() * spread,
                    player.getRandom().nextGaussian() * spread
            ).normalize();
            ClanProjectileEntity reflected = new ClanProjectileEntity(
                    player.serverLevel(), player, direction, "amplified_ninjutsu",
                    1.45D, absorbed.damage() * 4.0F, 0.9D, null, false
            );
            reflected.getPersistentData().putBoolean("NarutoShinobiNationsReflectedNinjutsu", true);
            player.serverLevel().addFreshEntity(reflected);
        }
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
                SoundSource.PLAYERS, 1.4F, 0.8F);
        burst(player.serverLevel(), player.getEyePosition().add(look.scale(1.2D)), 65);
    }

    private static boolean isIncoming(ServerPlayer player, Entity projectile) {
        Entity owner = owner(projectile);
        if (owner == player) {
            return false;
        }
        Vec3 toPlayer = player.getEyePosition().subtract(projectile.position());
        Vec3 motion = projectile.getDeltaMovement();
        return toPlayer.lengthSqr() <= 3.0D || (motion.lengthSqr() > 0.001D && motion.dot(toPlayer) > 0.0D);
    }

    private static Entity owner(Entity entity) {
        if (entity instanceof AbstractJutsuProjectileEntity projectile) {
            return projectile.getOwnerEntity();
        }
        if (entity instanceof Projectile projectile) {
            return projectile.getOwner();
        }
        if (entity instanceof FireNovaShardEntity shard) {
            return shard.getOwnerEntity();
        }
        return null;
    }

    private static boolean isNinjutsuProjectile(Entity entity) {
        if (entity instanceof ClanProjectileEntity projectile) {
            return "great_fireball".equals(projectile.variant())
                    || "amplified_ninjutsu".equals(projectile.variant());
        }
        return entity instanceof AbstractJutsuProjectileEntity
                || entity instanceof HomingFireballEntity
                || entity instanceof FireDragonProjectileEntity
                || entity instanceof FireNovaShardEntity;
    }

    private static float estimatedDamage(Entity entity) {
        if (entity instanceof AbstractJutsuProjectileEntity projectile) {
            return Math.max(2.0F, projectile.absorptionDamage());
        }
        if (entity instanceof FireDragonProjectileEntity) {
            return 28.0F;
        }
        if (entity instanceof HomingFireballEntity) {
            return 6.0F;
        }
        if (entity instanceof FireNovaShardEntity) {
            return 5.0F;
        }
        return 6.0F;
    }

    private static void burst(ServerLevel level, Vec3 center, int count) {
        level.sendParticles(ModParticles.SPACE_RIFT_PARTICLE.get(), center.x, center.y, center.z,
                count, 0.65D, 0.65D, 0.65D, 0.1D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z,
                Math.max(8, count / 2), 0.45D, 0.45D, 0.45D, 0.08D);
    }

    private record AbsorptionState(List<AbsorbedNinjutsu> stored) {
    }

    private record AbsorbedNinjutsu(float damage) {
    }
}
