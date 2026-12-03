package org.narutoshinobinations.sewishparodyaddon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;
import org.narutoshinobinations.mod.ClientboundClanVisualPacket;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.PlayerShinobiData;
import org.narutoshinobinations.mod.PlayerJutsuUnlockData;
import org.narutoshinobinations.mod.PlayerSkillData;
import org.narutoshinobinations.mod.ShinobiClan;
import org.narutoshinobinations.mod.SkillType;
import org.narutoshinobinations.mod.JutsuType;
import org.narutoshinobinations.mod.VillageAffiliation;

public final class AddonJutsuManager {
    private static final int COUNCIL_COST = 300;
    private static final long COUNCIL_COOLDOWN = 60L * 20L;
    private static final long COUNCIL_DURATION = 5L * 20L;
    private static final String[] COUNCIL_MESSAGES = {
            "message.sewish_parody_addon.council.1",
            "message.sewish_parody_addon.council.2",
            "message.sewish_parody_addon.council.3",
            "message.sewish_parody_addon.council.4",
            "message.sewish_parody_addon.council.5"
    };
    private static final int[] LAND_COST_PERCENT = {20, 40, 60, 80, 100};
    private static final Map<UUID, FreezeState> FROZEN = new HashMap<>();
    private static final Map<UUID, Territory> TERRITORIES = new HashMap<>();
    private static final DustParticleOptions CYAN_DUST = new DustParticleOptions(new Vector3f(0.10F, 0.85F, 1.0F), 1.15F);

    private AddonJutsuManager() {
    }

