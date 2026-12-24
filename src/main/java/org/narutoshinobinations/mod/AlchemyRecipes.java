package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

/**
 * The Alchemy Table's recipes (PLAN_SIMYA_DNA.md; for now clan DNA only): up to five things, one of each per slot, in
 * any order. A player finds them by trying: a mix that is no recipe tells how many of its things the nearest recipe
 * shares; the right blood and salt with the wrong catalyst says the bloodline wants something else and opens that
 * clan's riddle in the notebook. The creative-only codex shows everything.
 */
public final class AlchemyRecipes {
    private AlchemyRecipes() {
    }

    /** One thing a recipe wants, how the book names it, and the picture the book shows for it. */
    public record Ing(Predicate<ItemStack> test, Component name, java.util.function.Supplier<ItemStack> icon) { }

    /** What a recipe made of the matched stacks: the result, or why the things did not take (and for which clan). */
    public record Made(ItemStack output, String reason, ShinobiClan clan) {
        static Made of(ItemStack output) {
            return new Made(output, null, null);
        }

        static Made no(String reason, ShinobiClan clan) {
            return new Made(ItemStack.EMPTY, reason, clan);
        }
    }

    /** A recipe: its key (book texts), what it wants, what it makes of the matched stacks, and its result's picture. */
    public record Recipe(String key, List<Ing> ings, Function<List<ItemStack>, Made> make, java.util.function.Supplier<ItemStack> result) {
        public Component title() {
            return ModText.text("alchemy.recipe." + key);
        }

        public Component riddle() {
            return ModText.text("alchemy.riddle." + key);
        }
    }

    /**
     * What a mix came to: the result (or empty), the recipe, for a miss how close the nearest recipe was, and when all
     * the things were right in kind but did not take, why ("blood_disagrees", "wrong_catalyst") and the clan.
     */
    public record Result(ItemStack output, Recipe recipe, int matched, int total, String reason, ShinobiClan clan) {
        public boolean success() {
            return !output.isEmpty();
        }

        public boolean disagree() {
            return reason != null;
        }
    }

    private static Ing item(Item item) {
        return new Ing(stack -> stack.is(item), item.getDescription(), () -> new ItemStack(item));
    }

    private static Ing item(java.util.function.Supplier<Item> item, String name) {
        return new Ing(stack -> stack.is(item.get()), ModText.text("alchemy.ing." + name), () -> new ItemStack(item.get()));
    }

    /** For pictures that stand for any clan: each second another one. */
    private static ShinobiClan anyClan() {
        ShinobiClan[] clans = ShinobiClan.values();
        return clans[(int) (System.currentTimeMillis() / 1000L % clans.length)];
    }

