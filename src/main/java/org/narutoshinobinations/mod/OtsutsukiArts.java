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
 * The Ōtsutsuki arts learned like every other clan's jutsu (user, 19 Dec 2026: "the same JP logic as the old jutsu"): the
 * Ōtsutsuki clan scroll unlocks the next art of one's line for Jutsu Points (OTSUTSUKI_PLAN.md 1.3: Awakening 50, Evolution
 * 110 / 190 / 300 after Chūnin, Celestial 420 / 650 after Jōnin; Kaguya's order and chakra from 11.x, Yomotsu's place and
 * 250 chakra now the Dimension Gate's, the seal 50,000 by the user) and hands over its item. An art not
 * unlocked cannot be put on the bar or cast; its skill levels are checked like JutsuType.hasRequirements. No cooldowns.
 * Kinshiki's weapons are gear, not in here.
 */
public final class OtsutsukiArts {
    public record Art(String action, int chakra, SkillType skill, int points, SkillType skill2, int points2, Supplier<? extends Item> item) {}
    /** One place on a line's scroll and its JP; no rank needed, like every other clan scroll (user, 19 Dec). */
    public record Step(String action, int jp) {}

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

    /** Each line's arts in scroll order; the Dimension Gate (an Evolution art) is every line's. */
    public static List<Step> line(OtsutsukiLineage line) {
        if (line == null) return List.of();
        return switch (line) {
            case KAGUYA -> List.of(new Step(KinshikiFormItem.KAGUYA_ACTION, 50), new Step(KinshikiFormItem.HAIR_ACTION, 110),
                    new Step(KinshikiFormItem.PORTAL_ACTION, 190), new Step(KinshikiFormItem.ASH_ACTION, 420),
                    new Step(KinshikiFormItem.SEAL_ACTION, 650));
            case KINSHIKI -> List.of(new Step(KinshikiFormItem.KINSHIKI_ACTION, 50), new Step(KinshikiFormItem.PORTAL_ACTION, 110));
            default -> {   // V3: the form, an art, the gate, three arts
                List<Step> steps = new ArrayList<>(List.of(new Step(KinshikiFormItem.formAction(line), 50)));
                int[] jp = {110, 300, 420, 650};
                for (OtsutsukiTechniques.Art a : OtsutsukiTechniques.Art.values()) if (a.line == line) {
                    steps.add(new Step(a.action(), jp[steps.size() == 1 ? 0 : steps.size() - 2]));
                    if (steps.size() == 2) steps.add(new Step(KinshikiFormItem.PORTAL_ACTION, 190));
                }
                yield steps;
            }
        };
    }

    /** The line an art or a form belongs to (not the Dimension Gate: it is everyone's). */
    static OtsutsukiLineage lineOf(String action) {
        for (OtsutsukiLineage line : OtsutsukiLineage.values()) for (Step s : line(line)) if (s.action().equals(action)) return line;
        throw new IllegalArgumentException(action);
    }

