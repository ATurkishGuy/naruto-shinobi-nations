package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The Ōtsutsuki arts, chakra and skills. The Karma gives them, at 1, 30, 60 and 100 %, for nothing (user, 24 Dec 2026; before,
 * the clan scroll sold them for Jutsu Points). An art not given yet cannot be put on the bar or cast; its skill levels are
 * checked like JutsuType.hasRequirements. No cooldowns.
 * Kinshiki's weapons are gear, not in here.
 */
public final class OtsutsukiArts {
    public record Art(String action, int chakra, SkillType skill, int points, SkillType skill2, int points2, Supplier<? extends Item> item) {}

    public static final Map<String, Art> ARTS = new LinkedHashMap<>();
    private static void put(String action, int chakra, SkillType s, int p, SkillType s2, int p2, Supplier<? extends Item> item) {
        ARTS.put(action, new Art(action, chakra, s, p, s2, p2, item));
    }
    static {
        put(KinshikiFormItem.KAGUYA_ACTION, 3000, SkillType.NINJUTSU, 1000, SkillType.DOJUTSU, 500, ModItems.KAGUYA_FORM);
        put(KinshikiFormItem.KINSHIKI_ACTION, 1000, SkillType.TAIJUTSU, 800, null, 0, ModItems.KINSHIKI_FORM);
        put(KinshikiFormItem.HAIR_ACTION, 160, SkillType.NINJUTSU, 400, SkillType.TAIJUTSU, 300, ModItems.KAGUYA_HAIR_BIND);
        put(KinshikiFormItem.PORTAL_ACTION, 250, SkillType.NINJUTSU, 800, SkillType.FUINJUTSU, 300, ModItems.OTSUTSUKI_PORTAL);
        put(KinshikiFormItem.ASH_ACTION, 400, SkillType.TAIJUTSU, 500, SkillType.NINJUTSU, 300, ModItems.KAGUYA_ASH_BONES);
        put(KinshikiFormItem.SEAL_ACTION, 50000, SkillType.NINJUTSU, 1500, SkillType.DOJUTSU, 1000, ModItems.KAGUYA_DIMENSION_SEAL);
        for (int kind = KinshikiForm.MOMOSHIKI; kind <= KinshikiForm.ASURA; kind++) {
            String form = KinshikiForm.line(kind).key() + "_form";
            put(KinshikiFormItem.formAction(KinshikiForm.line(kind)), 2000, SkillType.NINJUTSU, 800, null, 0, ModItems.OTSUTSUKI.get(form));
        }
        for (OtsutsukiTechniques.Art a : OtsutsukiTechniques.Art.values()) put(a.action(), a.chakra, a.skill, a.points, a.skill2, a.points2, ModItems.OTSUTSUKI.get(a.id()));
    }
    /** The Ash Bones fan (Ctrl / held): the plan gives one cost for the art. */
    public static final int ASH_FAN_CHAKRA = 400;

    private OtsutsukiArts() {}

    /** Each line's arts, its form first; the Dimension Gate (an Evolution art) is every line's. */
    public static List<String> line(OtsutsukiLineage line) {
        if (line == null) return List.of();
        List<String> actions = new ArrayList<>(List.of(KinshikiFormItem.formAction(line), KinshikiFormItem.PORTAL_ACTION));
        if (line == OtsutsukiLineage.KAGUYA) actions.addAll(List.of(KinshikiFormItem.HAIR_ACTION, KinshikiFormItem.ASH_ACTION, KinshikiFormItem.SEAL_ACTION));
        for (OtsutsukiTechniques.Art a : OtsutsukiTechniques.Art.values()) if (a.line == line) actions.add(a.action());
        return actions;
    }

    /** The line an art or a form belongs to (not the Dimension Gate: it is everyone's). */
    static OtsutsukiLineage lineOf(String action) {
        for (OtsutsukiLineage line : OtsutsukiLineage.values()) if (line(line).contains(action)) return line;
        throw new IllegalArgumentException(action);
    }

    public static int chakra(String action) {
        return ARTS.get(action).chakra();
    }

    /** The save key, kept in the same unlocked-jutsu list as every jutsu. */
    private static String key(String action) {
        return "otsutsuki_art_" + action.substring(action.indexOf(':') + 1);
    }

    static boolean unlocked(ServerPlayer player, String action) {
        return PlayerJutsuUnlockData.hasUnlockedKey(player, key(action));
    }

    /** Given by the Karma; false if it was known already. */
    static boolean learn(ServerPlayer player, String action) {
        return PlayerJutsuUnlockData.unlockKey(player, key(action));
    }

