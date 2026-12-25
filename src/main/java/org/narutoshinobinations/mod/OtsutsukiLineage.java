package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * The Ōtsutsuki's second roll (OTSUTSUKI_PLAN.md 1.2): once the clan comes, one of ten lines, each with its own jutsu.
 * Jutsu order is the tiers: the first is Awakening, the last two Celestial (Jōnin and up), the rest Evolution (Chūnin).
 * Lines still without jutsu have an empty list until their turn in the plan's order (12.4).
 */
public enum OtsutsukiLineage {
    KINSHIKI("kinshiki", List.of()),
    URASHIKI("urashiki", List.of()),
    TONERI("toneri", List.of()),
    MOMOSHIKI("momoshiki", List.of()),
    ASURA("asura", List.of()),
    INDRA("indra", List.of()),
    HAMURA("hamura", List.of()),
    ISSHIKI("isshiki", List.of()),
    HAGOROMO("hagoromo", List.of()),
    KAGUYA("kaguya", List.of());

    static final String KEY = "NsnOtsutsukiLineage";
    /** The lines that can come, like the four Mangekyō: all ten since every line has its arts (22 Dec 2026). */
    public static final List<OtsutsukiLineage> PLAYABLE = List.of(values());
    private static final String MIGRATED = "NsnOtsutsukiMigrated";
    /** The six jutsu the old clan had, and what each cost (refunded once, plan 1.1). */
    private static final java.util.Map<String, Integer> OLD_JUTSU = java.util.Map.of("otsutsuki_celestial_sight", 50,
            "otsutsuki_black_receivers", 110, "otsutsuki_space_rift", 190, "otsutsuki_gravity_palm", 300,
            "otsutsuki_chakra_absorption", 420, "otsutsuki_celestial_judgement", 650);
    private static final int[] COSTS = {50, 110, 190, 300, 300, 420, 650};

    private final String key;
    private final List<JutsuType> jutsus;

    OtsutsukiLineage(String key, List<JutsuType> jutsus) {
        this.key = key;
        this.jutsus = jutsus;
    }

    public String key() {
        return key;
    }

    public List<JutsuType> jutsus() {
        return jutsus;
    }

    /** The name alone, the same in every language. */
    public String shortName() {
        return Character.toUpperCase(key.charAt(0)) + key.substring(1);
    }

    public Component displayComponent() {
        return ModText.text("otsutsuki.lineage." + key);
    }

    public static OtsutsukiLineage fromKey(String key) {
        for (OtsutsukiLineage l : values()) if (l.key.equals(key)) return l;
        return null;
    }

    /** 0 Awakening, 1 Evolution, 2 Celestial. */
    public int tier(JutsuType jutsu) {
        int i = jutsus.indexOf(jutsu);
        return i <= 0 ? 0 : i >= jutsus.size() - 2 ? 2 : 1;
    }

    /** Every line's jutsu (admin policy, the clan-wide checks). */
    public static List<JutsuType> allJutsus() {
        List<JutsuType> all = new ArrayList<>();
        for (OtsutsukiLineage l : values()) all.addAll(l.jutsus);
        return all;
    }

    /** Unlock costs by place in the list: 50, 110, 190, 300 (the extra Evolution jutsu 300 too), 420, 650 for the two Celestial. */
    static void putCosts(java.util.Map<JutsuType, Integer> costs) {
        for (OtsutsukiLineage l : values()) {
            int n = l.jutsus.size();
            for (int i = 0; i < n; i++) {
                int tier = l.tier(l.jutsus.get(i));
                costs.put(l.jutsus.get(i), tier == 2 ? COSTS[5 + (i - (n - 2))] : tier == 0 ? COSTS[0] : COSTS[Math.min(4, i)]);
            }
        }
    }

    public static OtsutsukiLineage of(ServerPlayer player) {
        return fromKey(PlayerShinobiData.data(player).getString(KEY));
    }

    /** Sets the line outright (admin and the self-test); the player must already be Ōtsutsuki. */
    public static void force(ServerPlayer player, OtsutsukiLineage line) {
        PlayerShinobiData.data(player).putString(KEY, line.key);
        Karma.set(player, 100, true);
        grantByakugan(player);
        ModNetworking.syncSkills(player);
    }

