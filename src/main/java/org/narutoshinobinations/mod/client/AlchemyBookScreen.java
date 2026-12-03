package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.narutoshinobinations.mod.AlchemyItems;
import org.narutoshinobinations.mod.AlchemyRecipes;
import org.narutoshinobinations.mod.AlchemyTraits;
import org.narutoshinobinations.mod.AlchemyMentor;
import org.narutoshinobinations.mod.GeneticData;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.ShinobiClan;

/**
 * The alchemy notebook (what was found; riddles and ??? for the rest) or the creative-only codex (everything), as a
 * large two-page panel: bookmark tabs and a list on the left page, the chosen entry on the right with the things'
 * pictures (hover for their names). Tabs: First Steps, Recipes, Catalysts, My Blood, Encyclopedia.
 */
public final class AlchemyBookScreen extends Screen {
    private static final int INK = 0xFF2A1A0E, FAINT = 0xFF7A6248, PAGE = 0xFFF1E4C6, PAGE_DARK = 0xFFE3D2AE, LEATHER = 0xFF4A2A18;
    private static final String[] TABS = {"guide", "quests", "recipes", "ingredients", "catalysts", "blood", "encyclopedia", "body"};
    private final AlchemyItems.OpenBook book;
    private int tab, selected, listScroll, textScroll;
    private int left, top, w, h, split;
    private ItemStack hovered = ItemStack.EMPTY;

    public AlchemyBookScreen(AlchemyItems.OpenBook book) {
        super(ModText.text(book.codex() ? "screen.alchemy.codex" : "screen.alchemy.notebook"));
        this.book = book;
        this.tab = book.codex() ? 1 : 0;
    }

    @Override
    protected void init() {
        w = Math.min(width - 24, 460);
        h = Math.min(height - 24, 270);
        left = (width - w) / 2;
        top = (height - h) / 2;
        split = left + Math.max(140, w * 36 / 100);
    }

    /** For the self-test's pictures: that tab, its first entry. */
    public void showTab(int index) {
        tab = Math.floorMod(index, TABS.length);
        selected = listScroll = textScroll = 0;
    }

    private boolean knows(String key) {
        return book.codex() || book.known().contains(key);
    }

    // ---------------------------------------------------------------- the entries of the current tab

    /** Every ingredient with essences (the encyclopedia of the Herb Way). */
    private static final List<ItemStack> INGREDIENTS = AlchemyTraits.catalogue();

    private List<Component> entries() {
        List<Component> out = new ArrayList<>();
        switch (TABS[tab]) {
            // in the list only the short name: what is in brackets shows on the right page
            case "recipes" -> AlchemyRecipes.RECIPES.forEach(r -> out.add(knows(r.key())
                    ? Component.literal(r.title().getString().split(" [(]")[0]) : Component.literal("???")));
            case "catalysts" -> {
                for (ShinobiClan clan : ShinobiClan.values()) out.add(clan.displayComponent());
            }
            case "encyclopedia" -> {
                for (ShinobiClan clan : seenClans()) out.add(clan.displayComponent());
            }
            case "body" -> {
                for (String[] m : mutations()) out.add(ModText.text("alchemy.mutation." + m[0]));
            }
            case "ingredients" -> {
                for (ItemStack stack : INGREDIENTS) out.add(knows(AlchemyTraits.key(stack)) ? stack.getHoverName() : Component.literal("???"));
            }
            default -> { }
        }
        return out;
    }

    /** The "My Body" page's mutations, sent along as "mut:key:stage:locked" (AlchemyItems.AlchemyBookItem). */
    private List<String[]> mutations() {
        List<String[]> out = new ArrayList<>();
        for (String key : book.known()) if (key.startsWith("mut:")) out.add(key.substring(4).split(":"));
        return out;
    }

    private List<ShinobiClan> seenClans() {
        List<ShinobiClan> out = new ArrayList<>();
        for (ShinobiClan clan : ShinobiClan.values()) if (knows("seen:" + clan.key())) out.add(clan);
        return out;
    }

