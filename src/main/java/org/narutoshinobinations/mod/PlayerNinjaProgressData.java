package org.narutoshinobinations.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class PlayerNinjaProgressData {
    private static final String ROOT_KEY = "NarutoShinobiNationsNinjaProgress";
    private static final String MISSION_POINTS_KEY = "mission_points";
    private static final String HOSTILE_SPAWNS_KEY = "hostile_ninja_spawns";
    private static final String TRACKER_SELECTION_KEY = "tracker_selection";
    private static final String VILLAGE_KEY = "village";
    private static final String VILLAGE_SELECTED_ONCE_KEY = "village_selected_once";
    private static final String FORMER_VILLAGE_KEY = "former_village";
    private static final String ORGANIZATION_KEY = "organization";
    private static final String CUSTOM_GROUP_KEY = "custom_group";
    private static final String TRESPASS_VILLAGE_KEY = "trespass_village";
    private static final String SUPPRESSED_TRESPASS_VILLAGE_KEY = "suppressed_trespass_village";
    private static final String BORDER_WARNINGS_KEY = "border_warning_times";
    private static final String KILL_REWARDS_KEY = "kill_reward_times";
    private static final String GRUDGES_KEY = "neutral_grudges";
    private static final String DECLARED_WAR_KEY = "declared_war";
    private static final String UNION_KEY = "union";

    private PlayerNinjaProgressData() {
    }

    public static int missionPoints(ServerPlayer player) {
        return data(player).getInt(MISSION_POINTS_KEY);
    }

    public static NinjaRank rank(ServerPlayer player) {
        return VillageGovernanceData.get(player.serverLevel()).effectiveRank(player);
    }

    public static void addMissionPoints(ServerPlayer player, int amount) {
        CompoundTag data = data(player);
        data.putInt(MISSION_POINTS_KEY, Math.max(0, data.getInt(MISSION_POINTS_KEY) + amount));
        VillageGovernanceData.get(player.serverLevel()).updatePlayer(player);
        PlayerSkillData.sync(player);
    }

    public static boolean naturalNormalMobSpawnsEnabled(ServerPlayer player) {
        return ShinobiWorldSettingsData.get(player.serverLevel()).naturalNormalMobSpawns();
    }

    public static boolean toggleNaturalNormalMobSpawns(ServerPlayer player) {
        boolean enabled = ShinobiWorldSettingsData.get(player.serverLevel()).toggleNaturalNormalMobSpawns();
        if (player.getServer() != null) {
            for (ServerPlayer online : player.getServer().getPlayerList().getPlayers()) {
                PlayerSkillData.sync(online);
            }
        }
        return enabled;
    }

    public static int trackerSelection(ServerPlayer player) {
        return data(player).getInt(TRACKER_SELECTION_KEY);
    }

    public static void setTrackerSelection(ServerPlayer player, int selection) {
        data(player).putInt(TRACKER_SELECTION_KEY, Math.max(0, selection));
    }

    public static ShinobiVillage village(ServerPlayer player) {
        return ShinobiVillage.fromKey(data(player).getString(VILLAGE_KEY));
    }

    public static void setVillage(ServerPlayer player, ShinobiVillage village) {
        data(player).putString(VILLAGE_KEY, village.key());
        data(player).putBoolean(VILLAGE_SELECTED_ONCE_KEY, true);
        VillageGovernanceData.get(player.serverLevel()).updatePlayer(player);
        PlayerSkillData.sync(player);
    }

    public static void clearVillage(ServerPlayer player) {
        data(player).putString(VILLAGE_KEY, "");
        VillageGovernanceData.get(player.serverLevel()).updatePlayer(player);
        PlayerSkillData.sync(player);
    }

    public static boolean selectVillageOnce(ServerPlayer player, ShinobiVillage village) {
        if (village == null || village(player) != null || hasSelectedVillageOnce(player)) {
            return false;
        }

        setVillage(player, village);
        return true;
    }

    /** An add-on (the story) may hold the start items back while it gives them its own way. */
    public static java.util.function.Predicate<ServerPlayer> startItemsHeld = player -> false;

    public static void giveVillageSelectorIfNeeded(ServerPlayer player) {
        if (village(player) != null || hasSelectedVillageOnce(player) || startItemsHeld.test(player)
                || !organization(player).isEmpty() || customGroup(player) != null
                || player.getInventory().contains(new ItemStack(ModItems.VILLAGE_SELECTION_SCROLL.get()))) {
            return;
        }

        ItemStack selector = new ItemStack(ModItems.VILLAGE_SELECTION_SCROLL.get());
        if (!player.getInventory().add(selector)) {
            player.drop(selector, false);
        }
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        newPlayer.getPersistentData().put(ROOT_KEY, data(oldPlayer).copy());
    }

    public static boolean claimKillReward(ServerPlayer player, String targetKey, long cooldownTicks) {
        CompoundTag rewards = data(player).getCompound(KILL_REWARDS_KEY);
        long now = player.serverLevel().getGameTime();
        long previous = rewards.getLong(targetKey);
        if (previous > 0L && now - previous < cooldownTicks) return false;
        rewards.putLong(targetKey, now);
        data(player).put(KILL_REWARDS_KEY, rewards);
        return true;
    }

    public static boolean hasSelectedVillageOnce(ServerPlayer player) {
        CompoundTag data = data(player);
        if (village(player) != null && !data.getBoolean(VILLAGE_SELECTED_ONCE_KEY)) {
            data.putBoolean(VILLAGE_SELECTED_ONCE_KEY, true);
        }
        return data.getBoolean(VILLAGE_SELECTED_ONCE_KEY);
    }

    public static ShinobiVillage formerVillage(ServerPlayer player) {
        return ShinobiVillage.fromKey(data(player).getString(FORMER_VILLAGE_KEY));
    }

    public static void setFormerVillage(ServerPlayer player, ShinobiVillage village) {
        data(player).putString(FORMER_VILLAGE_KEY, village == null ? "" : village.key());
    }

    public static String organization(ServerPlayer player) {
        return data(player).getString(ORGANIZATION_KEY);
    }

    public static void setOrganization(ServerPlayer player, String organization) {
        BuiltInOrganization builtIn = BuiltInOrganization.fromKey(organization);
        data(player).putString(ORGANIZATION_KEY, builtIn != null ? builtIn.key() : organization == null ? "" : organization);
    }

    public static java.util.UUID customGroup(ServerPlayer player) {
        String stored = data(player).getString(CUSTOM_GROUP_KEY);
        if (stored.isBlank()) return null;
        try {
            return java.util.UUID.fromString(stored);
        } catch (IllegalArgumentException ignored) {
            data(player).putString(CUSTOM_GROUP_KEY, "");
            return null;
        }
    }

    public static void setCustomGroup(ServerPlayer player, java.util.UUID groupId) {
        data(player).putString(CUSTOM_GROUP_KEY, groupId == null ? "" : groupId.toString());
    }

    public static boolean hasAnyAffiliation(ServerPlayer player) {
        return village(player) != null || !organization(player).isEmpty() || customGroup(player) != null;
    }

    /** A group of neutral ninja (see NarutoNpcEntity.grudgeGroup) this player struck: they hunt him for good. */
    public static boolean hasGrudge(ServerPlayer player, String group) {
        return data(player).getCompound(GRUDGES_KEY).getBoolean(group);
    }

    public static void addGrudge(ServerPlayer player, String group) {
        CompoundTag grudges = data(player).getCompound(GRUDGES_KEY);
        grudges.putBoolean(group, true);
        data(player).put(GRUDGES_KEY, grudges);
    }

    /** The player declared war on the villages (the story's war path): every village ninja and neutral fights him. */
    public static boolean declaredWar(ServerPlayer player) {
        return data(player).getBoolean(DECLARED_WAR_KEY);
    }

    public static void setDeclaredWar(ServerPlayer player, boolean war) {
        data(player).putBoolean(DECLARED_WAR_KEY, war);
    }

    /** The Union of the five villages this player leads (VillageUnion), or "". */
    public static String union(ServerPlayer player) {
        return data(player).getString(UNION_KEY);
    }

    public static void setUnion(ServerPlayer player, String name) {
        data(player).putString(UNION_KEY, name == null ? "" : name);
    }

    public static ShinobiVillage trespassVillage(ServerPlayer player) {
        return ShinobiVillage.fromKey(data(player).getString(TRESPASS_VILLAGE_KEY));
    }

    public static void setTrespassVillage(ServerPlayer player, ShinobiVillage village) {
        data(player).putString(TRESPASS_VILLAGE_KEY, village == null ? "" : village.key());
    }

    public static ShinobiVillage suppressedTrespassVillage(ServerPlayer player) {
        return ShinobiVillage.fromKey(data(player).getString(SUPPRESSED_TRESPASS_VILLAGE_KEY));
    }

    public static void setSuppressedTrespassVillage(ServerPlayer player, ShinobiVillage village) {
        data(player).putString(SUPPRESSED_TRESPASS_VILLAGE_KEY, village == null ? "" : village.key());
    }

    public static long borderWarningTime(ServerPlayer player, ShinobiVillage village) {
        long stored = data(player).getCompound(BORDER_WARNINGS_KEY).getLong(village.key());
        return stored == 0L ? Long.MIN_VALUE : stored - 1L;
    }

    public static void setBorderWarningTime(ServerPlayer player, ShinobiVillage village, long gameTime) {
        CompoundTag warnings = data(player).getCompound(BORDER_WARNINGS_KEY);
        warnings.putLong(village.key(), gameTime + 1L);
        data(player).put(BORDER_WARNINGS_KEY, warnings);
    }

    /** The sets given and the duel under way (ArmorMaster). */
    static CompoundTag armor(ServerPlayer player) {
        CompoundTag data = data(player);
        if (!data.contains("Armor")) data.put("Armor", new CompoundTag());
        return data.getCompound("Armor");
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT_KEY)) {
            CompoundTag data = new CompoundTag();
            data.putInt(MISSION_POINTS_KEY, 0);
            data.putBoolean(HOSTILE_SPAWNS_KEY, true);
            data.putInt(TRACKER_SELECTION_KEY, 0);
            data.putString(VILLAGE_KEY, "");
            data.putBoolean(VILLAGE_SELECTED_ONCE_KEY, false);
            data.putString(FORMER_VILLAGE_KEY, "");
            data.putString(ORGANIZATION_KEY, "");
            data.putString(CUSTOM_GROUP_KEY, "");
            data.putString(TRESPASS_VILLAGE_KEY, "");
            data.putString(SUPPRESSED_TRESPASS_VILLAGE_KEY, "");
            data.put(BORDER_WARNINGS_KEY, new CompoundTag());
            data.put(KILL_REWARDS_KEY, new CompoundTag());
            persistent.put(ROOT_KEY, data);
        }
        return persistent.getCompound(ROOT_KEY);
    }
}
