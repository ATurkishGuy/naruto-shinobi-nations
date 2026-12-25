package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

public class PlayerShinobiData {
    public static final int RANDOM_NATURE_COST = 200;
    public static final int RANDOM_KEKKEI_GENKAI_COST = 400;
    private static final String ROOT_KEY = "NarutoShinobiNationsShinobi";
    private static final String STARTER_ITEM_GIVEN_KEY = "starter_item_given";
    private static final String NAMIKAZE_REWARDS_GIVEN_KEY = "namikaze_rewards_given";
    private static final String CLAN_KEY = "clan";
    private static final String CLANS_KEY = "clans";
    private static final String NATURE_RELEASES_KEY = "nature_releases";
    private static final String KEKKEI_GENKAI_KEY = "kekkei_genkai";
    private static final String HYOTON_INITIAL_ROLL_DONE_KEY = "hyoton_initial_roll_done";
    private static final String RELEASE_INITIAL_ROLL_DONE_KEY = "release_initial_roll_done";
    private static final String MOKUTON_INITIAL_ROLL_DONE_KEY = "mokuton_initial_roll_done";
    private static final String JUTSU_POINTS_KEY = "jutsu_points";
    private static final String DATA_VERSION_KEY = "data_version";
    private static final int CURRENT_DATA_VERSION = 1;

    private PlayerShinobiData() {
    }

    public static boolean hasIdentity(ServerPlayer player) {
        return getClan(player) != null;
    }

    public static ShinobiClan getClan(ServerPlayer player) {
        ListTag clans = getOrCreateData(player).getList(CLANS_KEY, Tag.TAG_STRING);
        return clans.isEmpty() ? null : ShinobiClan.fromKey(clans.getString(0));
    }

    public static String getClanKey(ServerPlayer player) {
        ShinobiClan clan = getClan(player);
        return clan == null ? "" : clan.key();
    }

    public static List<ShinobiClan> getClans(ServerPlayer player) {
        return getOwnedClans(player).stream().filter(c -> AdminContentPolicy.clanActive(player,c)).toList();
    }

    /** Stored ownership, including temporarily suspended clans. */
    public static List<ShinobiClan> getOwnedClans(ServerPlayer player) {
        List<ShinobiClan> clans = new ArrayList<>();
        CompoundTag data = getOrCreateData(player);
        ListTag list = data.getList(CLANS_KEY, Tag.TAG_STRING);

        for (int i = 0; i < list.size(); i++) {
            ShinobiClan clan = ShinobiClan.fromKey(list.getString(i));

            if (clan != null) {
                clans.add(clan);
            }
        }

        return clans;
    }

    static void removeClanForPolicy(ServerPlayer player, ShinobiClan clan) {
        List<ShinobiClan> clans = new ArrayList<>(getOwnedClans(player));
        if (!clans.remove(clan)) return;
        CompoundTag data = getOrCreateData(player);
        setClanList(data,clans);
        data.putString(CLAN_KEY,clans.isEmpty()?"":clans.get(0).key());
        ItemStack replacement = new ItemStack(ModItems.ADMIN_CLAN_REPLACEMENT.get());
        replacement.getOrCreateTag().putUUID("Owner",player.getUUID());
        replacement.getOrCreateTag().putString("Token",java.util.UUID.randomUUID().toString());
        player.getInventory().placeItemBackInInventory(replacement);
        sync(player);
    }

    public static int getJutsuPoints(ServerPlayer player) {
        return getOrCreateData(player).getInt(JUTSU_POINTS_KEY);
    }

    public static List<NatureRelease> getNatureReleases(ServerPlayer player) {
        List<NatureRelease> releases = new ArrayList<>();
        ListTag list = getOrCreateData(player).getList(NATURE_RELEASES_KEY, Tag.TAG_STRING);

        for (int i = 0; i < list.size(); i++) {
            NatureRelease release = NatureRelease.fromKey(list.getString(i));

            if (release != null) {
                releases.add(release);
            }
        }

        return releases;
    }

