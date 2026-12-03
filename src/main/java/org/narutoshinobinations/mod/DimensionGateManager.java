package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

public final class DimensionGateManager {
    private static final int LIFETIME_TICKS = 20 * 30;
    private static final int TRANSFER_COOLDOWN_TICKS = 35;
    private static final List<GatePair> GATES = new ArrayList<>();
    private static final Map<UUID, Long> TRANSFER_COOLDOWNS = new ConcurrentHashMap<>();
    private static final DustParticleOptions BLACK =
            new DustParticleOptions(new Vector3f(0.005F, 0.005F, 0.008F), 1.6F);
    private static final DustParticleOptions VIOLET =
            new DustParticleOptions(new Vector3f(0.2F, 0.01F, 0.35F), 1.0F);

    private DimensionGateManager() {
    }

    public static boolean begin(ServerPlayer player, JutsuType type) {
        if (!PlayerMangekyouData.hasType(player, MangekyouType.SASUKE_AMATERASU)) {
            player.displayClientMessage(ModText.text("message.dimension_gate.wrong_rinnegan"), true);
            return false;
        }
        if (player.isShiftKeyDown()) {
            int closed = closeAll(player.getUUID());
            player.displayClientMessage(ModText.text("message.dimension_gate.closed", closed), true);
            return true;
        }
        if (!JutsuCooldownManager.canUse(player, type, true)) {
            return false;
        }

        MinecraftServer server = player.getServer();
        if (server == null) {
            return false;
        }
        List<String> dimensions = server.levelKeys().stream()
                .map(key -> key.location().toString())
                .sorted(Comparator.naturalOrder())
                .toList();
        ModNetworking.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new ClientboundOpenDimensionGatePacket(dimensions)
        );
        return true;
    }

    public static boolean open(ServerPlayer player, String dimensionId, JutsuType type) {
        if (!type.hasRequirements(player, true, true)
                || !PlayerMangekyouData.hasType(player, MangekyouType.SASUKE_AMATERASU)
                || !JutsuCooldownManager.canUse(player, type, true)) {
            return false;
        }

        ResourceLocation location = ResourceLocation.tryParse(dimensionId);
        MinecraftServer server = player.getServer();
        if (location == null || server == null) {
            player.displayClientMessage(ModText.text("message.dimension_gate.invalid_dimension"), true);
            return false;
        }
        ResourceKey<Level> destinationKey = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, location);
        ServerLevel destinationLevel = server.getLevel(destinationKey);
        if (destinationLevel == null) {
            player.displayClientMessage(ModText.text("message.dimension_gate.invalid_dimension"), true);
            return false;
        }
        if (!PlayerSkillData.consumeChakra(player, type.chakraCost())) {
            player.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
            return false;
        }

        Vec3 horizontalLook = new Vec3(player.getLookAngle().x, 0.0D, player.getLookAngle().z);
        if (horizontalLook.lengthSqr() < 0.001D) {
            horizontalLook = new Vec3(0.0D, 0.0D, 1.0D);
        }
        horizontalLook = horizontalLook.normalize();
        Vec3 sourceCenter = player.position().add(horizontalLook.scale(2.2D)).add(0.0D, 1.05D, 0.0D);
        int targetX = player.blockPosition().getX();
        int targetZ = player.blockPosition().getZ();
        Vec3 destinationCenter = safeDestination(destinationLevel, targetX, targetZ);

        closeAll(player.getUUID());
        long expiresAt = server.overworld().getGameTime() + LIFETIME_TICKS;
        synchronized (GATES) {
            GATES.add(new GatePair(
                    player.getUUID(),
                    new GateEndpoint(player.level().dimension(), sourceCenter),
                    new GateEndpoint(destinationKey, destinationCenter),
                    horizontalLook,
                    expiresAt
            ));
        }
        JutsuCooldownManager.start(player, type);
        ClanJutsuManager.playJutsuSound(player, type);
        ClanJutsuManager.recordObservedJutsu(player, type);
        player.displayClientMessage(ModText.text("message.dimension_gate.opened", dimensionId), true);
        return true;
    }

    public static void tick(ServerLevel level) {
        MinecraftServer server = level.getServer();
        long now = server.overworld().getGameTime();
        TRANSFER_COOLDOWNS.entrySet().removeIf(entry -> entry.getValue() <= now);

        synchronized (GATES) {
            Iterator<GatePair> iterator = GATES.iterator();
            while (iterator.hasNext()) {
                GatePair pair = iterator.next();
                if (pair.expiresAt() <= now) {
                    iterator.remove();
                    continue;
                }
                if (pair.first().dimension().equals(level.dimension())) {
                    tickEndpoint(level, pair, pair.first(), pair.second(), now);
                }
                if (pair.second().dimension().equals(level.dimension())) {
                    tickEndpoint(level, pair, pair.second(), pair.first(), now);
                }
            }
        }
    }

    private static void tickEndpoint(ServerLevel level, GatePair pair, GateEndpoint source,
                                     GateEndpoint destination, long now) {
        renderOval(level, source.center(), pair.exitDirection(), level.getGameTime());
        AABB portalBox = new AABB(
                source.center().x - 0.7D, source.center().y - 1.05D, source.center().z - 0.7D,
                source.center().x + 0.7D, source.center().y + 1.05D, source.center().z + 0.7D
        );
        List<Entity> entities = level.getEntities(
                (Entity) null,
                portalBox,
                entity -> entity.isAlive() && entity.canChangeDimensions()
                        && !TRANSFER_COOLDOWNS.containsKey(entity.getUUID())
        );
        for (Entity entity : entities) {
            ServerLevel destinationLevel = level.getServer().getLevel(destination.dimension());
            if (destinationLevel == null) {
                continue;
            }
            TRANSFER_COOLDOWNS.put(entity.getUUID(), now + TRANSFER_COOLDOWN_TICKS);
            Vec3 exit = destination.center().add(pair.exitDirection().scale(1.8D)).add(0.0D, -1.0D, 0.0D);
            transfer(entity, destinationLevel, exit);
            level.playSound(null, source.center().x, source.center().y, source.center().z,
                    SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 0.55F);
            destinationLevel.playSound(null, exit.x, exit.y, exit.z,
                    SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 0.65F);
        }
    }

    private static void transfer(Entity entity, ServerLevel destination, Vec3 exit) {
        entity.stopRiding();
        if (entity instanceof ServerPlayer player) {
            player.teleportTo(destination, exit.x, exit.y, exit.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 motion = entity.getDeltaMovement();
        entity.changeDimension(destination, new ITeleporter() {
            @Override
            public Entity placeEntity(Entity transferred, ServerLevel currentWorld,
                                      ServerLevel destinationWorld, float yaw,
                                      Function<Boolean, Entity> repositionEntity) {
                Entity placed = repositionEntity.apply(false);
                placed.teleportTo(exit.x, exit.y, exit.z);
                placed.setDeltaMovement(motion);
                return placed;
            }
        });
    }

    private static Vec3 safeDestination(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        y = Math.max(level.getMinBuildHeight() + 2, Math.min(level.getMaxBuildHeight() - 4, y));
        BlockPos floor = new BlockPos(x, y - 1, z);
        if (level.getBlockState(floor).isAir()) {
            level.setBlock(floor, Blocks.OBSIDIAN.defaultBlockState(), 3);
        }
        BlockPos body = floor.above();
        if (!level.getBlockState(body).canBeReplaced()) {
            y += 2;
        }
        return new Vec3(x + 0.5D, y + 1.05D, z + 0.5D);
    }

    private static void renderOval(ServerLevel level, Vec3 center, Vec3 normal, long time) {
        Vec3 right = new Vec3(-normal.z, 0.0D, normal.x).normalize();
        for (int index = 0; index < 20; index++) {
            double angle = Math.PI * 2.0D * index / 20.0D + time * 0.025D;
            double horizontal = Math.cos(angle) * 0.72D;
            double vertical = Math.sin(angle) * 1.05D;
            Vec3 point = center.add(right.scale(horizontal)).add(0.0D, vertical, 0.0D);
            level.sendParticles(index % 3 == 0 ? VIOLET : BLACK,
                    point.x, point.y, point.z,
                    1, 0.015D, 0.015D, 0.015D, 0.0D);
        }
        if (time % 2L == 0L) {
            level.sendParticles(ParticleTypes.SQUID_INK,
                    center.x, center.y, center.z, 2, 0.28D, 0.65D, 0.08D, 0.005D);
        }
    }

    private static int closeAll(UUID owner) {
        int before;
        synchronized (GATES) {
            before = GATES.size();
            GATES.removeIf(pair -> pair.owner().equals(owner));
            return before - GATES.size();
        }
    }

    private record GateEndpoint(ResourceKey<Level> dimension, Vec3 center) {
    }

    private record GatePair(UUID owner, GateEndpoint first, GateEndpoint second,
                            Vec3 exitDirection, long expiresAt) {
    }
}
