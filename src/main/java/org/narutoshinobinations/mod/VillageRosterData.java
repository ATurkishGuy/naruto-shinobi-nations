package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Everyone who belongs to a village, its shinobi and its villagers, kept while they are far away (unloaded) with what
 * they were last doing, so the workforce screen (N) still lists them. An NPC notes itself every few seconds while
 * loaded and is forgotten when it dies or is removed for good. Orders given to one that is far away (a job, a name,
 * a watch) wait here and are carried out when it loads again.
 */
public final class VillageRosterData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_village_roster";

    public static final class Entry {
        UUID id;
        String village = "", name = "", rank = "genin", status = "";
        boolean villager, guard, night, squad, fixed;
        int zone;
        ResourceKey<Level> dimension = Level.OVERWORLD;
        BlockPos pos = BlockPos.ZERO;
        long seen;
    }

    /** What waits for one far away: a work zone (-1: none), a new name (null: none), a watch (0 none, 1 day, 2 night). */
    static final class Order {
        int zone = -1, watch;
        String name;
        /** When it was first called in (0: not yet). */
        long since;
    }

    private final Map<UUID, Entry> entries = new LinkedHashMap<>();
    private final Map<UUID, Order> orders = new HashMap<>();

    public static VillageRosterData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(VillageRosterData::load, VillageRosterData::new, DATA_NAME);
    }

    /** The village an NPC is listed under, or null (enemies, clones). */
    static String villageOf(NarutoNpcEntity npc) {
        if (npc.isShadowClone() || npc.getVariant().hostile()) return null;
        String village = npc.villageKey();
        return village == null || village.isEmpty() ? null : village;
    }

    /** A loaded NPC tells the roster how it is now, and carries out anything ordered while it was away. */
    static void note(ServerLevel level, NarutoNpcEntity npc) {
        VillageRosterData data = get(level.getServer());
        Order order = data.orders.remove(npc.getUUID());
        if (order != null) WorkZones.carryOut(level, npc, order);
        // it works in a zone that lost count of it: it takes its place back
        if (npc.workZone() != 0) {
            WorkZoneData zones = WorkZoneData.get(level.getServer());
            WorkZoneData.Zone zone = zones.zone(npc.workZone());
            if (zone != null && zone.workers.add(npc.getUUID())) zones.changed();
        }
        String village = villageOf(npc);
        Entry previous = data.entries.get(npc.getUUID());
        // Converted NPCs can keep serving Mist until their active assignment ends.
        if (village == null && previous != null && ShinobiVillage.MIST.key().equals(previous.village)
                && NarutoNpcSpawnManager.hasChangedOrganizationHome(npc.getVariant())
                && npc.hasOrganizationHomeAssignment()) village = previous.village;
        if (village == null) {
            if (data.entries.remove(npc.getUUID()) != null) data.setDirty();
            return;
        }
        Entry entry = data.entries.computeIfAbsent(npc.getUUID(), id -> new Entry());
        entry.id = npc.getUUID();
        entry.village = village;
        entry.name = npc.getDisplayName().getString();
        entry.rank = rank(level, npc, village).key();
        entry.villager = npc.isWorker();
        entry.guard = npc.villageGuard();
        entry.night = npc.nightWatch();
        entry.squad = npc.getCommanderUuid() != null;
        entry.fixed = npc.getVariant().unique();
        entry.zone = npc.workZone();
        entry.status = npc.workZone() == 0 ? "" : npc.workState().status;
        entry.dimension = level.dimension();
        entry.pos = npc.blockPosition();
        entry.seen = level.getServer().overworld().getGameTime();
        // a named character that died came back with a new id: its old entry would wait for it for ever
        if (entry.fixed) data.entries.values().removeIf(other -> other != entry && other.fixed && other.name.equals(entry.name)
                && other.village.equals(entry.village));
        data.setDirty();
    }

    /**
     * The rank the village sees: a village has one Kage. A Kage-strong shinobi is Kage only as its own village's
     * default Kage while no player holds the office (VillageGovernanceData); any other is a Half Kage.
     */
    static NinjaRank rank(ServerLevel level, NarutoNpcEntity npc, String village) {
        NinjaRank rank = VillageGovernanceData.get(level).effectiveNpcRank(npc.getVariant());
        ShinobiVillage own = VillageAffiliation.of(npc.getVariant());
        if (rank == NinjaRank.KAGE && (own == null || !own.key().equals(village))) return NinjaRank.HALF_KAGE;
        return rank;
    }

    void forgetIdleMist(UUID id) {
        Entry entry = entries.get(id);
        if (entry != null && ShinobiVillage.MIST.key().equals(entry.village) && !entry.squad && entry.zone == 0) {
            forget(id);
        }
    }

    void forget(UUID id) {
        if (entries.remove(id) != null | orders.remove(id) != null) setDirty();
    }

    Entry entry(UUID id) {
        return entries.get(id);
    }

    List<Entry> of(String village) {
        List<Entry> result = new ArrayList<>();
        for (Entry entry : entries.values()) if (entry.village.equals(village)) result.add(entry);
        return result;
    }

    boolean waiting(UUID id) {
        return orders.containsKey(id);
    }

    Order order(UUID id) {
        setDirty();
        return orders.computeIfAbsent(id, ignored -> new Order());
    }

    static VillageRosterData load(CompoundTag tag) {
        VillageRosterData data = new VillageRosterData();
        for (Tag raw : tag.getList("Entries", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            Entry e = new Entry();
            e.id = t.getUUID("Id");
            e.village = t.getString("Village");
            e.name = t.getString("Name");
            e.rank = t.getString("Rank");
            e.status = t.getString("Status");
            e.villager = t.getBoolean("Villager");
            e.guard = t.getBoolean("Guard");
            e.night = t.getBoolean("Night");
            e.squad = t.getBoolean("Squad");
            e.fixed = t.getBoolean("Fixed");
            e.zone = t.getInt("Zone");
            ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dimension"));
            if (dim != null) e.dimension = ResourceKey.create(Registries.DIMENSION, dim);
            e.pos = BlockPos.of(t.getLong("Pos"));
            e.seen = t.getLong("Seen");
            data.entries.put(e.id, e);
        }
        for (Tag raw : tag.getList("Orders", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            Order o = new Order();
            o.zone = t.getInt("Zone");
            o.watch = t.getInt("Watch");
            if (t.contains("Name")) o.name = t.getString("Name");
            o.since = t.getLong("Since");
            data.orders.put(t.getUUID("Id"), o);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Entry e : entries.values()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", e.id);
            t.putString("Village", e.village);
            t.putString("Name", e.name);
            t.putString("Rank", e.rank);
            t.putString("Status", e.status);
            t.putBoolean("Villager", e.villager);
            t.putBoolean("Guard", e.guard);
            t.putBoolean("Night", e.night);
            t.putBoolean("Squad", e.squad);
            t.putBoolean("Fixed", e.fixed);
            t.putInt("Zone", e.zone);
            t.putString("Dimension", e.dimension.location().toString());
            t.putLong("Pos", e.pos.asLong());
            t.putLong("Seen", e.seen);
            list.add(t);
        }
        tag.put("Entries", list);
        ListTag pending = new ListTag();
        orders.forEach((id, o) -> {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", id);
            t.putInt("Zone", o.zone);
            t.putInt("Watch", o.watch);
            if (o.name != null) t.putString("Name", o.name);
            t.putLong("Since", o.since);
            pending.add(t);
        });
        tag.put("Orders", pending);
        return tag;
    }
}