    public static List<KekkeiGenkai> getKekkeiGenkai(ServerPlayer player) {
        List<KekkeiGenkai> kekkeiGenkai = new ArrayList<>();
        ListTag list = getOrCreateData(player).getList(KEKKEI_GENKAI_KEY, Tag.TAG_STRING);

        for (int i = 0; i < list.size(); i++) {
            KekkeiGenkai unlocked = KekkeiGenkai.fromKey(list.getString(i));

            if (unlocked != null) {
                kekkeiGenkai.add(unlocked);
            }
        }

        return kekkeiGenkai;
    }

    public static boolean grantRandomIdentity(ServerPlayer player) {
        if (hasIdentity(player)) {
            return false;
        }

        RandomSource random = player.getRandom();
        ShinobiClan clan = randomEnabledClan(player);
        if (clan == null) {
            player.sendSystemMessage(ModText.text("admin.content.no_clans"));
            return false;
        }
        List<NatureRelease> releases = randomNatureReleases(random);
        CompoundTag data = getOrCreateData(player);
        ListTag releaseTags = new ListTag();

        data.putString(CLAN_KEY, clan.key());
        setClanList(data, List.of(clan));

        for (NatureRelease release : releases) {
            releaseTags.add(StringTag.valueOf(release.key()));
        }

        data.put(NATURE_RELEASES_KEY, releaseTags);
        List<KekkeiGenkai> newKekkeiGenkai = grantAutomaticKekkeiGenkai(data, List.of(clan), releases, random, true);
        OtsutsukiLineage.ensure(player);
        data.putBoolean(STARTER_ITEM_GIVEN_KEY, true);
        giveNatureScrolls(player, releases);
        giveKekkeiGenkaiScrolls(player, newKekkeiGenkai);
        giveClanScroll(player, clan);
        grantClanRewards(player, clan);

        player.sendSystemMessage(ModText.text("message.clan", clan.displayComponent()));
        player.sendSystemMessage(ModText.text("message.nature_releases", ModText.natures(releases)));
        player.sendSystemMessage(ModText.text("message.kekkei_genkais", ModText.kekkeiGenkais(getKekkeiGenkai(player))));
        PlayerSkillData.applyDerivedStats(player);
        sync(player);
        return true;
    }

    public static void addJutsuPoints(ServerPlayer player, int amount) {
        addJutsuPointsWithoutSync(player, amount);
        sync(player);
    }

    static void addJutsuPointsWithoutSync(ServerPlayer player, int amount) {
        CompoundTag data = getOrCreateData(player);
        data.putInt(JUTSU_POINTS_KEY, Math.max(0, data.getInt(JUTSU_POINTS_KEY) + amount));
    }

    public static void setJutsuPoints(ServerPlayer player, int amount) {
        getOrCreateData(player).putInt(JUTSU_POINTS_KEY, Math.max(0, amount));
        sync(player);
    }

    public static boolean spendJutsuPoints(ServerPlayer player, int amount) {
        CompoundTag data = getOrCreateData(player);
        int points = data.getInt(JUTSU_POINTS_KEY);

        if (points < amount) {
            return false;
        }

        data.putInt(JUTSU_POINTS_KEY, points - amount);
        sync(player);
        return true;
    }

    public static boolean setClan(ServerPlayer player, ShinobiClan clan) {
        if (clan == null || !AdminContentPolicy.get(player.serverLevel()).canAcquire("clan",clan.key())) {
            return false;
        }

        CompoundTag data = getOrCreateData(player);
        data.putString(CLAN_KEY, clan.key());
        setClanList(data, List.of(clan));
        data.putBoolean(STARTER_ITEM_GIVEN_KEY, true);
        giveClanScroll(player, clan);
        grantClanRewards(player, clan);
        giveKekkeiGenkaiScrolls(player, grantAutomaticKekkeiGenkai(player, player.getRandom(), false));
        OtsutsukiLineage.ensure(player);
        PlayerSkillData.applyDerivedStats(player);
        sync(player);
        return true;
    }

    public static boolean addClan(ServerPlayer player, ShinobiClan clan) {
        if (clan == null || getOwnedClans(player).contains(clan)
                || !AdminContentPolicy.get(player.serverLevel()).canAcquire("clan",clan.key())) {
            return false;
        }

        CompoundTag data = getOrCreateData(player);
        ListTag list = data.getList(CLANS_KEY, Tag.TAG_STRING);
        list.add(StringTag.valueOf(clan.key()));
        data.put(CLANS_KEY, list);

        if (data.getString(CLAN_KEY).isEmpty()) {
            data.putString(CLAN_KEY, clan.key());
        }

        data.putBoolean(STARTER_ITEM_GIVEN_KEY, true);
        giveClanScroll(player, clan);
        grantClanRewards(player, clan);
        giveKekkeiGenkaiScrolls(player, grantAutomaticKekkeiGenkai(player, player.getRandom(), false));
        OtsutsukiLineage.ensure(player);
        PlayerSkillData.applyDerivedStats(player);
        sync(player);
        return true;
    }

