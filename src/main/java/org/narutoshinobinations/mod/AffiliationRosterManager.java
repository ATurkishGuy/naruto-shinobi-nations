package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.network.PacketDistributor;

/** Server-authoritative village/organization roster and Kage summons. */
public final class AffiliationRosterManager {
    private AffiliationRosterManager() { }

    public static boolean canManage(ServerPlayer player) {
        VillageStorageData.Context context = VillageStorageData.context(player);
        return context != null && VillageStorageData.isManager(player, context);
    }

    public static void sync(ServerPlayer player) {
        VillageStorageData.Context context = VillageStorageData.context(player);
        if (context == null || !VillageStorageData.isManager(player, context)) {
            player.sendSystemMessage(ModText.text("message.affiliation_roster.manager_only"));
            return;
        }
        List<ClientboundAffiliationRosterPacket.PlayerEntry> players = player.getServer().getPlayerList().getPlayers()
                .stream().filter(candidate -> VillageStorageData.isMember(candidate, context))
                .sorted(Comparator.comparing(ServerPlayer::getScoreboardName, String.CASE_INSENSITIVE_ORDER))
                .map(candidate -> new ClientboundAffiliationRosterPacket.PlayerEntry(
                        candidate.getUUID(), candidate.getScoreboardName())).toList();
        List<ClientboundAffiliationRosterPacket.NpcEntry> npcs = variants(context).stream()
                .sorted(Comparator.comparing(NarutoNpcVariant::key))
                .map(variant -> new ClientboundAffiliationRosterPacket.NpcEntry(variant.key(), variant.unique()))
                .toList();
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ClientboundAffiliationRosterPacket(context.name(),
                        context.organization(), players, npcs, context.builtInOrganizationKey()));
    }

    public static void call(ServerPlayer kage, ServerboundAffiliationCallPacket packet) {
        VillageStorageData.Context context = VillageStorageData.context(kage);
        if (context == null || !VillageStorageData.isManager(kage, context)) {
            kage.sendSystemMessage(ModText.text("message.affiliation_roster.manager_only"));
            return;
        }
        if (packet.type() == ServerboundAffiliationCallPacket.Type.PLAYER) callPlayer(kage, context, packet.target());
        else callNpc(kage, context, packet.target());
    }

    private static void callPlayer(ServerPlayer kage, VillageStorageData.Context context, String rawUuid) {
        try {
            ServerPlayer target = kage.getServer().getPlayerList().getPlayer(UUID.fromString(rawUuid));
            if (target == null || !VillageStorageData.isMember(target, context)) {
                kage.sendSystemMessage(ModText.text("message.affiliation_roster.player_unavailable"));
                return;
            }
            target.sendSystemMessage(ModText.text("message.affiliation_roster.kage_call", kage.getScoreboardName(),
                    kage.serverLevel().dimension().location().toString(), kage.getBlockX(), kage.getBlockY(), kage.getBlockZ()));
            kage.sendSystemMessage(ModText.text("message.affiliation_roster.player_called", target.getScoreboardName()));
        } catch (IllegalArgumentException ignored) {
            kage.sendSystemMessage(ModText.text("message.affiliation_roster.player_unavailable"));
        }
    }

    private static void callNpc(ServerPlayer kage, VillageStorageData.Context context, String variantKey) {
        NarutoNpcVariant variant = NarutoNpcVariant.fromKey(variantKey);
        if (variant == null || !variants(context).contains(variant)) {
            kage.sendSystemMessage(ModText.text("message.affiliation_roster.npc_unavailable"));
            return;
        }
        MinecraftServer server = kage.getServer();
        NarutoNpcEntity npc = findLoaded(server, variant);
        if (npc == null && variant.unique()) npc = loadTracked(server, variant);
        if (npc == null && !canSpawn(kage.serverLevel(), variant)
                || npc != null && hasOtherCommander(kage, npc)) {
            kage.sendSystemMessage(ModText.text("message.affiliation_roster.npc_unavailable"));
            return;
        }
        if (npc == null) {
            npc = spawn(kage.serverLevel(), variant, summonPosition(kage.serverLevel(), kage, variant.key().hashCode()));
        } else if (npc.level() != kage.serverLevel() || npc.distanceToSqr(kage) > 80.0D * 80.0D) {
            BlockPos destination = summonPosition(kage.serverLevel(), kage, variant.key().hashCode());
            npc = moveNpc(npc, kage.serverLevel(), destination);
        }
        if (npc == null || !npc.isAlive() || npc.level() != kage.serverLevel()) {
            kage.sendSystemMessage(ModText.text("message.affiliation_roster.npc_unavailable"));
            return;
        }
        npc.assignOrder(kage, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
        kage.sendSystemMessage(ModText.text("message.affiliation_roster.npc_called", variant.displayComponent()));
    }

    static NarutoNpcEntity moveNpc(NarutoNpcEntity npc, ServerLevel destination, BlockPos pos) {
        ServerLevel origin = (ServerLevel) npc.level();
        NarutoNpcVariant variant = npc.getVariant();
        if (origin == destination) {
            npc.teleportTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            if (variant.unique()) NarutoWorldData.get(origin).updatePosition(variant, npc.getUUID(), npc.blockPosition());
            return npc;
        }

        // Keep the transferred entity even when its destination chunk is still loading entities.
        Entity transferred = npc.changeDimension(destination, new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity entity, ServerLevel level,
                                            Function<ServerLevel, PortalInfo> defaultPortalInfo) {
                return new PortalInfo(Vec3.atBottomCenterOf(pos), entity.getDeltaMovement(),
                        entity.getYRot(), entity.getXRot());
            }

            @Override
            public Entity placeEntity(Entity entity, ServerLevel source, ServerLevel level, float yaw,
                                      Function<Boolean, Entity> repositionEntity) {
                return repositionEntity.apply(false);
            }
        });
        if (!(transferred instanceof NarutoNpcEntity moved)) return null;
        if (variant.unique()) {
            NarutoWorldData.get(origin).forgetTrackedPosition(variant, moved.getUUID());
            NarutoWorldData.get(destination).markSpawned(variant, moved.getUUID(), moved.blockPosition());
        }
        return moved;
    }

    static List<NarutoNpcVariant> variants(VillageStorageData.Context context) {
        if (context.kind() == VillageStorageData.Kind.ORGANIZATION) {
            BuiltInOrganization organization = context.builtInOrganization();
            return organization == null ? List.of() : organization.roster();
        }
        List<NarutoNpcVariant> result = new ArrayList<>();
        ShinobiVillage village = context.kind() == VillageStorageData.Kind.STANDARD_VILLAGE
                ? ShinobiVillage.fromKey(context.detail()) : null;
        for (NarutoNpcVariant variant : NarutoNpcVariant.values()) {
            if (village != null && VillageAffiliation.of(variant) == village) result.add(variant);
        }
        return result;
    }

    private static boolean hasOtherCommander(ServerPlayer kage, NarutoNpcEntity npc) {
        UUID commander = npc.getCommanderUuid();
        return commander != null && !commander.equals(kage.getUUID());
    }

    private static boolean canSpawn(ServerLevel level, NarutoNpcVariant variant) {
        if (!variant.unique()) return true;
        if (canonicalUuid(level.getServer(), variant) != null) return false;
        return !NarutoWorldData.get(level.getServer().overworld()).wasKilled(variant)
                || NarutoNpcPopulationManager.uniqueRespawn.test(level, variant);
    }

    private static UUID canonicalUuid(MinecraftServer server, NarutoNpcVariant variant) {
        UUID uuid = NarutoNpcPopulationData.get(server).uniqueOwner(variant);
        if (uuid != null) return uuid;
        for (ServerLevel level : server.getAllLevels()) {
            NarutoWorldData data = NarutoWorldData.get(level);
            if (data.isAlive(variant) && data.uuid(variant) != null) return data.uuid(variant);
        }
        return null;
    }

    static NarutoNpcEntity findLoaded(MinecraftServer server, NarutoNpcVariant variant) {
        UUID uuid = variant.unique() ? canonicalUuid(server, variant) : null;
        if (variant.unique() && uuid == null) return null;
        for (ServerLevel level : server.getAllLevels()) {
            if (uuid != null) {
                Entity entity = level.getEntity(uuid);
                if (eligible(entity, variant)) return (NarutoNpcEntity) entity;
            } else {
                for (Entity entity : level.getAllEntities()) {
                    if (eligible(entity, variant)) return (NarutoNpcEntity) entity;
                }
            }
        }
        return null;
    }

    private static boolean eligible(Entity entity, NarutoNpcVariant variant) {
        return entity instanceof NarutoNpcEntity npc && npc.getVariant() == variant && npc.isAlive()
                && !ShinobiHire.isHired(npc) && !npc.wasManuallySpawned() && !npc.isShadowClone()
                && !npc.getPersistentData().getBoolean("NsnStoryFoe");
    }

    private static NarutoNpcEntity loadTracked(MinecraftServer server, NarutoNpcVariant variant) {
        UUID uuid = canonicalUuid(server, variant);
        if (uuid == null) return null;
        for (ServerLevel level : server.getAllLevels()) {
            NarutoWorldData data = NarutoWorldData.get(level);
            BlockPos pos = data.position(variant);
            if (!data.isAlive(variant) || pos == null || !uuid.equals(data.uuid(variant))) continue;
            ChunkPos chunk = new ChunkPos(pos);
            level.getChunkSource().addRegionTicket(TicketType.POST_TELEPORT, chunk, 1, uuid.hashCode());
            level.getChunk(chunk.x, chunk.z);
            Entity loaded = level.getEntity(uuid);
            if (eligible(loaded, variant)) return (NarutoNpcEntity) loaded;
        }
        return null;
    }

    private static NarutoNpcEntity spawn(ServerLevel level, NarutoNpcVariant variant, BlockPos pos) {
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
        if (npc == null) return null;
        npc.setVariant(variant);
        npc.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        npc.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        return level.addFreshEntity(npc) ? npc : null;
    }

    private static BlockPos summonPosition(ServerLevel level, ServerPlayer player, int seed) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = Math.floorMod(seed + attempt * 83, 360) * Math.PI / 180.0D;
            int distance = 70 + Math.floorMod(seed + attempt * 7, 11);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            level.getChunk(x >> 4, z >> 4);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (level.getWorldBorder().isWithinBounds(pos) && level.getBlockState(pos).isAir()
                    && level.getBlockState(pos.above()).isAir()) return pos;
        }
        return player.blockPosition().offset(72, 0, 0);
    }
}
