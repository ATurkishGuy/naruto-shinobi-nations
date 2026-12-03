package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.network.PacketDistributor;

public final class SquadManager {
    private static final String ROOT = "NarutoShinobiNationsSquad";
    private static final double RECRUIT_RANGE = 2048.0D;

    private SquadManager() {
    }

    public static List<NarutoNpcEntity> members(ServerPlayer player) {
        List<NarutoNpcEntity> result = new ArrayList<>();
        for (ServerLevel level : player.getServer().getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof NarutoNpcEntity npc && npc.isAlive()
                        && player.getUUID().equals(npc.getCommanderUuid())) result.add(npc);
            }
        }
        result.sort(Comparator.comparing((NarutoNpcEntity npc) -> effectiveRank(player, npc).ordinal())
                .thenComparing(npc -> npc.getDisplayName().getString()));
        return result;
    }

    public static boolean recruit(ServerPlayer player, NarutoNpcEntity npc, boolean notify) {
        NinjaRank rank = effectiveRank(player, npc);
        if (!canRecruit(player, npc, rank)) {
            if (notify) player.sendSystemMessage(ModText.text("message.squad.cannot_recruit"));
            return false;
        }
        int limit = limit(PlayerNinjaProgressData.rank(player), rank);
        long count = members(player).stream().filter(member -> effectiveRank(player, member) == rank).count()
                + ShinobiDispatchManager.awayAtRank(player, rank);
        if (limit >= 0 && count >= limit) {
            if (notify) player.sendSystemMessage(ModText.text("message.squad.rank_limit", rank.displayComponent(), limit));
            return false;
        }
        npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
        if (notify) player.sendSystemMessage(ModText.text("message.npc.following", npc.getDisplayName()));
        return true;
    }

    public static void release(ServerPlayer player, NarutoNpcEntity npc, boolean notify) {
        if (!player.getUUID().equals(npc.getCommanderUuid())) return;
        npc.clearOrder(player);
        if (notify) player.sendSystemMessage(ModText.text("message.npc.stopped_following", npc.getDisplayName()));
    }

    public static void releaseAll(ServerPlayer player) {
        for (NarutoNpcEntity npc : members(player)) npc.clearOrder(player);
        sync(player);
    }

    public static void adjust(ServerPlayer player, NinjaRank rank, int delta) {
        if (delta > 0) {
            NarutoNpcEntity nearest = player.serverLevel().getEntitiesOfClass(
                            NarutoNpcEntity.class, player.getBoundingBox().inflate(RECRUIT_RANGE),
                            npc -> npc.getCommanderUuid() == null
                                    && effectiveRank(player, npc) == rank && canRecruit(player, npc, rank))
                    .stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
            if (nearest == null) player.sendSystemMessage(ModText.text("message.squad.no_nearby", rank.displayComponent()));
            else recruit(player, nearest, true);
        } else if (delta < 0) {
            NarutoNpcEntity member = members(player).stream()
                    .filter(npc -> effectiveRank(player, npc) == rank)
                    .max(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
            if (member != null) release(player, member, true);
        }
        sync(player);
    }

    public static void applyOrder(ServerPlayer player, SquadOrder order, List<UUID> selected,
                                  List<Long> requestedChunks) {
        List<Long> chunks = requestedChunks == null || requestedChunks.isEmpty()
                ? selectedChunks(player) : requestedChunks.stream().distinct().limit(512).toList();
        if (chunks.isEmpty()) chunks = List.of(player.chunkPosition().toLong());
        setSelectedChunks(player, chunks);
        Set<UUID> selection = selected == null ? Set.of() : Set.copyOf(selected);
        if (order == SquadOrder.SEND_ON_MISSION) {
            // a mission takes only the shinobi picked for it, never the whole squad by default
            ShinobiDispatchManager.dispatch(player, members(player).stream()
                    .filter(npc -> selection.contains(npc.getUUID())).collect(Collectors.toCollection(ArrayList::new)));
            return;
        }
        BlockPos village = villageCenter(player);
        int affected = 0;
        for (NarutoNpcEntity npc : members(player)) {
            if (!selection.isEmpty() && !selection.contains(npc.getUUID())) continue;
            long packedChunk = chunks.get(affected % chunks.size());
            ChunkPos chunk = new ChunkPos(packedChunk);
            BlockPos area = chunkCenter(player.serverLevel(), chunk.x, chunk.z);
            switch (order) {
                case RETREAT_VILLAGE -> npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.RETREAT, village);
                case DEFEND_AREA -> npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.DEFEND_AREA, area);
                case ATTACK_AREA -> npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.ATTACK_AREA, area);
                case ATTACK_EVERYTHING -> npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.ATTACK_ALL, area);
                case ATTACK_HOSTILES -> npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.ATTACK_HOSTILES, area);
                case FOLLOW_ME -> npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
                case WAIT_HERE -> npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.GUARD, npc.blockPosition());
                case SEND_ON_MISSION -> { }
            }
            affected++;
        }
        player.sendSystemMessage(ModText.text("message.squad.order_sent", affected,
                ModText.text("squad.order." + order.key)));
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        sync(player, false);
    }

    public static void sync(ServerPlayer player, boolean openScreen) {
        List<ClientboundSquadDataPacket.Member> roster = members(player).stream().map(npc ->
                new ClientboundSquadDataPacket.Member(npc.getUUID(), npc.getDisplayName().getString(),
                        effectiveRank(player, npc).key(), npc.getShinobiOrder().name().toLowerCase()))
                .collect(Collectors.toList());
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ClientboundSquadDataPacket(PlayerNinjaProgressData.rank(player).key(),
                        openScreen ? List.of(player.chunkPosition().toLong()) : selectedChunks(player),
                        roster, openScreen, AffiliationRosterManager.canManage(player)));
        if (openScreen) ClientboundVillageLandPacket.send(player);
    }

    public static int limit(NinjaRank commander, NinjaRank member) {
        if (commander == NinjaRank.KAGE) return -1;
        return switch (commander) {
            case CHUNIN -> member == NinjaRank.GENIN ? 3 : 0;
            case JONIN -> member == NinjaRank.GENIN ? 5 : member == NinjaRank.CHUNIN ? 3 : 0;
            case ANBU -> switch (member) {
                case GENIN -> 10;
                case CHUNIN -> 5;
                case JONIN -> 3;
                default -> 0;
            };
            case HALF_KAGE -> switch (member) {
                case GENIN -> 20;
                case CHUNIN -> 16;
                case JONIN -> 10;
                case ANBU -> 5;
                default -> 0;
            };
            default -> 0;
        };
    }

    private static boolean canRecruit(ServerPlayer player, NarutoNpcEntity npc, NinjaRank npcRank) {
        UUID current = npc.getCommanderUuid();
        if (current != null && !current.equals(player.getUUID())) return false;
        NinjaRank playerRank = PlayerNinjaProgressData.rank(player);
        if (playerRank == NinjaRank.KAGE && AffiliationManager.isOrganizationMember(player, npc.getVariant())
                && !ShinobiHire.isHired(npc) && !npc.isShadowClone()
                && !npc.getPersistentData().getBoolean("NsnStoryFoe")) {
            return true;
        }
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (village == null || VillageAffiliation.of(npc.getVariant()) != village) return false;
        return playerRank == NinjaRank.KAGE || limit(playerRank, npcRank) > 0;
    }

    static NinjaRank effectiveRank(ServerPlayer player, NarutoNpcEntity npc) {
        return VillageGovernanceData.get(player.serverLevel()).effectiveNpcRank(npc.getVariant());
    }

    private static BlockPos chunkCenter(ServerLevel level, int chunkX, int chunkZ) {
        int x = chunkX * 16 + 8;
        int z = chunkZ * 16 + 8;
        return level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                new BlockPos(x, 0, z));
    }

    private static BlockPos villageCenter(ServerPlayer player) {
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (village == null) return player.blockPosition();
        ShinobiMapZones.Zone zone = switch (village) {
            case LEAF -> ShinobiMapZones.Zone.KONOHA;
            case SAND -> ShinobiMapZones.Zone.SUNAGAKURE;
            case MIST -> ShinobiMapZones.Zone.KIRIGAKURE;
            case CLOUD -> ShinobiMapZones.Zone.KUMOGAKURE;
            case STONE -> ShinobiMapZones.Zone.IWAGAKURE;
        };
        if (zone == null) return player.blockPosition();
        return player.serverLevel().getHeightmapPos(
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                zone.horizontalCenter());
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT)) persistent.put(ROOT, new CompoundTag());
        return persistent.getCompound(ROOT);
    }

    public static List<Long> selectedChunks(ServerPlayer player) {
        CompoundTag data = data(player);
        long[] stored = data.getLongArray("SelectedChunks");
        if (stored.length > 0) return Arrays.stream(stored).boxed().toList();
        if (data.contains("SelectedChunkX") && data.contains("SelectedChunkZ")) {
            return List.of(ChunkPos.asLong(data.getInt("SelectedChunkX"), data.getInt("SelectedChunkZ")));
        }
        return List.of(player.chunkPosition().toLong());
    }

    private static void setSelectedChunks(ServerPlayer player, List<Long> chunks) {
        data(player).putLongArray("SelectedChunks", chunks.stream().mapToLong(Long::longValue).toArray());
    }

    public enum SquadOrder {
        RETREAT_VILLAGE("retreat_village"), DEFEND_AREA("defend_area"), ATTACK_AREA("attack_area"),
        ATTACK_EVERYTHING("attack_everything"), ATTACK_HOSTILES("attack_hostiles"),
        FOLLOW_ME("follow_me"), WAIT_HERE("wait_here"), SEND_ON_MISSION("send_mission");

        private final String key;
        SquadOrder(String key) { this.key = key; }
        public String key() { return key; }
    }
}