    private boolean listed() {
        return TABS[tab].equals("recipes") || TABS[tab].equals("catalysts") || TABS[tab].equals("encyclopedia") || TABS[tab].equals("ingredients") || TABS[tab].equals("body");
    }

    private int rows() {
        return (h - 50) / 12;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        hovered = ItemStack.EMPTY;
        // the leather cover, two pages and the spine
        graphics.fill(left - 6, top - 6, left + w + 6, top + h + 6, LEATHER);
        graphics.fill(left - 4, top - 4, left + w + 4, top + h + 4, 0xFF6B4026);
        graphics.fill(left, top, split - 2, top + h, PAGE);
        graphics.fill(split + 2, top, left + w, top + h, PAGE);
        graphics.fill(split - 2, top, split + 2, top + h, PAGE_DARK);
        graphics.fill(split - 1, top, split + 1, top + h, 0xFFB89A70);
        graphics.drawCenteredString(font, title.copy().withStyle(ChatFormatting.BOLD), left + w / 2, top - 6 - font.lineHeight, 0xFFF4E2B8);
        drawTabs(graphics, mouseX, mouseY);
        if (listed()) drawList(graphics, mouseX, mouseY);
        else drawLeftNote(graphics);
        drawRight(graphics, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (!hovered.isEmpty()) graphics.renderTooltip(font, hovered, mouseX, mouseY);
    }

    /** The bookmark tabs; returns nothing, places as tabX/tabWidth would. */
    private void drawTabs(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < TABS.length; i++) {
            int[] at = tabBox(i);
            Component label = ModText.text("screen.alchemy.tab." + TABS[i]);
            boolean on = i == tab, hover = mouseX >= at[0] && mouseX < at[0] + at[2] && mouseY >= at[1] && mouseY < at[1] + 14;
            graphics.fill(at[0], at[1], at[0] + at[2], at[1] + 14, on ? 0xFF8C2A1E : hover ? 0xFFC9A87A : 0xFFD8C29A);
            graphics.drawString(font, label, at[0] + 4, at[1] + 3, on ? 0xFFF8EBD0 : INK, false);
        }
        int under = tabBox(TABS.length - 1)[1] + 16;
        graphics.fill(left + 4, under, split - 6, under + 1, FAINT);
    }

    /** x, y, width of a tab: they run on as far as the left page goes, then a second row. */
    private int[] tabBox(int index) {
        int x = left + 6, y = top + 4;
        for (int i = 0; i <= index; i++) {
            int tw = font.width(ModText.text("screen.alchemy.tab." + TABS[i])) + 8;
            if (x + tw > split - 6) {
                x = left + 6;
                y += 16;
            }
            if (i == index) return new int[]{x, y, tw};
            x += tw + 2;
        }
        return new int[]{x, y, 0};
    }

    private int listTop() {
        return tabBox(TABS.length - 1)[1] + 22;
    }

    private void drawLeftNote(GuiGraphics graphics) {
        Component note = ModText.text("screen.alchemy.left." + (TABS[tab].equals("guide") || TABS[tab].equals("quests") ? TABS[tab] : "blood"));
        int y = listTop();
        for (FormattedCharSequence line : font.split(note, split - left - 16)) {
            graphics.drawString(font, line, left + 8, y, FAINT, false);
            y += font.lineHeight + 1;
        }
    }