    public static boolean castCouncil(ServerPlayer caster, boolean controlDown) {
        if (!canUse(caster, JutsuType.SEWISH_COUNCIL_SESSION)) return false;
        if (PlayerSkillData.get(caster, SkillType.GENJUTSU) < 250) {
            caster.displayClientMessage(Component.translatable("message.sewish_parody_addon.genjutsu_required", 250), true);
            return false;
        }
        long now = caster.serverLevel().getGameTime();
        long remaining = AddonPlayerData.councilCooldown(caster) - now;
        if (remaining > 0) {
            caster.displayClientMessage(Component.translatable("message.sewish_parody_addon.cooldown",
                    (remaining + 19L) / 20L), true);
            return false;
        }
        if (!PlayerSkillData.consumeChakra(caster, COUNCIL_COST)) {
            caster.displayClientMessage(Component.translatable("message.sewish_parody_addon.not_enough_chakra"), true);
            return false;
        }
        AddonPlayerData.setCouncilCooldown(caster, now + COUNCIL_COOLDOWN);
        ServerLevel level = caster.serverLevel();
        List<ServerPlayer> attendees = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && player.distanceToSqr(caster) <= 144.0D) attendees.add(player);
        }
        if (!attendees.contains(caster)) attendees.add(caster);
        boolean alternateEnding = caster.getRandom().nextFloat() < 0.10F;
        for (ServerPlayer player : attendees) {
            FROZEN.put(player.getUUID(), new FreezeState(level.dimension(), player.position(), now,
                    now + COUNCIL_DURATION, alternateEnding, -1));
            player.connection.send(new ClientboundSetTitlesAnimationPacket(2, 16, 2));
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new ClientboundClanVisualPacket("", 0, 0.0F, (int)COUNCIL_DURATION, 0.08F));
            spawnCouncilParticles(level, player.position());
        }
        return true;
    }

    public static boolean castPromisedLand(ServerPlayer caster, boolean controlDown) {
        if (!canUse(caster, JutsuType.SEWISH_PROMISED_LAND)) return false;
        if (controlDown) {
            Territory removed = TERRITORIES.remove(caster.getUUID());
            caster.sendSystemMessage(Component.translatable(removed == null
                    ? "message.sewish_parody_addon.land_not_active"
                    : "message.sewish_parody_addon.land_removed"));
            return removed != null;
        }
        if (PlayerSkillData.get(caster, SkillType.NINJUTSU) < 500) {
            caster.displayClientMessage(Component.translatable("message.sewish_parody_addon.ninjutsu_required", 500), true);
            return false;
        }
        Territory current = TERRITORIES.get(caster.getUUID());
        int nextStage = current == null || current.dimension != caster.level().dimension()
                ? 1 : Math.min(LAND_COST_PERCENT.length, current.stage + 1);
        int percent = LAND_COST_PERCENT[nextStage - 1];
        int cost = Math.max(1, (int)Math.ceil(PlayerSkillData.getMaxChakra(caster) * percent / 100.0D));
        if (!PlayerSkillData.consumeChakra(caster, cost)) {
            caster.displayClientMessage(Component.translatable("message.sewish_parody_addon.not_enough_chakra"), true);
            return false;
        }
        BlockPos center = current == null || current.dimension != caster.level().dimension()
                ? lookedBlock(caster) : current.center;
        Territory territory = new Territory(caster.level().dimension(), center, nextStage, new HashSet<>());
        TERRITORIES.put(caster.getUUID(), territory);
        caster.sendSystemMessage(Component.translatable(nextStage == 1
                ? "message.sewish_parody_addon.land_claimed"
                : "message.sewish_parody_addon.land_expanded"));
        spawnStar(caster.serverLevel(), Vec3.atCenterOf(center).add(0.0D, 1.2D, 0.0D));
        return true;
    }

    public static void tick(MinecraftServer server) {
        tickFrozen(server);
        if (server.getTickCount() % 10 == 0) tickTerritories(server);
    }

    public static void removePlayer(UUID player) {
        FROZEN.remove(player);
        TERRITORIES.remove(player);
        for (Territory territory : TERRITORIES.values()) territory.playersInside.remove(player);
    }

    private static void tickFrozen(MinecraftServer server) {
        Iterator<Map.Entry<UUID, FreezeState>> iterator = FROZEN.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, FreezeState> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            FreezeState state = entry.getValue();
            if (player == null || !player.isAlive() || player.level().dimension() != state.dimension
                    || player.serverLevel().getGameTime() >= state.endsAt) {
                if (player != null) player.connection.send(new ClientboundClearTitlesPacket(false));
                iterator.remove();
                continue;
            }
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
            if (player.position().distanceToSqr(state.position) > 0.0025D) {
                player.teleportTo(player.serverLevel(), state.position.x, state.position.y, state.position.z,
                        player.getYRot(), player.getXRot());
            }
            int message = (int)((player.serverLevel().getGameTime() - state.startedAt) / 20L);
            if (message >= 0 && message < COUNCIL_MESSAGES.length && message != state.lastMessage) {
                String key = message == 4 && state.alternateEnding
                        ? "message.sewish_parody_addon.council.alternate" : COUNCIL_MESSAGES[message];
                player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(key)));
                entry.setValue(state.withLastMessage(message));
            }
        }
    }

    private static void tickTerritories(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Territory>> iterator = TERRITORIES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Territory> entry = iterator.next();
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            Territory territory = entry.getValue();
            if (owner == null || !owner.isAlive() || owner.level().dimension() != territory.dimension) {
                iterator.remove();
                continue;
            }
            int half = territory.stage + 1;
            ServerLevel level = owner.serverLevel();
            Set<UUID> currentOccupants = new HashSet<>();
            for (ServerPlayer player : level.players()) {
                if (!inside(player.position(), territory.center, half)) continue;
                currentOccupants.add(player.getUUID());
                if (territory.playersInside.add(player.getUUID())) {
                    showPromisedLandWarning(player);
                }
                if (isFriendly(owner, player)) {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 2, false, false, true));
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 2, false, false, true));
                }
            }
            territory.playersInside.retainAll(currentOccupants);
            drawBoundary(level, territory.center, half);
        }
    }

    private static boolean isFriendly(ServerPlayer owner, ServerPlayer player) {
        return PlayerShinobiData.hasClan(player, ShinobiClan.SEWISH_PARODY)
                || owner.isAlliedTo(player)
                || VillageAffiliation.areProtectedAllies(owner.serverLevel(), owner, player);
    }

    private static void showPromisedLandWarning(ServerPlayer player) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 15));
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.translatable("message.sewish_parody_addon.land_entered_title")));
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                Component.translatable("message.sewish_parody_addon.land_entered_subtitle")));
    }

    private static boolean canUse(ServerPlayer player, JutsuType jutsuType) {
        if (!PlayerShinobiData.hasClan(player, ShinobiClan.SEWISH_PARODY) || !AddonPlayerData.confirmed(player)) {
            player.displayClientMessage(Component.translatable("message.sewish_parody_addon.clan_required"), true);
            return false;
        }
        if (!PlayerJutsuUnlockData.hasUnlocked(player, jutsuType)) {
            player.displayClientMessage(Component.translatable("message.sewish_parody_addon.not_unlocked"), true);
            return false;
        }
        return true;
    }

    private static BlockPos lookedBlock(ServerPlayer player) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(64.0D));
        BlockHitResult hit = player.serverLevel().clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : BlockPos.containing(end);
    }

    private static boolean inside(Vec3 position, BlockPos center, int half) {
        return Math.abs(position.x - (center.getX() + 0.5D)) <= half + 0.5D
                && Math.abs(position.z - (center.getZ() + 0.5D)) <= half + 0.5D
                && Math.abs(position.y - center.getY()) <= 12.0D;
    }

    private static void drawBoundary(ServerLevel level, BlockPos center, int half) {
        double y = center.getY() + 1.05D;
        for (int offset = -half; offset <= half; offset++) {
            level.sendParticles(CYAN_DUST, center.getX() + offset + 0.5D, y, center.getZ() - half + 0.5D, 1, 0, 0, 0, 0);
            level.sendParticles(CYAN_DUST, center.getX() + offset + 0.5D, y, center.getZ() + half + 0.5D, 1, 0, 0, 0, 0);
            level.sendParticles(CYAN_DUST, center.getX() - half + 0.5D, y, center.getZ() + offset + 0.5D, 1, 0, 0, 0, 0);
            level.sendParticles(CYAN_DUST, center.getX() + half + 0.5D, y, center.getZ() + offset + 0.5D, 1, 0, 0, 0, 0);
        }
    }

    private static void spawnCouncilParticles(ServerLevel level, Vec3 center) {
        ItemParticleOption paper = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.PAPER));
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2.0D * i / 12.0D;
            double x = center.x + Math.cos(angle) * 2.4D;
            double z = center.z + Math.sin(angle) * 2.4D;
            level.sendParticles(i % 3 == 0 ? ParticleTypes.ANGRY_VILLAGER : paper,
                    x, center.y + 1.1D, z, 3, 0.12D, 0.25D, 0.12D, 0.01D);
        }
    }

    private static void spawnStar(ServerLevel level, Vec3 center) {
        int[] order = {0, 2, 4, 1, 3, 0};
        Vec3[] points = new Vec3[5];
        for (int i = 0; i < 5; i++) {
            double angle = -Math.PI / 2.0D + i * Math.PI * 2.0D / 5.0D;
            points[i] = center.add(Math.cos(angle) * 2.0D, 0.0D, Math.sin(angle) * 2.0D);
        }
        for (int i = 0; i < order.length - 1; i++) {
            Vec3 a = points[order[i]], b = points[order[i + 1]];
            for (int step = 0; step <= 10; step++) {
                Vec3 point = a.lerp(b, step / 10.0D);
                level.sendParticles(CYAN_DUST, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            }
        }
    }

    private record FreezeState(ResourceKey<Level> dimension, Vec3 position, long startedAt, long endsAt,
                               boolean alternateEnding, int lastMessage) {
        FreezeState withLastMessage(int message) {
            return new FreezeState(dimension, position, startedAt, endsAt, alternateEnding, message);
        }
    }

    private static final class Territory {
        private final ResourceKey<Level> dimension;
        private final BlockPos center;
        private final int stage;
        private final Set<UUID> playersInside;

        private Territory(ResourceKey<Level> dimension, BlockPos center, int stage, Set<UUID> playersInside) {
            this.dimension = dimension;
            this.center = center;
            this.stage = stage;
            this.playersInside = playersInside;
        }
    }
}
