package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import org.narutoshinobinations.mod.JutsuType;

/** Snapshot-driven editor. The server remains authoritative over permissions and recipes. */
public class HandSealSettingsScreen extends Screen {
    private static final String[] SEALS = {"rat", "ox", "tiger", "hare", "dragon", "snake", "horse",
            "ram", "monkey", "bird", "dog", "boar", "clone", "palms", "one_hand", "mind_transfer"};
    private final boolean operator;
    private final Screen parent;
    private CompoundTag snapshot = new CompoundTag();
    private final List<CompoundTag> steps = new ArrayList<>();
    private final List<EditBox> durations = new ArrayList<>();
    private JutsuType selected;
    private String query = "";
    private boolean ruleEnabled;
    private int page, scroll, left, top, panelWidth, panelHeight, split, rows, stepRows;
    private int waitingRevision = -1;
    private long previewStart = -1;
    private EditBox search;
    private boolean returningFromConfirmation;
    private PreviewRenderer previewRenderer;

    /** Optional integration point; bounds cover the step-editor viewport during playback. */
    @FunctionalInterface
    public interface PreviewRenderer {
        void render(GuiGraphics graphics, int x, int y, int width, int height,
                String seal, int durationMs, int elapsedMs, float partialTick);
    }

    public void setPreviewRenderer(PreviewRenderer renderer) { previewRenderer = renderer; }

    public HandSealSettingsScreen(boolean operator, Screen parent) {
        super(text(operator ? "operator_title" : "personal_title"));
        this.operator = operator;
        this.parent = parent;
        this.previewRenderer = HandSealVisuals::renderSettingsPreview;
    }

    public static Component text(String key, Object... args) {
        return Component.translatable("screen.naruto_shinobi_nations.hand_seals." + key, args);
    }

    @Override protected void init() {
        if (operator && !AdminPanelScreen.canAdminister()) { onClose(); return; }
        if (returningFromConfirmation) {
            returningFromConfirmation = false;
            rebuild();
            return;
        }
        snapshot = ClientHandSealData.settings().copy();
        if (selected == null) { selected = JutsuType.values()[0]; loadRule(); }
        rebuild();
        ClientHandSealData.requestSettings();
    }

    /** Network receiver calls this for an already-open screen; never requests recursively. */
    public void refreshSnapshot() {
        snapshot = ClientHandSealData.settings().copy();
        // Any authoritative response settles the pending state, including a rejected stale patch.
        waitingRevision = -1;
        previewStart = -1;
        loadRule();
        if (minecraft != null && minecraft.screen == this) rebuild();
    }

    private boolean editable() {
        return ClientHandSealData.ready() && waitingRevision < 0
                && (operator ? AdminPanelScreen.canAdminister()
                : snapshot.getBoolean("enabled") && snapshot.getBoolean("personalAllowed"));
    }

    private static boolean defaultTrue(CompoundTag tag, String key) {
        return !tag.contains(key) || tag.getBoolean(key);
    }

    private boolean recipeEditable() {
        return editable() && selected != null;
    }

    private CompoundTag standard(String key) { return findRule("rules", key); }

    private CompoundTag findRule(String list, String key) {
        ListTag rules = snapshot.getList(list, Tag.TAG_COMPOUND);
        for (int i = 0; i < rules.size(); i++) {
            CompoundTag rule = rules.getCompound(i);
            if (key.equals(rule.getString("key"))) return rule;
        }
        return new CompoundTag();
    }

    private void loadRule() {
        steps.clear(); scroll = 0;
        if (selected == null) return;
        CompoundTag rule = operator ? standard(selected.key()) : findRule("personalRules", selected.key());
        if (rule.isEmpty()) rule = standard(selected.key());
        ruleEnabled = rule.getBoolean("enabled");
        ListTag recipe = rule.getList("steps", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(64, recipe.size()); i++) steps.add(recipe.getCompound(i).copy());
    }

    private List<JutsuType> filtered() {
        String needle = query.toLowerCase(Locale.ROOT).strip();
        return Arrays.stream(JutsuType.values()).filter(j -> j.key().toLowerCase(Locale.ROOT).contains(needle)
                || j.displayName().toLowerCase(Locale.ROOT).contains(needle)
                || Component.translatable(j.translationKey()).getString().toLowerCase(Locale.ROOT).contains(needle)).toList();
    }

    private Button button(int x, int y, int w, Component label, boolean active, Button.OnPress action) {
        Button result = addRenderableWidget(Button.builder(label, action).bounds(x, y, Math.max(16, w), 20).build());
        result.active = active;
        return result;
    }

    private Component toggle(String key, boolean value) {
        return text(key, Component.translatable(value ? "options.on" : "options.off"));
    }

    private void flag(String key, boolean value) {
        CompoundTag patch = new CompoundTag(); patch.putBoolean(key, value); send(patch);
    }

    private void send(CompoundTag patch) {
        if (!ClientHandSealData.ready() || waitingRevision >= 0
                || operator && !AdminPanelScreen.canAdminister()) return;
        waitingRevision = snapshot.getInt("revision");
        previewStart = -1;
        ClientHandSealData.saveSettings(operator, patch);
        rebuild();
    }

