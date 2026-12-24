package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.network.PacketDistributor;

public final class KamuiJutsuManager {
    public static final String ECHO_OWNER_KEY = "NarutoShinobiNationsKamuiEchoOwner";
    private static final String ACTIVE_KEY = "NarutoShinobiNationsKamuiIntangible";
    private static final String ORIGINAL_MODE_KEY = "NarutoShinobiNationsKamuiOriginalMode";
    private static final double DESTINATION_X = 12.5D;
    private static final double DESTINATION_Y = 9.0D;
    private static final double DESTINATION_Z = 7.5D;
    private static final double ECHO_X = 7.5D;
    private static final double ECHO_Y = 9.0D;
    private static final double ECHO_Z = 7.5D;
    private static final int MAX_INTANGIBILITY_TICKS = 20 * 60 * 5;
    private static final int CHAKRA_PER_SECOND = 5;
    private static final Map<UUID, IntangibilityState> ACTIVE = new HashMap<>();
    private static final java.util.Set<UUID> REFLECTING_DAMAGE = new java.util.HashSet<>();

    private KamuiJutsuManager() {
    }

    public static boolean castTouch(ServerPlayer player) {
        UUID targetId = findTouchTargetId(player);
        if (targetId == null) {
            player.displayClientMessage(ModText.text("message.kamui.touch_required"), true);
            return false;
        }
        return castTouchLocked(player, targetId);
    }

    public static UUID findTouchTargetId(ServerPlayer player) {
        Entity target = findAimedEntity(player, 3.0D, true);
        return target instanceof LivingEntity living && isTouching(player, living)
                ? living.getUUID()
                : null;
    }

    public static boolean castTouchLocked(ServerPlayer player, UUID targetId) {
        MinecraftServer server = player.getServer();
        if (server == null || targetId == null) {
            return false;
        }
        for (ServerLevel level : server.getAllLevels()) {
            Entity target = level.getEntity(targetId);
            if (target instanceof LivingEntity living && living.isAlive()) {
                return sendToKamui(player, living);
            }
        }
        return false;
    }

    public static boolean castLongRange(ServerPlayer player) {
        Entity target = findLongRangeTarget(player);
        if (target == null) {
            player.displayClientMessage(ModText.text("message.no_valid_target"), true);
            return false;
        }
        return sendToKamui(player, target);
    }

    public static UUID findLongRangeTargetId(ServerPlayer player) {
        Entity target = findLongRangeTarget(player);
        return target == null ? null : target.getUUID();
    }

    public static boolean castLongRangeLocked(ServerPlayer player, UUID targetId) {
        MinecraftServer server = player.getServer();
        if (server == null || targetId == null) {
            return false;
        }
        for (ServerLevel level : server.getAllLevels()) {
            Entity target = level.getEntity(targetId);
            if (target != null && target.isAlive() && !target.isSpectator()) {
                return sendToKamui(player, target);
            }
        }
        return false;
    }

    private static Entity findLongRangeTarget(ServerPlayer player) {
        Entity target = findExactAimedEntity(player, 128.0D);
        return target != null ? target : findAimedEntity(player, 128.0D, false);
    }

    private static Entity findExactAimedEntity(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult blockHit = player.level().clip(new ClipContext(
                eye,
                end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            end = blockHit.getLocation();
        }
        AABB search = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player.level(),
                player,
                eye,
                end,
                search,
                entity -> entity != player && !entity.isSpectator(),
                (float) eye.distanceToSqr(end)
        );
        return hit == null ? null : hit.getEntity();
    }

    public static boolean toggleIntangibility(ServerPlayer player, int activationCost) {
        if (isIntangible(player)) {
            deactivate(player, true);
            return true;
        }
        if (KamuiDimensions.isKamuiDimension(player.level())) {
            player.displayClientMessage(ModText.text("message.kamui.intangibility_wrong_dimension"), true);
            return false;
        }
        if (!PlayerSkillData.consumeChakra(player, activationCost)) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }

