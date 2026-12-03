package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

public final class TsukuyomiManager {
    public static final ResourceKey<Level> TSUKUYOMI_DIMENSION = ResourceKey.create(
            Registries.DIMENSION,
            new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "tsukuyomi_dimension")
    );
    private static final int DURATION_TICKS = 20 * 60 * 3;
    private static final float KUNAI_STRIKE_DAMAGE = 4.0F;
    private static final int ATTACKERS_PER_VICTIM = 2;
    private static final int COOLDOWN_TICKS = 20 * 120;
    private static final String COOLDOWN_KEY = "NarutoShinobiNationsTsukuyomiCooldown";
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private TsukuyomiManager() {
    }

    public static boolean cast(ServerPlayer caster) {
        return castLocked(caster, findTargetId(caster));
    }

    public static UUID findTargetId(ServerPlayer caster) {
        LivingEntity target = findTarget(caster, 32.0D);
        return target == null ? null : target.getUUID();
    }

    public static boolean castLocked(ServerPlayer caster, UUID targetId) {
        long now = caster.serverLevel().getGameTime();
        long remaining = caster.getPersistentData().getLong(COOLDOWN_KEY) - now;
        if (remaining > 0L) {
            caster.displayClientMessage(ModText.text(
                    "message.cooldown",
                    String.format(java.util.Locale.ROOT, "%.1f", remaining / 20.0D)
            ), true);
            return false;
        }

        Entity locked = findServerEntity(caster.getServer(), targetId);
        LivingEntity target = locked instanceof LivingEntity living && living.isAlive()
                && !living.isSpectator() ? living : null;
        if (target == null) {
            caster.displayClientMessage(ModText.text("message.tsukuyomi.no_target"), true);
            return false;
        }

        if (!(target instanceof ServerPlayer targetPlayer)) {
            caster.getPersistentData().putLong(COOLDOWN_KEY, now + COOLDOWN_TICKS);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DURATION_TICKS, 10, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DURATION_TICKS, 4, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DURATION_TICKS, 0, false, true));
            caster.serverLevel().sendParticles(ModParticles.SHARINGAN_TRACE.get(),
                    target.getX(), target.getY() + 1.0D, target.getZ(),
                    80, 1.0D, 1.3D, 1.0D, 0.04D);
            return true;
        }

        MinecraftServer server = caster.getServer();
        ServerLevel illusion = server == null ? null : server.getLevel(TSUKUYOMI_DIMENSION);
        if (illusion == null) {
            caster.displayClientMessage(ModText.text("message.tsukuyomi.unavailable"), true);
            return false;
        }

        caster.getPersistentData().putLong(COOLDOWN_KEY, now + COOLDOWN_TICKS);
        end(targetPlayer, false);
        int arena = Math.floorMod(targetPlayer.getUUID().hashCode(), 128);
        Vec3 targetSpot = new Vec3(arena * 96.0D + 0.5D, 2.0D, -12.5D);
        Session session = new Session(
                caster.getUUID(),
                targetPlayer.getUUID(),
                targetPlayer.level().dimension(),
                targetPlayer.position(),
                targetPlayer.getYRot(),
                targetPlayer.getXRot(),
                targetSpot,
                illusion.getGameTime() + DURATION_TICKS,
                new ArrayList<>(),
                new ArrayList<>()
        );
        SESSIONS.put(targetPlayer.getUUID(), session);
        targetPlayer.teleportTo(illusion, targetSpot.x, targetSpot.y, targetSpot.z, 0.0F, 0.0F);
        targetPlayer.setDeltaMovement(Vec3.ZERO);
        spawnScene(illusion, caster, targetPlayer, session, arena * 96.0D);
        ModNetworking.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> targetPlayer),
                new ClientboundTsukuyomiPacket(true, DURATION_TICKS)
        );
        illusion.playSound(null, targetSpot.x, targetSpot.y, targetSpot.z,
                SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.2F, 0.55F);
        return true;
    }

    public static void tickPlayer(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            return;
        }
        if (!player.isAlive() || player.level().getGameTime() >= session.expiresAt()) {
            end(player, true);
            return;
        }
        if (!player.level().dimension().equals(TSUKUYOMI_DIMENSION)) {
            end(player, false);
            return;
        }
        player.teleportTo(session.targetSpot().x, session.targetSpot().y, session.targetSpot().z);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 10, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, 10, 128, false, false));
    }

    public static void tickLevel(ServerLevel level) {
        if (!level.dimension().equals(TSUKUYOMI_DIMENSION) || level.getGameTime() % 20L != 0L) {
            return;
        }

        for (Session session : List.copyOf(SESSIONS.values())) {
            ServerPlayer target = level.getServer().getPlayerList().getPlayer(session.target());
            if (target == null) {
                SESSIONS.remove(session.target(), session);
                discardScene(level, session);
                continue;
            }
            if (target.level() != level) {
                continue;
            }
            if (session.clones().isEmpty()) {
                continue;
            }

            int struckVictimGroups = 0;
            for (int victimIndex = 0; victimIndex < session.clones().size(); victimIndex++) {
                Entity victimEntity = level.getEntity(session.clones().get(victimIndex));
                if (!(victimEntity instanceof WoodCloneEntity victim)) {
                    continue;
                }

                int attackerStart = victimIndex * ATTACKERS_PER_VICTIM;
                int groupSwings = 0;
                for (int offset = 0; offset < ATTACKERS_PER_VICTIM; offset++) {
                    int attackerIndex = attackerStart + offset;
                    if (attackerIndex >= session.attackers().size()) {
                        break;
                    }
                    Entity entity = level.getEntity(session.attackers().get(attackerIndex));
                    if (entity instanceof WoodCloneEntity attacker) {
                        attacker.getLookControl().setLookAt(victim, 180.0F, 180.0F);
                        attacker.swing(InteractionHand.MAIN_HAND, true);
                        groupSwings++;
                    }
                }
                if (groupSwings == 0) {
                    continue;
                }

                // Both executioners swing for the scene, but each victim clone transfers
                // one kunai strike to the real target. Do not count the pair twice.
                struckVictimGroups++;
                level.broadcastEntityEvent(victim, (byte) 2);
                Vec3 struckClone = victim.getBoundingBox().getCenter();
                level.sendParticles(ModParticles.SHARINGAN_TRACE.get(),
                        struckClone.x, struckClone.y, struckClone.z,
                        8, 0.25D, 0.5D, 0.25D, 0.015D);
            }
            if (struckVictimGroups > 0) {
                level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG,
                        SoundSource.PLAYERS, 1.15F, 0.65F);
                target.hurt(level.damageSources().magic(), KUNAI_STRIKE_DAMAGE * struckVictimGroups);
            }
        }
    }

    private static Entity findServerEntity(MinecraftServer server, UUID targetId) {
        if (server == null || targetId == null) return null;
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(targetId);
            if (entity != null) return entity;
        }
        return null;
    }

    public static void clearPlayer(ServerPlayer target, boolean returnTarget) {
        end(target, returnTarget);
    }

    private static void spawnScene(ServerLevel level, ServerPlayer caster, ServerPlayer target,
                                   Session session, double centerX) {
        for (int index = 0; index < 20; index++) {
            int row = index / 10;
            int column = index % 10;
            double x = centerX - 13.5D + column * 3.0D;
            double z = 3.0D + row * 5.0D;
            WoodCloneEntity victim = makeClone(level, target, x, 2.0D, z, true);
            if (victim != null) {
                victim.setYRot(0.0F);
                session.clones().add(victim.getUUID());
            }

            WoodCloneEntity left = makeClone(level, caster, x - 0.55D, 2.0D, z + 1.3D, false);
            WoodCloneEntity right = makeClone(level, caster, x + 0.55D, 2.0D, z + 1.3D, false);
            if (left != null) {
                left.setYRot(180.0F);
                equipKunai(left);
                session.attackers().add(left.getUUID());
            }
            if (right != null) {
                right.setYRot(180.0F);
                equipKunai(right);
                session.attackers().add(right.getUUID());
            }
        }
    }

    private static WoodCloneEntity makeClone(ServerLevel level, ServerPlayer owner,
                                             double x, double y, double z, boolean victim) {
        WoodCloneEntity clone = ModEntities.WOOD_CLONE.get().create(level);
        if (clone == null) {
            return null;
        }
        clone.setOwnerUUID(owner.getUUID());
        clone.setTame(true);
        clone.setShadowClone(true);
        clone.setNoAi(true);
        clone.setInvulnerable(true);
        clone.setSilent(true);
        clone.moveTo(x, y, z, victim ? 180.0F : 0.0F, 0.0F);
        level.addFreshEntity(clone);
        return clone;
    }

    private static void equipKunai(WoodCloneEntity clone) {
        clone.setItemSlot(EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(ModItems.KUNAI.get()));
        clone.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    private static void end(ServerPlayer target, boolean returnTarget) {
        Session session = SESSIONS.remove(target.getUUID());
        if (session == null) {
            return;
        }
        ServerLevel illusion = target.getServer() == null ? null
                : target.getServer().getLevel(TSUKUYOMI_DIMENSION);
        if (illusion != null) {
            discardScene(illusion, session);
        }
        ModNetworking.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> target),
                new ClientboundTsukuyomiPacket(false, 0)
        );
        if (!returnTarget || target.getServer() == null) {
            return;
        }
        ServerLevel destination = target.getServer().getLevel(session.returnDimension());
        if (destination == null) {
            destination = target.getServer().overworld();
        }
        target.teleportTo(destination,
                session.returnPosition().x, session.returnPosition().y, session.returnPosition().z,
                session.returnYaw(), session.returnPitch());
        target.setDeltaMovement(Vec3.ZERO);
        target.fallDistance = 0.0F;
    }

    private static void discardScene(ServerLevel illusion, Session session) {
        for (UUID id : session.clones()) {
            Entity entity = illusion.getEntity(id);
            if (entity != null) {
                entity.discard();
            }
        }
        for (UUID id : session.attackers()) {
            Entity entity = illusion.getEntity(id);
            if (entity != null) {
                entity.discard();
            }
        }
    }

    private static LivingEntity findTarget(ServerPlayer caster, double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult blockHit = caster.level().clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster
        ));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }
        AABB box = caster.getBoundingBox().expandTowards(look.scale(range)).inflate(2.25D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                caster.level(), caster, eye, end, box,
                entity -> entity instanceof LivingEntity && entity != caster && !entity.isSpectator(),
                (float) (range * range)
        );
        if (hit != null && hit.getEntity() instanceof LivingEntity living) {
            return living;
        }

        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity candidate : caster.serverLevel().getEntitiesOfClass(
                LivingEntity.class, caster.getBoundingBox().inflate(range),
                entity -> entity != caster && entity.isAlive() && !entity.isSpectator())) {
            Vec3 toTarget = candidate.getBoundingBox().getCenter().subtract(eye);
            double distance = toTarget.length();
            if (distance <= 0.01D || distance > range) {
                continue;
            }
            double dot = look.dot(toTarget.scale(1.0D / distance));
            if (dot < 0.94D || !caster.hasLineOfSight(candidate)) {
                continue;
            }
            double score = distance * (2.0D - dot);
            if (score < bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private record Session(
            UUID caster,
            UUID target,
            ResourceKey<Level> returnDimension,
            Vec3 returnPosition,
            float returnYaw,
            float returnPitch,
            Vec3 targetSpot,
            long expiresAt,
            List<UUID> clones,
            List<UUID> attackers
    ) {
    }
}