    /** What the art costs on that line's scroll (0 if not on it). */
    private static int jp(OtsutsukiLineage line, String action) {
        for (Step step : line(line)) if (step.action().equals(action)) return step.jp();
        return 0;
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

    private static boolean skills(ServerPlayer player, Art art) {
        return SkillRequirements.require(player, art.skill(), art.points())
                && (art.skill2() == null || SkillRequirements.require(player, art.skill2(), art.points2()));
    }

    /** Putting it on the bar or casting it: unlocked from the clan scroll, and the skills (with the reason shown). */
    static boolean ready(ServerPlayer player, String action) {
        if (!unlocked(player, action)) {
            player.displayClientMessage(ModText.text("message.unlock_from_clan_scroll"), true);
            return false;
        }
        return skills(player, ARTS.get(action));
    }

    /** The Ōtsutsuki clan scroll (ClanJutsuScrollItem): the line's next art, as the other scrolls do it. */
    static void scroll(ServerPlayer player) {
        Step step = null;
        for (Step s : line(OtsutsukiLineage.of(player))) if (!unlocked(player, s.action())) { step = s; break; }
        if (step == null) {
            player.displayClientMessage(ModText.text("message.clan_all_unlocked", ShinobiClan.OUTSUSUKI.displayComponent()), true);
            return;
        }
        Art next = ARTS.get(step.action());
        if (!skills(player, next)) return;
        if (!PlayerShinobiData.spendJutsuPoints(player, step.jp())) {
            player.displayClientMessage(ModText.text("message.jutsu_points_required_have", step.jp(), PlayerShinobiData.getJutsuPoints(player)), true);
            return;
        }
        if (!PlayerJutsuUnlockData.unlockKey(player, key(next.action()))) {
            PlayerShinobiData.addJutsuPoints(player, step.jp());
            return;
        }
        ItemStack stack = new ItemStack(next.item().get());
        Component name = stack.getHoverName();
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        player.displayClientMessage(ModText.text("message.jutsu_unlocked", name, step.jp()), true);
    }

    /** The scroll's tooltip: the line's arts and what each costs (client side: the line is known, not what is unlocked). */
    public static void scrollTooltip(List<Component> tooltip) {
        for (Step step : line(OtsutsukiLineage.fromKey(ClientShinobiData.lineageKey())))
            ScrollTooltipHelper.addCostLine(tooltip, new ItemStack(ARTS.get(step.action()).item().get()).getHoverName(), step.jp());
    }

    /** The self-test: every art unlocked, or none (forget = true). */
    public static void testLearned(ServerPlayer player, boolean forget) {
        java.util.Set<String> keys = new java.util.HashSet<>();
        for (String k : ARTS.keySet()) keys.add(key(k));
        PlayerJutsuUnlockData.removeRawKeys(player, keys);
        if (!forget) for (String k : keys) PlayerJutsuUnlockData.unlockKey(player, k);
    }

    /** /naruto unlock all|everything|jutsus: every art, as if bought from the scroll; returns how many were new. */
    public static int unlockAll(ServerPlayer player) {
        int n = 0;
        for (String action : ARTS.keySet()) if (PlayerJutsuUnlockData.unlockKey(player, key(action))) n++;
        return n;
    }

    /** The items of what this player has unlocked on their own line (the recover command). */
    static List<Item> ownedItems(ServerPlayer player) {
        List<Item> items = new ArrayList<>();
        for (Step s : line(OtsutsukiLineage.of(player))) if (unlocked(player, s.action())) items.add(ARTS.get(s.action()).item().get());
        return items;
    }

    public static boolean testUnlocked(ServerPlayer player, String action) {
        return unlocked(player, action);
    }

    /** The lines every jutsu item shows: requirements, JP, chakra. */
    public static void tooltip(List<Component> tooltip, String action) {
        Art art = ARTS.get(action);
        List<Component> needs = new ArrayList<>();
        needs.add(ModText.text("skill_requirement", art.skill().displayComponent(), art.points()));
        if (art.skill2() != null) needs.add(ModText.text("skill_requirement", art.skill2().displayComponent(), art.points2()));
        needs.add(ModText.text("clan_name", ShinobiClan.OUTSUSUKI.displayComponent()));
        tooltip.add(ModText.text("tooltip.requires.generic", ModText.commaSeparated(needs)).withStyle(ChatFormatting.RED));
        int jp = jp(OtsutsukiLineage.fromKey(ClientShinobiData.lineageKey()), action);   // the viewer's own line (client side)
        if (jp > 0) tooltip.add(ModText.text("tooltip.jutsu_points_cost", jp).withStyle(ChatFormatting.YELLOW));
        tooltip.add(ModText.text("tooltip.chakra_cost", art.chakra()).withStyle(ChatFormatting.AQUA));
    }
}