        MinecraftServer server = player.getServer();
        ServerLevel kamui = server == null ? null : server.getLevel(KamuiDimensions.KAMUI_DIMENSION);
        if (kamui == null) {
            PlayerSkillData.restoreChakra(player, activationCost);
            player.displayClientMessage(ModText.text("message.kamui_unavailable"), true);
            return false;
        }

        GameType originalMode = player.gameMode.getGameModeForPlayer();
        WoodCloneEntity echo = spawnEcho(kamui, player);
        if (echo == null) {
            PlayerSkillData.restoreChakra(player, activationCost);
            return false;
        }

        boolean originalMayFly = player.getAbilities().mayfly;
        boolean originalFlying = player.getAbilities().flying;
        ACTIVE.put(player.getUUID(), new IntangibilityState(
                originalMode,
                echo.getUUID(),
                originalMayFly,
                originalFlying,
                player.serverLevel().getGameTime() + MAX_INTANGIBILITY_TICKS
        ));
        CompoundTag data = player.getPersistentData();
        data.putBoolean(ACTIVE_KEY, true);
        data.putString(ORIGINAL_MODE_KEY, originalMode.getName());
        enablePhasing(player);
        syncState(player, true);
        player.displayClientMessage(ModText.text("message.kamui.intangibility_enabled"), true);
        particleBurst(player.serverLevel(), player.position().add(0.0D, 1.0D, 0.0D));
        return true;
    }

    public static boolean isIntangible(ServerPlayer player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    public static boolean isActiveEcho(UUID ownerUuid, UUID echoUuid) {
        IntangibilityState state = ACTIVE.get(ownerUuid);
        return state != null && state.echoUuid().equals(echoUuid);
    }

    public static void tick(ServerPlayer player) {
        IntangibilityState state = ACTIVE.get(player.getUUID());
        if (state == null) {
            return;
        }
        if (player.serverLevel().getGameTime() >= state.expiresAt()) {
            deactivate(player, false);
            player.displayClientMessage(ModText.text("message.kamui.intangibility_expired"), true);
            return;
        }
        if (player.tickCount % 20 == 0
                && !PlayerSkillData.consumeChakra(player, CHAKRA_PER_SECOND)) {
            deactivate(player, false);
            player.displayClientMessage(ModText.text("message.kamui.intangibility_no_chakra"), true);
            return;
        }
        enablePhasing(player);

        MinecraftServer server = player.getServer();
        ServerLevel kamui = server == null ? null : server.getLevel(KamuiDimensions.KAMUI_DIMENSION);
        if (kamui == null || !(kamui.getEntity(state.echoUuid()) instanceof WoodCloneEntity echo)) {
            if (kamui != null) {
                WoodCloneEntity replacement = spawnEcho(kamui, player);
                if (replacement != null) {
                    ACTIVE.put(player.getUUID(), new IntangibilityState(
                            state.originalMode(), replacement.getUUID(), state.originalMayFly(),
                            state.originalFlying(), state.expiresAt()
                    ));
                }
            }
        } else {
            discardDuplicateEchoes(kamui, player.getUUID(), echo.getUUID());
        }
    }

    public static boolean handleLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim && isIntangible(victim)
                && !REFLECTING_DAMAGE.contains(victim.getUUID())) {
            event.setCanceled(true);
            return true;
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && isIntangible(attacker)) {
            event.setCanceled(true);
            return true;
        }
        return false;
    }

    public static boolean handleLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof WoodCloneEntity echo)) {
            return false;
        }
        CompoundTag data = echo.getPersistentData();
        if (!data.hasUUID(ECHO_OWNER_KEY)) {
            return false;
        }

        event.setCanceled(true);
        MinecraftServer server = echo.getServer();
        ServerPlayer owner = server == null ? null : server.getPlayerList().getPlayer(data.getUUID(ECHO_OWNER_KEY));
        if (owner == null || !isIntangible(owner)) {
            echo.discard();
            return true;
        }

        float damage = Math.max(0.0F, event.getAmount());
        boolean lethal = damage >= owner.getHealth();
        REFLECTING_DAMAGE.add(owner.getUUID());
        try {
            if (!lethal) {
                owner.setHealth(owner.getHealth() - damage);
            } else {
                // Spectator-like phasing used to make ordinary hurt calls
                // non-lethal. End intangibility first, then use a bypassing
                // source so the vulnerable Kamui body can genuinely kill.
                deactivate(owner, false);
                owner.hurt(owner.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
                if (owner.isAlive()) owner.setHealth(0.0F);
            }
        } finally {
            REFLECTING_DAMAGE.remove(owner.getUUID());
        }
        particleBurst(owner.serverLevel(), owner.position().add(0.0D, 1.0D, 0.0D));
        return true;
    }

    public static void deactivate(ServerPlayer player, boolean showMessage) {
        IntangibilityState state = ACTIVE.remove(player.getUUID());
        if (state == null && !player.getPersistentData().getBoolean(ACTIVE_KEY)) {
            return;
        }
        GameType restore = state == null ? storedGameMode(player) : state.originalMode();
        UUID echoUuid = state == null ? null : state.echoUuid();
        discardEcho(player.getServer(), echoUuid, player.getUUID());
        player.getPersistentData().remove(ACTIVE_KEY);
        player.getPersistentData().remove(ORIGINAL_MODE_KEY);
        player.noPhysics = false;

        // Restore the real game mode first.  Calculating flight permissions while
        // the player is still a spectator leaves survival players able to fly.
        if (player.gameMode.getGameModeForPlayer() != restore) {
            player.gameMode.changeGameModeForPlayer(restore);
        }
        boolean naturallyMayFly = player.isCreative() || player.isSpectator();
        player.getAbilities().mayfly = naturallyMayFly || (state != null && state.originalMayFly());
        player.getAbilities().flying = player.getAbilities().mayfly
                && state != null && state.originalFlying();
        player.onUpdateAbilities();
        syncState(player, false);
        moveOutOfBlocks(player);
        if (showMessage) {
            player.displayClientMessage(ModText.text("message.kamui.intangibility_disabled"), true);
        }
    }

    public static void recoverAfterLogin(ServerPlayer player) {
        if (player.getPersistentData().getBoolean(ACTIVE_KEY)) {
            deactivate(player, false);
        }
    }

    public static void syncStateTo(ServerPlayer viewer, Entity target) {
        if (target instanceof ServerPlayer phased && isIntangible(phased)) {
            ModNetworking.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> viewer),
                    new ClientboundKamuiIntangibilityPacket(phased.getUUID(), true)
            );
        }
    }

    /** The Kamui shuriken: whoever its cut did not kill goes on through; nobody comes back out by it. */
    static void carryOff(ServerPlayer caster, Entity target) {
        if (target.level().dimension() != KamuiDimensions.KAMUI_DIMENSION) sendToKamui(caster, target, false);
    }

    private static boolean sendToKamui(ServerPlayer caster, Entity target) {
        return sendToKamui(caster, target, true);
    }

    private static boolean sendToKamui(ServerPlayer caster, Entity target, boolean burst) {
        MinecraftServer server = caster.getServer();
        ServerLevel destination = server == null ? null : server.getLevel(KamuiDimensions.KAMUI_DIMENSION);
        if (destination == null || server == null) {
            caster.displayClientMessage(ModText.text("message.kamui_unavailable"), true);
            return false;
        }

        if (target.level() == destination) {
            if (!(target instanceof ServerPlayer serverPlayer)) {
                caster.displayClientMessage(ModText.text("message.kamui.player_return_only"), true);
                return false;
            }
            particleBurst(destination, serverPlayer.getBoundingBox().getCenter());
            return KamuiDimensions.returnToSource(serverPlayer, server);
        }

        if (burst) particleBurst(caster.serverLevel(), target.getBoundingBox().getCenter());
        destination.getChunk(((int)DESTINATION_X) >> 4, ((int)DESTINATION_Z) >> 4);
        prepareArrival(destination);
        if (target instanceof ServerPlayer serverPlayer) {
            KamuiDimensions.rememberSourcePosition(serverPlayer);
            serverPlayer.stopRiding();
            serverPlayer.teleportTo(destination, DESTINATION_X, DESTINATION_Y, DESTINATION_Z,
                    serverPlayer.getYRot(), serverPlayer.getXRot());
            serverPlayer.setDeltaMovement(Vec3.ZERO);
        } else {
            Vec3 motion = target.getDeltaMovement();
            Entity transferred = target.changeDimension(destination, new ITeleporter() {
                @Override
                public Entity placeEntity(Entity entity, ServerLevel currentWorld, ServerLevel destinationWorld,
                                          float yaw, Function<Boolean, Entity> repositionEntity) {
                    Entity placed = repositionEntity.apply(false);
                    placed.teleportTo(DESTINATION_X, DESTINATION_Y, DESTINATION_Z);
                    placed.setDeltaMovement(motion);
                    return placed;
                }
            });
            if (transferred == null) {
                caster.displayClientMessage(ModText.text("message.kamui.transfer_failed"), true);
                return false;
            }
        }
        destination.playSound(null, DESTINATION_X, DESTINATION_Y, DESTINATION_Z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2F, 0.55F);
        return true;
    }

    private static Entity findAimedEntity(ServerPlayer player, double range, boolean livingOnly) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB search = player.getBoundingBox().expandTowards(look.scale(range)).inflate(livingOnly ? 1.0D : 1.6D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player.level(), player, eye, end, search,
                entity -> entity != player && !entity.isSpectator() && (!livingOnly || entity instanceof LivingEntity),
                (float)(range * range)
        );
        if (hit != null) {
            return hit.getEntity();
        }

        Entity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity entity : player.level().getEntities(player, search,
                entity -> entity != player && !entity.isSpectator()
                        && (!livingOnly || entity instanceof LivingEntity))) {
            Vec3 center = entity.getBoundingBox().getCenter();
            Vec3 offset = center.subtract(eye);
            double along = offset.dot(look);
            if (along < 0.0D || along > range) {
                continue;
            }
            double perpendicularSq = Math.max(0.0D, offset.lengthSqr() - along * along);
            double tolerance = livingOnly ? 1.75D : Math.max(1.5D, entity.getBbWidth() * 0.5D + 1.0D);
            if (perpendicularSq > tolerance * tolerance) {
                continue;
            }
            double score = perpendicularSq * 10.0D + along * 0.001D;
            if (score < bestScore) {
                best = entity;
                bestScore = score;
            }
        }
        return best;
    }

    private static boolean isTouching(ServerPlayer player, LivingEntity target) {
        return Math.abs(player.getX() - target.getX()) <= 1.5D
                && Math.abs(player.getZ() - target.getZ()) <= 1.5D
                && Math.abs(player.getY() - target.getY()) <= 2.25D;
    }

    private static WoodCloneEntity spawnEcho(ServerLevel kamui, ServerPlayer owner) {
        kamui.getChunk(((int)ECHO_X) >> 4, ((int)ECHO_Z) >> 4);
        discardDuplicateEchoes(kamui, owner.getUUID(), null);
        WoodCloneEntity echo = ModEntities.WOOD_CLONE.get().create(kamui);
        if (echo == null) {
            return null;
        }
        echo.setOwnerUUID(owner.getUUID());
        echo.setTame(true);
        echo.setNoAi(true);
        echo.setPersistenceRequired();
        echo.setHealth(echo.getMaxHealth());
        echo.moveTo(ECHO_X, ECHO_Y, ECHO_Z, owner.getYRot(), 0.0F);
        echo.setCustomName(ModText.text("entity.kamui_vulnerable_body", owner.getDisplayName()));
        echo.setCustomNameVisible(true);
        echo.getPersistentData().putUUID(ECHO_OWNER_KEY, owner.getUUID());
        return kamui.addFreshEntity(echo) ? echo : null;
    }

    private static void enablePhasing(ServerPlayer player) {
        // Keep the original game mode so every body part remains rendered.
        // Collision/flight are supplied explicitly and interactions are
        // rejected by the existing Kamui guards.
        player.noPhysics = true;
        player.fallDistance = 0.0F;
        if (!player.getAbilities().mayfly || !player.getAbilities().flying) {
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }
    }

    private static void syncState(ServerPlayer player, boolean active) {
        ModNetworking.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new ClientboundKamuiIntangibilityPacket(player.getUUID(), active)
        );
    }

    private static void prepareArrival(ServerLevel destination) {
        BlockPos feet = BlockPos.containing(DESTINATION_X, DESTINATION_Y, DESTINATION_Z);
        destination.setBlockAndUpdate(feet.below(), Blocks.OBSIDIAN.defaultBlockState());
        destination.setBlockAndUpdate(feet, Blocks.AIR.defaultBlockState());
        destination.setBlockAndUpdate(feet.above(), Blocks.AIR.defaultBlockState());
    }

    private static void discardEcho(MinecraftServer server, UUID echoUuid, UUID ownerUuid) {
        if (server == null) {
            return;
        }
        ServerLevel kamui = server.getLevel(KamuiDimensions.KAMUI_DIMENSION);
        if (kamui == null) {
            return;
        }
        if (echoUuid != null && kamui.getEntity(echoUuid) instanceof WoodCloneEntity echo) {
            echo.discard();
        }
        discardDuplicateEchoes(kamui, ownerUuid, null);
    }

    private static void discardDuplicateEchoes(ServerLevel kamui, UUID ownerUuid, UUID keepUuid) {
        for (WoodCloneEntity echo : kamui.getEntitiesOfClass(WoodCloneEntity.class,
                new AABB(ECHO_X - 64.0D, ECHO_Y - 32.0D, ECHO_Z - 64.0D,
                        ECHO_X + 64.0D, ECHO_Y + 32.0D, ECHO_Z + 64.0D),
                candidate -> candidate.getPersistentData().hasUUID(ECHO_OWNER_KEY)
                        && ownerUuid.equals(candidate.getPersistentData().getUUID(ECHO_OWNER_KEY)))) {
            if (keepUuid == null || !keepUuid.equals(echo.getUUID())) {
                echo.discard();
            }
        }
    }

    private static GameType storedGameMode(ServerPlayer player) {
        String name = player.getPersistentData().getString(ORIGINAL_MODE_KEY);
        GameType mode = GameType.byName(name, GameType.SURVIVAL);
        return mode == GameType.SPECTATOR ? GameType.SURVIVAL : mode;
    }

    private static void moveOutOfBlocks(ServerPlayer player) {
        if (player.level().noCollision(player)) {
            return;
        }
        BlockPos origin = player.blockPosition();
        for (int radius = 1; radius <= 8; radius++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        BlockPos pos = origin.offset(dx, dy, dz);
                        if (player.level().getBlockState(pos).getCollisionShape(player.level(), pos).isEmpty()
                                && player.level().getBlockState(pos.above()).getCollisionShape(player.level(), pos.above()).isEmpty()) {
                            player.teleportTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
                            return;
                        }
                    }
                }
            }
        }
    }

    private static void particleBurst(ServerLevel level, Vec3 center) {
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z,
                55, 0.6D, 0.8D, 0.6D, 0.12D);
    }

    private record IntangibilityState(
            GameType originalMode,
            UUID echoUuid,
            boolean originalMayFly,
            boolean originalFlying,
            long expiresAt
    ) {
    }
}