    private void drawList(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Component> list = entries();
        int y = listTop();
        if (list.isEmpty()) {
            for (FormattedCharSequence line : font.split(ModText.text("screen.alchemy.encyclopedia_empty"), split - left - 16)) {
                graphics.drawString(font, line, left + 8, y, FAINT, false);
                y += font.lineHeight + 1;
            }
            return;
        }
        int rows = (top + h - 8 - y) / 12;
        listScroll = Mth.clamp(listScroll, 0, Math.max(0, list.size() - rows));
        for (int i = listScroll; i < Math.min(list.size(), listScroll + rows); i++) {
            boolean on = i == selected, hover = mouseX >= left + 4 && mouseX < split - 6 && mouseY >= y - 1 && mouseY < y + 11;
            if (on) graphics.fill(left + 4, y - 1, split - 6, y + 11, 0x558C2A1E);
            else if (hover) graphics.fill(left + 4, y - 1, split - 6, y + 11, 0x33000000);
            if (TABS[tab].equals("recipes")) {
                int color = knows(AlchemyRecipes.RECIPES.get(i).key()) ? INK : FAINT;
                graphics.drawString(font, fit(list.get(i), split - left - 18), left + 8, y + 1, color, false);
            } else if (TABS[tab].equals("body")) {   // stage pips, a lock when fixed
                String[] m = mutations().get(i);
                graphics.drawString(font, fit(list.get(i), split - left - 50), left + 8, y + 1, INK, false);
                int stage = Integer.parseInt(m[1]);
                for (int pip = 0; pip < 3; pip++) graphics.fill(split - 30 + pip * 6, y + 2, split - 26 + pip * 6, y + 7, pip < stage ? 0xFF6A2C8A : 0x33000000);
                if ("1".equals(m[2])) graphics.drawString(font, "\u25C6", split - 40, y + 1, 0xFF2E7DA0, false);
            } else if (TABS[tab].equals("ingredients")) {   // a dot of each nature it holds, once found out
                boolean known = knows(AlchemyTraits.key(INGREDIENTS.get(i)));
                graphics.drawString(font, fit(list.get(i), split - left - 50), left + 8, y + 1, known ? INK : FAINT, false);
                if (known) {
                    int dx = split - 10;
                    int[] traits = AlchemyTraits.of(INGREDIENTS.get(i));
                    for (AlchemyTraits.Nature nature : AlchemyTraits.Nature.values()) {
                        if (traits[nature.ordinal()] <= 0) continue;
                        dx -= 7;
                        graphics.fill(dx, y + 2, dx + 5, y + 7, 0xFF000000 | nature.color);
                    }
                }
            } else {   // a little swatch of the clan's colour
                ShinobiClan clan = TABS[tab].equals("catalysts") ? ShinobiClan.values()[i] : seenClans().get(i);
                graphics.fill(left + 8, y + 1, left + 15, y + 8, 0xFF000000 | GeneticData.color(clan));
                boolean done = TABS[tab].equals("catalysts") && knows("catalyst:" + clan.key());
                graphics.drawString(font, fit(list.get(i), split - left - 40), left + 19, y + 1, INK, false);
                if (done) graphics.drawString(font, "✔", split - 18, y + 1, 0xFF2E7D32, false);
            }
            y += 12;
        }
        if (list.size() > rows) {
            int height = rows * 12, bar = Math.max(12, height * rows / list.size());
            int at = listTop() + (height - bar) * listScroll / Math.max(1, list.size() - rows);
            graphics.fill(split - 6, at, split - 4, at + bar, 0xFF9C7C56);
        }
    }

    private FormattedCharSequence fit(Component text, int width) {
        List<FormattedCharSequence> lines = font.split(text, width);
        return lines.isEmpty() ? FormattedCharSequence.EMPTY : lines.get(0);
    }