    private void rebuild() {
        clearWidgets(); durations.clear();
        panelWidth = Math.min(760, width - 12); panelHeight = Math.min(460, height - 12);
        left = (width - panelWidth) / 2; top = (height - panelHeight) / 2;
        if (width < 420 || height < 228) {
            button(left + 8, top + panelHeight - 28, panelWidth - 16, Component.translatable("gui.done"), true, b -> onClose());
            return;
        }
        split = left + Math.max(150, panelWidth / 3);
        rows = Math.max(1, (panelHeight - 164) / 24);
        // Steps start at 110; reserve four pixels before the action row at height - 100.
        stepRows = Math.max(1, (panelHeight - 210) / 24);
        boolean ready = ClientHandSealData.ready() && waitingRevision < 0;
        int half = (panelWidth - 28) / 2;
        if (operator) {
            button(left + 8, top + 30, half, toggle("system", snapshot.getBoolean("enabled")), ready,
                    b -> flag("enabled", !snapshot.getBoolean("enabled")));
            button(left + 16 + half, top + 30, half, text(snapshot.getBoolean("personalAllowed") ? "player_choice" : "op_standard"), ready,
                    b -> flag("personalAllowed", !snapshot.getBoolean("personalAllowed")));
        } else {
            button(left + 8, top + 30, half, toggle("personal", defaultTrue(snapshot, "personalEnabled")), editable(),
                    b -> flag("personalEnabled", !defaultTrue(snapshot, "personalEnabled")));
            button(left + 16 + half, top + 30, half, toggle("naruto_run", defaultTrue(snapshot, "narutoRun")), ready,
                    b -> flag("narutoRun", !defaultTrue(snapshot, "narutoRun")));
        }
        search = new EditBox(font, left + 8, top + 58, split - left - 16, 20, text("search"));
        search.setMaxLength(100); search.setHint(text("search")); search.setValue(query);
        search.setResponder(value -> { query = value; page = 0; rebuild(); setFocused(search); });
        addRenderableWidget(search);
        List<JutsuType> list = filtered();
        int pages = Math.max(1, (list.size() + rows - 1) / rows); page = Math.min(page, pages - 1);
        for (int i = 0; i < rows && page * rows + i < list.size(); i++) {
            JutsuType j = list.get(page * rows + i);
            button(left + 8, top + 84 + i * 24, split - left - 16,
                    Component.translatable(j.translationKey()), true, b -> { selected = j; loadRule(); previewStart = -1; rebuild(); });
        }
        button(left + 8, top + panelHeight - 82, 30, Component.literal("<"), page > 0, b -> { page--; rebuild(); });
        button(split - 38, top + panelHeight - 82, 30, Component.literal(">"), page + 1 < pages, b -> { page++; rebuild(); });
        int x = split + 8, w = left + panelWidth - x - 8;
        button(x, top + 86, w, toggle("recipe", ruleEnabled), recipeEditable(), b -> { ruleEnabled = !ruleEnabled; rebuild(); });
        scroll = Math.max(0, Math.min(scroll, Math.max(0, steps.size() - stepRows)));
        for (int r = 0; r < stepRows && scroll + r < steps.size(); r++) {
            final int index = scroll + r; CompoundTag step = steps.get(index); int y = top + 110 + r * 24;
            button(x, y, w - 154, text("seal." + step.getString("seal")), recipeEditable(), b -> {
                int current = Arrays.asList(SEALS).indexOf(step.getString("seal"));
                step.putString("seal", SEALS[(current + 1) % SEALS.length]); rebuild();
            });
            EditBox duration = new EditBox(font, x + w - 150, y, 58, 20, text("duration"));
            duration.setMaxLength(5); duration.setFilter(s -> s.isEmpty() || s.matches("[0-9]{1,5}") && Integer.parseInt(s) <= 10000);
            duration.setValue(Integer.toString(Math.max(0, Math.min(10000, step.getInt("ms")))));
            duration.setResponder(s -> { if (!s.isEmpty()) step.putInt("ms", Integer.parseInt(s)); });
            duration.setEditable(recipeEditable()); addRenderableWidget(duration); durations.add(duration);
            button(x + w - 88, y, 26, Component.literal("↑"), recipeEditable() && index > 0,
                    b -> { java.util.Collections.swap(steps, index, index - 1); rebuild(); });
            button(x + w - 58, y, 26, Component.literal("↓"), recipeEditable() && index + 1 < steps.size(),
                    b -> { java.util.Collections.swap(steps, index, index + 1); rebuild(); });
            button(x + w - 28, y, 28, Component.literal("−"), recipeEditable(), b -> { steps.remove(index); rebuild(); });
        }
        button(x, top + panelHeight - 100, w / 3 - 3, text("add"), recipeEditable() && steps.size() < 64,
                b -> { CompoundTag step = new CompoundTag(); step.putString("seal", "rat"); step.putInt("ms", 150); steps.add(step); scroll = Math.max(0, steps.size() - stepRows); rebuild(); });
        button(x + w / 3, top + panelHeight - 100, w / 3 - 3, text("preview"), !steps.isEmpty(), b -> {
            var sequence=steps.stream().map(org.narutoshinobinations.mod.HandSealStep::load).toList();
            minecraft.setScreen(new HandSealPreviewScreen(sequence, () -> {
                returningFromConfirmation=true;
                minecraft.setScreen(this);
            }));
        });
        button(x + 2 * w / 3, top + panelHeight - 100, w / 3, text("save"), recipeEditable(), b -> saveRule());
        button(x, top + panelHeight - 76, w, text("bulk"), recipeEditable(), b -> confirmBulk());
        button(left + 8, top + panelHeight - 28, 95, Component.translatable("gui.done"), true, b -> onClose());
        button(left + panelWidth - 103, top + panelHeight - 28, 95, text("refresh"), true,
                b -> { waitingRevision = -1; ClientHandSealData.requestSettings(); rebuild(); });
    }

