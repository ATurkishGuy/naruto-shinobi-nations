package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Who works for which village, and who is coming back. Workers are counted per village (also while unloaded or
 * waiting to come back) so the village cap holds. NPCs that belonged to a player (squad members and workers)
 * come back after they die, if World Settings allow it: a minute later, in their village's centre, with the same
 * commander, empty-handed (their things dropped where they fell).
 */
public final class ShinobiWorkforceData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_workforce";
    public static final int RESPAWN_DELAY_TICKS = 20 * 60;

    private final Map<String, Set<UUID>> workers = new HashMap<>();
    private final List<Respawn> pending = new ArrayList<>();
    /** Villages whose guards the game splits into day and night watch by itself. */
    private final Set<String> autoWatch = new HashSet<>();

    private record Respawn(String variant, UUID commander, String village, int skin, ResourceKey<Level> dimension,
                           BlockPos fallback, long due, int zone) {}

    public static ShinobiWorkforceData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ShinobiWorkforceData::load, ShinobiWorkforceData::new, DATA_NAME);
    }

    /** The key workers of this player count against: their village, group or organization; alone, themself. */
    public static String villageKey(ServerPlayer player) {
        DiplomacyVillageRef ref = DiplomacyVillageRef.forPlayer(player);
        return ref != null ? ref.key() : "player:" + player.getUUID();
    }

    /** How many of a village's NPCs are on their way back after dying. */
    public int returning(String village) {
        return (int) pending.stream().filter(r -> r.village.equals(village)).count();
    }

    /** Workers of a village alive or on their way back. */
    public int workerCount(String village) {
        int waiting = (int) pending.stream()
                .filter(r -> r.village.equals(village) && r.variant.equals(NarutoNpcVariant.SHINOBI_WORKER.key())).count();
        return workers.getOrDefault(village, Set.of()).size() + waiting;
    }

    void registerWorker(String village, UUID worker) {
        if (workers.computeIfAbsent(village, ignored -> new HashSet<>()).add(worker)) setDirty();
    }

    /** Tests: who is registered for a village and what is pending for it. */
    String debugWorkers(String village) {
        StringBuilder text = new StringBuilder();
        for (UUID id : workers.getOrDefault(village, Set.of())) text.append(id.toString(), 0, 8).append(' ');
        for (Respawn respawn : pending) if (respawn.village.equals(village)) text.append("pending:").append(respawn.variant).append(' ');
        return text.toString();
    }

    void unregisterWorker(UUID worker) {
        for (Set<UUID> set : workers.values()) {
            if (set.remove(worker)) setDirty();
        }
    }

    void scheduleRespawn(NarutoNpcEntity npc, long now) {
        pending.add(new Respawn(npc.getVariant().key(), npc.getCommanderUuid(), npc.homeVillage(), npc.getSkinVariant(),
                npc.level().dimension(), npc.blockPosition(), now + RESPAWN_DELAY_TICKS, npc.workZone()));
        setDirty();
    }

    public boolean autoWatch(String village) { return autoWatch.contains(village); }

    void setAutoWatch(String village, boolean on) {
        if (on ? autoWatch.add(village) : autoWatch.remove(village)) setDirty();
    }

    /** Every other guard of each auto-watch village (in a fixed order) on the night watch, newcomers included. */
    void balanceWatches(MinecraftServer server) {
        if (autoWatch.isEmpty()) return;
        Map<String, List<NarutoNpcEntity>> byVillage = new HashMap<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
                if (entity instanceof NarutoNpcEntity npc && npc.isAlive() && npc.villageGuard() && autoWatch.contains(npc.villageKey())) {
                    byVillage.computeIfAbsent(npc.villageKey(), ignored -> new ArrayList<>()).add(npc);
                }
            }
        }
        for (List<NarutoNpcEntity> guards : byVillage.values()) {
            guards.sort(java.util.Comparator.comparing(npc -> npc.getUUID().toString()));
            for (int i = 0; i < guards.size(); i++) guards.get(i).setNightWatch(i % 2 == 1);
        }
    }

    int pendingCount() {
        return pending.size();
    }

    /** Once a second: brings back whoever's minute is up. */
    public void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        if (now % 200 == 0) balanceWatches(server);
        if (now % 20 != 0 || pending.isEmpty()) return;
        for (Iterator<Respawn> it = pending.iterator(); it.hasNext(); ) {
            Respawn respawn = it.next();
            if (respawn.due > now) continue;
            ServerLevel level = server.getLevel(respawn.dimension);
            if (level == null) level = server.overworld();
            it.remove();
            setDirty();
            bringBack(level, respawn);
        }
    }

    /** Tests: everyone waiting comes back now; returns who came back. */
    List<NarutoNpcEntity> respawnAllNow(MinecraftServer server) {
        List<Respawn> due = new ArrayList<>(pending);
        pending.clear();
        setDirty();
        List<NarutoNpcEntity> back = new ArrayList<>();
        for (Respawn respawn : due) {
            ServerLevel level = server.getLevel(respawn.dimension);
            NarutoNpcEntity npc = bringBack(level == null ? server.overworld() : level, respawn);
            if (npc != null) back.add(npc);
        }
        return back;
    }

    /** Spawns a returning NPC at its village centre (the main villages), else where it fell. */
    private NarutoNpcEntity bringBack(ServerLevel level, Respawn respawn) {
        BlockPos at = villageCentre(level, respawn.village);
        if (at == null) at = respawn.fallback;
        at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
        if (npc == null) return null;
        NarutoNpcVariant variant = NarutoNpcVariant.fromKey(respawn.variant);
        npc.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        npc.setVariant(variant);
        npc.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
        npc.setSkinVariant(respawn.skin);
        npc.restoreOwner(respawn.commander, respawn.village);
        if (variant == NarutoNpcVariant.SHINOBI_WORKER || respawn.zone != 0) npc.makeVillageWorker(respawn.village);
        if (!level.addFreshEntity(npc)) return null;
        if (variant == NarutoNpcVariant.SHINOBI_WORKER) registerWorker(respawn.village, npc.getUUID());
        // back to the work zone it had, if that zone is still there
        WorkZoneData zones = WorkZoneData.get(level.getServer());
        WorkZoneData.Zone zone = respawn.zone == 0 ? null : zones.zone(respawn.zone);
        if (zone != null) {
            npc.setWorkZone(zone.id);
            zone.workers.add(npc.getUUID());
            zones.changed();
        }
        if (variant.unique()) NarutoWorldData.get(level).markSpawned(variant, npc.getUUID(), npc.blockPosition());
        return npc;
    }

    /** The centre of one of the five main villages in the Shinobi World, or null for any other village. */
    static BlockPos villageCentre(ServerLevel level, String village) {
        ShinobiVillage standard = ShinobiVillage.fromKey(village);
        if (standard == null || !ShinobiDimensions.isShinobiWorld(level)) return null;
        ShinobiMapZones.Zone zone = switch (standard) {
            case LEAF -> ShinobiMapZones.Zone.KONOHA;
            case SAND -> ShinobiMapZones.Zone.SUNAGAKURE;
            case MIST -> ShinobiMapZones.Zone.KIRIGAKURE;
            case CLOUD -> ShinobiMapZones.Zone.KUMOGAKURE;
            case STONE -> ShinobiMapZones.Zone.IWAGAKURE;
        };
        return zone.horizontalCenter();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag byVillage = new CompoundTag();
        workers.forEach((village, set) -> {
            ListTag list = new ListTag();
            for (UUID id : set) {
                CompoundTag entry = new CompoundTag();
                entry.putUUID("Id", id);
                list.add(entry);
            }
            byVillage.put(village, list);
        });
        tag.put("Workers", byVillage);
        ListTag list = new ListTag();
        for (Respawn r : pending) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Variant", r.variant);
            if (r.commander != null) entry.putUUID("Commander", r.commander);
            entry.putString("Village", r.village);
            entry.putInt("Skin", r.skin);
            entry.putString("Dimension", r.dimension.location().toString());
            entry.putLong("Fallback", r.fallback.asLong());
            entry.putLong("Due", r.due);
            entry.putInt("Zone", r.zone);
            list.add(entry);
        }
        tag.put("Respawns", list);
        ListTag auto = new ListTag();
        for (String village : autoWatch) auto.add(net.minecraft.nbt.StringTag.valueOf(village));
        tag.put("AutoWatch", auto);
        return tag;
    }

    private static ShinobiWorkforceData load(CompoundTag tag) {
        ShinobiWorkforceData data = new ShinobiWorkforceData();
        CompoundTag byVillage = tag.getCompound("Workers");
        for (String village : byVillage.getAllKeys()) {
            Set<UUID> set = new HashSet<>();
            for (Tag raw : byVillage.getList(village, Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) raw;
                if (entry.hasUUID("Id")) set.add(entry.getUUID("Id"));
            }
            data.workers.put(village, set);
        }
        for (Tag raw : tag.getList("Respawns", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) raw;
            ResourceLocation dimension = ResourceLocation.tryParse(e.getString("Dimension"));
            if (dimension == null) continue;
            data.pending.add(new Respawn(e.getString("Variant"), e.hasUUID("Commander") ? e.getUUID("Commander") : null,
                    e.getString("Village"), e.getInt("Skin"), ResourceKey.create(Registries.DIMENSION, dimension),
                    BlockPos.of(e.getLong("Fallback")), e.getLong("Due"), e.getInt("Zone")));
        }
        for (Tag raw : tag.getList("AutoWatch", Tag.TAG_STRING)) data.autoWatch.add(raw.getAsString());
        return data;
    }
}