    /** The right page: a heading, maybe pictures, then text that scrolls. */
    private void drawRight(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = split + 10, width = left + w - x - 10, y = top + 10;
        List<Component> text = new ArrayList<>();
        switch (TABS[tab]) {
            case "guide" -> {
                y = heading(graphics, ModText.text("screen.alchemy.tab.guide"), x, y);
                for (int i = 1; i <= 9; i++) {
                    text.add(ModText.text("screen.alchemy.guide." + i));
                    text.add(Component.empty());
                }
            }
            case "quests" -> {   // the apprentice tasks (PLAN_CIRAKLIK_KIRALAMA_ANLASMA.md)
                y = heading(graphics, ModText.text("screen.alchemy.tab.quests"), x, y);
                int title = GeneticData.title(book.known(), book.xp());
                text.add(ModText.text("screen.alchemy.your_title", ModText.text("screen.alchemy.title." + title), book.xp()).withStyle(ChatFormatting.BOLD));
                text.add(Component.empty());
                if (title == 0) text.add(ModText.text("screen.alchemy.quests_locked"));
                for (AlchemyMentor.Quest quest : AlchemyMentor.QUESTS) {
                    boolean done = quest.done().test(book.known());
                    text.add(Component.literal(done ? "\u2714 " : "\u2610 ").append(ModText.text("mentor.quest." + quest.key() + ".title"))
                            .withStyle(done ? ChatFormatting.DARK_GREEN : ChatFormatting.RESET));
                }
                text.add(Component.empty());
                int next = AlchemyMentor.nextQuest(book.known());
                if (title >= 1 && next >= 0) {
                    text.add(ModText.text("screen.alchemy.mentor_says").withStyle(ChatFormatting.ITALIC));
                    text.add(ModText.text("mentor.quest." + AlchemyMentor.QUESTS.get(next).key() + ".hint"));
                    text.add(Component.empty());
                }
                text.add(ModText.text("screen.alchemy.exams", AlchemyMentor.JOURNEYMAN_XP, AlchemyMentor.JOURNEYMAN_PURITY,
                        AlchemyMentor.MASTER_XP, AlchemyMentor.MASTER_PURITY));
            }
            case "blood" -> {
                y = heading(graphics, ModText.text("screen.alchemy.my_blood"), x, y);
                graphics.drawString(font, ModText.text("screen.alchemy.genes", book.resistance(), book.load()), x, y, 0xFF8C1A1A, false);
                y += font.lineHeight + 2;
                int full = book.resistance() <= 0 ? 0 : Math.min(width, width * book.load() / book.resistance());   // how full the body is
                graphics.fill(x, y, x + width, y + 6, 0xFFCDB993);
                graphics.fill(x, y, x + full, y + 6, 0xFF9B1C2C);
                y += 12;
                int title = GeneticData.title(book.known(), book.xp());
                text.add(ModText.text("screen.alchemy.rank", ModText.text("screen.alchemy.title." + title), book.xp(),
                        GeneticData.purityCap(Math.max(0, title - 1))));
                text.add(Component.empty());
                text.add(ModText.text("screen.alchemy.my_transfers").withStyle(ChatFormatting.BOLD));
                if (book.transfers().isEmpty()) text.add(ModText.text("none").withStyle(ChatFormatting.DARK_GRAY));
                for (String entry : book.transfers()) {
                    String[] parts = entry.split(":");
                    ShinobiClan clan = ShinobiClan.fromKey(parts[0]);
                    int adapt = parts.length > 1 ? Integer.parseInt(parts[1]) : 100;
                    if (clan != null) text.add(ModText.text(adapt >= 100 ? "screen.alchemy.settled" : "screen.alchemy.settling", clan.displayComponent(), adapt));
                }
            }
            case "recipes" -> {
                AlchemyRecipes.Recipe recipe = AlchemyRecipes.RECIPES.get(Mth.clamp(selected, 0, AlchemyRecipes.RECIPES.size() - 1));
                boolean known = knows(recipe.key());
                y = heading(graphics, known ? recipe.title() : Component.literal("???"), x, y);
                if (known) {
                    // the result twice the size, and the things it wants in slots
                    ItemStack result = recipe.result().get();
                    graphics.pose().pushPose();
                    graphics.pose().translate(x + width - 32, top + 8, 0);
                    graphics.pose().scale(2.0F, 2.0F, 1.0F);
                    graphics.renderItem(result, 0, 0);
                    graphics.pose().popPose();
                    if (in(mouseX, mouseY, x + width - 32, top + 8, 32)) hovered = result;
                }
                int sx = x;
                for (AlchemyRecipes.Ing ing : recipe.ings()) {
                    slot(graphics, sx, y);
                    ItemStack icon = known ? ing.icon().get() : ItemStack.EMPTY;
                    if (icon.isEmpty() || icon.is(Items.BARRIER)) {
                        graphics.drawCenteredString(font, "?", sx + 9, y + 5, known ? 0xFF8C2A1E : FAINT);
                    } else {
                        graphics.renderItem(icon, sx + 1, y + 1);
                        if (in(mouseX, mouseY, sx + 1, y + 1, 16)) hovered = icon;
                    }
                    sx += 20;
                }
                y += 26;
                if (known) {
                    for (AlchemyRecipes.Ing ing : recipe.ings()) text.add(Component.literal("• ").append(ing.name()));
                    text.add(Component.empty());
                    text.add(recipe.riddle().copy().withStyle(ChatFormatting.ITALIC, ChatFormatting.DARK_GRAY));
                } else {
                    text.add(ModText.text("screen.alchemy.unknown_recipe").withStyle(ChatFormatting.DARK_GRAY));
                    text.add(Component.empty());
                    text.add(recipe.riddle().copy().withStyle(ChatFormatting.ITALIC));
                }
            }
            case "catalysts" -> {
                ShinobiClan clan = ShinobiClan.values()[Mth.clamp(selected, 0, ShinobiClan.values().length - 1)];
                y = heading(graphics, clan.displayComponent(), x, y);
                slot(graphics, x, y);
                if (knows("catalyst:" + clan.key())) {
                    ItemStack icon = new ItemStack(GeneticData.catalyst(clan));
                    graphics.renderItem(icon, x + 1, y + 1);
                    if (in(mouseX, mouseY, x + 1, y + 1, 16)) hovered = icon;
                    graphics.drawString(font, icon.getHoverName(), x + 24, y + 5, INK, false);
                } else {
                    graphics.drawCenteredString(font, "?", x + 9, y + 5, 0xFF8C2A1E);
                    graphics.drawString(font, ModText.text("screen.alchemy.catalyst_unknown_short"), x + 24, y + 5, FAINT, false);
                }
                y += 26;
                text.add(knows("hint:" + clan.key()) || knows("catalyst:" + clan.key())
                        ? ModText.text("alchemy.catalyst_riddle." + clan.key()).withStyle(ChatFormatting.ITALIC)
                        : ModText.text("screen.alchemy.catalyst_how").withStyle(ChatFormatting.DARK_GRAY));
            }
            case "body" -> {
                List<String[]> all = mutations();
                if (all.isEmpty()) {
                    text.add(ModText.text("screen.alchemy.body_none").withStyle(ChatFormatting.DARK_GRAY));
                    break;
                }
                String[] m = all.get(Mth.clamp(selected, 0, all.size() - 1));
                y = heading(graphics, ModText.text("alchemy.mutation." + m[0]), x, y);
                text.add(ModText.text("screen.alchemy.body_stage", m[1], 3));
                text.add(ModText.text("alchemy.mutation." + m[0] + ".good").withStyle(ChatFormatting.DARK_GREEN));
                text.add(ModText.text("alchemy.mutation." + m[0] + ".bad").withStyle(ChatFormatting.DARK_RED));
                text.add(Component.empty());
                text.add(ModText.text("1".equals(m[2]) ? "screen.alchemy.body_locked" : "screen.alchemy.body_grows").withStyle(ChatFormatting.ITALIC));
                text.add(Component.empty());
                text.add(ModText.text("screen.alchemy.body_how").withStyle(ChatFormatting.DARK_GRAY));
            }
            case "ingredients" -> {
                ItemStack stack = INGREDIENTS.get(Mth.clamp(selected, 0, INGREDIENTS.size() - 1));
                boolean known = knows(AlchemyTraits.key(stack));
                y = heading(graphics, known ? stack.getHoverName() : Component.literal("???"), x, y);
                slot(graphics, x, y);
                if (known) {
                    graphics.renderItem(stack, x + 1, y + 1);
                    if (in(mouseX, mouseY, x + 1, y + 1, 16)) hovered = stack;
                } else {
                    graphics.drawCenteredString(font, "?", x + 9, y + 5, 0xFF8C2A1E);
                }
                y += 26;
                int found = 0;
                for (ItemStack each : INGREDIENTS) if (knows(AlchemyTraits.key(each))) found++;
                text.add(ModText.text("screen.alchemy.ingredients_found", found, INGREDIENTS.size()).withStyle(ChatFormatting.DARK_GRAY));
                text.add(Component.empty());
                if (known) {
                    text.add(ModText.text("tooltip.alchemy.natures").append(AlchemyTraits.describe(AlchemyTraits.of(stack))));
                    text.add(Component.empty());
                }
                text.add(ModText.text("screen.alchemy.ingredients_how").withStyle(ChatFormatting.DARK_GRAY));
                text.add(Component.empty());
                text.add(ModText.text("screen.alchemy.natures_cycle").withStyle(ChatFormatting.ITALIC));
            }
            case "encyclopedia" -> {
                List<ShinobiClan> seen = seenClans();
                if (seen.isEmpty()) {
                    text.add(ModText.text("screen.alchemy.encyclopedia_how").withStyle(ChatFormatting.DARK_GRAY));
                    break;
                }
                ShinobiClan clan = seen.get(Mth.clamp(selected, 0, seen.size() - 1));
                y = heading(graphics, clan.displayComponent(), x, y);
                graphics.fill(x, y, x + 18, y + 18, 0xFF000000 | GeneticData.color(clan));
                graphics.renderItem(AlchemyItems.BloodSampleItem.of(clan, "?"), x + 1, y + 1);
                y += 24;
                text.add(ModText.text("screen.alchemy.card_resistance", GeneticData.resistanceOf(clan)));
                text.add(ModText.text("screen.alchemy.card_load", GeneticData.transferCost(clan)));
                text.add(ModText.text("alchemy.symptom." + clan.key()).withStyle(ChatFormatting.DARK_RED));
                text.add(ModText.text("screen.alchemy.card_catalyst", knows("catalyst:" + clan.key())
                        ? GeneticData.catalyst(clan).getDescription() : Component.literal("???")));
            }
            default -> { }
        }
        // the text below, wrapped and scrollable
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (Component c : text) {
            if (c.getString().isEmpty()) lines.add(FormattedCharSequence.EMPTY);
            else lines.addAll(font.split(c, width));
        }
        int visible = Math.max(1, (top + h - 8 - y) / (font.lineHeight + 1));
        textScroll = Mth.clamp(textScroll, 0, Math.max(0, lines.size() - visible));
        for (int i = textScroll; i < Math.min(lines.size(), textScroll + visible); i++) {
            graphics.drawString(font, lines.get(i), x, y, INK, false);
            y += font.lineHeight + 1;
        }
        if (lines.size() > visible) graphics.drawString(font, "▼", left + w - 12, top + h - 12, FAINT, false);
    }