    public static boolean addNatureRelease(ServerPlayer player, NatureRelease release) {
        if (release == null || hasNatureRelease(player, release)) {
            return false;
        }

        CompoundTag data = getOrCreateData(player);
        ListTag list = data.getList(NATURE_RELEASES_KEY, Tag.TAG_STRING);

        if (list.size() >= NatureRelease.values().length) {
            return false;
        }

        list.add(StringTag.valueOf(release.key()));
        data.put(NATURE_RELEASES_KEY, list);
        giveScroll(player, ModItems.scrollFor(release));
        giveKekkeiGenkaiScrolls(player, grantAutomaticKekkeiGenkai(player, player.getRandom(), false));
        sync(player);
        return true;
    }

    public static boolean addKekkeiGenkai(ServerPlayer player, KekkeiGenkai kekkeiGenkai) {
        if (kekkeiGenkai == null || hasKekkeiGenkai(player, kekkeiGenkai)) {
            return false;
        }

        CompoundTag data = getOrCreateData(player);
        if (!addKekkeiGenkai(data, kekkeiGenkai)) {
            return false;
        }

        if (kekkeiGenkai != KekkeiGenkai.SHARINGAN) {
            giveScroll(player, ModItems.scrollFor(kekkeiGenkai));
        }
        if (kekkeiGenkai == KekkeiGenkai.MANGEKYOU_SHARINGAN) {
            PlayerMangekyouData.ensureType(player);
        }
        sync(player);
        return true;
    }

    public static boolean addRandomNatureForCost(ServerPlayer player) {
        if (getNatureReleases(player).size() >= NatureRelease.values().length) {
            player.displayClientMessage(ModText.text("message.all_natures_owned"), true);
            return false;
        }

        if (!spendJutsuPoints(player, RANDOM_NATURE_COST)) {
            player.displayClientMessage(ModText.text("message.not_enough_jutsu_points", RANDOM_NATURE_COST), true);
            return false;
        }

        NatureRelease release = randomMissingNatureRelease(player.getRandom(), getNatureReleases(player));

        if (!addNatureRelease(player, release)) {
            addJutsuPoints(player, RANDOM_NATURE_COST);
            return false;
        }

        player.sendSystemMessage(ModText.text("message.new_nature", release.displayComponent()));
        return true;
    }

    public static boolean addRandomKekkeiGenkaiForCost(ServerPlayer player) {
        List<KekkeiGenkai> candidates = eligibleMissingKekkeiGenkai(player);
        // these eyes are earned, never drawn (user, 24 Dec)
        candidates.removeAll(List.of(KekkeiGenkai.MANGEKYOU_SHARINGAN, KekkeiGenkai.RINNEGAN));

        if (candidates.isEmpty()) {
            player.displayClientMessage(ModText.text("message.no_eligible_kekkei"), true);
            return false;
        }

        if (!spendJutsuPoints(player, RANDOM_KEKKEI_GENKAI_COST)) {
            player.displayClientMessage(ModText.text("message.not_enough_jutsu_points", RANDOM_KEKKEI_GENKAI_COST), true);
            return false;
        }

        KekkeiGenkai unlocked = candidates.get(player.getRandom().nextInt(candidates.size()));

        if (!addKekkeiGenkai(player, unlocked)) {
            addJutsuPoints(player, RANDOM_KEKKEI_GENKAI_COST);
            return false;
        }

        player.sendSystemMessage(ModText.text("message.new_kekkei", unlocked.displayComponent()));
        return true;
    }

    public static void giveStarterItemIfNeeded(ServerPlayer player) {
        CompoundTag data = getOrCreateData(player);

        if (hasIdentity(player) || data.getBoolean(STARTER_ITEM_GIVEN_KEY)) {
            return;
        }

        ItemStack stack = new ItemStack(ModItems.SHINOBI_ORIGIN_SCROLL.get());

        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }

        data.putBoolean(STARTER_ITEM_GIVEN_KEY, true);
        player.sendSystemMessage(ModText.text("message.origin_card_received"));
    }

    public static void reset(ServerPlayer player) {
        CompoundTag data = getOrCreateData(player);
        data.putString(CLAN_KEY, "");
        data.put(CLANS_KEY, new ListTag());
        data.put(NATURE_RELEASES_KEY, new ListTag());
        data.put(KEKKEI_GENKAI_KEY, new ListTag());
        data.putBoolean(HYOTON_INITIAL_ROLL_DONE_KEY, false);
        data.putBoolean(RELEASE_INITIAL_ROLL_DONE_KEY, false);
        data.putBoolean(MOKUTON_INITIAL_ROLL_DONE_KEY, false);
        data.putBoolean(STARTER_ITEM_GIVEN_KEY, false);
        data.putBoolean(NAMIKAZE_REWARDS_GIVEN_KEY, false);
        PlayerMangekyouData.reset(player);
        sync(player);
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        newPlayer.getPersistentData().put(ROOT_KEY, getOrCreateData(oldPlayer).copy());
    }

    public static String identityDisplayName(ServerPlayer player) {
        ShinobiClan clan = getClan(player);

        if (clan == null) {
            return "Not revealed";
        }

        return clansDisplayName(getClans(player))
                + " | " + releasesDisplayName(getNatureReleases(player))
                + " | " + kekkeiGenkaiDisplayName(getKekkeiGenkai(player));
    }

    public static Component identityDisplayComponent(ServerPlayer player) {
        if (getClan(player) == null) {
            return ModText.text("not_revealed");
        }

        return ModText.text(
                "identity.summary",
                ModText.clans(getClans(player)),
                ModText.natures(getNatureReleases(player)),
                ModText.kekkeiGenkais(getKekkeiGenkai(player))
        );
    }

    public static String clansDisplayName(List<ShinobiClan> clans) {
        if (clans.isEmpty()) {
            return "Not revealed";
        }

        List<String> names = new ArrayList<>();

        for (ShinobiClan clan : clans) {
            names.add(clan.displayName());
        }

        return String.join(", ", names);
    }

    public static String releasesDisplayName(List<NatureRelease> releases) {
        if (releases.isEmpty()) {
            return "None";
        }

        List<String> names = new ArrayList<>();

        for (NatureRelease release : releases) {
            names.add(release.displayName());
        }

        return String.join(", ", names);
    }

    public static String kekkeiGenkaiDisplayName(List<KekkeiGenkai> kekkeiGenkai) {
        if (kekkeiGenkai.isEmpty()) {
            return "None";
        }

        List<String> names = new ArrayList<>();

        for (KekkeiGenkai unlocked : kekkeiGenkai) {
            names.add(unlocked.displayName());
        }

        return String.join(", ", names);
    }

    private static List<NatureRelease> randomNatureReleases(RandomSource random) {
        int count = rollNatureReleaseCount(random);
        List<NatureRelease> pool = new ArrayList<>(List.of(NatureRelease.values()));
        List<NatureRelease> releases = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            releases.add(pool.remove(random.nextInt(pool.size())));
        }

        return releases;
    }

    public static boolean hasNatureRelease(ServerPlayer player, NatureRelease release) {
        return containsKey(getOrCreateData(player).getList(NATURE_RELEASES_KEY, Tag.TAG_STRING), release.key());
    }

    public static boolean hasKekkeiGenkai(ServerPlayer player, KekkeiGenkai kekkeiGenkai) {
        return containsKey(getOrCreateData(player).getList(KEKKEI_GENKAI_KEY, Tag.TAG_STRING), kekkeiGenkai.key());
    }

    public static boolean hasClan(ServerPlayer player, ShinobiClan clan) {
        return containsKey(getOrCreateData(player).getList(CLANS_KEY, Tag.TAG_STRING), clan.key())
                && AdminContentPolicy.clanActive(player,clan);
    }

    static int chakraBonus(ServerPlayer player) {
        int bonus = 0;
        for (ShinobiClan clan : getClans(player)) {
            String key = clan.key();

            if (ShinobiClan.UZUMAKI.key().equals(key)) {
                bonus += 500;
            }
        }

        return bonus;
    }

    public static ShinobiClan randomEnabledClan(ServerPlayer player) {
        var policy=AdminContentPolicy.get(player.serverLevel());
        List<ShinobiClan> pool=java.util.Arrays.stream(ShinobiClan.values())
                .filter(c->c!=ShinobiClan.SEWISH_PARODY || ShinobiAddonRegistry.isClanAvailable(c))
                .filter(c->policy.canAcquire("clan",c.key())).toList();
        if (pool.isEmpty()) return null;
        // Retain the original weighted roll whenever possible, with a bounded fallback.
        for (int i=0;i<128;i++) {
            ShinobiClan rolled=ShinobiClan.random(player.getRandom());
            if (pool.contains(rolled)) return rolled;
        }
        return pool.get(player.getRandom().nextInt(pool.size()));
    }

    private static boolean containsKey(ListTag list, String key) {
        for (int i = 0; i < list.size(); i++) {
            if (key.equals(list.getString(i))) {
                return true;
            }
        }

        return false;
    }

    private static NatureRelease randomMissingNatureRelease(RandomSource random, List<NatureRelease> ownedReleases) {
        List<NatureRelease> pool = new ArrayList<>(List.of(NatureRelease.values()));
        pool.removeAll(ownedReleases);
        return pool.get(random.nextInt(pool.size()));
    }

    private static void sync(ServerPlayer player) {
        ModNetworking.syncSkills(player);
    }

    /** Takes a clan away (alchemy's Blood Cleansing); the clan one was born into (the first) is never taken. */
    public static boolean removeClan(ServerPlayer player, ShinobiClan clan) {
        List<ShinobiClan> owned = new java.util.ArrayList<>(getOwnedClans(player));
        if (owned.isEmpty() || owned.get(0) == clan || !owned.remove(clan)) return false;
        setClanList(getOrCreateData(player), owned);
        OtsutsukiLineage.ensure(player);   // the clan gone: its line goes with it
        PlayerSkillData.applyDerivedStats(player);
        sync(player);
        return true;
    }

    private static void setClanList(CompoundTag data, List<ShinobiClan> clans) {
        ListTag list = new ListTag();

        for (ShinobiClan clan : clans) {
            list.add(StringTag.valueOf(clan.key()));
        }

        data.put(CLANS_KEY, list);
    }

    private static List<KekkeiGenkai> grantAutomaticKekkeiGenkai(ServerPlayer player, RandomSource random, boolean allowMokutonRoll) {
        return grantAutomaticKekkeiGenkai(getOrCreateData(player), getClans(player), getNatureReleases(player), random, allowMokutonRoll);
    }

    static List<KekkeiGenkai> grantAutomaticKekkeiGenkai(
            CompoundTag data,
            List<ShinobiClan> clans,
            List<NatureRelease> natureReleases,
            RandomSource random,
            boolean allowMokutonRoll
    ) {
        List<KekkeiGenkai> unlocked = new ArrayList<>();

        if (clans.contains(ShinobiClan.UCHIHA)) {
            if (addKekkeiGenkai(data, KekkeiGenkai.SHARINGAN)) {
                unlocked.add(KekkeiGenkai.SHARINGAN);
            }
        }

        if (clans.contains(ShinobiClan.SENJU)
                && natureReleases.contains(NatureRelease.EARTH)
                && natureReleases.contains(NatureRelease.WATER)
                && allowMokutonRoll
                && !data.getBoolean(MOKUTON_INITIAL_ROLL_DONE_KEY)) {
            data.putBoolean(MOKUTON_INITIAL_ROLL_DONE_KEY, true);

            if (random.nextBoolean()) {
                if (addKekkeiGenkai(data, KekkeiGenkai.MOKUTON)) {
                    unlocked.add(KekkeiGenkai.MOKUTON);
                }
            }
        }

        if (allowMokutonRoll && hasHyotonNatures(natureReleases)
                && !data.getBoolean(HYOTON_INITIAL_ROLL_DONE_KEY)) {
            data.putBoolean(HYOTON_INITIAL_ROLL_DONE_KEY, true);
            if (random.nextFloat() < 0.35F && addKekkeiGenkai(data, KekkeiGenkai.HYOTON)) {
                unlocked.add(KekkeiGenkai.HYOTON);
            }
        }

        List<KekkeiGenkai> blends = Arrays.stream(KekkeiGenkai.values()).filter(k -> k.isRelease() && k.blendedFrom(natureReleases)).toList();
        if (allowMokutonRoll && !blends.isEmpty() && !data.getBoolean(RELEASE_INITIAL_ROLL_DONE_KEY)) {   // one chance for all of them, and none beside Hyoton or Mokuton
            data.putBoolean(RELEASE_INITIAL_ROLL_DONE_KEY, true);
            if (!unlocked.contains(KekkeiGenkai.HYOTON) && !unlocked.contains(KekkeiGenkai.MOKUTON) && random.nextFloat() < 0.35F) {
                KekkeiGenkai won = blends.get(random.nextInt(blends.size()));
                if (addKekkeiGenkai(data, won)) unlocked.add(won);
            }
        }

        return unlocked;
    }

    private static boolean hasHyotonNatures(List<NatureRelease> releases) {
        return releases.contains(NatureRelease.WATER) && releases.contains(NatureRelease.WIND);
    }

    private static boolean addKekkeiGenkai(CompoundTag data, KekkeiGenkai kekkeiGenkai) {
        ListTag list = data.getList(KEKKEI_GENKAI_KEY, Tag.TAG_STRING);

        for (int i = 0; i < list.size(); i++) {
            if (list.getString(i).equals(kekkeiGenkai.key())) {
                return false;
            }
        }

        list.add(StringTag.valueOf(kekkeiGenkai.key()));
        data.put(KEKKEI_GENKAI_KEY, list);
        return true;
    }

    static List<KekkeiGenkai> eligibleMissingKekkeiGenkai(ServerPlayer player) {
        List<KekkeiGenkai> candidates = new ArrayList<>();
        List<ShinobiClan> clans = getClans(player);
        List<NatureRelease> natureReleases = getNatureReleases(player);

        addCandidate(player, candidates, KekkeiGenkai.SHARINGAN, clans.contains(ShinobiClan.UCHIHA));
        addCandidate(player, candidates, KekkeiGenkai.MANGEKYOU_SHARINGAN, clans.contains(ShinobiClan.UCHIHA));
        addCandidate(player, candidates, KekkeiGenkai.RINNEGAN, clans.contains(ShinobiClan.UCHIHA));
        addCandidate(player, candidates, KekkeiGenkai.MOKUTON,
                clans.contains(ShinobiClan.SENJU)
                        && natureReleases.contains(NatureRelease.EARTH)
                        && natureReleases.contains(NatureRelease.WATER));

        for (KekkeiGenkai kekkei : KekkeiGenkai.values()) addCandidate(player, candidates, kekkei, kekkei.blendedFrom(natureReleases));

        return candidates;
    }

    private static void addCandidate(ServerPlayer player, List<KekkeiGenkai> candidates, KekkeiGenkai kekkeiGenkai, boolean eligible) {
        if (eligible && !hasKekkeiGenkai(player, kekkeiGenkai)) {
            candidates.add(kekkeiGenkai);
        }
    }

    private static void giveNatureScrolls(ServerPlayer player, List<NatureRelease> releases) {
        for (NatureRelease release : releases) {
            giveScroll(player, ModItems.scrollFor(release));
        }
    }

    private static void giveKekkeiGenkaiScrolls(ServerPlayer player, List<KekkeiGenkai> kekkeiGenkai) {
        for (KekkeiGenkai unlocked : kekkeiGenkai) {
            if (unlocked != KekkeiGenkai.SHARINGAN) {
                giveScroll(player, ModItems.scrollFor(unlocked));
            }
        }
    }

    private static void giveClanScroll(ServerPlayer player, ShinobiClan clan) {
        if (ShinobiAddonRegistry.handleClanAssigned(player, clan)) {
            return;
        }
        if (clan != ShinobiClan.SENJU) {
            giveScroll(player, ModItems.scrollFor(clan));
        }
    }

    private static void grantClanRewards(ServerPlayer player, ShinobiClan clan) {
        if (clan != ShinobiClan.NAMIKAZE) {
            return;
        }
        CompoundTag data = getOrCreateData(player);
        if (data.getBoolean(NAMIKAZE_REWARDS_GIVEN_KEY)) {
            return;
        }

        PlayerJutsuUnlockData.unlock(player, JutsuType.RASENGAN);
        giveStack(player, new ItemStack(ModItems.RASENGAN_JUTSU.get()));
        giveStack(player, new ItemStack(ModItems.FLYING_RAIJIN_KUNAI.get(), 10));
        data.putBoolean(NAMIKAZE_REWARDS_GIVEN_KEY, true);
    }

    private static void giveScroll(ServerPlayer player, net.minecraft.world.item.Item item) {
        giveStack(player, new ItemStack(item));
    }

    private static void giveStack(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static int rollNatureReleaseCount(RandomSource random) {
        int roll = random.nextInt(100);

        if (roll < 50) {
            return 1;
        }

        if (roll < 75) {
            return 2;
        }

        if (roll < 90) {
            return 3;
        }

        if (roll < 97) {
            return 4;
        }

        return 5;
    }

    /** The shinobi data that survives death (clone copy); the Ōtsutsuki line lives here too. */
    static CompoundTag data(ServerPlayer player) {
        return getOrCreateData(player);
    }

    private static CompoundTag getOrCreateData(ServerPlayer player) {
        CompoundTag persistentData = player.getPersistentData();

        if (!persistentData.contains(ROOT_KEY)) {
            CompoundTag data = new CompoundTag();
            data.putBoolean(STARTER_ITEM_GIVEN_KEY, false);
            data.putString(CLAN_KEY, "");
            data.put(CLANS_KEY, new ListTag());
            data.put(NATURE_RELEASES_KEY, new ListTag());
            data.put(KEKKEI_GENKAI_KEY, new ListTag());
            data.putBoolean(HYOTON_INITIAL_ROLL_DONE_KEY, false);
            data.putBoolean(RELEASE_INITIAL_ROLL_DONE_KEY, false);
            data.putBoolean(MOKUTON_INITIAL_ROLL_DONE_KEY, false);
            data.putInt(JUTSU_POINTS_KEY, 0);
            data.putInt(DATA_VERSION_KEY, CURRENT_DATA_VERSION);
            persistentData.put(ROOT_KEY, data);
        }

        CompoundTag data = persistentData.getCompound(ROOT_KEY);

        if (data.getInt(DATA_VERSION_KEY) >= CURRENT_DATA_VERSION) {
            return data;
        }

        if (!data.contains(STARTER_ITEM_GIVEN_KEY)) {
            data.putBoolean(STARTER_ITEM_GIVEN_KEY, false);
        }
        if (!data.contains(NAMIKAZE_REWARDS_GIVEN_KEY)) {
            data.putBoolean(NAMIKAZE_REWARDS_GIVEN_KEY, false);
        }

        if (!data.contains(CLAN_KEY)) {
            data.putString(CLAN_KEY, "");
        }

        if (!data.contains(CLANS_KEY, Tag.TAG_LIST)) {
            ListTag clans = new ListTag();
            ShinobiClan legacyClan = ShinobiClan.fromKey(data.getString(CLAN_KEY));

            if (legacyClan != null) {
                clans.add(StringTag.valueOf(legacyClan.key()));
            }

            data.put(CLANS_KEY, clans);
        }

        if (!data.contains(NATURE_RELEASES_KEY, Tag.TAG_LIST)) {
            data.put(NATURE_RELEASES_KEY, new ListTag());
        }

        if (!data.contains(KEKKEI_GENKAI_KEY, Tag.TAG_LIST)) {
            data.put(KEKKEI_GENKAI_KEY, new ListTag());
        }

        if (!data.contains(HYOTON_INITIAL_ROLL_DONE_KEY)) {
            data.putBoolean(HYOTON_INITIAL_ROLL_DONE_KEY, false);
        }
        if (!data.contains(MOKUTON_INITIAL_ROLL_DONE_KEY)) {
            data.putBoolean(MOKUTON_INITIAL_ROLL_DONE_KEY, false);
        }

        if (!data.contains(JUTSU_POINTS_KEY)) {
            data.putInt(JUTSU_POINTS_KEY, 0);
        }

        data.putInt(DATA_VERSION_KEY, CURRENT_DATA_VERSION);

        return data;
    }
}
