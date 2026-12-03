package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent, server-wide ownership and population index for Naruto NPCs. */
public final class NarutoNpcPopulationData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_npc_population";
    private final Map<UUID, Member> members = new HashMap<>();
    private final Set<UUID> retiredMembers = new HashSet<>();
    private long resetGeneration;
    private boolean rosterReconciled;

    public static NarutoNpcPopulationData get(MinecraftServer server) {
        NarutoNpcPopulationData data = server.overworld().getDataStorage().computeIfAbsent(
                NarutoNpcPopulationData::load, NarutoNpcPopulationData::new, DATA_NAME);
        if (!data.rosterReconciled) {
            VillageRosterData roster = VillageRosterData.get(server);
            data.members.forEach((uuid, member) -> {
                if (NarutoNpcSpawnManager.hasChangedOrganizationHome(member.variant())) roster.forgetIdleMist(uuid);
            });
            data.rosterReconciled = true;
        }
        return data;
    }

    public long resetGeneration() {
        return resetGeneration;
    }

    public int population(ShinobiVillage village) {
        int count = 0;
        for (Member member : members.values()) {
            if (member.village == village) count++;
        }
        return count;
    }

    public int population(NarutoNpcVariant variant) {
        int count = 0;
        for (Member member : members.values()) {
            if (member.variant == variant) count++;
        }
        return count;
    }

    public boolean containsVariant(NarutoNpcVariant variant) {
        if (!variant.unique()) return false;
        for (Member member : members.values()) {
            if (member.variant == variant) return true;
        }
        return false;
    }

    public UUID uniqueOwner(NarutoNpcVariant variant) {
        if (!variant.unique()) return null;
        for (Map.Entry<UUID, Member> entry : members.entrySet()) {
            if (entry.getValue().variant == variant) return entry.getKey();
        }
        return null;
    }

    public Member member(UUID uuid) {
        return members.get(uuid);
    }

    public boolean isRetired(UUID uuid) {
        return retiredMembers.contains(uuid);
    }

    public void consumeRetired(UUID uuid) {
        if (retiredMembers.remove(uuid)) setDirty();
    }

    public void register(UUID uuid, NarutoNpcVariant variant, ShinobiVillage village) {
        members.put(uuid, new Member(variant, village));
        setDirty();
    }

    public void unregister(UUID uuid) {
        if (members.remove(uuid) != null || retiredMembers.remove(uuid)) setDirty();
    }

    /** That one is gone for good from wherever it is unloaded; if it ever loads again it leaves at once. */
    public void retire(UUID uuid) {
        if (members.remove(uuid) != null) {
            retiredMembers.add(uuid);
            setDirty();
        }
    }

    public UUID retireOneGeneric(ShinobiVillage village) {
        UUID selected = null;
        for (Map.Entry<UUID, Member> entry : members.entrySet()) {
            Member member = entry.getValue();
            if (member.village == village && !member.variant.unique()) {
                selected = entry.getKey();
                break;
            }
        }
        if (selected != null) {
            members.remove(selected);
            retiredMembers.add(selected);
            setDirty();
        }
        return selected;
    }

    public void beginAdministrativeReset() {
        resetGeneration++;
        members.clear();
        retiredMembers.clear();
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("ResetGeneration", resetGeneration);
        ListTag memberList = new ListTag();
        for (Map.Entry<UUID, Member> entry : members.entrySet()) {
            CompoundTag memberTag = new CompoundTag();
            memberTag.putUUID("Uuid", entry.getKey());
            memberTag.putString("Variant", entry.getValue().variant.key());
            if (entry.getValue().village != null) {
                memberTag.putString("Village", entry.getValue().village.key());
            }
            memberList.add(memberTag);
        }
        tag.put("Members", memberList);
        ListTag retiredList = new ListTag();
        for (UUID uuid : retiredMembers) {
            CompoundTag retiredTag = new CompoundTag();
            retiredTag.putUUID("Uuid", uuid);
            retiredList.add(retiredTag);
        }
        tag.put("Retired", retiredList);
        return tag;
    }

    static NarutoNpcPopulationData load(CompoundTag tag) {
        NarutoNpcPopulationData data = new NarutoNpcPopulationData();
        data.resetGeneration = Math.max(0L, tag.getLong("ResetGeneration"));
        for (Tag element : tag.getList("Members", Tag.TAG_COMPOUND)) {
            CompoundTag memberTag = (CompoundTag) element;
            if (!memberTag.hasUUID("Uuid")) continue;
            NarutoNpcVariant variant = NarutoNpcVariant.fromKey(memberTag.getString("Variant"));
            ShinobiVillage village = VillageAffiliation.of(variant);
            data.members.put(memberTag.getUUID("Uuid"), new Member(variant, village));
        }
        for (Tag element : tag.getList("Retired", Tag.TAG_COMPOUND)) {
            CompoundTag retiredTag = (CompoundTag) element;
            if (retiredTag.hasUUID("Uuid")) data.retiredMembers.add(retiredTag.getUUID("Uuid"));
        }
        return data;
    }

    public record Member(NarutoNpcVariant variant, ShinobiVillage village) {
    }
}