    private int heading(GuiGraphics graphics, Component text, int x, int y) {
        graphics.drawString(font, text.copy().withStyle(ChatFormatting.BOLD), x, y, 0xFF5A1A12, false);
        graphics.fill(x, y + font.lineHeight + 1, x + Math.min(font.width(text) + 20, left + w - x - 44), y + font.lineHeight + 2, FAINT);
        return y + font.lineHeight + 6;
    }

    private static void slot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF5C4630);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFF8EED8);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFFD9C6A0);
    }

    private static boolean in(int mx, int my, int x, int y, int size) {
        return mx >= x && mx < x + size && my >= y && my < y + size;
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < TABS.length; i++) {
            int[] at = tabBox(i);
            if (mouseX >= at[0] && mouseX < at[0] + at[2] && mouseY >= at[1] && mouseY < at[1] + 14) {
                tab = i;
                selected = listScroll = textScroll = 0;
                return true;
            }
        }
        if (listed() && mouseX >= left + 4 && mouseX < split - 6 && mouseY >= listTop() - 1) {
            int index = listScroll + (int) ((mouseY - listTop() + 1) / 12);
            if (index < entries().size()) {
                selected = index;
                textScroll = 0;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int step = (int) -Math.signum(delta);
        if (mouseX < split) listScroll = Math.max(0, listScroll + step);
        else textScroll = Math.max(0, textScroll + step);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
