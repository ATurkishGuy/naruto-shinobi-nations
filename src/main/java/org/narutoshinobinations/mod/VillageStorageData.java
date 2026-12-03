package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** Server-wide, persistent storage and access lists for villages and organizations. */
public final class VillageStorageData extends SavedData {
    public static final int COLUMNS = 40;
    public static final int ROWS = 20;
    public static final int SLOT_COUNT = COLUMNS * ROWS;
    public static final int TIER_PRICE = 512;
    /** Four times the old four tiers. */
    public static final int TIER_COUNT = 16;
    private static final String DATA_NAME = "naruto_shinobi_nations_village_storage";
    private final Map<String, Entry> entries = new LinkedHashMap<>();

    static void markChanged(net.minecraft.server.MinecraftServer server) {
        get(server.overworld()).setDirty();
    }

    public static VillageStorageData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                VillageStorageData::load, VillageStorageData::new, DATA_NAME);
    }

    public static Context context(ServerPlayer player) {
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (village != null) {
            return new Context("village:" + village.key(), village.displayComponent().getString(),
                    Kind.STANDARD_VILLAGE, null, village.key());
        }
        UUID groupId = PlayerNinjaProgressData.customGroup(player);
        if (groupId != null) {
            AffiliationWorldData.Group group = AffiliationWorldData.get(player.serverLevel()).group(groupId);
            if (group != null && group.members().contains(player.getUUID())) {
                return new Context("group:" + group.id(), group.name(), Kind.CUSTOM_GROUP,
                        group.id(), group.kind().key());
            }
        }
        String organization = PlayerNinjaProgressData.organization(player);
        if (organization != null && !organization.isBlank()) {
            return organizationContext("organization:" + organization.toLowerCase(java.util.Locale.ROOT), organization);
        }
        return null;
    }

    public static boolean isManager(ServerPlayer player, Context context) {
        if (context == null || !isMember(player, context)) return false;
        return switch (context.kind) {
            case STANDARD_VILLAGE -> VillageGovernanceData.get(player.serverLevel()).isActiveKage(player);
            case CUSTOM_GROUP -> {
                AffiliationWorldData.Group group = AffiliationWorldData.get(player.serverLevel())
                        .group(context.groupId);
                yield group != null && group.isOwner(player.getUUID());
            }
            case ORGANIZATION -> PlayerNinjaProgressData.rank(player) == NinjaRank.KAGE;
        };
    }

    public static boolean isMember(ServerPlayer player, Context context) {
        Context current = context(player);
        return current != null && current.key.equals(context.key);
    }

    public boolean canAccess(ServerPlayer player, Context context) {
        return isManager(player, context) || accessTier(player, context) > 0 && unlockedTier(context) > 0;
    }

    public boolean canAccess(ServerPlayer player, Context context, int tier) {
        return tier >= 1 && tier <= maximumTier(context) && accessTier(player, context) >= tier
                && isTierUnlocked(context, tier);
    }

    public int accessTier(ServerPlayer player, Context context) {
        if (!isMember(player, context)) return 0;
        if (isManager(player, context)) return maximumTier(context);
        return Math.min(maximumTier(context), entry(context).accessTiers.getOrDefault(player.getUUID(), 0));
    }

    public Container container(Context context, int tier) {
        return new StorageContainer(this, entry(context), clampTier(tier) - 1);
    }

    public int maximumTier(Context context) {
        return context != null && context.organization() ? 8 : TIER_COUNT;
    }

    public int unlockedTier(Context context) {
        if (context == null) return 0;
        return Math.min(maximumTier(context), entry(context).unlockedTier);
    }

    public int highestUnlockedTier(Context context) {
        return unlockedTier(context);
    }

    public boolean isTierUnlocked(Context context, int tier) {
        return context != null && tier >= 1 && tier <= unlockedTier(context);
    }

    public List<AccessEntry> accessEntries(ServerPlayer viewer, Context context) {
        Entry entry = entry(context);
        List<AccessEntry> result = new ArrayList<>();
        UUID manager = managerUuid(viewer, context);
        if (manager != null) {
            result.add(new AccessEntry(manager, profileName(viewer.getServer(), manager), true,
                    maximumTier(context), true));
        }
        entry.accessTiers.keySet().stream().filter(uuid -> !uuid.equals(manager))
                .sorted(Comparator.comparing(uuid -> entry.names.getOrDefault(uuid,
                        profileName(viewer.getServer(), uuid)), String.CASE_INSENSITIVE_ORDER))
                .forEach(uuid -> result.add(new AccessEntry(uuid,
                        entry.names.getOrDefault(uuid, profileName(viewer.getServer(), uuid)), false,
                        Math.min(maximumTier(context), entry.accessTiers.getOrDefault(uuid, 1)), entry.workManagers.contains(uuid))));
        return result;
    }

    public AddResult grant(ServerPlayer manager, Context context, String requestedName) {
        if (!isManager(manager, context)) return AddResult.NOT_MANAGER;
        String name = requestedName == null ? "" : requestedName.trim();
        MinecraftServer server = manager.getServer();
        ServerPlayer target = server.getPlayerList().getPlayerByName(name);
        GameProfile profile = target == null ? server.getProfileCache().get(name).orElse(null)
                : target.getGameProfile();
        if (profile == null) return AddResult.PLAYER_OFFLINE;
        if (!isMember(server, context, profile.getId())) return AddResult.NOT_MEMBER;
        if (profile.getId().equals(managerUuid(manager, context))) return AddResult.ALREADY_ALLOWED;
        Entry entry = entry(context);
        if (entry.accessTiers.containsKey(profile.getId())) return AddResult.ALREADY_ALLOWED;
        entry.accessTiers.put(profile.getId(), 1);
        entry.names.put(profile.getId(), profile.getName());
        setDirty();
        return AddResult.SUCCESS;
    }

    private static boolean isMember(MinecraftServer server, Context context, UUID playerId) {
        if (server == null || context == null || playerId == null) return false;
        return switch (context.kind) {
            case STANDARD_VILLAGE -> {
                ShinobiVillage expected = ShinobiVillage.fromKey(context.detail);
                yield expected != null && VillageGovernanceData.get(server.overworld()).villageOf(playerId) == expected;
            }
            case CUSTOM_GROUP -> {
                AffiliationWorldData.Group group = AffiliationWorldData.get(server.overworld()).group(context.groupId);
                yield group != null && group.members().contains(playerId);
            }
            case ORGANIZATION -> {
                ServerPlayer online = server.getPlayerList().getPlayer(playerId);
                yield online != null && isMember(online, context);
            }
        };
    }

    public boolean revoke(ServerPlayer manager, Context context, UUID target) {
        if (!isManager(manager, context) || target == null || target.equals(managerUuid(manager, context))) {
            return false;
        }
        Entry entry = entry(context);
        boolean changed = entry.accessTiers.remove(target) != null;
        entry.names.remove(target);
        entry.workManagers.remove(target);
        if (changed) setDirty();
        return changed;
    }

    /** May this player run the village's workers: its Kage (or owner), or a member the Kage gave the right. */
    public static boolean canManageWork(ServerPlayer player, Context context) {
        if (context == null) return false;
        if (isManager(player, context)) return true;
        return isMember(player, context) && get(player.serverLevel()).entry(context).workManagers.contains(player.getUUID());
    }

    public boolean toggleWork(ServerPlayer manager, Context context, UUID target) {
        if (!isManager(manager, context) || target == null) return false;
        Entry entry = entry(context);
        if (!entry.accessTiers.containsKey(target)) return false;
        if (!entry.workManagers.remove(target)) entry.workManagers.add(target);
        setDirty();
        return true;
    }

    public boolean setAccessTier(ServerPlayer manager, Context context, UUID target, int tier) {
        if (!isManager(manager, context) || target == null || target.equals(managerUuid(manager, context))) return false;
        Entry entry = entry(context);
        if (!entry.accessTiers.containsKey(target)) return false;
        int normalized = Math.max(1, Math.min(maximumTier(context), tier));
        if (entry.accessTiers.get(target) == normalized) return false;
        entry.accessTiers.put(target, normalized);
        setDirty();
        return true;
    }

    public void removeGrantForCustomGroup(UUID groupId, UUID member) {
        if (groupId == null || member == null) return;
        Entry entry = entries.get("group:" + groupId);
        if (entry == null) return;
        boolean changed = entry.accessTiers.remove(member) != null;
        changed |= entry.names.remove(member) != null;
        if (changed) setDirty();
    }

    public void removeGrant(Context context, UUID member) {
        if (context == null || member == null) return;
        Entry entry = entries.get(context.key);
        if (entry == null) return;
        boolean changed = entry.accessTiers.remove(member) != null;
        changed |= entry.names.remove(member) != null;
        if (changed) setDirty();
    }

    public void transferAndRemove(String key, ServerPlayer recipient, ServerLevel fallbackLevel) {
        Entry removed = entries.remove(key);
        if (removed == null) return;
        BlockPos fallback = fallbackLevel.getSharedSpawnPos();
        for (NonNullList<ItemStack> tier : removed.tiers) {
            for (ItemStack original : tier) {
                if (original.isEmpty()) continue;
                ItemStack stack = original.copy();
                if (recipient != null) {
                    recipient.getInventory().add(stack);
                    if (!stack.isEmpty()) recipient.drop(stack, false);
                } else {
                    Containers.dropItemStack(fallbackLevel, fallback.getX() + 0.5D,
                            fallback.getY() + 1.0D, fallback.getZ() + 0.5D, stack);
                }
            }
        }
        setDirty();
    }

    public void transferAndRemoveCustomGroup(UUID groupId, ServerPlayer recipient, ServerLevel level) {
        if (groupId != null) transferAndRemove("group:" + groupId, recipient, level);
    }

    private UUID managerUuid(ServerPlayer viewer, Context context) {
        return switch (context.kind) {
            case STANDARD_VILLAGE -> {
                ShinobiVillage village = ShinobiVillage.fromKey(context.detail);
                yield village == null ? null : VillageGovernanceData.get(viewer.serverLevel())
                        .activePlayerKage(village);
            }
            case CUSTOM_GROUP -> {
                AffiliationWorldData.Group group = AffiliationWorldData.get(viewer.serverLevel())
                        .group(context.groupId);
                yield group == null ? null : group.owner();
            }
            case ORGANIZATION -> isManager(viewer, context) ? viewer.getUUID() : null;
        };
    }

    private Entry entry(Context context) {
        Entry entry = entries.computeIfAbsent(context.key, ignored -> new Entry());
        if (entry.unlockedTier < 0) {
            entry.unlockedTier = defaultUnlockedTier(context);
            setDirty();
        }
        return entry;
    }

    private static int defaultUnlockedTier(Context context) {
        if (context.kind == Kind.STANDARD_VILLAGE) return 1;
        return context.kind == Kind.ORGANIZATION
                && context.builtInOrganization() != null ? 1 : 0;
    }

    public static Context context(DiplomacyVillageRef village) {
        if (village == null) return null;
        if (village.standardVillage() != null) {
            ShinobiVillage standard = village.standardVillage();
            return new Context("village:" + standard.key(), village.name(), Kind.STANDARD_VILLAGE, null,
                    standard.key());
        }
        return new Context("group:" + village.customGroupId(), village.name(), Kind.CUSTOM_GROUP,
                village.customGroupId(), AffiliationWorldData.GroupKind.VILLAGE.key());
    }

    /** The storage a key names ("village:leaf", "group:<id>", "organization:<name>"), or null. */
    public static Context contextByKey(ServerLevel level, String key) {
        if (key == null) return null;
        if (key.startsWith("village:")) {
            ShinobiVillage village = ShinobiVillage.fromKey(key.substring(8));
            return village == null ? null : new Context(key, village.displayComponent().getString(), Kind.STANDARD_VILLAGE, null, village.key());
        }
        if (key.startsWith("group:")) {
            try {
                AffiliationWorldData.Group group = AffiliationWorldData.get(level).group(UUID.fromString(key.substring(6)));
                return group == null ? null : new Context(key, group.name(), Kind.CUSTOM_GROUP, group.id(), group.kind().key());
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        if (key.startsWith("organization:")) {
            String name = key.substring(13);
            return organizationContext(key, name);
        }
        return null;
    }

    private static Context organizationContext(String legacyKey, String name) {
        BuiltInOrganization organization = BuiltInOrganization.fromKey(name);
        if (organization == null) return new Context(legacyKey, name, Kind.ORGANIZATION, null, name);
        return new Context("organization:" + organization.key(), organization.key(), Kind.ORGANIZATION, null,
                organization.key());
    }

    /**
     * The old storage page of a tier, now the inbox: what was stored before depot chests, and what arrives with
     * no chest to take it. Couriers move it into chests; players may only take from it.
     */
    public NonNullList<ItemStack> inbox(Context context, int tier) {
        return entry(context).tiers.get(clampTier(tier) - 1);
    }

    public boolean deposit(Context context, int tier, List<ItemStack> incoming) {
        if (context == null || incoming == null || !isTierUnlocked(context, tier)) return false;
        NonNullList<ItemStack> original = entry(context).tiers.get(clampTier(tier) - 1);
        NonNullList<ItemStack> simulated = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (int i = 0; i < original.size(); i++) simulated.set(i, original.get(i).copy());
        for (ItemStack stack : incoming) if (!insert(simulated, stack.copy())) return false;
        for (int i = 0; i < original.size(); i++) original.set(i, simulated.get(i));
        setDirty();
        return true;
    }

    public UnlockResult unlockNextTier(ServerPlayer manager, Context context, int requestedTier) {
        if (!isManager(manager, context)) return UnlockResult.NOT_MANAGER;
        int maximum = maximumTier(context);
        if (requestedTier < 1 || requestedTier > maximum) return UnlockResult.TIER_NOT_ALLOWED;
        Entry entry = entry(context);
        if (requestedTier <= entry.unlockedTier) return UnlockResult.ALREADY_UNLOCKED;
        if (requestedTier != entry.unlockedTier + 1) return UnlockResult.PREVIOUS_TIER_REQUIRED;
        int cost = unlockCost(requestedTier);
        if (countRyo(manager) < cost) return UnlockResult.NOT_ENOUGH_RYO;
        consumeRyo(manager, cost);
        entry.unlockedTier = requestedTier;
        setDirty();
        return UnlockResult.SUCCESS;
    }

    public static int unlockCost(int tier) {
        return tier >= 1 && tier <= TIER_COUNT ? TIER_PRICE : Integer.MAX_VALUE; // every tier costs what tier 2 used to
    }

    private static int countRyo(ServerPlayer player) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ModItems.RYO.get())) total += stack.getCount();
        }
        return total;
    }

    private static void consumeRyo(ServerPlayer player, int amount) {
        int remaining = amount;
        for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(ModItems.RYO.get())) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
        }
        player.getInventory().setChanged();
    }

    private static boolean insert(NonNullList<ItemStack> items, ItemStack stack) {
        for (ItemStack existing : items) {
            if (stack.isEmpty()) return true;
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, stack)) {
                int moved = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                if (moved > 0) { existing.grow(moved); stack.shrink(moved); }
            }
        }
        for (int i = 0; i < items.size() && !stack.isEmpty(); i++) {
            if (!items.get(i).isEmpty()) continue;
            int moved = Math.min(stack.getCount(), stack.getMaxStackSize());
            ItemStack placed = stack.copy();
            placed.setCount(moved);
            items.set(i, placed);
            stack.shrink(moved);
        }
        return stack.isEmpty();
    }

    private static int clampTier(int tier) { return Math.max(1, Math.min(TIER_COUNT, tier)); }

    private static String profileName(MinecraftServer server, UUID uuid) {
        if (server == null || uuid == null) return "?";
        ServerPlayer online = server.getPlayerList().getPlayer(uuid);
        if (online != null) return online.getGameProfile().getName();
        return server.getProfileCache().get(uuid).map(GameProfile::getName).orElse(uuid.toString());
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag storageList = new ListTag();
        for (Map.Entry<String, Entry> mapEntry : entries.entrySet()) {
            CompoundTag storage = new CompoundTag();
            storage.putString("Key", mapEntry.getKey());
            if (mapEntry.getValue().unlockedTier >= 0) {
                storage.putInt("UnlockedTier", mapEntry.getValue().unlockedTier);
            }
            ListTag tiers = new ListTag();
            for (int tierIndex = 0; tierIndex < TIER_COUNT; tierIndex++) {
                CompoundTag tierTag = new CompoundTag();
                tierTag.putInt("Index", tierIndex);
                ListTag items = new ListTag();
                NonNullList<ItemStack> tierItems = mapEntry.getValue().tiers.get(tierIndex);
                for (int slot = 0; slot < tierItems.size(); slot++) {
                    ItemStack stack = tierItems.get(slot);
                    if (stack.isEmpty()) continue;
                    CompoundTag item = new CompoundTag();
                    item.putInt("Slot", slot);
                    stack.save(item);
                    items.add(item);
                }
                tierTag.put("Items", items);
                tiers.add(tierTag);
            }
            storage.put("Tiers", tiers);
            ListTag grants = new ListTag();
            for (Map.Entry<UUID, Integer> access : mapEntry.getValue().accessTiers.entrySet()) {
                UUID uuid = access.getKey();
                CompoundTag grant = new CompoundTag();
                grant.putUUID("Uuid", uuid);
                grant.putString("Name", mapEntry.getValue().names.getOrDefault(uuid, ""));
                grant.putInt("Tier", access.getValue());
                grant.putBoolean("Work", mapEntry.getValue().workManagers.contains(uuid));
                grants.add(grant);
            }
            storage.put("Grants", grants);
            storageList.add(storage);
        }
        tag.put("Storages", storageList);
        return tag;
    }

    static VillageStorageData load(CompoundTag tag) {
        VillageStorageData data = new VillageStorageData();
        for (Tag raw : tag.getList("Storages", Tag.TAG_COMPOUND)) {
            CompoundTag storage = (CompoundTag) raw;
            String key = storage.getString("Key");
            if (key.isBlank()) continue;
            Entry entry = new Entry();
            entry.unlockedTier = storage.contains("UnlockedTier", Tag.TAG_INT)
                    ? storage.getInt("UnlockedTier") : -1;
            if (storage.contains("Tiers", Tag.TAG_LIST)) {
                for (Tag tierRaw : storage.getList("Tiers", Tag.TAG_COMPOUND)) {
                    CompoundTag tierTag = (CompoundTag) tierRaw;
                    int tierIndex = tierTag.getInt("Index");
                    if (tierIndex < 0 || tierIndex >= TIER_COUNT) continue;
                    loadItems(tierTag.getList("Items", Tag.TAG_COMPOUND), entry.tiers.get(tierIndex));
                }
            } else {
                loadItems(storage.getList("Items", Tag.TAG_COMPOUND), entry.tiers.get(0));
            }
            for (Tag grantRaw : storage.getList("Grants", Tag.TAG_COMPOUND)) {
                CompoundTag grant = (CompoundTag) grantRaw;
                if (!grant.hasUUID("Uuid")) continue;
                UUID uuid = grant.getUUID("Uuid");
                entry.accessTiers.put(uuid, clampTier(grant.contains("Tier") ? grant.getInt("Tier") : 1));
                entry.names.put(uuid, grant.getString("Name"));
                if (grant.getBoolean("Work")) entry.workManagers.add(uuid);
            }
            data.entries.put(key, entry);
        }
        data.setDirty(false);
        return data;
    }

    public enum Kind { STANDARD_VILLAGE, CUSTOM_GROUP, ORGANIZATION }
    public enum AddResult { SUCCESS, NOT_MANAGER, PLAYER_OFFLINE, NOT_MEMBER, ALREADY_ALLOWED }
    public enum UnlockResult {
        SUCCESS, NOT_MANAGER, TIER_NOT_ALLOWED, ALREADY_UNLOCKED, PREVIOUS_TIER_REQUIRED, NOT_ENOUGH_RYO
    }
    public record Context(String key, String name, Kind kind, UUID groupId, String detail) {
        public BuiltInOrganization builtInOrganization() {
            return kind == Kind.ORGANIZATION ? BuiltInOrganization.fromKey(detail) : null;
        }

        public String builtInOrganizationKey() {
            BuiltInOrganization builtIn = builtInOrganization();
            return builtIn == null ? "" : builtIn.key();
        }

        public Component displayComponent() {
            BuiltInOrganization builtIn = builtInOrganization();
            return builtIn == null ? Component.literal(name) : builtIn.displayComponent();
        }

        public boolean organization() {
            return kind == Kind.ORGANIZATION || kind == Kind.CUSTOM_GROUP
                    && AffiliationWorldData.GroupKind.ORGANIZATION.key().equals(detail);
        }
    }
    public record AccessEntry(UUID uuid, String name, boolean manager, int tier, boolean work) { }

    private static final class Entry {
        private final List<NonNullList<ItemStack>> tiers = new ArrayList<>();
        private final Map<UUID, Integer> accessTiers = new LinkedHashMap<>();
        private final Map<UUID, String> names = new LinkedHashMap<>();
        /** Members the Kage lets manage the village's workers (the N screen). */
        private final java.util.Set<UUID> workManagers = new java.util.LinkedHashSet<>();
        private int unlockedTier = -1;
        private Entry() {
            for (int i = 0; i < TIER_COUNT; i++) tiers.add(NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY));
        }
    }

    private static void loadItems(ListTag list, NonNullList<ItemStack> target) {
        for (Tag itemRaw : list) {
            CompoundTag item = (CompoundTag) itemRaw;
            int slot = item.getInt("Slot");
            if (slot >= 0 && slot < SLOT_COUNT) target.set(slot, ItemStack.of(item));
        }
    }

    private static final class StorageContainer implements Container {
        private final VillageStorageData owner;
        private final Entry entry;
        private final int tierIndex;
        private StorageContainer(VillageStorageData owner, Entry entry, int tierIndex) {
            this.owner = owner;
            this.entry = entry;
            this.tierIndex = tierIndex;
        }
        private NonNullList<ItemStack> items() { return entry.tiers.get(tierIndex); }
        @Override public int getContainerSize() { return SLOT_COUNT; }
        @Override public boolean isEmpty() { return items().stream().allMatch(ItemStack::isEmpty); }
        @Override public ItemStack getItem(int slot) { return items().get(slot); }
        @Override public ItemStack removeItem(int slot, int amount) {
            ItemStack result = net.minecraft.world.ContainerHelper.removeItem(items(), slot, amount);
            if (!result.isEmpty()) setChanged();
            return result;
        }
        @Override public ItemStack removeItemNoUpdate(int slot) {
            ItemStack result = net.minecraft.world.ContainerHelper.takeItem(items(), slot);
            if (!result.isEmpty()) setChanged();
            return result;
        }
        @Override public void setItem(int slot, ItemStack stack) {
            items().set(slot, stack);
            if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
            setChanged();
        }
        @Override public void setChanged() { owner.setDirty(); }
        @Override public boolean stillValid(Player player) { return true; }
        @Override public void clearContent() {
            for (int slot = 0; slot < items().size(); slot++) items().set(slot, ItemStack.EMPTY);
            setChanged();
        }
    }
}