    private static final Ing WATER = new Ing(stack -> stack.is(Items.POTION) && PotionUtils.getPotion(stack) == Potions.WATER,
            ModText.text("alchemy.ing.water"), () -> PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER));
    private static final Ing BLOOD = new Ing(stack -> stack.getItem() instanceof AlchemyItems.BloodSampleItem
            && AlchemyItems.BloodSampleItem.clanOf(stack) != null, ModText.text("alchemy.ing.blood"),
            () -> AlchemyItems.BloodSampleItem.of(anyClan(), "?"));
    private static final Ing CLAN_CATALYST = new Ing(stack -> GeneticData.catalystOf(stack) != null, ModText.text("alchemy.ing.clan_catalyst"),
            () -> new ItemStack(Items.BARRIER));   // shown as a question mark in the book until the bloodline is known
    private static final Ing SALT = item(() -> ModItems.SEPARATING_SALT.get(), "salt");
    private static final Ing CATALYST = item(() -> ModItems.CHAKRA_CATALYST.get(), "catalyst");
    private static final Ing SYRINGE = item(() -> ModItems.EMPTY_SYRINGE.get(), "syringe");
    private static final Ing ESSENCE = new Ing(stack -> stack.getItem() instanceof AlchemyItems.DnaEssenceItem
            && AlchemyItems.DnaEssenceItem.clanOf(stack) != null, ModText.text("alchemy.ing.essence"),
            () -> AlchemyItems.DnaEssenceItem.of(anyClan(), 80));

    private static Ing herb(AlchemyHerbs.Herb herb) {
        return new Ing(stack -> stack.is(ModItems.HERBS.get(herb).get()), net.minecraft.network.chat.Component.translatable("block.naruto_shinobi_nations." + herb.key),
                () -> new ItemStack(ModItems.HERBS.get(herb).get()));
    }

    /** A legend's blood (Itachi, Hashirama...) of that clan. */
    private static Ing legendBlood(ShinobiClan clan) {
        return new Ing(stack -> stack.getItem() instanceof AlchemyItems.BloodSampleItem && AlchemyItems.BloodSampleItem.clanOf(stack) == clan
                && AlchemyItems.BloodSampleItem.legend(stack), ModText.text("alchemy.ing.legend_blood", clan.displayComponent()),
                () -> AlchemyItems.BloodSampleItem.of(clan, "?", 95, true));
    }

    private static Ing essenceOf(ShinobiClan clan) {
        return new Ing(stack -> stack.getItem() instanceof AlchemyItems.DnaEssenceItem && AlchemyItems.DnaEssenceItem.clanOf(stack) == clan,
                ModText.text("alchemy.ing.essence_of", clan.displayComponent()), () -> AlchemyItems.DnaEssenceItem.of(clan, 90));
    }

    private static final Ing STRANGE = item(() -> ModItems.STRANGE_ESSENCE.get(), "strange_essence");

    private static Made kekkei(List<ItemStack> matched, AlchemyItems.SerumKind kind, ShinobiClan clan) {
        ItemStack essence = matched.stream().filter(stack -> stack.getItem() instanceof AlchemyItems.DnaEssenceItem).findFirst().orElseThrow();
        return Made.of(AlchemyItems.DnaSerumItem.of(kind, clan, AlchemyItems.purity(essence)));
    }

    private static Recipe legend(AlchemyLegends.Legend legend, List<Ing> ings) {
        return new Recipe(legend.recipeKey(), ings, m -> Made.of(new ItemStack(ModItems.LEGENDS.get(legend).get())),
                () -> new ItemStack(ModItems.LEGENDS.get(legend).get()));
    }

    /** Lost Recipes are brewed only by who has read all three fragments; kekkei genkai serums only by a master. */
    public static boolean isLegend(Recipe recipe) {
        return recipe.key().startsWith("legend_");
    }

    public static boolean isKekkei(Recipe recipe) {
        return recipe.key().equals("sharingan_serum") || recipe.key().equals("mokuton_serum") || recipe.key().equals("rinnegan_serum") || recipe.key().equals("mangekyou_serum");
    }

    /** The game time of the mix under way (blood goes off with time); 0: as drawn. Set by mix, server thread only. */
    private static long now;

    /** The one clan of these tubes, or null when they are of more than one. */
    private static ShinobiClan bloodline(List<ItemStack> matched) {
        ShinobiClan clan = null;
        for (ItemStack stack : matched) {
            ShinobiClan own = stack.getItem() instanceof AlchemyItems.BloodSampleItem ? AlchemyItems.BloodSampleItem.clanOf(stack)
                    : stack.getItem() instanceof AlchemyItems.DnaEssenceItem ? AlchemyItems.DnaEssenceItem.clanOf(stack) : null;
            if (own == null) continue;
            if (clan != null && own != clan) return null;
            clan = own;
        }
        return clan;
    }

    /** Three tubes of one clan, the salt and that clan's catalyst: its essence, as pure as the blood was good (part 3). */
    private static Made essence(List<ItemStack> matched) {
        ShinobiClan clan = bloodline(matched);
        if (clan == null) return Made.no("blood_disagrees", null);
        ItemStack catalyst = matched.stream().filter(stack -> GeneticData.catalystOf(stack) != null).findFirst().orElse(ItemStack.EMPTY);
        if (!catalyst.is(GeneticData.catalyst(clan))) return Made.no("wrong_catalyst", clan);
        int quality = 0, tubes = 0;
        for (ItemStack stack : matched) {
            if (!(stack.getItem() instanceof AlchemyItems.BloodSampleItem)) continue;
            quality += AlchemyItems.BloodSampleItem.quality(stack, now);
            tubes++;
        }
        return Made.of(AlchemyItems.DnaEssenceItem.of(clan, Math.min(99, quality / Math.max(1, tubes))));
    }

    /** An essence, chakra and one more tube of its clan: ten purer, at most 99. */
    private static Made refined(List<ItemStack> matched) {
        ShinobiClan clan = bloodline(matched);
        if (clan == null) return Made.no("blood_disagrees", null);
        ItemStack essence = matched.stream().filter(stack -> stack.getItem() instanceof AlchemyItems.DnaEssenceItem).findFirst().orElseThrow();
        return Made.of(AlchemyItems.DnaEssenceItem.of(clan, Math.min(99, AlchemyItems.purity(essence) + 10)));
    }

    private static Made serum(List<ItemStack> matched) {
        ItemStack essence = matched.stream().filter(stack -> stack.getItem() instanceof AlchemyItems.DnaEssenceItem).findFirst().orElseThrow();
        return Made.of(AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.CLAN, AlchemyItems.DnaEssenceItem.clanOf(essence),
                AlchemyItems.purity(essence)));
    }

    // shortcut: the kekkei genkai serums (SerumKind SHARINGAN/MOKUTON/RINNEGAN) have no recipe for now (11-21: clans
    // only); their injection code stays, a recipe each brings them back
    private static final List<Recipe> FIXED = List.of(
            new Recipe("separating_salt", List.of(item(Items.BONE_MEAL), item(Items.SUGAR), item(Items.REDSTONE), item(Items.GUNPOWDER), WATER),
                    m -> Made.of(new ItemStack(ModItems.SEPARATING_SALT.get(), 2)), () -> new ItemStack(ModItems.SEPARATING_SALT.get(), 2)),
            new Recipe("chakra_catalyst", List.of(item(Items.GLOWSTONE_DUST), item(Items.LAPIS_LAZULI), item(Items.ENDER_PEARL), item(Items.AMETHYST_SHARD), WATER),
                    m -> Made.of(new ItemStack(ModItems.CHAKRA_CATALYST.get())), () -> new ItemStack(ModItems.CHAKRA_CATALYST.get())),
            new Recipe("clan_essence", List.of(BLOOD, BLOOD, BLOOD, SALT, CLAN_CATALYST), AlchemyRecipes::essence,
                    () -> AlchemyItems.DnaEssenceItem.of(anyClan(), 80)),
            new Recipe("refined_essence", List.of(ESSENCE, CATALYST, BLOOD), AlchemyRecipes::refined, () -> AlchemyItems.DnaEssenceItem.of(anyClan(), 90)),
            new Recipe("clan_serum", List.of(ESSENCE, SYRINGE, item(Items.HONEY_BOTTLE), item(Items.NETHER_WART)), AlchemyRecipes::serum,
                    () -> AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.CLAN, anyClan(), 80)),
            new Recipe("sealed_blood", List.of(BLOOD, item(Items.PAPER), item(Items.ICE)), m -> Made.of(AlchemyItems.BloodSampleItem.sealed(
                    m.stream().filter(stack -> stack.getItem() instanceof AlchemyItems.BloodSampleItem).findFirst().orElseThrow(), now)),
                    () -> AlchemyItems.BloodSampleItem.sealed(AlchemyItems.BloodSampleItem.of(anyClan(), "?"), 0L)),
            new Recipe("alchemy_soil", List.of(item(Items.DIRT), item(Items.BONE_MEAL), SALT),
                    m -> Made.of(new ItemStack(ModItems.ALCHEMY_SOIL.get(), 4)), () -> new ItemStack(ModItems.ALCHEMY_SOIL.get(), 4)),
            new Recipe("mutagen", List.of(STRANGE, BLOOD, CATALYST, SYRINGE),
                    m -> Made.of(new ItemStack(ModItems.MUTAGEN.get())), () -> new ItemStack(ModItems.MUTAGEN.get())),
            new Recipe("sharingan_serum", List.of(essenceOf(ShinobiClan.UCHIHA), legendBlood(ShinobiClan.UCHIHA), CATALYST, item(Items.ENDER_EYE), SYRINGE),
                    m -> kekkei(m, AlchemyItems.SerumKind.SHARINGAN, ShinobiClan.UCHIHA),
                    () -> AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.SHARINGAN, ShinobiClan.UCHIHA, 90)),
            new Recipe("mokuton_serum", List.of(essenceOf(ShinobiClan.SENJU), legendBlood(ShinobiClan.SENJU), CATALYST, item(Items.OAK_SAPLING), SYRINGE),
                    m -> kekkei(m, AlchemyItems.SerumKind.MOKUTON, ShinobiClan.SENJU),
                    () -> AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.MOKUTON, ShinobiClan.SENJU, 90)),
            new Recipe("rinnegan_serum", List.of(essenceOf(ShinobiClan.UCHIHA), legendBlood(ShinobiClan.UCHIHA), legendBlood(ShinobiClan.SENJU), CATALYST, SYRINGE),
                    m -> kekkei(m, AlchemyItems.SerumKind.RINNEGAN, ShinobiClan.UCHIHA),
                    () -> AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.RINNEGAN, ShinobiClan.UCHIHA, 90)),
            new Recipe("mangekyou_serum", List.of(essenceOf(ShinobiClan.UCHIHA), legendBlood(ShinobiClan.UCHIHA), new Ing(stack -> stack.is(ModItems.MUTAGEN.get()), ModItems.MUTAGEN.get().getDescription(), () -> new ItemStack(ModItems.MUTAGEN.get())), item(Items.ENDER_EYE), CATALYST),
                    m -> kekkei(m, AlchemyItems.SerumKind.MANGEKYOU, ShinobiClan.UCHIHA),
                    () -> AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.MANGEKYOU, ShinobiClan.UCHIHA, 90)),
            legend(AlchemyLegends.Legend.REBIRTH, List.of(item(Items.GOLDEN_APPLE), item(Items.GHAST_TEAR), BLOOD, herb(AlchemyHerbs.Herb.CHAKRA_CRYSTAL), CATALYST)),
            legend(AlchemyLegends.Legend.FORGETTING, List.of(herb(AlchemyHerbs.Herb.MOONFLOWER), herb(AlchemyHerbs.Herb.SHADOW_MUSHROOM), item(Items.INK_SAC), WATER, SALT)),
            legend(AlchemyLegends.Legend.SIX_PATHS, List.of(herb(AlchemyHerbs.Herb.CHAKRA_CRYSTAL), item(Items.ENDER_EYE), item(Items.BLAZE_POWDER), item(Items.PRISMARINE_CRYSTALS), CATALYST)),
            legend(AlchemyLegends.Legend.LIFE_TREE, List.of(item(Items.OAK_SAPLING), item(Items.GOLDEN_APPLE), item(Items.MOSS_BLOCK), item(Items.HONEY_BOTTLE), herb(AlchemyHerbs.Herb.WIND_GRASS))),
            legend(AlchemyLegends.Legend.STABILITY, List.of(SALT, item(Items.OBSIDIAN), item(Items.AMETHYST_SHARD), herb(AlchemyHerbs.Herb.SALT_CRYSTAL), CATALYST)),
            new Recipe("cleanse_serum", List.of(SALT, item(Items.MILK_BUCKET), item(Items.GOLDEN_APPLE), SYRINGE),
                    m -> Made.of(AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.CLEANSE, null, 100)),
                    () -> AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.CLEANSE, null, 100)));

    /**
     * A Herb Way pill as the notebook shows it (PLAN_SIMYA_FAZ4.md): the natures it wants, drawn as sigils. These never
     * match things by kind; the table brews them from the sum of the natures ({@link AlchemyPills#brew}).
     */
    private static Recipe pill(AlchemyPills.Kind kind) {
        List<Ing> wants = new ArrayList<>();
        for (AlchemyTraits.Nature nature : AlchemyTraits.Nature.values()) {
            int value = kind.wants[nature.ordinal()];
            if (value <= 0) continue;
            wants.add(new Ing(stack -> false, nature.title().append(" ×" + value),
                    () -> new ItemStack(ModItems.NATURE_SIGILS.get(nature).get(), value)));
        }
        return new Recipe(kind.recipeKey(), wants, m -> Made.no("pill", null), () -> kind.stack(75));
    }

    public static boolean isPill(Recipe recipe) {
        return recipe.key().startsWith("pill_");
    }

    /** Every recipe the notebook, the scrolls and the codex know of: the fixed ones, then the pills. */
    public static final List<Recipe> RECIPES;

    static {
        List<Recipe> all = new ArrayList<>(FIXED);
        for (AlchemyPills.Kind kind : AlchemyPills.Kind.values()) all.add(pill(kind));
        RECIPES = List.copyOf(all);
    }

    public static Recipe byKey(String key) {
        for (Recipe recipe : RECIPES) if (recipe.key.equals(key)) return recipe;
        return null;
    }

    /** Blood and essences survive a failed mix; the rest boils away. */
    public static boolean precious(ItemStack stack) {
        return stack.getItem() instanceof AlchemyItems.BloodSampleItem || stack.getItem() instanceof AlchemyItems.DnaEssenceItem;
    }

    /** As drawn: no time has gone by for the blood (tests, the books). */
    public static Result mix(List<ItemStack> slots) {
        return mix(slots, 0L);
    }

    /** The table's verdict on these stacks at game time {@code at} (empty ones ignored). Pure: consumes nothing. */
    public static Result mix(List<ItemStack> slots, long at) {
        now = at;
        List<ItemStack> inputs = new ArrayList<>();
        for (ItemStack stack : slots) if (!stack.isEmpty()) inputs.add(stack);
        Recipe nearest = null;
        int best = -1;
        for (Recipe recipe : FIXED) {
            int[] assignment = new int[recipe.ings.size()];
            int matched = match(recipe.ings, inputs, 0, new boolean[inputs.size()], assignment);
            if (matched == recipe.ings.size() && inputs.size() == recipe.ings.size()) {
                List<ItemStack> ordered = new ArrayList<>();
                for (int index : assignment) ordered.add(inputs.get(index));
                Made made = recipe.make.apply(ordered);
                return new Result(made.output(), recipe, matched, matched, made.reason(), made.clan());
            }
            int score = Math.min(matched, recipe.ings.size()) * 10 - Math.abs(inputs.size() - recipe.ings.size());
            if (score > best) {
                best = score;
                nearest = recipe;
            }
        }
        // the Herb Way: the natures of all the things together
        int[] sum = AlchemyTraits.sum(inputs);
        AlchemyPills.Kind pill = AlchemyPills.brew(sum, inputs.size());
        if (pill != null) {
            return new Result(pill.stack(AlchemyPills.purity(pill, sum)), byKey(pill.recipeKey()), inputs.size(), inputs.size(), null, null);
        }
        int matched = nearest == null ? 0 : match(nearest.ings, inputs, 0, new boolean[inputs.size()], new int[nearest.ings.size()]);
        if ((nearest == null || matched * 2 < nearest.ings.size()) && nearPill(sum, inputs.size()) != null) {
            return new Result(ItemStack.EMPTY, byKey(nearPill(sum, inputs.size()).recipeKey()), 0, 0, "near_pill", null);
        }
        return new Result(ItemStack.EMPTY, nearest, matched, nearest == null ? 0 : nearest.ings.size(), null, null);
    }

    /** A pill this brew is one or two points from (the cauldron's "it is starting to look like something"), or null. */
    public static AlchemyPills.Kind nearPill(int[] sum, int things) {
        if (things < 1) return null;
        AlchemyPills.Kind best = null;
        int bestDeficit = 3;
        for (AlchemyPills.Kind kind : AlchemyPills.Kind.values()) {
            int deficit = kind.deficit(sum);
            if (deficit > 0 && deficit < bestDeficit) {
                best = kind;
                bestDeficit = deficit;
            }
        }
        return best;
    }

    /** The most of these ingredients (from index i on) that distinct inputs can stand for; fills assignment for a full match. */
    private static int match(List<Ing> ings, List<ItemStack> inputs, int i, boolean[] used, int[] assignment) {
        if (i == ings.size()) return 0;
        int best = match(ings, inputs, i + 1, used, assignment);   // this one left unmatched
        for (int j = 0; j < inputs.size(); j++) {
            if (used[j] || !ings.get(i).test.test(inputs.get(j))) continue;
            used[j] = true;
            int[] trial = assignment.clone();
            int got = 1 + match(ings, inputs, i + 1, used, trial);
            used[j] = false;
            if (got > best) {
                best = got;
                trial[i] = j;
                System.arraycopy(trial, 0, assignment, 0, assignment.length);
                if (best == ings.size() - i) break;
            }
        }
        return best;
    }
}