    /**
     * The line follows the clan: rolled the moment the clan is there (start, clan change, DNA serum, an old save), cleared
     * when the clan goes, so a new Ōtsutsuki rolls again. Old saves also get their old jutsu's points back, once.
     */
    public static void ensure(ServerPlayer player) {
        CompoundTag data = PlayerShinobiData.data(player);
        boolean has = PlayerShinobiData.getOwnedClans(player).contains(ShinobiClan.OUTSUSUKI);
        if (!has) {
            if (data.contains(KEY)) {
                data.remove(KEY);
                Karma.lose(player);
            }
            return;
        }
        refundOldJutsu(player);
        refundDraftJutsu(player);
        grantByakugan(player);
        OtsutsukiLineage now = of(player);
        if (now != null && PLAYABLE.contains(now)) {
            Karma.old(player);
            return;
        }   // an old save on a line with no arts yet rolls again, once (List.of rejects null)
        OtsutsukiLineage line = PLAYABLE.get(player.getRandom().nextInt(PLAYABLE.size()));
        data.putString(KEY, line.key);
        Karma.begin(player);   // the line comes as its mark first (user, 24 Dec)
        // no "X's line" text: the line just comes, like a random Mangekyō; the clan scroll shows its 金式-style octagon (user, 9 Dec)
        player.level().playSound(null, player.blockPosition(), ModSounds.EYE_ACTIVATION.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
        grantByakugan(player);
    }

    /** Those with the Byakugan (OTSUTSUKI_TASARIM_V2.md 1.6, V3): the Hyūga's, given once the line is theirs. */
    private static final java.util.Set<OtsutsukiLineage> BYAKUGAN = java.util.EnumSet.of(KINSHIKI, KAGUYA, MOMOSHIKI, URASHIKI, HAMURA, ISSHIKI);
    private static void grantByakugan(ServerPlayer player) {
        OtsutsukiLineage line = of(player);
        if (line != null && BYAKUGAN.contains(line) && !PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.HYUGA_BYAKUGAN)) {
            PlayerJutsuUnlockData.unlock(player, JutsuType.HYUGA_BYAKUGAN);
        }
    }

    /** The removed Kinshiki/Urashiki drafts (TASK_LOG 99-101, removed 10 Dec): unlocked in test saves, points come back. */
    private static final List<String> DRAFT_JUTSU = List.of("weapon", "amanohabaya", "odachi", "absorb_shield", "wheel", "stake_forest",
            "rod", "stolen", "gyokko", "origami", "ryugu", "rewind");
    private static final int[] DRAFT_COST = {50, 110, 190, 300, 420, 650};

    private static void refundDraftJutsu(ServerPlayer player) {
        java.util.Map<String, Integer> costs = new java.util.HashMap<>();
        for (int i = 0; i < DRAFT_JUTSU.size(); i++)
            costs.put("otsutsuki_" + (i < 6 ? "kinshiki_" : "urashiki_") + DRAFT_JUTSU.get(i), DRAFT_COST[i % 6]);
        int refund = PlayerJutsuUnlockData.removeRawKeys(player, costs.keySet()).stream().mapToInt(costs::get).sum();
        if (refund > 0) {
            PlayerShinobiData.addJutsuPoints(player, refund);
            player.sendSystemMessage(ModText.text("message.otsutsuki.refund", refund).withStyle(ChatFormatting.GOLD));
        }
    }

    /** The old clan's six jutsu are gone from the game: their keys leave the save and their points come back (once). */
    private static void refundOldJutsu(ServerPlayer player) {
        CompoundTag root = PlayerShinobiData.data(player);
        if (root.getBoolean(MIGRATED)) return;
        root.putBoolean(MIGRATED, true);
        int refund = PlayerJutsuUnlockData.removeRawKeys(player, OLD_JUTSU.keySet()).stream().mapToInt(OLD_JUTSU::get).sum();
        if (!PlayerShinobiData.getOwnedClans(player).contains(ShinobiClan.HYUGA)) {   // the old clan lent the Hyūga's Byakugan
            PlayerJutsuUnlockData.removeRawKeys(player, java.util.Set.of(JutsuType.HYUGA_BYAKUGAN.key(), JutsuType.HYUGA_BYAKUGAN_2.key(),
                    JutsuType.HYUGA_BYAKUGAN_3.key()));
        }
        if (refund > 0) {
            PlayerShinobiData.addJutsuPoints(player, refund);
            player.sendSystemMessage(ModText.text("message.otsutsuki.refund", refund).withStyle(ChatFormatting.GOLD));
        }
    }
}
