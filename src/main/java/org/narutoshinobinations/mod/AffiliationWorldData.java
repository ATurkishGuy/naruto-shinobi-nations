package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent player-created villages, organizations, and their pending membership requests. */
public final class AffiliationWorldData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_affiliations";
    private static final UUID SYSTEM_OWNER = new UUID(0L, 0L);
    private final java.util.Map<UUID, Group> groups = new java.util.LinkedHashMap<>();
    private final java.util.Map<UUID, JoinRequest> requests = new java.util.LinkedHashMap<>();
    private boolean legacyMigrationComplete;

    public static AffiliationWorldData get(ServerLevel level) {
        ServerLevel storageLevel = level.getServer().overworld();
        AffiliationWorldData canonical = storageLevel.getDataStorage().computeIfAbsent(
                AffiliationWorldData::load, AffiliationWorldData::new, DATA_NAME);
        canonical.migrateLegacyDimensionData(level.getServer());
        return canonical;
    }

    /**
     * Early affiliation builds stored this SavedData in whichever dimension the
     * founder happened to be standing in.  Diplomacy is server-wide now, so fold
     * those old dimension-local groups into the Overworld copy exactly once.
     */
    private void migrateLegacyDimensionData(MinecraftServer server) {
        if (legacyMigrationComplete) return;
        ServerLevel overworld = server.overworld();
        for (ServerLevel candidate : server.getAllLevels()) {
            if (candidate == overworld) continue;
            AffiliationWorldData legacy = candidate.getDataStorage().computeIfAbsent(
                    AffiliationWorldData::load, AffiliationWorldData::new, DATA_NAME);
            for (Group old : legacy.groups.values()) {
                Group current = groups.get(old.id);
                if (current == null) {
                    groups.put(old.id, new Group(old.id, old.name, old.kind, old.owner,
                            old.ownerName, new LinkedHashSet<>(old.members)));
                } else current.members.addAll(old.members);
            }
            for (JoinRequest request : legacy.requests.values()) {
                requests.putIfAbsent(request.id(), request);
            }
        }
        legacyMigrationComplete = true;
        // Persist the marker even when there was nothing to import, otherwise
        // every affiliation lookup would reopen all dimension data stores.
        setDirty();
    }

    public Collection<Group> groups() {
        return groups.values().stream()
                .sorted(Comparator.comparing(Group::name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(group -> group.id().toString()))
                .toList();
    }

    public Group group(UUID id) {
        return id == null ? null : groups.get(id);
    }

    public Group group(GroupKind kind, String name) {
        if (kind == null || name == null) return null;
        return groups.values().stream()
                .filter(group -> group.kind == kind && group.name.equalsIgnoreCase(name.trim()))
                .findFirst().orElse(null);
    }

    public Group createGroup(UUID owner, String ownerName, String name, GroupKind kind) {
        UUID id = UUID.randomUUID();
        Group group = new Group(id, name, kind, owner, ownerName, new LinkedHashSet<>());
        group.members.add(owner);
        groups.put(id, group);
        setDirty();
        return group;
    }

    /** Creates an administrative group without assigning any player as owner or member. */
    public Group createUnownedGroup(String name, GroupKind kind) {
        UUID id = UUID.randomUUID();
        Group group = new Group(id, name, kind, SYSTEM_OWNER, "Server", new LinkedHashSet<>());
        groups.put(id, group);
        setDirty();
        return group;
    }

    public boolean nameExists(String name) {
        return groups.values().stream().anyMatch(group -> group.name.equalsIgnoreCase(name));
    }

    public Group removeGroup(UUID id) {
        Group removed = id == null ? null : groups.remove(id);
        if (removed == null) return null;
        String targetKey = removed.id.toString();
        requests.values().removeIf(request -> request.targetKind == TargetKind.CUSTOM_GROUP
                && request.targetKey.equals(targetKey));
        setDirty();
        return removed;
    }

    public void addMember(UUID groupId, UUID member) {
        Group group = groups.get(groupId);
        if (group != null && group.members.add(member)) setDirty();
    }

    public void removeMember(UUID groupId, UUID member) {
        Group group = groups.get(groupId);
        if (group != null && group.members.remove(member)) setDirty();
    }

    public JoinRequest createRequest(UUID applicant, String applicantName, UUID owner,
                                     TargetKind targetKind, String targetKey) {
        JoinRequest duplicate = requests.values().stream()
                .filter(request -> request.applicant.equals(applicant)
                        && request.owner.equals(owner)
                        && request.targetKind == targetKind
                        && request.targetKey.equals(targetKey))
                .findFirst().orElse(null);
        if (duplicate != null) return duplicate;
        JoinRequest request = new JoinRequest(UUID.randomUUID(), applicant, applicantName, owner,
                targetKind, targetKey);
        requests.put(request.id, request);
        setDirty();
        return request;
    }

    public JoinRequest request(UUID id) {
        return requests.get(id);
    }

    public List<JoinRequest> requestsForOwner(UUID owner) {
        return requests.values().stream().filter(request -> request.owner.equals(owner)).toList();
    }

    public void removeRequest(UUID id) {
        if (requests.remove(id) != null) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("LegacyMigrationComplete", legacyMigrationComplete);
        ListTag groupList = new ListTag();
        for (Group group : groups.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", group.id);
            entry.putString("Name", group.name);
            entry.putString("Kind", group.kind.key);
            entry.putUUID("Owner", group.owner);
            entry.putString("OwnerName", group.ownerName);
            ListTag members = new ListTag();
            for (UUID member : group.members) {
                CompoundTag memberTag = new CompoundTag();
                memberTag.putUUID("Uuid", member);
                members.add(memberTag);
            }
            entry.put("Members", members);
            groupList.add(entry);
        }
        tag.put("Groups", groupList);

        ListTag requestList = new ListTag();
        for (JoinRequest request : requests.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", request.id);
            entry.putUUID("Applicant", request.applicant);
            entry.putString("ApplicantName", request.applicantName);
            entry.putUUID("Owner", request.owner);
            entry.putString("TargetKind", request.targetKind.key);
            entry.putString("TargetKey", request.targetKey);
            requestList.add(entry);
        }
        tag.put("Requests", requestList);
        return tag;
    }

    private static AffiliationWorldData load(CompoundTag tag) {
        AffiliationWorldData data = new AffiliationWorldData();
        data.legacyMigrationComplete = tag.getBoolean("LegacyMigrationComplete");
        for (Tag raw : tag.getList("Groups", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            if (!entry.hasUUID("Id") || !entry.hasUUID("Owner")) continue;
            GroupKind kind = GroupKind.fromKey(entry.getString("Kind"));
            if (kind == null) continue;
            Set<UUID> members = new LinkedHashSet<>();
            for (Tag memberRaw : entry.getList("Members", Tag.TAG_COMPOUND)) {
                CompoundTag member = (CompoundTag) memberRaw;
                if (member.hasUUID("Uuid")) members.add(member.getUUID("Uuid"));
            }
            UUID owner = entry.getUUID("Owner");
            if (!SYSTEM_OWNER.equals(owner)) members.add(owner);
            Group group = new Group(entry.getUUID("Id"), entry.getString("Name"), kind,
                    owner, entry.getString("OwnerName"), members);
            data.groups.put(group.id, group);
        }
        for (Tag raw : tag.getList("Requests", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            if (!entry.hasUUID("Id") || !entry.hasUUID("Applicant") || !entry.hasUUID("Owner")) continue;
            TargetKind targetKind = TargetKind.fromKey(entry.getString("TargetKind"));
            if (targetKind == null) continue;
            JoinRequest request = new JoinRequest(entry.getUUID("Id"), entry.getUUID("Applicant"),
                    entry.getString("ApplicantName"), entry.getUUID("Owner"), targetKind,
                    entry.getString("TargetKey"));
            data.requests.put(request.id, request);
        }
        data.setDirty(false);
        return data;
    }

    public enum GroupKind {
        VILLAGE("village"), ORGANIZATION("organization");
        private final String key;
        GroupKind(String key) { this.key = key; }
        public String key() { return key; }
        public static GroupKind fromKey(String key) {
            for (GroupKind kind : values()) if (kind.key.equals(key)) return kind;
            return null;
        }
    }

    public enum TargetKind {
        STANDARD_VILLAGE("standard_village"), CUSTOM_GROUP("custom_group");
        private final String key;
        TargetKind(String key) { this.key = key; }
        public static TargetKind fromKey(String key) {
            for (TargetKind kind : values()) if (kind.key.equals(key)) return kind;
            return null;
        }
    }

    public static final class Group {
        private final UUID id;
        private final String name;
        private final GroupKind kind;
        private final UUID owner;
        private final String ownerName;
        private final Set<UUID> members;

        private Group(UUID id, String name, GroupKind kind, UUID owner, String ownerName, Set<UUID> members) {
            this.id = id;
            this.name = name;
            this.kind = kind;
            this.owner = owner;
            this.ownerName = ownerName;
            this.members = members;
        }

        public UUID id() { return id; }
        public String name() { return name; }
        public GroupKind kind() { return kind; }
        public UUID owner() { return owner; }
        public String ownerName() { return ownerName; }
        public int memberCount() { return members.size(); }
        public Set<UUID> members() { return Set.copyOf(members); }
        public boolean isOwner(UUID player) { return owner.equals(player); }
    }

    public record JoinRequest(UUID id, UUID applicant, String applicantName, UUID owner,
                              TargetKind targetKind, String targetKey) { }
}