    /** Putting it on the bar or casting it: given by the Karma (24 Dec: no Jutsu Points), and the skills (with the reason shown). */
    static boolean ready(ServerPlayer player, String action) {
        if (!unlocked(player, action)) {
            OtsutsukiLineage line = OtsutsukiLineage.of(player);
            player.displayClientMessage(line == null ? ModText.text("message.unlock_from_clan_scroll") : ModText.text("message.karma.locked", Karma.at(line, action)), true);
            return false;
        }
        return skills(player, ARTS.get(action));
    }

    private static boolean skills(ServerPlayer player, Art art) {
        return SkillRequirements.require(player, art.skill(), art.points())
                && (art.skill2() == null || SkillRequirements.require(player, art.skill2(), art.points2()));
    }

    /** The Ōtsutsuki clan scroll teaches nothing any more: it tells how far the Karma is and what comes next. */
    static void scroll(ServerPlayer player) {
        OtsutsukiLineage line = OtsutsukiLineage.of(player);
        String next = line(line).stream().filter(s -> !unlocked(player, s)).min(java.util.Comparator.comparingInt(s -> Karma.at(line, s))).orElse(null);
        if (next == null) player.displayClientMessage(ModText.text("message.clan_all_unlocked", ShinobiClan.OUTSUSUKI.displayComponent()), true);
        else player.displayClientMessage(ModText.text("message.karma.next", (int) Karma.percent(player), new ItemStack(ARTS.get(next).item().get()).getHoverName(),
                Karma.at(line, next)), true);
    }

    /** The scroll's tooltip: the line's arts and the percent each comes at. */
    public static void scrollTooltip(List<Component> tooltip) {
        OtsutsukiLineage line = OtsutsukiLineage.fromKey(ClientShinobiData.lineageKey());
        line(line).stream().sorted(java.util.Comparator.comparingInt(s -> Karma.at(line, s))).forEach(s -> tooltip.add(
                ModText.text("tooltip.karma.art", Karma.at(line, s), new ItemStack(ARTS.get(s).item().get()).getHoverName()).withStyle(ChatFormatting.LIGHT_PURPLE)));
    }

    /** The self-test: every art unlocked, or none (forget = true). */
    public static void testLearned(ServerPlayer player, boolean forget) {
        java.util.Set<String> keys = new java.util.HashSet<>();
        for (String k : ARTS.keySet()) keys.add(key(k));
        PlayerJutsuUnlockData.removeRawKeys(player, keys);
        if (!forget) for (String k : keys) PlayerJutsuUnlockData.unlockKey(player, k);
    }

    /** /naruto unlock all|everything|jutsus: every art, with the Karma complete; returns how many were new. */
    public static int unlockAll(ServerPlayer player) {
        Karma.set(player, 100, true);
        int n = 0;
        for (String action : ARTS.keySet()) if (PlayerJutsuUnlockData.unlockKey(player, key(action))) n++;
        return n;
    }

    /** The items of what this player has unlocked on their own line (the recover command). */
    static List<Item> ownedItems(ServerPlayer player) {
        List<Item> items = new ArrayList<>();
        for (String s : line(OtsutsukiLineage.of(player))) if (unlocked(player, s)) items.add(ARTS.get(s).item().get());
        return items;
    }

    public static boolean testUnlocked(ServerPlayer player, String action) {
        return unlocked(player, action);
    }

    /** The lines every jutsu item shows: requirements, JP, chakra. */
    public static void tooltip(List<Component> tooltip, String action) {
        Art art = ARTS.get(action);
        OtsutsukiLineage line = OtsutsukiLineage.fromKey(ClientShinobiData.lineageKey());   // the viewer's own line (client side)
        List<Component> needs = new ArrayList<>();
        needs.add(ModText.text("skill_requirement", art.skill().displayComponent(), art.points()));
        if (art.skill2() != null) needs.add(ModText.text("skill_requirement", art.skill2().displayComponent(), art.points2()));
        needs.add(ModText.text("clan_name", ShinobiClan.OUTSUSUKI.displayComponent()));
        tooltip.add(ModText.text("tooltip.requires.generic", ModText.commaSeparated(needs)).withStyle(ChatFormatting.RED));
        if (line(line).contains(action)) tooltip.add(ModText.text("tooltip.karma.at", Karma.at(line, action)).withStyle(ChatFormatting.YELLOW));
        tooltip.add(ModText.text("tooltip.chakra_cost", art.chakra()).withStyle(ChatFormatting.AQUA));
    }
}