    private CompoundTag recipe() {
        CompoundTag rule = new CompoundTag(); rule.putBoolean("enabled", ruleEnabled);
        ListTag list = new ListTag(); steps.forEach(s -> list.add(s.copy())); rule.put("steps", list); return rule;
    }

    private void saveRule() {
        if (!recipeEditable()) return;
        CompoundTag patch = new CompoundTag(); patch.putString("key", selected.key()); patch.put("rule", recipe()); send(patch);
    }

    private boolean eligible(JutsuType jutsu) {
        return !standard(jutsu.key()).getList("steps", Tag.TAG_COMPOUND).isEmpty();
    }

    private void confirmBulk() {
        if (!recipeEditable()) return;
        CompoundTag current = recipe();
        minecraft.setScreen(new ConfirmScreen(confirmed -> {
            // Submit before setScreen invokes init; returning must not invalidate ready().
            if (confirmed && recipeEditable()) {
                ListTag rules = new ListTag();
                for (JutsuType j : JutsuType.values()) if (eligible(j)) {
                    CompoundTag rule = current.copy(); rule.putString("key", j.key()); rules.add(rule);
                }
                if (!rules.isEmpty()) {
                    CompoundTag patch = new CompoundTag(); patch.put("rules", rules); send(patch);
                }
            }
            returningFromConfirmation = true;
            minecraft.setScreen(this);
        }, text("bulk"), text("bulk_confirm")));
    }

    @Override public boolean mouseScrolled(double x, double y, double delta) {
        if (x >= split && y >= top + 110 && y < top + panelHeight - 104 && delta != 0) {
            scroll += delta < 0 ? 1 : -1; rebuild(); return true;
        }
        return super.mouseScrolled(x, y, delta);
    }

    @Override public void tick() {
        if (operator && !AdminPanelScreen.canAdminister()) { onClose(); return; }
        if (search != null) search.tick(); durations.forEach(EditBox::tick);
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g); AdminPanelScreen.frame(g, left, top, panelWidth, panelHeight);
        g.drawCenteredString(font, title, width / 2, top + 10, 0x68E4EC);
        if (width < 420 || height < 228) {
            g.drawWordWrap(font, text("small"), left + 8, top + 54, panelWidth - 16, 0xFFFFFF);
            super.render(g, mouseX, mouseY, partialTick); return;
        }
        if (selected != null) {
            g.drawString(font, font.plainSubstrByWidth(Component.translatable(selected.translationKey()).getString(), left + panelWidth - split - 16), split + 8, top + 59, 0xFFFFFF);
            g.drawString(font, text(standard(selected.key()).getBoolean("adapted") ? "adapted" : "researched"), split + 8, top + 76, 0x8CA9B9);
        }
        int count = filtered().size();
        g.drawCenteredString(font, text("page", page + 1, Math.max(1, (count + rows - 1) / rows)), (left + split) / 2, top + panelHeight - 44, 0x8CA9B9);
        Component status = !ClientHandSealData.ready() ? text("loading") : waitingRevision >= 0 ? text("waiting")
                : !editable() ? text("locked") : text("limits");
        String previewSeal = null;
        int previewDuration = 0, previewElapsed = 0;
        if (previewStart >= 0) {
            long elapsed = System.currentTimeMillis() - previewStart; boolean playing = false;
            for (CompoundTag step : steps) {
                int ms = Math.max(0, step.getInt("ms"));
                if (elapsed < ms) {
                    previewSeal = step.getString("seal"); previewDuration = ms; previewElapsed = (int) elapsed;
                    status = text("playing", text("seal." + previewSeal), ms); playing = true; break;
                }
                elapsed -= ms;
            }
            if (!playing) previewStart = -1;
        }
        g.drawString(font, font.plainSubstrByWidth(status.getString(), panelWidth - 16), left + 8, top + panelHeight - 54, 0xB4DDE9);
        super.render(g, mouseX, mouseY, partialTick);
        if (previewSeal != null && previewRenderer != null) {
            previewRenderer.render(g, split + 8, top + 110, left + panelWidth - split - 16,
                    stepRows * 24 - 4, previewSeal, previewDuration, previewElapsed, partialTick);
        }
    }

    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
